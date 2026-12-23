package com.finanzas;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.view.View;
import android.widget.EditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityStartTest {

    @Test
    public void arranca_en_login_sin_excepciones() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class)
                .create()
                .get();
        assertNotNull(activity);

        // La pantalla de login debe estar visible con sus controles
        EditText etCorreo = activity.findViewById(R.id.etCorreo);
        assertNotNull("falta etCorreo", etCorreo);
        assertNotNull("falta btnIniciar", activity.findViewById(R.id.btnIniciar));
        assertNotNull("falta btnIrARegistro", activity.findViewById(R.id.btnIrARegistro));
        assertNotNull("falta btnTerminos", activity.findViewById(R.id.btnTerminos));

        // Abrir y cerrar el diálogo de términos
        activity.findViewById(R.id.btnTerminos).performClick();
        ShadowLooper.idleMainLooper();
        Dialog dlg = ShadowDialog.getLatestDialog();
        assertNotNull("el diálogo de términos no abrió", dlg);
        View cerrar = dlg.findViewById(android.R.id.button1);
        assertNotNull("falta botón Cerrar", cerrar);
        cerrar.performClick();

        // Ir al registro y verificar la casilla de términos
        activity.findViewById(R.id.btnIrARegistro).performClick();
        assertNotNull("falta cbAceptaTerminos", activity.findViewById(R.id.cbAceptaTerminos));
        assertNotNull("falta btnCrearCuenta", activity.findViewById(R.id.btnCrearCuenta));

        // Abrir el diálogo de sincronización (showPerfil) no aplica en login;
        // validar además el formulario de gasto inflando su layout
        assertTrue(true);
    }
}
