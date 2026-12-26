package com.finanzas;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Pruebas del lector de hojas de cálculo (CSV). */
public class CsvTest {

    @Test
    public void delimitadorPuntoYComa() {
        assertEquals(";", Csv.detectarDelimitador("Fecha;Hora;Nombre;Tipo;Monto;Moneda"));
    }

    @Test
    public void delimitadorComa() {
        assertEquals(",", Csv.detectarDelimitador("date,name,amount"));
    }

    @Test
    public void delimitadorTabulador() {
        assertEquals("\t", Csv.detectarDelimitador("fecha\tmonto\tnombre"));
    }

    @Test
    public void parseaComillasYPuntoYComa() {
        List<String[]> filas = Csv.parsear("Fecha;Nombre;Monto\n25/12/2026;\"Café, con leche\";12,50", ";");
        assertEquals(2, filas.size());
        assertEquals("Café, con leche", filas.get(1)[1]);
        assertEquals("12,50", filas.get(1)[2]);
    }

    @Test
    public void parseaComillasDoblesEscapadas() {
        List<String[]> filas = Csv.parsear("a,\"b\"\"c\",d", ",");
        assertEquals(3, filas.get(0).length);
        assertEquals("b\"c", filas.get(0)[1]);
    }

    @Test
    public void parseaSaltoDeLineaEntreComillas() {
        List<String[]> filas = Csv.parsear("\"linea1\nlinea2\";x", ";");
        assertEquals(1, filas.size());
        assertEquals("linea1\nlinea2", filas.get(0)[0]);
    }

    @Test
    public void montoComaDecimal() {
        assertEquals(1234.56, Csv.monto("1.234,56"), 0.001);
        assertEquals(12.5, Csv.monto("12,50"), 0.001);
    }

    @Test
    public void montoPuntoDecimal() {
        assertEquals(1234.56, Csv.monto("1,234.56"), 0.001);
        assertEquals(12.5, Csv.monto("$12.50"), 0.001);
    }

    @Test
    public void montoSinMonedaNiNumero() {
        assertNull(Csv.monto("TOTAL"));
        assertNull(Csv.monto("abc"));
        assertNull(Csv.monto(""));
        assertNull(Csv.monto(null));
    }

    @Test
    public void fechaDiaPrimero() {
        Long ms = Csv.fecha("25/12/2026");
        assertNotNull(ms);
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        assertEquals("25/12/2026", f.format(new java.util.Date(ms)));
    }

    @Test
    public void fechaIso() {
        Long ms = Csv.fecha("2026-01-05");
        assertNotNull(ms);
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        assertEquals("05/01/2026", f.format(new java.util.Date(ms)));
    }

    @Test
    public void fechaInvalida() {
        assertNull(Csv.fecha("32/13/2026"));
        assertNull(Csv.fecha("hola"));
        assertNull(Csv.fecha(""));
    }

    @Test
    public void horaValidaEInvalida() {
        assertEquals("14:30", Csv.hora("14:30"));
        assertEquals("09:05", Csv.hora("9:05"));
        assertNull(Csv.hora("25:00"));
        assertNull(Csv.hora("mañana"));
    }

    @Test
    public void normalizaAcentos() {
        assertEquals("categoria", Csv.normalizar("Categoría"));
        assertEquals("fecha", Csv.normalizar("  FECHA * "));
    }

    @Test
    public void detectaEncabezadosEspanol() {
        int[] c = Csv.detectarColumnas(new String[]{"Fecha", "Hora", "Nombre", "Tipo", "Monto", "Moneda"});
        assertNotNull(c);
        assertEquals(0, c[0]);
        assertEquals(1, c[1]);
        assertEquals(2, c[2]);
        assertEquals(3, c[3]);
        assertEquals(4, c[4]);
    }

    @Test
    public void detectaEncabezadosIngles() {
        int[] c = Csv.detectarColumnas(new String[]{"date", "description", "category", "amount"});
        assertNotNull(c);
        assertEquals(0, c[0]);
        assertEquals(1, c[2]);
        assertEquals(2, c[3]);
        assertEquals(3, c[4]);
    }

    @Test
    public void filaDeDatosNoEsEncabezado() {
        assertNull(Csv.detectarColumnas(new String[]{"25/12/2026", "Café", "12,50"}));
    }
}