package com.finanzas;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lectura de hojas de cálculo guardadas como CSV (Excel / Google Sheets). */
public class Csv {

    private static final Pattern NUMERO =
            Pattern.compile("\\d{1,3}(?:[.,\\s]\\d{3})+(?:[.,]\\d{2})?|\\d+(?:[.,]\\d{2})?");

    private static final String[][] SINONIMOS = {
            {"fecha", "date", "dia", "data", "dates", "fechas"},
            {"hora", "time", "horario", "hours"},
            {"nombre", "name", "description", "descripcion", "concepto",
             "detalle", "detail", "item", "producto", "title", "nota", "note", "observacion"},
            {"tipo", "type", "categoria", "category", "cat", "clase", "rubro"},
            {"monto", "amount", "importe", "valor", "total", "precio", "price",
             "coste", "costo", "gasto", "spent", "spend", "value", "dinero"}
    };

    /** ';' para Excel en español, ',' para inglés, tab para copiar/pegar. */
    public static String detectarDelimitador(String primeraLinea) {
        if (primeraLinea == null || primeraLinea.isEmpty()) return ";";
        int pyc = contar(primeraLinea, ';');
        int coma = contar(primeraLinea, ',');
        int tab = contar(primeraLinea, '\t');
        if (tab > pyc && tab > coma) return "\t";
        return pyc >= coma ? ";" : ",";
    }

    private static int contar(String linea, char c) {
        boolean comillas = false;
        int n = 0;
        for (int i = 0; i < linea.length(); i++) {
            char ch = linea.charAt(i);
            if (ch == '"') comillas = !comillas;
            else if (ch == c && !comillas) n++;
        }
        return n;
    }

    /** Parsea el CSV respetando comillas, comillas dobles escapadas y saltos de línea. */
    public static List<String[]> parsear(String texto, String sep) {
        List<String[]> filas = new ArrayList<String[]>();
        if (texto == null) return filas;
        List<String> campos = new ArrayList<String>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;
        char separador = sep != null && sep.length() > 0 ? sep.charAt(0) : ';';
        for (int i = 0; i < texto.length(); i++) {
            char ch = texto.charAt(i);
            if (enComillas) {
                if (ch == '"') {
                    if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        enComillas = false;
                    }
                } else {
                    actual.append(ch);
                }
            } else if (ch == '"' && actual.length() == 0) {
                enComillas = true;
            } else if (ch == separador) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else if (ch == '\n') {
                campos.add(actual.toString());
                actual.setLength(0);
                filas.add(campos.toArray(new String[0]));
                campos.clear();
            } else if (ch != '\r') {
                actual.append(ch);
            }
        }
        if (actual.length() > 0 || !campos.isEmpty()) {
            campos.add(actual.toString());
            filas.add(campos.toArray(new String[0]));
        }
        return filas;
    }

    /** Primer número de la celda: "$1.234,56" → 1234.56; "TOTAL" → null. */
    public static Double monto(String celda) {
        if (celda == null) return null;
        Matcher m = NUMERO.matcher(celda);
        if (!m.find()) return null;
        return parseNumero(m.group());
    }

    /** Número con coma o punto decimal y millares → Double. */
    public static Double parseNumero(String s) {
        if (s == null) return null;
        s = s.replace(" ", "").replace("\u00A0", "");
        if (s.isEmpty()) return null;
        boolean hayPunto = s.indexOf('.') >= 0;
        boolean hayComa = s.indexOf(',') >= 0;
        if (hayPunto && hayComa) {
            if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                s = s.replace(".", "").replace(',', '.');
            } else {
                s = s.replace(",", "");
            }
        } else if (hayComa) {
            int iC = s.lastIndexOf(',');
            if (s.length() - iC - 1 == 2) s = s.replace(',', '.');
            else s = s.replace(",", "");
        } else if (hayPunto) {
            int iP = s.lastIndexOf('.');
            if (s.length() - iP - 1 == 3) s = s.replace(".", "");
        }
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** "25/12/2026", "25-12-26", "2026-12-25" → medianoche en ms; si no, null. */
    public static Long fecha(String celda) {
        if (celda == null) return null;
        String s = celda.trim();
        Matcher m = Pattern.compile("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2,4})$").matcher(s);
        if (m.find()) {
            int anio = Integer.parseInt(m.group(3));
            if (anio < 100) anio += 2000;
            return armar(anio, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
        }
        m = Pattern.compile("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").matcher(s);
        if (m.find()) {
            return armar(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        }
        return null;
    }

    private static Long armar(int anio, int mes, int dia) {
        if (anio < 2000 || anio > 2100 || mes < 1 || mes > 12 || dia < 1 || dia > 31) return null;
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(anio, mes - 1, dia, 0, 0, 0);
        return c.getTimeInMillis();
    }

    /** "14:30" → "14:30"; valores inválidos → null. */
    public static String hora(String celda) {
        if (celda == null) return null;
        Matcher m = Pattern.compile("^(\\d{1,2}):(\\d{2})").matcher(celda.trim());
        if (!m.find()) return null;
        int h = Integer.parseInt(m.group(1));
        int mm = Integer.parseInt(m.group(2));
        if (h > 23 || mm > 59) return null;
        return String.format(Locale.US, "%02d:%02d", h, mm);
    }

    /** Encabezado en minúsculas y sin acentos ("Categoría" → "categoria"). */
    public static String normalizar(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.US).trim();
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case 'á': case 'à': sb.append('a'); break;
                case 'é': case 'è': sb.append('e'); break;
                case 'í': case 'ì': sb.append('i'); break;
                case 'ó': case 'ò': sb.append('o'); break;
                case 'ú': case 'ù': sb.append('u'); break;
                case 'ñ': sb.append('n'); break;
                case 'ç': sb.append('c'); break;
                default: sb.append(c);
            }
        }
        return sb.toString().replace("*", "").replace(":", "").trim();
    }

    /**
     * Detecta columnas por encabezados (es/en/pt). Devuelve int[5] con los
     * índices de fecha, hora, nombre, tipo y monto (-1 = no encontrada),
     * o null si la fila no parece un encabezado (menos de 2 aciertos).
     */
    public static int[] detectarColumnas(String[] fila) {
        if (fila == null) return null;
        int[] res = {-1, -1, -1, -1, -1};
        int aciertos = 0;
        for (int col = 0; col < fila.length; col++) {
            String n = normalizar(fila[col]);
            if (n.isEmpty()) continue;
            for (int tipo = 0; tipo < SINONIMOS.length; tipo++) {
                if (res[tipo] >= 0) continue;
                boolean visto = false;
                for (String sin : SINONIMOS[tipo]) {
                    if (n.equals(sin)) {
                        res[tipo] = col;
                        aciertos++;
                        visto = true;
                        break;
                    }
                }
                if (visto) break;
            }
        }
        return aciertos >= 2 ? res : null;
    }
}
