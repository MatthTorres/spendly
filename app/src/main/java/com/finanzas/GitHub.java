package com.finanzas;

import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class GitHub {

    private static final String API = "https://api.github.com";

    public static class Archivo {
        public String content;
        public String error;
    }

    private static class Res {
        int code;
        String body;
        boolean ok;
        String error;
    }

    public static boolean isConfigured() {
        return !Store.prefsString("gh_token", "").isEmpty()
                && !Store.prefsString("gh_repo", "").isEmpty();
    }

    public static void saveConfig(String token, String repo, String branch) {
        Store.setPrefsString("gh_token", token == null ? "" : token.trim());
        String rr = repo == null ? "" : repo.trim();
        int i = rr.indexOf("github.com/");
        if (i >= 0) rr = rr.substring(i + 11);
        if (rr.endsWith(".git")) rr = rr.substring(0, rr.length() - 4);
        while (rr.endsWith("/")) rr = rr.substring(0, rr.length() - 1);
        Store.setPrefsString("gh_repo", rr);
        Store.setPrefsString("gh_branch", branch == null ? "" : branch.trim());
    }

    private static String token() {
        return Store.prefsString("gh_token", "");
    }

    private static String repo() {
        return Store.prefsString("gh_repo", "");
    }

    private static String branch() {
        String b = Store.prefsString("gh_branch", "");
        if (b.isEmpty()) {
            b = "main";
            Res r = req("GET", "/repos/" + repo(), null);
            if (r.ok) {
                try {
                    String def = new JSONObject(r.body).optString("default_branch", "");
                    if (!def.isEmpty()) b = def;
                } catch (Exception e) {
                }
            }
            Store.setPrefsString("gh_branch", b);
        }
        return b;
    }

    private static Res req(String method, String path, String jsonBody) {
        Res r = new Res();
        HttpURLConnection conn = null;
        try {
            URL url = new URL(API + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("Authorization", "Bearer " + token());
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            if (jsonBody != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                OutputStream os = conn.getOutputStream();
                os.write(jsonBody.getBytes("UTF-8"));
                os.close();
            }
            r.code = conn.getResponseCode();
            InputStream is = (r.code >= 400) ? conn.getErrorStream() : conn.getInputStream();
            r.body = leer(is);
            r.ok = (r.code >= 200 && r.code < 300);
            if (!r.ok) r.error = "HTTP " + r.code + ": " + msgDe(r.body);
        } catch (Exception e) {
            r.ok = false;
            r.error = "Error de red: " + (e.getMessage() == null ? e.toString() : e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
        return r;
    }

    private static String leer(InputStream is) {
        if (is == null) return "";
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            return bos.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }


    private static String enc(String seg) {
        try {
            return URLEncoder.encode(seg, "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return seg;
        }
    }

    private static String contentsPath(String path) {
        StringBuilder sb = new StringBuilder("/repos/" + repo() + "/contents/");
        String[] parts = path.split("/");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("/");
            sb.append(enc(parts[i]));
        }
        return sb.toString();
    }

    // Lee un archivo del repositorio. 404/409 = no existe aún (content null, sin error)
    public static Archivo getFile(String path) {
        Archivo a = new Archivo();
        Res r = req("GET", contentsPath(path) + "?ref=" + enc(branch()), null);
        if (r.ok) {
            try {
                JSONObject o = new JSONObject(r.body);
                String c = o.optString("content", "");
                if (c.isEmpty()) {
                    a.error = "No se pudo leer " + path + " (vacío o demasiado grande)";
                } else {
                    c = c.replace("\n", "").replace("\r", "");
                    a.content = new String(Base64.decode(c, Base64.DEFAULT), "UTF-8");
                }
            } catch (Exception e) {
                a.error = "No se pudo leer " + path;
            }
        } else if (r.code == 404 || r.code == 409) {
            a.content = null;
            a.error = null;
        } else {
            a.error = r.error;
        }
        return a;
    }

    // Sube un archivo (crea o actualiza). Devuelve null si salió bien o un mensaje de error
    public static String putFile(String path, String content, String message) {
        String sha = null;
        Res gr = req("GET", contentsPath(path) + "?ref=" + enc(branch()), null);
        if (gr.ok) {
            try {
                sha = new JSONObject(gr.body).optString("sha", "");
            } catch (Exception e) {
            }
        } else if (gr.code != 404 && gr.code != 409) {
            return gr.error;
        }
        try {
            JSONObject p = new JSONObject();
            p.put("message", message);
            p.put("content", Base64.encodeToString(content.getBytes("UTF-8"), Base64.NO_WRAP));
            p.put("branch", branch());
            if (sha != null && !sha.isEmpty()) p.put("sha", sha);
            Res r = req("PUT", contentsPath(path), p.toString());
            if (r.ok) return null;
            return r.error;
        } catch (Exception e) {
            return "Error al subir: " + (e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    // Valida token/repo y guarda la rama por defecto. Devuelve null si todo OK
    public static String testConnection() {
        if (token().isEmpty()) return "Falta el token de GitHub";
        if (repo().isEmpty()) return "Falta el repositorio (usuario/nombre)";
        Res r = req("GET", "/repos/" + repo(), null);
        if (!r.ok) return "No se pudo conectar: " + r.error;
        try {
            String def = new JSONObject(r.body).optString("default_branch", "");
            if (!def.isEmpty()) Store.setPrefsString("gh_branch", def);
        } catch (Exception e) {
        }
        return null;
    }

    private static String msgDe(String body) {
        if (body == null || body.isEmpty()) return "";
        try {
            String m = new JSONObject(body).optString("message", "");
            if (!m.isEmpty()) return m;
        } catch (Exception e) {
        }
        return corta(body);
    }

    private static String corta(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ");
        return s.length() > 140 ? s.substring(0, 140) : s;
    }
}

