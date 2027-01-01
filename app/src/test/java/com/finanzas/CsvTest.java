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

    // ---- Factura real (ticket Calzamoda reportado por el usuario) ----
    private static final String TICKET = String.join("\n",
            "CALZAMODA",
            "MILTON ARLEY ORDOÑEZ URBANO",
            "NIT.98.322.345-4",
            "Calle 8 # 8-61 Centro - Fusagasuga",
            "IVA. REGIMEN COMUN",
            "ACT. ECONOMICA 4771 26/12/2026",
            "FACTURA No.CA1 — 28661",
            "CANTIDAD V/UNITARIO V/TOTAL",
            "MAZIREY",
            "1.00 55,000.00 55,000.00",
            "MAZIREY",
            "1.00 55,000.00 55,000.00",
            "# de Referencias 2",
            "BASE IVA",
            "92,436.98 17,563.02",
            "TOTAL FACTURA 110,000.00",
            "Pago Con:",
            "Efectivo $ 110,000",
            "RESOLUCION 187640518811106",
            "FECHA RESOLUCION 14/07/2023");

    @Test
    public void facturaTomaElTotalYNoElNit() {
        assertEquals(110000.0, Csv.montoDeFactura(TICKET), 0.001);
    }

    @Test
    public void facturaTotalEnLineaAparteSigueFuncionando() {
        String texto = TICKET.replace("TOTAL FACTURA 110,000.00", "TOTAL FACTURA\n110,000.00");
        assertEquals(110000.0, Csv.montoDeFactura(texto), 0.001);
    }

    @Test
    public void facturaNoTomaElNitNiElNumeroDeFactura() {
        assertNull(Csv.montoDeFactura("NIT.98.322.345-4\nFACTURA No.CA1 — 28661"));
    }

    @Test
    public void facturaIgnoraSubtotalCuandoHayTotal() {
        assertEquals(55000.0, Csv.montoDeFactura("SUBTOTAL 110,000.00\nTOTAL 55,000.00"), 0.001);
    }

    @Test
    public void facturaLeeLaFechaDelTicket() {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        assertEquals("26/12/2026", f.format(new java.util.Date(Csv.fechaDeFactura(TICKET))));
    }

    @Test
    public void facturaFechaFuturaSeCorrigeAlAnioActual() {
        Long r = Csv.fechaDeFactura("FACTURA 01/01/2099");
        assertNotNull(r);
        java.util.Calendar res = java.util.Calendar.getInstance();
        res.setTimeInMillis(r);
        assertEquals(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
                res.get(java.util.Calendar.YEAR));
        assertEquals(0, res.get(java.util.Calendar.MONTH));
        assertEquals(1, res.get(java.util.Calendar.DAY_OF_MONTH));
    }

    @Test
    public void facturaLargaNoConfundeConteoDeArticulosConElTotal() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 60; i++) {
            sb.append("ITEM ").append(i).append(" 1.00 15,000.00 15,000.00\n");
        }
        sb.append("TOTAL A PAGAR 1,071,000.00\n");
        sb.append("TOTAL ARTICULOS 60");
        assertEquals(1071000.0, Csv.montoDeFactura(sb.toString()), 0.001);
    }

    @Test
    public void facturaNoTomaElCambioNiElPagoComoTotal() {
        assertEquals(110000.0,
                Csv.montoDeFactura("TOTAL 110,000.00\nPAGO CON 200,000.00\nTOTAL CAMBIO 90,000.00"),
                0.001);
    }

    @Test
    public void facturaIgnoraFechasDeVencimientoYResolucion() {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        String texto = "FECHA VENCIMIENTO 15/01/2027\nEMISION 26/12/2026\nRESOLUCION 14/07/2023";
        assertEquals("26/12/2026",
                f.format(new java.util.Date(Csv.fechaDeFactura(texto))));
    }

    @Test
    public void facturaTomaElNombreDelLugar() {
        assertEquals("CALZAMODA", Csv.lugarDeFactura(TICKET));
    }

    @Test
    public void facturaSaltaCabecerasDireccionesEIdentificacion() {
        String texto = "FACTURA ELECTRÓNICA VENTA\nNIT98.322.345-4\n"
                + "Calle8 #8-61 Centro\nTienda Los Pinos S.A.S.\nTOTAL100,000.00";
        assertEquals("Tienda Los Pinos S.A.S.", Csv.lugarDeFactura(texto));
    }

    // ---- Factura electrónica colombiana (Benavides, reportada por el usuario) ----
    private static final String TICKET_ELECTRONICO = String.join("\n",
            "BENAVIDES  AMAYA  S.A.S",
            "N.I.T.900.823.4020-7",
            "PUNTO DE VENTA: ANTONELLY #99",
            "CR 77 # 27-84, Bogotá D.C.",
            "FACTURA ELECTRONICA DE VENTA",
            "N°99FV-4139",
            "RECEPTOR:",
            "Consumidor final",
            "FECHA EMISION:28/12/2026   13:59",
            "1 AN2370 UN.1 32.900 32.900 CHULETA VALDUNA",
            "2 AN1390 UN.1 7.900 7.900 LIMONADA YERBABUENA",
            "Total items:2",
            "TOTAL     40.800",
            "JC 8%      37.778       3.022",
            "FORMA DE PAGO     CONTADO",
            "MEDIO DE PAGO: Mastercard Cr40.800",
            "PROVEEDOR: Toteat Colombia S.A.S -",
            "NIT:901.438.900-3 - www.toteat.com.co",
            "RESOLUCIÓN N°18764115281258",
            "FECHA RESOLUCIÓN07/09/2026",
            "FECHA VENCIMIENTO RESOLUCIÓN07/09/2028");

    @Test
    public void facturaElectronicaPuntoComoMiles() {
        assertEquals(40800.0, Csv.montoDeFactura(TICKET_ELECTRONICO), 0.001);
    }

    @Test
    public void facturaElectronicaNombreYFecha() {
        assertEquals("BENAVIDES AMAYA S.A.S", Csv.lugarDeFactura(TICKET_ELECTRONICO));
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        assertEquals("28/12/2026",
                f.format(new java.util.Date(Csv.fechaDeFactura(TICKET_ELECTRONICO))));
    }

    @Test
    public void facturaElectronicaNoTomaItemsNiPagado() {
        String texto = TICKET_ELECTRONICO
                + "\nFORMA DE PAGO CONTADO\nTOTAL PAGADO40.800\nTOTAL PENDIENTE0";
        assertEquals(40800.0, Csv.montoDeFactura(texto), 0.001);
    }

    // ---- Dollar City: varios "total" en el mismo ticket ----
    @Test
    public void facturaConVariosTotalesGanaElMayor() {
        String texto = "Dollarcity\nNIT.901.163.765-8\nCOMPROBANTE DE VENTA\n"
                + "FECHA:26/12/2026\n1 ARTICULO1 16000.00 B\n"
                + "TOTAL COP42000.00\nMASTERCARD COP2000.00\n"
                + "SUBTOTAL COP35294.12\nTotal:2000.00";
        assertEquals(42000.0, Csv.montoDeFactura(texto), 0.001);
        assertEquals("Dollarcity", Csv.lugarDeFactura(texto));
    }

    @Test
    public void facturaNombreAntesDelNitPegado() {
        assertEquals("D1 SAS", Csv.lugarDeFactura(
                "D1 SAS NIT900275952-1 Gran contribuyente y Agente\nCL108A02 SILVANIA\nTOTAL30,910"));
    }

    @Test
    public void facturaFechaSinEspacioAntesDeLaHora() {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM/yyyy");
        String texto = "Fecha de Emisión:26/12/202613:05:55\nTOTAL A PAGAR: $173.000,00";
        assertEquals("26/12/2026", f.format(new java.util.Date(Csv.fechaDeFactura(texto))));
    }

    @Test
    public void facturaIgnoraFechasDeVigencia() {
        assertNull(Csv.fechaDeFactura("Desde:2026-01-15 Hasta:2028-01-15"));
    }
}