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

    // ---- Lectura de facturas (OCR) ----
    private static final Pattern FECHA_DMY =
            Pattern.compile("\\b(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2,4})");
    private static final Pattern FECHA_ISO =
            Pattern.compile("\\b(\\d{4})-(\\d{1,2})-(\\d{1,2})");
    private static final Pattern PATRON_SON = Pattern.compile("\\bson\\b");
    private static final Pattern PATRON_ID =
            Pattern.compile("\\bnit|n\\.i\\.t|\\bcuit\\b|\\bdni\\b|\\bcif\\b|\\brfc\\b|\\brif\\b"
                    + "|\\bresolucion\\b|\\breferencia\\b|\\bno\\.");
    private static final Pattern PATRON_FECHA_MALA =
            Pattern.compile("resolucion|vencimiento|expira|caduc|validez|hasta|desde|vigencia|vence");
    private static final Pattern PATRON_NIT_EN_LINEA =
            Pattern.compile("\\bnit|n\\.i\\.t", Pattern.CASE_INSENSITIVE);

    /** Línea con datos de identificación (NIT, factura No., resolución...). */
    private static boolean esLineaId(String l) {
        return PATRON_ID.matcher(l).find();
    }

    /** Token con decimales explícitos ("110,000.00" sí, "98.322.345" no). */
    private static boolean conDecimales(String token) {
        return token.matches(".*[.,]\\d{2}");
    }

    /** Número seguido de guión+dígito = dígito verificador de NIT/CUIT. */
    private static boolean esIdEn(String linea, Matcher mat) {
        int fin = mat.end();
        return fin < linea.length() && linea.charAt(fin) == '-'
                && fin + 1 < linea.length() && Character.isDigit(linea.charAt(fin + 1));
    }

    /** Mejor número de una línea: prefiere los que llevan decimales. */
    private static Double maximoEnLinea(String linea) {
        Double mejorDec = null;
        Double mejorAny = null;
        Matcher mat = NUMERO.matcher(linea);
        while (mat.find()) {
            if (esIdEn(linea, mat)) continue;
            Double m = parseNumero(mat.group());
            if (m == null || m <= 0) continue;
            if (conDecimales(mat.group())) {
                if (mejorDec == null || m > mejorDec) mejorDec = m;
            } else if (mejorAny == null || m > mejorAny) {
                mejorAny = m;
            }
        }
        return mejorDec != null ? mejorDec : mejorAny;
    }

    /**
     * Fuerza de una línea como total:3 = total a pagar/factura/importe total;
     *2 = total común;1 = conteos o entregas (artículos, unidades, cambio,
     * pagado...) que en facturas largas no son el total a pagar.
     */
    private static int fuerzaTotal(String l) {
        if (l.contains("a pagar") || l.contains("total factura") || l.contains("importe total")
                || l.contains("total general") || l.contains("gran total")
                || l.contains("a cancelar") || l.contains("saldo")) return 3;
        if (l.contains("articulo") || l.contains("unidad") || l.contains("cantidad")
                || l.contains("cambio") || l.contains("entregado") || l.contains("recibido")
                || l.contains("devuelta") || l.contains("referencia") || l.contains("item")
                || l.contains("pagado") || l.contains("abono") || l.contains("vuelto")) return 1;
        if (l.contains("total") || l.contains("importe") || l.contains("monto")
                || PATRON_SON.matcher(l).find()) return 2;
        return 0;
    }

    /**
     * Mejor candidato al total de una factura leída por OCR:
     * 1) líneas con palabra clave (sin SUBTOTAL ni líneas de NIT/IDs);
     * 2) números con decimales explícitos de todo el ticket;
     * 3) cualquier número con separador de miles.
     */
    public static Double montoDeFactura(String texto) {
        if (texto == null || texto.trim().isEmpty()) return null;
        String[] lineas = texto.split("\n");
        Double porClave = null;
        int mejorFuerza = 0;
        for (String linea : lineas) {
            String l = normalizar(linea);
            if (l.isEmpty() || esLineaId(l) || l.contains("subtotal")) continue;
            int f = fuerzaTotal(l);
            if (f == 0) continue;
            Double m = maximoEnLinea(linea);
            if (m == null) continue;
            // con la misma fuerza gana el mayor (evita que "Total:2000" le
            // quite el lugar a "TOTAL42000" de otra línea del mismo ticket)
            if (f > mejorFuerza || (f == mejorFuerza && m > porClave)) {
                mejorFuerza = f;
                porClave = m;
            }
        }
        if (mejorFuerza >= 2 && porClave != null) return porClave;
        Double mejorDecimal = null;
        for (String linea : lineas) {
            if (esLineaId(normalizar(linea))) continue;
            Matcher mat = NUMERO.matcher(linea);
            while (mat.find()) {
                if (!conDecimales(mat.group()) || esIdEn(linea, mat)) continue;
                Double m = parseNumero(mat.group());
                if (m != null && m > 0 && (mejorDecimal == null || m > mejorDecimal)) mejorDecimal = m;
            }
        }
        if (mejorDecimal != null) return mejorDecimal;
        Double mejor = null;
        for (String linea : lineas) {
            if (esLineaId(normalizar(linea))) continue;
            Matcher mat = NUMERO.matcher(linea);
            while (mat.find()) {
                String token = mat.group();
                if (!token.contains(".") && !token.contains(",")) continue;
                if (esIdEn(linea, mat)) continue;
                Double m = parseNumero(token);
                if (m != null && m > 0 && (mejor == null || m > mejor)) mejor = m;
            }
        }
        return mejor;
    }

    /**
     * Primera fecha razonable del ticket. Si queda muy en el futuro (error
     * típico de OCR en el año, ej: 2028 en vez de 2026), se conserva el
     * día/mes con el año actual; si aun así sigue rara, se descarta.
     */
    public static Long fechaDeFactura(String texto) {
        if (texto == null) return null;
        long limite = System.currentTimeMillis() + 31L * 24 * 60 * 60 * 1000;
        for (String linea : texto.split("\n")) {
            if (PATRON_FECHA_MALA.matcher(normalizar(linea)).find()) continue;
            Matcher m1 = FECHA_DMY.matcher(linea);
            while (m1.find()) {
                int anio = Integer.parseInt(m1.group(3));
                if (anio < 100) anio += 2000;
                Long r = corregirFutura(armar(anio, Integer.parseInt(m1.group(2)),
                        Integer.parseInt(m1.group(1))), limite);
                if (r != null) return r;
            }
            Matcher m2 = FECHA_ISO.matcher(linea);
            while (m2.find()) {
                Long r = corregirFutura(armar(Integer.parseInt(m2.group(1)),
                        Integer.parseInt(m2.group(2)), Integer.parseInt(m2.group(3))), limite);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static Long corregirFutura(Long r, long limite) {
        if (r == null) return null;
        if (r <= limite) return r;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(r);
        c.set(Calendar.YEAR, Calendar.getInstance().get(Calendar.YEAR));
        long corregida = c.getTimeInMillis();
        return corregida <= limite ? corregida : null;
    }

    private static final Pattern PATRON_CABECERA = Pattern.compile(
            "^(factura|boleta|ticket|nota|remision|comprobante|electronica|venta|caja"
                    + "|vendedor|atendio|cliente|direccion|telefono|domicilio|sucursal"
                    + "|resolucion|regimen|act|iva|base|pago|efectivo|tarjeta|cambio"
                    + "|total|subtotal|cantidad|unitario|detalle|item|articulo|precio"
                    + "|fecha|hora|referencia|codigo|barras|gracias|bienvenido|nit|ruc"
                    + "|cuit|orden|pedido|mesa|turno|transaccion|cajero|operador|usuario"
                    + "|www|http|tel|celular|fono)\\b");
    private static final Pattern PATRON_DIRECCION = Pattern.compile(
            "^(calle|carrera|avenida|av|cll|kr|diag|transversal|via|km|manzana"
                    + "|barrio|colonia|municipio|ciudad|estado|pais)\\b|#");

    /**
     * Nombre del lugar (comercio) en el encabezado de la factura: la primera
     * línea con letras que no sea cabecera, dirección, NIT ni número de factura.
     */
    public static String lugarDeFactura(String texto) {
        if (texto == null) return null;
        String[] lineas = texto.split("\n");
        int hasta = Math.min(lineas.length, 20);
        for (int i = 0; i < hasta; i++) {
            String crudo = lineas[i].trim().replaceAll("\\s+", " ");
            if (crudo.isEmpty()) continue;
            // si el NIT va pegado a la línea, usa solo lo que va antes
            java.util.regex.Matcher idm = PATRON_NIT_EN_LINEA.matcher(crudo);
            if (idm.find()) {
                if (idm.start() == 0) continue;
                crudo = crudo.substring(0, idm.start()).trim();
            }
            crudo = crudo.replaceAll("\\s*\\d{7,}[\\d.\\-]*$", "");
            if (!crudo.equals(lineas[i].trim().replaceAll("\\s+", " "))) {
                crudo = crudo.replaceAll("\\.$", "").trim();
            }
            if (crudo.isEmpty() || crudo.length() > 60) continue;
            String l = normalizar(crudo);
            if (esLineaId(l)) continue;
            if (PATRON_CABECERA.matcher(l).find()) continue;
            if (PATRON_DIRECCION.matcher(l).find()) continue;
            int letras = 0;
            int total = 0;
            for (char c : crudo.toCharArray()) {
                if (Character.isLetter(c)) letras++;
                if (!Character.isWhitespace(c)) total++;
            }
            if (letras < 4 || total == 0 || letras * 2 < total) continue;
            return crudo;
        }
        return null;
    }
}
