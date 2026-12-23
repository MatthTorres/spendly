package com.finanzas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.finanzas.Store.Usuario;

import org.junit.Test;

public class StoreTest {

    @Test
    public void hashPassword_esEstable_de64Hex() {
        String h1 = Store.hashPassword("usuario@correo.com", "secreta123");
        String h2 = Store.hashPassword("usuario@correo.com", "secreta123");
        assertEquals(h1, h2);
        assertEquals(64, h1.length());
        assertNotEquals("secreta123", h1);
        assertTrue(h1.matches("[0-9a-f]{64}"));
    }

    @Test
    public void hashPassword_cambiaConCorreoYConPassword() {
        String base = Store.hashPassword("a@correo.com", "secreta");
        assertNotEquals(base, Store.hashPassword("b@correo.com", "secreta"));
        assertNotEquals(base, Store.hashPassword("a@correo.com", "otra"));
    }

    @Test
    public void checkPassword_aceptaHash() {
        Usuario u = new Usuario();
        u.correo = "a@correo.com";
        u.password = Store.hashPassword("a@correo.com", "secreta123");
        assertTrue(Store.checkPassword(u, "secreta123"));
        assertFalse(Store.checkPassword(u, "incorrecta"));
        assertFalse(Store.checkPassword(null, "secreta123"));
    }

    @Test
    public void checkPassword_compatibleConUsuariosAntiguosEnPlano() {
        Usuario legacy = new Usuario();
        legacy.correo = "a@correo.com";
        legacy.password = "secreta123";
        assertTrue(Store.checkPassword(legacy, "secreta123"));
        assertFalse(Store.checkPassword(legacy, "otra"));
    }

    @Test
    public void gastos_serializanYRecuperan() {
        // round-trip JSON de gastos sin tocar SharedPreferences
        String json = "[{\"id\":1,\"monto\":123.45,\"fecha\":1700000000000,"
                + "\"hora\":1700000000000,\"nombre\":\"Mercado\",\"tipo\":\"mercado\"}]";
        java.lang.reflect.Method m;
        try {
            m = Store.class.getDeclaredMethod("jsonToGastos", String.class);
            m.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.List<Store.Gasto> list =
                    (java.util.List<Store.Gasto>) m.invoke(null, json);
            assertEquals(1, list.size());
            assertEquals(123.45, list.get(0).monto, 0.0001);
            assertEquals("Mercado", list.get(0).nombre);
            assertEquals("mercado", list.get(0).tipo);

            java.lang.reflect.Method to = Store.class.getDeclaredMethod(
                    "gastosToJson", java.util.List.class);
            to.setAccessible(true);
            String again = (String) to.invoke(null, list);
            assertEquals(1, new org.json.JSONArray(again).length());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
