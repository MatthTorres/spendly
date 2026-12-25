package com.finanzas;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Store {

    public static final String PREF = "finanzas_prefs";

    // Tipos de gastos sugeridos
    public static final String[] TIPOS = {
        "ropa", "mercado", "celular", "transporte", "arriendo",
        "mascota", "cuidado personal", "medico", "viaje", "inversion", "otros"
    };

    private static Context appContext;

    public static class Gasto {
        public int id;
        public double monto;
        public long fecha;
        public long hora;
        public String nombre;
        public String tipo;
        public String foto = "";
    }

    public static class Usuario {
        public String correo;
        public String nombre;
        public String password;
        public String pregunta = "";
        public String respuesta = "";
    }

    public static void init(Context c) {
        appContext = c.getApplicationContext();
    }

    private static SharedPreferences prefs() {
        return appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String prefsString(String key, String def) {
        return prefs().getString(key, def);
    }

    public static void setPrefsString(String key, String value) {
        prefs().edit().putString(key, value).apply();
    }

    // ---- Sesión ----
    public static boolean isLoggedIn() {
        return !prefsString("session", "").isEmpty();
    }

    public static void setSession(String correo) {
        setPrefsString("session", correo);
    }

    public static String getSession() {
        return prefsString("session", "");
    }

    // ---- Usuarios ----
    public static Usuario findUser(String correo) {
        if (correo == null) return null;
        for (Usuario u : loadUsers()) {
            if (u.correo.equalsIgnoreCase(correo)) return u;
        }
        return null;
    }

    public static void saveUser(Usuario u) {
        List<Usuario> list = loadUsers();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).correo.equalsIgnoreCase(u.correo)) {
                list.set(i, u);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(u);
        saveUsers(list);
    }

    public static List<Usuario> loadUsers() {
        List<Usuario> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefsString("usuarios", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Usuario u = new Usuario();
                u.correo = o.getString("correo");
                u.nombre = o.getString("nombre");
                u.password = o.getString("password");
                u.pregunta = o.optString("pregunta", "");
                u.respuesta = o.optString("respuesta", "");
                list.add(u);
            }
        } catch (Exception e) {
            // sin usuarios guardados
        }
        return list;
    }

    private static void saveUsers(List<Usuario> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Usuario u : list) {
                JSONObject o = new JSONObject();
                o.put("correo", u.correo);
                o.put("nombre", u.nombre);
                o.put("password", u.password);
                o.put("pregunta", u.pregunta == null ? "" : u.pregunta);
                o.put("respuesta", u.respuesta == null ? "" : u.respuesta);
                arr.put(o);
            }
        } catch (Exception e) {
        }
        setPrefsString("usuarios", arr.toString());
    }

    // ---- Contraseñas (hash SHA-256, nunca en texto plano) ----
    public static String hashPassword(String correo, String pass) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest((correo + ":" + pass).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) {
                String hex = Integer.toHexString(b & 0xff);
                if (hex.length() == 1) sb.append('0');
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            return pass;
        }
    }

    public static boolean checkPassword(Usuario u, String pass) {
        if (u == null || pass == null) return false;
        if (u.password.equals(pass)) return true;
        return u.password.equals(hashPassword(u.correo, pass));
    }


    // ---- Recuperación de contraseña ----
    public static String hashRespuesta(String correo, String resp) {
        return hashPassword(correo, resp == null ? "" : resp.trim().toLowerCase());
    }

    public static String obtenerPregunta(String correo) {
        Usuario u = findUser(correo);
        if (u == null) return null;
        return u.pregunta == null ? "" : u.pregunta;
    }

    public static void guardarPregunta(String pregunta, String respuesta) {
        Usuario u = findUser(getSession());
        if (u == null) return;
        u.pregunta = pregunta;
        u.respuesta = hashRespuesta(u.correo, respuesta);
        saveUser(u);
    }

    // null = todo bien, o mensaje de error
    public static String recuperarContrasena(String correo, String respuesta, String nueva) {
        Usuario u = findUser(correo);
        if (u == null) return "no_cuenta";
        if (u.pregunta == null || u.pregunta.isEmpty()) {
            return "sin_pregunta";
        }
        if (!u.respuesta.equals(hashRespuesta(correo, respuesta))) {
            return "respuesta_mala";
        }
        if (nueva == null || nueva.isEmpty()) return "pass_vacia";
        u.password = hashPassword(correo, nueva);
        saveUser(u);
        return null;
    }

    // ---- Gastos (aislados por usuario) ----
    private static String scopeKey(String user, String key) {
        if (user == null || user.isEmpty()) return key;
        return key + "_" + user;
    }

    private static String scope(String key) {
        return scopeKey(prefsString("session", ""), key);
    }

    public static List<Gasto> loadGastos() {
        return loadGastosFor(getSession());
    }

    public static List<Gasto> loadGastosFor(String correo) {
        return jsonToGastos(prefsString(scopeKey(correo, "gastos"), "[]"));
    }

    private static List<Gasto> jsonToGastos(String json) {
        List<Gasto> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Gasto g = new Gasto();
                g.id = o.getInt("id");
                g.monto = o.getDouble("monto");
                g.fecha = o.getLong("fecha");
                g.hora = o.getLong("hora");
                g.nombre = o.getString("nombre");
                g.tipo = o.getString("tipo");
                g.foto = o.optString("foto", "");
                list.add(g);
            }
        } catch (Exception e) {
            // sin gastos guardados
        }
        return list;
    }

    public static void saveGastos(List<Gasto> list) {
        saveGastosFor(getSession(), list);
    }

    public static void saveGastosFor(String correo, List<Gasto> list) {
        setPrefsString(scopeKey(correo, "gastos"), gastosToJson(list));
    }

    private static String gastosToJson(List<Gasto> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Gasto g : list) {
                JSONObject o = new JSONObject();
                o.put("id", g.id);
                o.put("monto", g.monto);
                o.put("fecha", g.fecha);
                o.put("hora", g.hora);
                o.put("nombre", g.nombre);
                o.put("tipo", g.tipo);
                o.put("foto", g.foto == null ? "" : g.foto);
                arr.put(o);
            }
        } catch (Exception e) {
        }
        return arr.toString();
    }

    public static void limpiarGastos() {
        saveGastos(new ArrayList<Gasto>());
    }

    public static Gasto newGasto() {
        Gasto g = new Gasto();
        List<Gasto> list = loadGastos();
        int maxId = 0;
        for (Gasto x : list) if (x.id > maxId) maxId = x.id;
        g.id = maxId + 1;
        return g;
    }

    // ---- Perfil de personalización (aislado por usuario) ----
    public static String getNombreUsuario() {
        return prefsString(scope("nombreUsuario"), "Usuario");
    }

    public static void setNombreUsuario(String v) {
        setPrefsString(scope("nombreUsuario"), v);
    }

    public static String getTipoPorDefecto() {
        String t = prefsString(scope("tipoPorDefecto"), "");
        if (t == null || t.isEmpty()) t = TIPOS[0];
        return t;
    }

    public static void setTipoPorDefecto(String v) {
        setPrefsString(scope("tipoPorDefecto"), v);
    }

    public static String getMoneda() {
        return prefsString(scope("moneda"), "USD");
    }

    public static void setMoneda(String v) {
        setPrefsString(scope("moneda"), v);
    }

    public static String getTema() {
        return prefsString(scope("tema"), "auto");
    }

    public static void setTema(String v) {
        setPrefsString(scope("tema"), v);
    }

    // ---- Cuenta: cambiar correo, nombre y contraseña ----
    public static void borrarUsuario(String correo) {
        List<Usuario> list = loadUsers();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).correo.equalsIgnoreCase(correo)) list.remove(i);
        }
        saveUsers(list);
    }

    public static boolean cambiarContrasena(String passNueva) {
        String correo = getSession();
        Usuario u = findUser(correo);
        if (u == null) return false;
        u.password = hashPassword(correo, passNueva);
        saveUser(u);
        return true;
    }

    // Devuelve null si todo salió bien o un mensaje de error
    public static String cambiarCorreo(String nuevo) {
        nuevo = nuevo == null ? "" : nuevo.trim();
        String antiguo = getSession();
        if (nuevo.isEmpty()) return "vacio";
        if (!nuevo.contains("@") || !nuevo.contains(".")) return "invalido";
        if (nuevo.equalsIgnoreCase(antiguo)) return null;
        if (findUser(nuevo) != null) return "en_uso";
        Usuario u = findUser(antiguo);
        if (u == null) return "no_cuenta";
        u.correo = nuevo;
        saveUser(u);
        borrarUsuario(antiguo);
        migrarDatos(antiguo, nuevo);
        setSession(nuevo);
        return null;
    }

    private static void migrarDatos(String antiguo, String nuevo) {
        String[] claves = {"gastos", "nombreUsuario", "tipoPorDefecto", "moneda", "tema"};
        SharedPreferences p = prefs();
        for (String c : claves) {
            String k = c + "_" + antiguo;
            String v = p.getString(k, null);
            if (v != null) {
                p.edit().putString(c + "_" + nuevo, v).remove(k).apply();
            }
        }
    }

    // ---- Tipos de gasto personalizados ----
    public static List<String> getTipos() {
        List<String> r = new ArrayList<>();
        for (String t : TIPOS) r.add(t);
        try {
            JSONArray arr = new JSONArray(prefsString("tiposExtra", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String t = arr.getString(i);
                if (!t.isEmpty() && !r.contains(t)) r.add(t);
            }
        } catch (Exception e) {
        }
        return r;
    }

    public static boolean esTipoPropio(String t) {
        for (String d : TIPOS) if (d.equals(t)) return false;
        return true;
    }

    public static void addTipo(String t) {
        t = t == null ? "" : t.trim();
        if (t.isEmpty()) return;
        List<String> tipos = getTipos();
        if (tipos.contains(t)) return;
        JSONArray arr = new JSONArray();
        try {
            for (String x : tipos) if (esTipoPropio(x)) arr.put(x);
            arr.put(t);
        } catch (Exception e) {
        }
        setPrefsString("tiposExtra", arr.toString());
    }

    public static void removeTipo(String t) {
        JSONArray arr = new JSONArray();
        try {
            for (String x : getTipos()) if (esTipoPropio(x) && !x.equals(t)) arr.put(x);
        } catch (Exception e) {
        }
        setPrefsString("tiposExtra", arr.toString());
    }

    // ---- Sincronización con GitHub ----
    private static String encPath(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return s;
        }
    }

    private static String pathPerfil(String correo) {
        return "datos/" + encPath(correo) + "/perfil.json";
    }

    private static String pathGastos(String correo) {
        return "datos/" + encPath(correo) + "/gastos.json";
    }

    public static String perfilToJson(String correo) {
        JSONObject o = new JSONObject();
        try {
            o.put("nombreUsuario", prefsString(scopeKey(correo, "nombreUsuario"), "Usuario"));
            o.put("tipoPorDefecto", prefsString(scopeKey(correo, "tipoPorDefecto"), TIPOS[0]));
            o.put("moneda", prefsString(scopeKey(correo, "moneda"), "USD"));
            o.put("tema", prefsString(scopeKey(correo, "tema"), "automático"));
        } catch (Exception e) {
        }
        return o.toString();
    }

    public static void applyPerfilJson(String correo, String json) {
        try {
            JSONObject o = new JSONObject(json);
            setPrefsString(scopeKey(correo, "nombreUsuario"), o.optString("nombreUsuario", "Usuario"));
            setPrefsString(scopeKey(correo, "tipoPorDefecto"), o.optString("tipoPorDefecto", TIPOS[0]));
            setPrefsString(scopeKey(correo, "moneda"), o.optString("moneda", "USD"));
            setPrefsString(scopeKey(correo, "tema"), o.optString("tema", "claro"));
        } catch (Exception e) {
        }
    }

    public static String pushUsuarios() {
        if (!GitHub.isConfigured()) return null;
        return GitHub.putFile("usuarios.json", prefsString("usuarios", "[]"), "sync: usuarios");
    }

    public static String pushPerfil() {
        if (!GitHub.isConfigured()) return null;
        String u = getSession();
        if (u.isEmpty()) return null;
        return GitHub.putFile(pathPerfil(u), perfilToJson(u), "sync: perfil " + u);
    }

    public static String pushGastos() {
        if (!GitHub.isConfigured()) return null;
        String u = getSession();
        if (u.isEmpty()) return null;
        return GitHub.putFile(pathGastos(u), gastosToJson(loadGastosFor(u)), "sync: gastos " + u);
    }

    public static String pushAll() {
        if (!GitHub.isConfigured()) return "sin_config";
        String e = pushUsuarios();
        if (e != null) return e;
        e = pushPerfil();
        if (e != null) return e;
        return pushGastos();
    }

    public static String pullUsuarios() {
        if (!GitHub.isConfigured()) return null;
        GitHub.Archivo a = GitHub.getFile("usuarios.json");
        if (a.error != null) return a.error;
        if (a.content != null && a.content.trim().startsWith("[")) {
            setPrefsString("usuarios", a.content);
        }
        return null;
    }

    public static String pullDatos(String correo) {
        if (!GitHub.isConfigured()) return null;
        GitHub.Archivo p = GitHub.getFile(pathPerfil(correo));
        if (p.error != null) return p.error;
        if (p.content != null) applyPerfilJson(correo, p.content);
        GitHub.Archivo g = GitHub.getFile(pathGastos(correo));
        if (g.error != null) return g.error;
        if (g.content != null) saveGastosFor(correo, jsonToGastos(g.content));
        return null;
    }

    public static String pullAll() {
        if (!GitHub.isConfigured()) return "sin_config";
        String e = pullUsuarios();
        if (e != null) return e;
        String u = getSession();
        if (!u.isEmpty()) {
            e = pullDatos(u);
            if (e != null) return e;
        }
        return null;
    }

    // ---- Idioma (global para toda la app) ----
    public static String getIdioma() {
        return prefsString("idioma", "es");
    }

    public static void setIdioma(String cod) {
        setPrefsString("idioma", cod);
    }

    // ---- Tema en códigos para poder traducir las etiquetas ----
    public static final String[] TEMA_CODIGOS = {"light", "dark", "auto"};

    // Acepta valores antiguos: claro/oscuro/automático
    public static String temaCodigo(String t) {
        if ("claro".equals(t) || "light".equals(t)) return "light";
        if ("oscuro".equals(t) || "dark".equals(t)) return "dark";
        return "auto";
    }

    // ---- Monedas ----
    public static final String[] MONEDAS = {
        "EUR", "USD",
        // Latinoamérica
        "COP", "MXN", "BRL", "ARS", "CLP", "PEN",
        "UYU", "PYG", "BOB", "DOP", "VES", "GTQ", "HNL", "NIO",
        "CRC", "PAB", "CUP", "JMD", "TTD",
        // Resto del mundo
        "GBP", "PLN", "JPY", "CAD", "AUD", "CHF", "CNY", "INR"
    };

    // Símbolo para mostrar junto a los montos
    public static String monedaTexto() {
        String m = getMoneda();
        if ("EUR".equals(m) || "€".equals(m)) return "€";
        if ("USD".equals(m) || "$".equals(m)) return "$";
        if ("GBP".equals(m)) return "£";
        if ("JPY".equals(m) || "CNY".equals(m)) return "¥";
        if ("BRL".equals(m)) return "R$";
        if ("INR".equals(m)) return "₹";
        if ("PYG".equals(m)) return "₲";
        if ("CRC".equals(m)) return "₡";
        if ("PAB".equals(m)) return "B/.";
        if ("GTQ".equals(m)) return "Q";
        if ("PLN".equals(m)) return "zł";
        return m;
    }

    public static void logout() {
        setPrefsString("session", "");
    }
}

