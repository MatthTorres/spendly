package com.finanzas;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.finanzas.Store.Gasto;
import com.finanzas.Store.Usuario;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private FrameLayout contenedor;
    private LinearLayout barraMenu;
    private EditText etCorreo;
    private EditText etPassword;
    private EditText etNombreRegistro;
    private EditText etCorreoRegistro;
    private EditText etPasswordRegistro;
    private Spinner spinnerTipoPorDefecto;
    private Spinner spinnerMoneda;
    private Spinner spinnerTema;
    private EditText etMonto;
    private EditText etFecha;
    private EditText etHora;
    private EditText etNombreDescripcion;
    private String tipoSeleccionado;
    private String fotoUri = null;
    private String fotoUriPendiente = null;
    private boolean fotoPendientePermiso = false;
    private ListView listGastos;
    private TextView tvTotal;
    private Calendar selFecha;
    private Calendar selHora;
    private static final String[] IDIOMAS_COD = {"es", "en", "pt"};
    private static boolean volverAjustes = false;
    private String csvPendiente = null;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences(Store.PREF, Context.MODE_PRIVATE);
        String tema = Store.temaCodigo(prefs.getString("tema", "auto"));
        String codIdioma = prefs.getString("idioma", "es");
        Locale loc = new Locale(codIdioma);
        Locale.setDefault(loc);
        boolean oscuro;
        if ("dark".equals(tema)) {
            oscuro = true;
        } else if ("light".equals(tema)) {
            oscuro = false;
        } else {
            int night = newBase.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK;
            oscuro = night == Configuration.UI_MODE_NIGHT_YES;
        }
        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.setLocale(loc);
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (oscuro ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        super.attachBaseContext(newBase.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Store.init(this);
        aplicarTema();
        setContentView(R.layout.activity_main);
        contenedor = (FrameLayout) findViewById(R.id.contenedor);
        barraMenu = (LinearLayout) findViewById(R.id.barraMenu);
        configurarMenu();
        if (Store.isLoggedIn()) {
            if (volverAjustes) {
                volverAjustes = false;
                showAjustes();
            } else {
                showInicio();
            }
        } else {
            showLogin();
        }
    }

    private void aplicarTema() {
        String tema = Store.temaCodigo(Store.getTema());
        boolean oscuro;
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if ("dark".equals(tema)) {
            oscuro = true;
        } else if ("light".equals(tema)) {
            oscuro = false;
        } else {
            oscuro = night == Configuration.UI_MODE_NIGHT_YES;
        }
        setTheme(oscuro ? R.style.TemaApp : R.style.TemaAppClaro);
    }

    private void setContent(int res) {
        contenedor.removeAllViews();
        View vista = getLayoutInflater().inflate(res, contenedor, false);
        contenedor.addView(vista);
    }

    // ---- Menú inferior ----
    private void configurarMenu() {
        findViewById(R.id.tabInicio).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showInicio(); }
        });
        findViewById(R.id.tabGasto).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAddGasto(); }
        });
        findViewById(R.id.tabGastos).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showLista(); }
        });
        findViewById(R.id.tabAjustes).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAjustes(); }
        });
    }

    private void mostrarBarra(boolean visible) {
        barraMenu.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void resaltarTab(int cual) {
        int[] ids = {R.id.tabInicio, R.id.tabGasto, R.id.tabGastos, R.id.tabAjustes};
        for (int i = 0; i < ids.length; i++) {
            LinearLayout tab = (LinearLayout) findViewById(ids[i]);
            if (i == cual) {
                tab.setBackgroundResource(R.drawable.bg_tab_activo);
            } else {
                tab.setBackground(null);
            }
            TextView etiqueta = (TextView) tab.getChildAt(1);
            int color = (i == cual)
                    ? getResources().getColor(R.color.primario)
                    : getResources().getColor(R.color.texto_suave);
            etiqueta.setTextColor(color);
        }
    }

    // ---- Inicio (resumen) ----
    private void showInicio() {
        setContent(R.layout.inicio);
        mostrarBarra(true);
        resaltarTab(0);

        TextView tvSaludo = (TextView) findViewById(R.id.tvSaludo);
        tvSaludo.setText(getString(R.string.home_saludo, Store.getNombreUsuario()));

        List<Gasto> gastos = Store.loadGastos();
        double total = 0;
        for (Gasto g : gastos) total += g.monto;

        TextView tvTotal = (TextView) findViewById(R.id.tvHomeTotal);
        tvTotal.setText(String.format(Locale.US, "%.2f", total) + " " + Store.monedaTexto());

        TextView tvConteo = (TextView) findViewById(R.id.tvHomeConteo);
        if (gastos.size() == 1) {
            tvConteo.setText(getString(R.string.home_count_one));
        } else {
            tvConteo.setText(getString(R.string.home_count_many, gastos.size()));
        }

        TextView tvEstado = (TextView) findViewById(R.id.tvHomeEstado);
        if (GitHub.isConfigured()) {
            tvEstado.setText(getString(R.string.home_resp_ok, Store.prefsString("gh_repo", "")));
        } else {
            tvEstado.setText(getString(R.string.home_resp_no));
        }

        findViewById(R.id.btnInicioAnadir).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAddGasto(); }
        });
        findViewById(R.id.btnInicioVer).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showLista(); }
        });
        findViewById(R.id.btnInicioAjustes).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAjustes(); }
        });
    }

    // ---- Login ----
    private void showLogin() {
        setContent(R.layout.login);
        mostrarBarra(false);
        etCorreo = (EditText) findViewById(R.id.etCorreo);
        etPassword = (EditText) findViewById(R.id.etPassword);
        Button btnIniciar = (Button) findViewById(R.id.btnIniciar);
        Button btnIrARegistro = (Button) findViewById(R.id.btnIrARegistro);
        Button btnTerminos = (Button) findViewById(R.id.btnTerminos);
        Button btnTogglePass = (Button) findViewById(R.id.btnTogglePass);
        btnTogglePass.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { alternarContrasena(etPassword); }
        });
        Button btnOlvidePass = (Button) findViewById(R.id.btnOlvidePass);
        btnOlvidePass.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoRecuperarContrasena(); }
        });
        btnIrARegistro.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showRegister(); }
        });
        btnTerminos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTerminos(); }
        });
        btnIniciar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String correo = etCorreo.getText().toString().trim();
                final String pass = etPassword.getText().toString();
                if (correo.isEmpty() || pass.isEmpty()) {
                    toast(getString(R.string.msg_completa_login));
                    return;
                }
                toast(getString(R.string.msg_validando));
                new Thread(new Runnable() {
                    public void run() {
                        Store.pullUsuarios();
                        final Usuario u = Store.findUser(correo);
                        final boolean ok = Store.checkPassword(u, pass);
                        if (ok && u != null) {
                            String h = Store.hashPassword(correo, pass);
                            if (!u.password.equals(h)) {
                                u.password = h;
                                Store.saveUser(u);
                                Store.pushUsuarios();
                            }
                        }
                        if (ok) {
                            Store.setSession(correo);
                            Store.pullDatos(correo);
                            String nom = Store.getNombreUsuario();
                            if ((nom.isEmpty() || nom.equals("Usuario"))
                                    && u != null && u.nombre != null && !u.nombre.isEmpty()) {
                                Store.setNombreUsuario(u.nombre);
                            }
                        }
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!ok) {
                                    toast(getString(R.string.msg_login_error));
                                    return;
                                }
                                toast(getString(R.string.msg_sesion));
                                showInicio();
                            }
                        });
                    }
                }).start();
            }
        });
    }

    // ---- Registro ----
    private void showRegister() {
        setContent(R.layout.register);
        mostrarBarra(false);
        etNombreRegistro = (EditText) findViewById(R.id.etNombreRegistro);
        etCorreoRegistro = (EditText) findViewById(R.id.etCorreoRegistro);
        etPasswordRegistro = (EditText) findViewById(R.id.etPasswordRegistro);
        final CheckBox cbAceptaTerminos = (CheckBox) findViewById(R.id.cbAceptaTerminos);
        Button btnCrearCuenta = (Button) findViewById(R.id.btnCrearCuenta);
        Button btnVerTerminos = (Button) findViewById(R.id.btnVerTerminos);
        btnVerTerminos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTerminos(); }
        });
        final Spinner spIdioma = (Spinner) findViewById(R.id.spinnerIdioma);
        ArrayAdapter<String> aIdi = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.idiomas));
        spIdioma.setAdapter(aIdi);
        String idiomActual = Store.getIdioma();
        for (int i = 0; i < IDIOMAS_COD.length; i++) {
            if (IDIOMAS_COD[i].equals(idiomActual)) { spIdioma.setSelection(i); break; }
        }
        final Spinner spMonedaRegistro = (Spinner) findViewById(R.id.spinnerMonedaRegistro);
        ArrayAdapter<String> aMonReg = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Store.MONEDAS);
        spMonedaRegistro.setAdapter(aMonReg);
        for (int i = 0; i < Store.MONEDAS.length; i++) {
            if ("USD".equals(Store.MONEDAS[i])) { spMonedaRegistro.setSelection(i); break; }
        }
        final Spinner spPregunta = (Spinner) findViewById(R.id.spinnerPregunta);
        final String[] preguntasArr = getResources().getStringArray(R.array.preguntas);
        ArrayAdapter<String> aPreg = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, preguntasArr);
        spPregunta.setAdapter(aPreg);
        final EditText etRespuesta = (EditText) findViewById(R.id.etRespuesta);
        Button btnTogglePassReg = (Button) findViewById(R.id.btnTogglePassReg);
        btnTogglePassReg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { alternarContrasena(etPasswordRegistro); }
        });
        btnCrearCuenta.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String nombre = etNombreRegistro.getText().toString().trim();
                String correo = etCorreoRegistro.getText().toString().trim();
                String pass = etPasswordRegistro.getText().toString();
                if (nombre.isEmpty() || correo.isEmpty() || pass.isEmpty()) {
                    toast(getString(R.string.msg_completa_registro));
                    return;
                }
                if (!cbAceptaTerminos.isChecked()) {
                    toast(getString(R.string.msg_acepto));
                    return;
                }
                if (Store.findUser(correo) != null) {
                    toast(getString(R.string.msg_correo_registrado));
                    return;
                }
                String respuesta = etRespuesta.getText().toString().trim();
                if (respuesta.isEmpty()) {
                    toast(getString(R.string.msg_responde_pregunta));
                    return;
                }
                Usuario u = new Usuario();
                u.correo = correo;
                u.nombre = nombre;
                u.password = Store.hashPassword(correo, pass);
                u.pregunta = (String) spPregunta.getSelectedItem();
                u.respuesta = Store.hashRespuesta(correo, respuesta);
                Store.saveUser(u);
                Store.setSession(u.correo);
                Store.setNombreUsuario(nombre);
                Store.setMoneda((String) spMonedaRegistro.getSelectedItem());
                String idiomSel = IDIOMAS_COD[spIdioma.getSelectedItemPosition()];
                String idiomAntes = Store.getIdioma();
                Store.setIdioma(idiomSel);
                toast(getString(R.string.msg_cuenta_creada));
                if (!idiomSel.equals(idiomAntes)) {
                    recreate();
                } else {
                    showInicio();
                }
                if (GitHub.isConfigured()) {
                    syncEnHilo(new SyncTask() {
                        public String run() { return Store.pushAll(); }
                    }, getString(R.string.msg_cuenta_sync));
                }
            }
        });
    }


    // ---- Ajustes ----
    private void showAjustes() {
        setContent(R.layout.ajustes);
        mostrarBarra(true);
        resaltarTab(3);
        spinnerTipoPorDefecto = (Spinner) findViewById(R.id.spinnerTipoPorDefecto);
        spinnerMoneda = (Spinner) findViewById(R.id.spinnerMoneda);
        spinnerTema = (Spinner) findViewById(R.id.spinnerTema);
        Button btnGuardarPerfil = (Button) findViewById(R.id.btnGuardarPerfil);
        Button btnCerrarSesion = (Button) findViewById(R.id.btnCerrarSesion);

        List<String> tiposDisponibles = Store.getTipos();
        ArrayAdapter<String> aTipo = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, tiposDisponibles);
        spinnerTipoPorDefecto.setAdapter(aTipo);
        int idxTipo = 0;
        for (int i = 0; i < tiposDisponibles.size(); i++) {
            if (tiposDisponibles.get(i).equals(Store.getTipoPorDefecto())) { idxTipo = i; break; }
        }
        spinnerTipoPorDefecto.setSelection(idxTipo);

        List<String> monedas = new ArrayList<String>();
        for (int i = 0; i < Store.MONEDAS.length; i++) monedas.add(Store.MONEDAS[i]);
        String monedaActual = Store.getMoneda();
        if (!monedas.contains(monedaActual)) monedas.add(monedaActual);
        ArrayAdapter<String> aMoneda = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, monedas);
        spinnerMoneda.setAdapter(aMoneda);
        int idxMoneda = 0;
        for (int i = 0; i < monedas.size(); i++) {
            if (monedas.get(i).equals(monedaActual)) { idxMoneda = i; break; }
        }
        spinnerMoneda.setSelection(idxMoneda);

        String[] temas = getResources().getStringArray(R.array.temas);
        ArrayAdapter<String> aTema = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, temas);
        spinnerTema.setAdapter(aTema);
        String temaCod = Store.temaCodigo(Store.getTema());
        int idxTema = 0;
        for (int i = 0; i < Store.TEMA_CODIGOS.length; i++) {
            if (Store.TEMA_CODIGOS[i].equals(temaCod)) { idxTema = i; break; }
        }
        spinnerTema.setSelection(idxTema);

        Spinner spIdiomaAj = (Spinner) findViewById(R.id.spinnerIdiomaAjustes);
        ArrayAdapter<String> aIdiAj = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.idiomas));
        spIdiomaAj.setAdapter(aIdiAj);
        String idiomAct = Store.getIdioma();
        int idxIdi = 0;
        for (int i = 0; i < IDIOMAS_COD.length; i++) {
            if (IDIOMAS_COD[i].equals(idiomAct)) { idxIdi = i; break; }
        }
        spIdiomaAj.setSelection(idxIdi);

        btnGuardarPerfil.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { savePerfil(); }
        });
        btnCerrarSesion.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(getString(R.string.btn_cerrar_sesion))
                        .setMessage(getString(R.string.msg_cerrar_sesion))
                        .setPositiveButton(getString(R.string.btn_cerrar_sesion), new DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int which) {
                                Store.logout();
                                showLogin();
                            }
                        })
                        .setNegativeButton(getString(R.string.btn_cancelar), null)
                        .show();
            }
        });
        Button btnPreguntaSeguridad = (Button) findViewById(R.id.btnPreguntaSeguridad);
        btnPreguntaSeguridad.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoPreguntaSeguridad(); }
        });
        Button btnTerminosPerfil = (Button) findViewById(R.id.btnTerminosPerfil);
        btnTerminosPerfil.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTerminos(); }
        });
        Button btnPrivacidad = (Button) findViewById(R.id.btnPrivacidad);
        btnPrivacidad.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTexto(getString(R.string.dlg_politica), getString(R.string.doc_privacidad)); }
        });
        Button btnSobreNosotros = (Button) findViewById(R.id.btnSobreNosotros);
        btnSobreNosotros.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTexto(getString(R.string.dlg_sobre), getString(R.string.doc_sobre)); }
        });

        // ---- Datos de la cuenta ----
        TextView tvCorreoCuenta = (TextView) findViewById(R.id.tvCorreoCuenta);
        tvCorreoCuenta.setText(Store.getSession());
        TextView tvNombreCuenta = (TextView) findViewById(R.id.tvNombreCuenta);
        tvNombreCuenta.setText(Store.getNombreUsuario());
        Button btnCambiarCorreo = (Button) findViewById(R.id.btnCambiarCorreo);
        btnCambiarCorreo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoCambiarCorreo(); }
        });
        Button btnCambiarNombre = (Button) findViewById(R.id.btnCambiarNombre);
        btnCambiarNombre.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoCambiarNombre(); }
        });
        Button btnCambiarPassword = (Button) findViewById(R.id.btnCambiarPassword);
        btnCambiarPassword.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoCambiarContrasena(); }
        });

        // ---- Sincronización con GitHub ----
        final EditText etGhToken = (EditText) findViewById(R.id.etGhToken);
        final EditText etGhRepo = (EditText) findViewById(R.id.etGhRepo);
        final EditText etGhBranch = (EditText) findViewById(R.id.etGhBranch);
        Button btnGhProbar = (Button) findViewById(R.id.btnGhProbar);
        Button btnGhSubir = (Button) findViewById(R.id.btnGhSubir);
        Button btnGhBajar = (Button) findViewById(R.id.btnGhBajar);
        etGhToken.setText(Store.prefsString("gh_token", ""));
        etGhRepo.setText(Store.prefsString("gh_repo", ""));
        etGhBranch.setText(Store.prefsString("gh_branch", ""));
        final TextView tvGhEstado = (TextView) findViewById(R.id.tvGhEstado);
        if (GitHub.isConfigured()) {
            tvGhEstado.setText(getString(R.string.gh_estado_ok, Store.prefsString("gh_repo", "")));
        } else {
            tvGhEstado.setText(getString(R.string.gh_estado_sin));
        }
        Button btnGhGuia = (Button) findViewById(R.id.btnGhGuia);
        btnGhGuia.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarGuiaGitHub(); }
        });

        btnGhProbar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast(getString(R.string.msg_pegar_token));
                    return;
                }
                toast(getString(R.string.msg_probando));
                syncEnHilo(new SyncTask() {
                    public String run() { return GitHub.testConnection(); }
                }, getString(R.string.msg_conn_ok), new Runnable() {
                    public void run() {
                        tvGhEstado.setText(getString(R.string.gh_estado_ok, Store.prefsString("gh_repo", "")));
                    }
                });
            }
        });
        btnGhSubir.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast(getString(R.string.msg_pegar_token));
                    return;
                }
                toast(getString(R.string.msg_subiendo));
                syncEnHilo(new SyncTask() {
                    public String run() { return Store.pushAll(); }
                }, getString(R.string.msg_subido));
            }
        });
        btnGhBajar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast(getString(R.string.msg_pegar_token));
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(getString(R.string.dlg_descargar_t))
                        .setMessage(getString(R.string.msg_descargar_conf))
                        .setPositiveButton(getString(R.string.btn_si_descargar), new DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int which) {
                                toast(getString(R.string.msg_descargando));
                                syncEnHilo(new SyncTask() {
                                    public String run() { return Store.pullAll(); }
                                }, getString(R.string.msg_descargado));
                            }
                        })
                        .setNegativeButton(getString(R.string.btn_cancelar), null)
                        .show();
            }
        });

        // Aviso único para activar la sincronización
        if (!GitHub.isConfigured() && Store.prefsString("gh_aviso", "").isEmpty()) {
            Store.setPrefsString("gh_aviso", "1");
            final ScrollView svPerfil = (ScrollView) contenedor.getChildAt(0);
            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.dlg_respalda_t))
                    .setMessage(getString(R.string.msg_respalda))
                    .setPositiveButton(getString(R.string.btn_ir_alli), new DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int which) {
                            if (svPerfil != null) {
                                svPerfil.post(new Runnable() {
                                    public void run() {
                                        svPerfil.smoothScrollTo(0, etGhToken.getTop());
                                    }
                                });
                            }
                        }
                    })
                    .setNegativeButton(getString(R.string.btn_ahora_no), null)
                    .show();
        }
    }

    private void guardarConfigGh(EditText t, EditText r, EditText b) {
        GitHub.saveConfig(t.getText().toString(), r.getText().toString(), b.getText().toString());
    }

    public interface SyncTask {
        String run();
    }

    private void syncEnHilo(final SyncTask task, final String okMsg) {
        syncEnHilo(task, okMsg, null);
    }

    private void syncEnHilo(final SyncTask task, final String okMsg, final Runnable onOk) {
        new Thread(new Runnable() {
            public void run() {
                String err = null;
                try {
                    err = task.run();
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String e = err;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (e != null) {
                            toast(e);
                        } else {
                            if (okMsg != null) toast(okMsg);
                            if (onOk != null) onOk.run();
                        }
                    }
                });
            }
        }).start();
    }

    private void savePerfil() {
        String tipo = (String) spinnerTipoPorDefecto.getSelectedItem();
        Store.setTipoPorDefecto(tipo);
        String moneda = (String) spinnerMoneda.getSelectedItem();
        Store.setMoneda(moneda);
        String tema = Store.TEMA_CODIGOS[spinnerTema.getSelectedItemPosition()];
        String temaAntes = Store.temaCodigo(Store.getTema());
        Store.setTema(tema);
        Spinner spIdiomaAj = (Spinner) findViewById(R.id.spinnerIdiomaAjustes);
        String idiom = IDIOMAS_COD[spIdiomaAj.getSelectedItemPosition()];
        String idiomAntes = Store.getIdioma();
        Store.setIdioma(idiom);
        toast(getString(R.string.msg_perfil_guardado));
        if (GitHub.isConfigured()) {
            syncEnHilo(new SyncTask() {
                public String run() { return Store.pushPerfil(); }
            }, null);
        }
        if (!tema.equals(temaAntes) || !idiom.equals(idiomAntes)) {
            volverAjustes = true;
            recreate();
        }
    }


    // ---- Formulario de gasto ----
    private void showAddGasto() {
        setContent(R.layout.add_gasto);
        mostrarBarra(true);
        resaltarTab(1);
        etMonto = (EditText) findViewById(R.id.etMonto);
        etFecha = (EditText) findViewById(R.id.etFecha);
        etHora = (EditText) findViewById(R.id.etHora);
        etNombreDescripcion = (EditText) findViewById(R.id.etNombreDescripcion);
        Button btnCambiarFecha = (Button) findViewById(R.id.btnCambiarFecha);
        Button btnCambiarHora = (Button) findViewById(R.id.btnCambiarHora);
        Button btnGuardarGasto = (Button) findViewById(R.id.btnGuardarGasto);

        // fecha y hora automáticas (hoy y la hora actual)
        Calendar c = Calendar.getInstance();
        selFecha = (Calendar) c.clone();
        selFecha.set(Calendar.HOUR_OF_DAY, 0);
        selFecha.set(Calendar.MINUTE, 0);
        selFecha.set(Calendar.SECOND, 0);
        selFecha.set(Calendar.MILLISECOND, 0);
        selHora = (Calendar) c.clone();
        etFecha.setText(fmtFecha(selFecha.getTimeInMillis()));
        etHora.setText(fmtHora(selHora.getTimeInMillis()));

        // tipos de gasto como chips personalizables
        tipoSeleccionado = Store.getTipoPorDefecto();
        dibujarTipos();

        // foto de la factura
        fotoUri = null;
        final ImageView imgFoto = (ImageView) findViewById(R.id.imgFoto);
        final Button btnQuitarFoto = (Button) findViewById(R.id.btnQuitarFoto);
        imgFoto.setVisibility(View.GONE);
        btnQuitarFoto.setVisibility(View.GONE);
        Button btnTomarFoto = (Button) findViewById(R.id.btnTomarFoto);
        btnTomarFoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tomarFoto(); }
        });
        imgFoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (fotoUri != null) verFoto(fotoUri); }
        });
        btnQuitarFoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                borrarArchivoFoto(fotoUri);
                fotoUri = null;
                imgFoto.setVisibility(View.GONE);
                v.setVisibility(View.GONE);
                toast(getString(R.string.msg_foto_quitada));
            }
        });

        btnCambiarFecha.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(android.widget.DatePicker dp, int y, int m, int d) {
                        selFecha.set(y, m, d, 0, 0, 0);
                        selFecha.set(Calendar.MILLISECOND, 0);
                        etFecha.setText(fmtFecha(selFecha.getTimeInMillis()));
                    }
                }, selFecha.get(Calendar.YEAR), selFecha.get(Calendar.MONTH), selFecha.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        btnCambiarHora.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(android.widget.TimePicker tp, int h, int mi) {
                        selHora.set(Calendar.HOUR_OF_DAY, h);
                        selHora.set(Calendar.MINUTE, mi);
                        selHora.set(Calendar.SECOND, 0);
                        selHora.set(Calendar.MILLISECOND, 0);
                        etHora.setText(fmtHora(selHora.getTimeInMillis()));
                    }
                }, selHora.get(Calendar.HOUR_OF_DAY), selHora.get(Calendar.MINUTE), false).show();
            }
        });
        btnGuardarGasto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { guardarGasto(); }
        });
    }


    private void guardarGasto() {
        String montoS = etMonto.getText().toString().trim();
        double monto;
        try {
            monto = Double.parseDouble(montoS);
        } catch (NumberFormatException e) {
            toast(getString(R.string.msg_monto_invalido));
            return;
        }
        if (monto <= 0) {
            toast(getString(R.string.msg_monto_cero));
            return;
        }
        String nombre = etNombreDescripcion.getText().toString().trim();
        if (nombre.isEmpty()) {
            toast(getString(R.string.msg_nombre_gasto));
            return;
        }
        String tipo = (tipoSeleccionado == null || tipoSeleccionado.isEmpty())
                ? Store.getTipoPorDefecto() : tipoSeleccionado;
        Gasto g = Store.newGasto();
        g.monto = monto;
        g.fecha = selFecha.getTimeInMillis();
        g.hora = selHora.getTimeInMillis();
        g.nombre = nombre;
        g.tipo = tipo;
        g.foto = fotoUri == null ? "" : fotoUri;
        List<Gasto> gastos = Store.loadGastos();
        gastos.add(g);
        Store.saveGastos(gastos);
        toast(getString(R.string.msg_gasto_guardado));
        if (GitHub.isConfigured()) {
            syncEnHilo(new SyncTask() {
                public String run() { return Store.pushGastos(); }
            }, null);
        }
        showLista();
    }

    // ---- Lista de gastos ----
    private void showLista() {
        setContent(R.layout.lista);
        mostrarBarra(true);
        resaltarTab(2);
        Button btnExportar = (Button) findViewById(R.id.btnExportar);
        btnExportar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { exportarCsv(); }
        });
        listGastos = (ListView) findViewById(R.id.listGastos);
        tvTotal = (TextView) findViewById(R.id.tvTotal);
        Button btnAnadir = (Button) findViewById(R.id.btnAnadir);

        List<Gasto> gastos = Store.loadGastos();
        double total = 0;
        for (Gasto g : gastos) total += g.monto;
        listGastos.setAdapter(new GastoAdapter(gastos));
        listGastos.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                dialogoEditarGasto(gastos.get(position));
                return true;
            }
        });
        listGastos.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Gasto g = gastos.get(position);
                if (g.foto != null && !g.foto.isEmpty()) {
                    dialogoFotoGasto(g);
                }
            }
        });
        tvTotal.setText(String.format(Locale.US, "%.2f", total) + " " + Store.monedaTexto());

        btnAnadir.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAddGasto(); }
        });
        Button btnLimpiar = (Button) findViewById(R.id.btnLimpiar);
        btnLimpiar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoLimpiarHistorial(); }
        });
    }

    // ---- Adaptador de la lista de gastos ----
    private class GastoAdapter extends BaseAdapter {
        private final List<Gasto> datos;

        GastoAdapter(List<Gasto> d) {
            datos = d;
        }

        public int getCount() { return datos.size(); }

        public Object getItem(int i) { return datos.get(i); }

        public long getItemId(int i) { return datos.get(i).id; }

        public View getView(int i, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = getLayoutInflater().inflate(R.layout.fila_gasto, parent, false);
            }
            Gasto g = datos.get(i);
            TextView nombre = (TextView) v.findViewById(R.id.tvFilaNombre);
            TextView detalle = (TextView) v.findViewById(R.id.tvFilaDetalle);
            TextView monto = (TextView) v.findViewById(R.id.tvFilaMonto);
            nombre.setText(g.nombre);
            detalle.setText(g.tipo + " · " + fmtFecha(g.fecha) + " " + fmtHora(g.hora)
                    + (g.foto != null && !g.foto.isEmpty() ? " · 📷" : ""));
            monto.setText(String.format(Locale.US, "%.2f", g.monto) + " " + Store.monedaTexto());
            return v;
        }
    }

    // ---- Helpers de formato ----
    private static String fmtFecha(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        return f.format(new Date(millis));
    }

    private static String fmtHora(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
        return f.format(new Date(millis));
    }

    // ---- Chips de tipos de gasto ----
    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void dibujarTipos() {
        LinearLayout cont = (LinearLayout) findViewById(R.id.contenedorTipos);
        if (cont == null) return;
        cont.removeAllViews();
        final List<String> tipos = Store.getTipos();
        if (!tipos.contains(tipoSeleccionado) && !tipos.isEmpty()) {
            tipoSeleccionado = tipos.get(0);
        }
        for (int i = 0; i < tipos.size(); i++) {
            final String t = tipos.get(i);
            TextView chip = new TextView(this);
            chip.setText(t);
            int pad = dp(14);
            chip.setPadding(pad, dp(8), pad, dp(8));
            chip.setTextSize(14);
            boolean activo = t.equals(tipoSeleccionado);
            chip.setBackgroundResource(activo ? R.drawable.bg_chip_activo : R.drawable.bg_chip);
            chip.setTextColor(activo ? Color.WHITE : getResources().getColor(R.color.texto));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            cont.addView(chip, lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    tipoSeleccionado = t;
                    dibujarTipos();
                }
            });
            if (Store.esTipoPropio(t)) {
                chip.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle(getString(R.string.dlg_eliminar_tipo))
                                .setMessage(getString(R.string.msg_eliminar_tipo, t))
                                .setPositiveButton(getString(R.string.btn_eliminar), new DialogInterface.OnClickListener() {
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        Store.removeTipo(t);
                                        dibujarTipos();
                                    }
                                })
                                .setNegativeButton(getString(R.string.btn_cancelar), null)
                                .show();
                        return true;
                    }
                });
            }
        }
        TextView mas = new TextView(this);
        mas.setText(getString(R.string.chip_nuevo));
        int pad2 = dp(14);
        mas.setPadding(pad2, dp(8), pad2, dp(8));
        mas.setTextSize(14);
        mas.setBackgroundResource(R.drawable.bg_boton_secundario);
        mas.setTextColor(getResources().getColor(R.color.primario));
        LinearLayout.LayoutParams lpMas = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpMas.rightMargin = dp(8);
        cont.addView(mas, lpMas);
        mas.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialogoNuevoTipo(); }
        });
    }

    private void dialogoNuevoTipo() {
        final EditText campo = new EditText(this);
        campo.setHint(getString(R.string.hint_nuevo_tipo));
        LinearLayout env = new LinearLayout(this);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        env.addView(campo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_nuevo_tipo))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_agregar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        Store.addTipo(campo.getText().toString());
                        tipoSeleccionado = campo.getText().toString().trim();
                        dibujarTipos();
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    // ---- Guía de GitHub ----
    private static final String GUIA_GITHUB =
            "CÓMO ACTIVAR EL RESPALDO (guía rápida)\n\n" +
            "Paso 1 — Crea una cuenta gratis en github.com (si aún no tienes).\n\n" +
            "Paso 2 — Crea un repositorio privado:\n" +
            " 1. En github.com pulsa el botón + (arriba a la derecha) y elige New repository.\n" +
            " 2. Escribe un nombre, por ejemplo: mis-finanzas.\n" +
            " 3. Marca Private y pulsa Create repository.\n\n" +
            "Paso 3 — Crea tu token de acceso:\n" +
            " 1. En github.com entra en tu foto → Settings.\n" +
            " 2. Menú lateral: Developer settings → Personal access tokens → Tokens (classic).\n" +
            " 3. Pulsa Generate new token (classic).\n" +
            " 4. Dale un nombre (ej: spendly), marca la casilla repo y pulsa Generate token.\n" +
            " 5. Copia el token que empieza con ghp_ (solo se muestra una vez).\n\n" +
            "Paso 4 — Vuelve a esta pantalla y pega el token en Token de GitHub. En Repositorio escribe: tu-usuario/mis-finanzas (el mismo nombre del Paso 2).\n\n" +
            "Paso 5 — Pulsa en orden: Paso 1 (probar y guardar), luego Paso 2 (subir mis datos).\n\n" +
            "Listo: cada gasto que guardes se copiará solo a tu repositorio privado.";

    private void mostrarGuiaGitHub() {
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        tv.setTextSize(14);
        tv.setTextColor(getResources().getColor(R.color.texto));
        tv.setText(getString(R.string.doc_guia));
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_guia))
                .setView(sv)
                .setPositiveButton(getString(R.string.btn_entendido), null)
                .show();
    }

    private static final String TEXTO_PRIVACIDAD =
            "POLÍTICA DE PRIVACIDAD — Spendly\n\n" +
            "1. Qué datos guardamos\n" +
            "Solo los que tú introduces: nombre de usuario, correo, contraseña (guardada como hash SHA-256, nunca en texto plano), pregunta y respuesta de seguridad (también hasheadas) y tus gastos con sus montos, fechas, tipos, moneda y tema.\n\n" +
            "2. Dónde se guardan\n" +
            "En el almacenamiento privado de tu teléfono. La app no tiene servidores propios. Si activas la sincronización opcional, los datos se copian a TU repositorio privado de GitHub; el token que introduces solo se queda en tu teléfono y no se sube a ningún repositorio.\n\n" +
            "3. Qué no hacemos\n" +
            "Sin publicidad, sin rastreo, sin analíticas y sin venta de datos. No enviamos nada a servidores del desarrollador ni compartimos información con terceros.\n\n" +
            "4. Responsabilidad\n" +
            "Eres responsable de cuidar tu contraseña y tu respuesta de seguridad. Si las olvidas y no tienes pregunta de seguridad configurada, no será posible recuperar la cuenta.\n\n" +
            "5. Cambios y contacto\n" +
            "Puedes dejar de usar la app en cualquier momento; al desinstalarla se eliminan todos los datos locales. Dudas o sugerencias: abre un issue en github.com/MatthTorres/spendly.\n\n" +
            "Última actualización: diciembre de 2026.";

    private static final String TEXTO_SOBRE =
            "SOBRE NOSOTROS — Spendly\n\n" +
            "Spendly es una aplicación independiente y de código abierto para anotar gastos diarios desde el celular y dejar atrás la hoja de cálculo.\n\n" +
            "• Licencia: MIT (código abierto)\n" +
            "• Código fuente: github.com/MatthTorres/spendly\n" +
            "• Sin publicidad, sin cuentas en la nube obligatorias y sin rastreo.\n" +
            "• Tus datos siempre en tu teléfono, con respaldo opcional en tu GitHub.\n\n" +
            "¿Por qué existe? Porque anotar gastos debería tomar segundos, no una tarde frente a la computadora.\n\n" +
            "¿Sugerencias o errores? Abre un issue en el repositorio de GitHub y lo revisamos.\n\n" +
            "Gracias por usar Spendly 💚.";

    private static final String TEXTO_TERMINOS =
            "TÉRMINOS DE USO — Spendly\n\n" +
            "1. Uso de la app\n" +
            "Spendly es una herramienta personal y gratuita para anotar tus gastos diarios. " +
            "No tiene publicidad, no vende datos y no realiza cobros.\n\n" +
            "2. Tus datos\n" +
            "Tus gastos, perfil y usuarios se guardan localmente en tu teléfono. " +
            "Si activas la sincronización con GitHub, además se copian a tu propio repositorio privado. " +
            "Ningún dato se envía a servidores del desarrollador.\n\n" +
            "3. Cuentas y contraseñas\n" +
            "Eres responsable de mantener tus credenciales. Las contraseñas se almacenan con hash SHA-256, " +
            "nunca en texto plano. No existe recuperación de contraseña: si la olvidas, deberás crear una cuenta nueva.\n\n" +
            "4. Sincronización con GitHub (opcional)\n" +
            "Requiere un token personal y un repositorio privado tuyos. El uso de GitHub está sujeto a sus propios " +
            "términos y condiciones. Si hay cambios en el mismo dato desde dos lugares, prevalece el último guardado.\n\n" +
            "5. Responsabilidad\n" +
            "Los montos y registros son introducidos por ti. La app no ofrece asesoría financiera, presupuestos " +
            "ni recomendaciones de inversión.\n\n" +
            "6. Cambios en estos términos\n" +
            "Pueden actualizarse en futuras versiones de la app. El uso continuo implica la aceptación de la versión vigente.\n\n" +
            "7. Licencia\n" +
            "Código abierto bajo licencia MIT: github.com/MatthTorres/spendly\n\n" +
            "Última actualización: diciembre de 2026.";

    private void mostrarTerminos() {
        mostrarTexto(getString(R.string.dlg_terminos), getString(R.string.doc_terminos));
    }

    private void mostrarTexto(String titulo, String cuerpo) {
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        tv.setTextSize(14);
        tv.setTextColor(getResources().getColor(R.color.texto));
        tv.setText(cuerpo);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setView(sv)
                .setPositiveButton(getString(R.string.btn_cerrar), null)
                .show();
    }

    private void dialogoRecuperarContrasena() {
        final EditText campoCorreo = new EditText(this);
        campoCorreo.setHint(getString(R.string.hint_cuenta_correo));
        campoCorreo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout env = new LinearLayout(this);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        env.addView(campoCorreo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_recuperar_t))
                .setMessage(getString(R.string.msg_recuperar_intro))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_siguiente), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String correo = campoCorreo.getText().toString().trim();
                        String pregunta = Store.obtenerPregunta(correo);
                        if (pregunta == null) {
                            toast(getString(R.string.msg_no_cuenta_correo));
                            return;
                        }
                        if (pregunta.isEmpty()) {
                            toast(getString(R.string.msg_sin_pregunta));
                            return;
                        }
                        dialogoResponderRecuperacion(correo, pregunta);
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoResponderRecuperacion(final String correo, String pregunta) {
        TextView tvPregunta = new TextView(this);
        tvPregunta.setText(pregunta);
        tvPregunta.setTextColor(getResources().getColor(R.color.texto));
        tvPregunta.setPadding(0, 0, 0, dp(8));

        final EditText resp = new EditText(this);
        resp.setHint(getString(R.string.hint_tu_respuesta));
        final EditText nueva = new EditText(this);
        nueva.setHint(getString(R.string.hint_pass_nueva));
        nueva.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText repetir = new EditText(this);
        repetir.setHint(getString(R.string.hint_pass_repetir));
        repetir.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText[] claves = {nueva, repetir};

        LinearLayout env = new LinearLayout(this);
        env.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        env.addView(tvPregunta, lp);
        env.addView(resp, lp);
        env.addView(nueva, lp);
        env.addView(repetir, lp);

        Button ver = new Button(this);
        ver.setText(getString(R.string.btn_mostrar_pass));
        ver.setBackgroundResource(R.drawable.bg_boton_secundario);
        ver.setTextColor(getResources().getColor(R.color.texto));
        ver.setElevation(0);
        ver.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean oculto = claves[0].getTransformationMethod() != null;
                for (int i = 0; i < claves.length; i++) {
                    EditText c = claves[i];
                    if (oculto) {
                        c.setTransformationMethod(null);
                    } else {
                        c.setTransformationMethod(PasswordTransformationMethod.getInstance());
                    }
                    c.setSelection(c.getText().length());
                }
            }
        });
        env.addView(ver, lp);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_nueva_pass_t))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String r = resp.getText().toString();
                        String n = nueva.getText().toString();
                        String rep = repetir.getText().toString();
                        if (r.isEmpty() || n.isEmpty() || rep.isEmpty()) {
                            toast(getString(R.string.msg_completa_tres));
                            return;
                        }
                        if (!n.equals(rep)) {
                            toast(getString(R.string.msg_pass_no_coinciden));
                            return;
                        }
                        String err = Store.recuperarContrasena(correo, r, n);
                        if (err != null) {
                            toast(msgError(err));
                            return;
                        }
                        toast(getString(R.string.msg_pass_act_ok));
                        etCorreo.setText(correo);
                        etPassword.setText(n);
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoPreguntaSeguridad() {
        final Spinner sp = new Spinner(this);
        final String[] preguntasArr = getResources().getStringArray(R.array.preguntas);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, preguntasArr);
        sp.setAdapter(a);
        String actual = Store.obtenerPregunta(Store.getSession());
        if (actual != null) {
            for (int i = 0; i < preguntasArr.length; i++) {
                if (preguntasArr[i].equals(actual)) { sp.setSelection(i); break; }
            }
        }
        final EditText resp = new EditText(this);
        resp.setHint(getString(R.string.hint_tu_respuesta));
        LinearLayout env = new LinearLayout(this);
        env.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        TextView aviso = new TextView(this);
        aviso.setText(getString(R.string.aviso_pregunta));
        aviso.setTextColor(getResources().getColor(R.color.texto_suave));
        aviso.setPadding(0, 0, 0, dp(8));
        env.addView(aviso, lp);
        env.addView(sp, lp);
        env.addView(resp, lp);
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_pregunta_seg))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String r = resp.getText().toString().trim();
                        if (r.isEmpty()) {
                            toast(getString(R.string.msg_escribe_resp));
                            return;
                        }
                        Store.guardarPregunta((String) sp.getSelectedItem(), r);
                        toast(getString(R.string.msg_pregunta_guardada));
                        if (GitHub.isConfigured()) {
                            syncEnHilo(new SyncTask() {
                                public String run() { return Store.pushUsuarios(); }
                            }, null);
                        }
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoCambiarNombre() {
        final EditText campo = new EditText(this);
        campo.setText(Store.getNombreUsuario());
        campo.setSelection(campo.getText().length());
        LinearLayout env = new LinearLayout(this);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        env.addView(campo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_cambiar_nombre))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String n = campo.getText().toString().trim();
                        if (n.isEmpty()) {
                            toast(getString(R.string.msg_nombre_vacio));
                            return;
                        }
                        Store.setNombreUsuario(n);
                        ((TextView) findViewById(R.id.tvNombreCuenta)).setText(n);
                        toast(getString(R.string.msg_nombre_act));
                        if (GitHub.isConfigured()) {
                            syncEnHilo(new SyncTask() {
                                public String run() { return Store.pushPerfil(); }
                            }, null);
                        }
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoCambiarCorreo() {
        final EditText campo = new EditText(this);
        campo.setText(Store.getSession());
        campo.setSelection(campo.getText().length());
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout env = new LinearLayout(this);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        env.addView(campo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_cambiar_correo))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String err = Store.cambiarCorreo(campo.getText().toString());
                        if (err != null) {
                            toast(msgError(err));
                            return;
                        }
                        ((TextView) findViewById(R.id.tvCorreoCuenta)).setText(Store.getSession());
                        toast(getString(R.string.msg_correo_act));
                        if (GitHub.isConfigured()) {
                            syncEnHilo(new SyncTask() {
                                public String run() { return Store.pushAll(); }
                            }, null);
                        }
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoCambiarContrasena() {
        final EditText actual = new EditText(this);
        actual.setHint(getString(R.string.hint_pass_actual));
        actual.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText nueva = new EditText(this);
        nueva.setHint(getString(R.string.hint_pass_nueva));
        nueva.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText repetir = new EditText(this);
        repetir.setHint(getString(R.string.hint_pass_repetir));
        repetir.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText[] campos = {actual, nueva, repetir};

        LinearLayout env = new LinearLayout(this);
        env.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        env.addView(actual, lp);
        env.addView(nueva, lp);
        env.addView(repetir, lp);

        Button ver = new Button(this);
        ver.setText(getString(R.string.btn_mostrar_pass));
        ver.setBackgroundResource(R.drawable.bg_boton_secundario);
        ver.setTextColor(getResources().getColor(R.color.texto));
        ver.setElevation(0);
        ver.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean oculto = campos[0].getTransformationMethod() != null;
                for (int i = 0; i < campos.length; i++) {
                    EditText c = campos[i];
                    if (oculto) {
                        c.setTransformationMethod(null);
                    } else {
                        c.setTransformationMethod(PasswordTransformationMethod.getInstance());
                    }
                    c.setSelection(c.getText().length());
                }
            }
        });
        env.addView(ver, lp);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_cambiar_pass))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String a = actual.getText().toString();
                        String n = nueva.getText().toString();
                        String r = repetir.getText().toString();
                        if (a.isEmpty() || n.isEmpty() || r.isEmpty()) {
                            toast(getString(R.string.msg_completa_tres));
                            return;
                        }
                        if (!n.equals(r)) {
                            toast(getString(R.string.msg_pass_no_coinciden));
                            return;
                        }
                        if (!Store.checkPassword(Store.findUser(Store.getSession()), a)) {
                            toast(getString(R.string.msg_pass_actual_mala));
                            return;
                        }
                        Store.cambiarContrasena(n);
                        toast(getString(R.string.msg_pass_act));
                        if (GitHub.isConfigured()) {
                            syncEnHilo(new SyncTask() {
                                public String run() { return Store.pushUsuarios(); }
                            }, null);
                        }
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    // ---- Editar gasto (manteniendo presionado) ----
    private void dialogoEditarGasto(final Gasto g) {
        final EditText campoMonto = new EditText(this);
        campoMonto.setText(String.format(Locale.US, "%.2f", g.monto));
        campoMonto.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        campoMonto.setHint(getString(R.string.hint_monto));
        final EditText campoNombre = new EditText(this);
        campoNombre.setText(g.nombre);
        campoNombre.setHint(getString(R.string.ag_nombre));

        LinearLayout env = new LinearLayout(this);
        env.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        env.setPadding(p, 0, p, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);

        TextView lblMonto = new TextView(this);
        lblMonto.setText(getString(R.string.ag_cuanto));
        lblMonto.setTextColor(getResources().getColor(R.color.texto));
        env.addView(lblMonto, lp);
        env.addView(campoMonto, lp);

        TextView lblNombre = new TextView(this);
        lblNombre.setText(getString(R.string.ag_nombre));
        lblNombre.setTextColor(getResources().getColor(R.color.texto));
        lblNombre.setPadding(0, dp(8), 0, 0);
        env.addView(lblNombre, lp);
        env.addView(campoNombre, lp);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_editar_gasto))
                .setView(env)
                .setPositiveButton(getString(R.string.btn_guardar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        double monto;
                        try {
                            monto = Double.parseDouble(campoMonto.getText().toString().trim());
                        } catch (NumberFormatException e) {
                            toast(getString(R.string.msg_monto_invalido));
                            return;
                        }
                        if (monto <= 0) {
                            toast(getString(R.string.msg_monto_cero));
                            return;
                        }
                        String nombre = campoNombre.getText().toString().trim();
                        if (nombre.isEmpty()) {
                            toast(getString(R.string.msg_nombre_gasto));
                            return;
                        }
                        List<Gasto> lista = Store.loadGastos();
                        for (Gasto x : lista) {
                            if (x.id == g.id) {
                                x.monto = monto;
                                x.nombre = nombre;
                                break;
                            }
                        }
                        Store.saveGastos(lista);
                        toast(getString(R.string.msg_gasto_act));
                        if (GitHub.isConfigured()) {
                            syncEnHilo(new SyncTask() {
                                public String run() { return Store.pushGastos(); }
                            }, null);
                        }
                        showLista();
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void dialogoFotoGasto(final Gasto g) {
        new AlertDialog.Builder(this)
                .setTitle(g.nombre)
                .setItems(new String[]{
                        getString(R.string.btn_ver_foto),
                        getString(R.string.btn_quitar_foto),
                        getString(R.string.btn_cancelar)},
                        new DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int which) {
                                if (which == 0) {
                                    verFoto(g.foto);
                                } else if (which == 1) {
                                    borrarArchivoFoto(g.foto);
                                    g.foto = "";
                                    List<Gasto> lista = Store.loadGastos();
                                    for (Gasto x : lista) {
                                        if (x.id == g.id) {
                                            x.foto = "";
                                            break;
                                        }
                                    }
                                    Store.saveGastos(lista);
                                    toast(getString(R.string.msg_foto_quitada));
                                    if (GitHub.isConfigured()) {
                                        syncEnHilo(new SyncTask() {
                                            public String run() { return Store.pushGastos(); }
                                        }, null);
                                    }
                                    showLista();
                                }
                            }
                        })
                .show();
    }

    // ---- Fotos de facturas ----
    private static final int REQ_FOTO = 1010;

    private void tomarFoto() {
        if (Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
            fotoPendientePermiso = true;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1003);
            return;
        }
        try {
            ContentValues valores = new ContentValues();
            valores.put(MediaStore.Images.Media.DISPLAY_NAME, "factura_" + System.currentTimeMillis() + ".jpg");
            valores.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= 29) {
                valores.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Spendly");
            }
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores);
            if (uri == null) {
                toast(getString(R.string.msg_camara_fallo));
                return;
            }
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            fotoUriPendiente = uri.toString();
            startActivityForResult(i, REQ_FOTO);
        } catch (Exception e) {
            toast(getString(R.string.msg_camara_fallo));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FOTO && fotoUriPendiente != null) {
            if (resultCode == RESULT_OK) {
                String vieja = fotoUri;
                fotoUri = fotoUriPendiente;
                if (vieja != null && !vieja.equals(fotoUri)) borrarArchivoFoto(vieja);
                mostrarFotoFormulario(fotoUri);
                toast(getString(R.string.msg_foto_lista));
                leerDatosFactura(fotoUri);
            } else {
                borrarArchivoFoto(fotoUriPendiente);
            }
            fotoUriPendiente = null;
        }
    }

    private void mostrarFotoFormulario(String uriStr) {
        ImageView imgFoto = (ImageView) findViewById(R.id.imgFoto);
        Button btnQuitarFoto = (Button) findViewById(R.id.btnQuitarFoto);
        if (imgFoto == null) return;
        try {
            Uri uri = Uri.parse(uriStr);
            BitmapFactory.Options op = new BitmapFactory.Options();
            op.inJustDecodeBounds = true;
            InputStream is1 = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(is1, null, op);
            if (is1 != null) is1.close();
            int escala = 1;
            while (op.outWidth / escala / 2 >= 1024 && op.outHeight / escala / 2 >= 1024) escala *= 2;
            BitmapFactory.Options op2 = new BitmapFactory.Options();
            op2.inSampleSize = escala;
            InputStream is2 = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(is2, null, op2);
            if (is2 != null) is2.close();
            imgFoto.setImageBitmap(bmp);
            imgFoto.setVisibility(View.VISIBLE);
            btnQuitarFoto.setVisibility(View.VISIBLE);
        } catch (Exception e) {
        }
    }

    private void borrarArchivoFoto(String uriStr) {
        if (uriStr == null || uriStr.isEmpty()) return;
        try {
            getContentResolver().delete(Uri.parse(uriStr), null, null);
        } catch (Exception e) {
        }
    }

    private void verFoto(String uriStr) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.parse(uriStr), "image/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) {
            toast(getString(R.string.msg_no_visor));
        }
    }

    // ---- Lectura de la factura (OCR en el dispositivo) ----
    private void leerDatosFactura(final String uriStr) {
        toast(getString(R.string.msg_leyendo));
        new Thread(new Runnable() {
            public void run() {
                try {
                    InputImage imagen = InputImage.fromFilePath(MainActivity.this, Uri.parse(uriStr));
                    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                            .process(imagen)
                            .addOnSuccessListener(new OnSuccessListener<Text>() {
                                public void onSuccess(final Text resultado) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            aplicarDatosFactura(resultado.getText());
                                        }
                                    });
                                }
                            })
                            .addOnFailureListener(new OnFailureListener() {
                                public void onFailure(Exception e) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            toast(getString(R.string.msg_ocr_fallo));
                                        }
                                    });
                                }
                            });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast(getString(R.string.msg_ocr_fallo));
                        }
                    });
                }
            }
        }).start();
    }

    private void aplicarDatosFactura(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            toast(getString(R.string.msg_sin_datos));
            return;
        }
        Double monto = extraerMonto(texto);
        Long fechaMs = extraerFecha(texto);
        boolean ok = false;
        if (monto != null) {
            etMonto.setText(String.format(Locale.US, "%.2f", monto));
            ok = true;
        }
        if (fechaMs != null) {
            selFecha.setTimeInMillis(fechaMs);
            etFecha.setText(fmtFecha(fechaMs));
            ok = true;
        }
        if (ok) {
            toast(getString(R.string.msg_datos_leidos));
        } else {
            toast(getString(R.string.msg_sin_datos));
        }
    }

    private static final java.util.regex.Pattern PATRON_MONTO =
            java.util.regex.Pattern.compile("\\d{1,3}(?:[.,\\s]\\d{3})+(?:[.,]\\d{2})?|\\d+(?:[.,]\\d{2})?");

    private Double extraerMonto(String texto) {
        String[] lineas = texto.split("\n");
        // 1) líneas con palabras clave de total
        for (String linea : lineas) {
            String l = linea.toLowerCase(Locale.US);
            if (l.contains("total") || l.contains("importe") || l.contains("a pagar")
                    || l.contains("monto") || l.contains("son:")) {
                Double m = ultimoMonto(linea);
                if (m != null && m > 0) return m;
            }
        }
        // 2) fallback: el monto con decimales más grande del ticket
        Double mejor = null;
        for (String linea : lineas) {
            java.util.regex.Matcher mat = PATRON_MONTO.matcher(linea);
            while (mat.find()) {
                String token = mat.group();
                if (!token.contains(".") && !token.contains(",")) continue;
                Double m = parseNumero(token);
                if (m != null && m >= 0.01 && (mejor == null || m > mejor)) mejor = m;
            }
        }
        return mejor;
    }

    private Double ultimoMonto(String linea) {
        Double ultimo = null;
        java.util.regex.Matcher mat = PATRON_MONTO.matcher(linea);
        while (mat.find()) {
            Double m = parseNumero(mat.group());
            if (m != null && m > 0) ultimo = m;
        }
        return ultimo;
    }

    private Double parseNumero(String s) {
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

    private Long extraerFecha(String texto) {
        java.util.regex.Matcher m1 = java.util.regex.Pattern
                .compile("\\b(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{2,4})\\b")
                .matcher(texto);
        while (m1.find()) {
            int dia = Integer.parseInt(m1.group(1));
            int mes = Integer.parseInt(m1.group(2));
            int anio = Integer.parseInt(m1.group(3));
            if (anio < 100) anio += 2000;
            Long r = fechaValida(anio, mes, dia);
            if (r != null) return r;
        }
        java.util.regex.Matcher m2 = java.util.regex.Pattern
                .compile("\\b(\\d{4})-(\\d{2})-(\\d{2})\\b")
                .matcher(texto);
        while (m2.find()) {
            Long r = fechaValida(Integer.parseInt(m2.group(1)),
                    Integer.parseInt(m2.group(2)), Integer.parseInt(m2.group(3)));
            if (r != null) return r;
        }
        return null;
    }

    private Long fechaValida(int anio, int mes, int dia) {
        if (anio < 2000 || anio > 2100 || mes < 1 || mes > 12 || dia < 1 || dia > 31) return null;
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(anio, mes - 1, dia, 0, 0, 0);
        return c.getTimeInMillis();
    }

    // ---- Exportar gastos a hoja de cálculo (CSV) ----
    private void exportarCsv() {
        List<Gasto> gastos = Store.loadGastos();
        if (gastos.isEmpty()) {
            toast(getString(R.string.msg_no_gastos_csv));
            return;
        }
        List<Gasto> orden = new ArrayList<Gasto>(gastos);
        Collections.sort(orden, new Comparator<Gasto>() {
            public int compare(Gasto a, Gasto b) {
                if (a.fecha != b.fecha) return Long.compare(b.fecha, a.fecha);
                return Long.compare(b.hora, a.hora);
            }
        });
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM para que Excel reconozca acentos
        sb.append(getString(R.string.csv_header)).append('\n');
        String moneda = Store.getMoneda();
        for (Gasto g : orden) {
            sb.append(campoCsv(fmtFecha(g.fecha))).append(';');
            sb.append(campoCsv(fmtHora(g.hora))).append(';');
            sb.append(campoCsv(g.nombre)).append(';');
            sb.append(campoCsv(g.tipo)).append(';');
            sb.append(String.format(Locale.US, "%.2f", g.monto).replace('.', ',')).append(';');
            sb.append(campoCsv(moneda)).append('\n');
        }
        double total = 0;
        for (Gasto g : orden) total += g.monto;
        sb.append('\n');
        sb.append("TOTAL;;;;");
        sb.append(String.format(Locale.US, "%.2f", total).replace('.', ',')).append(';');
        sb.append(campoCsv(moneda)).append('\n');
        String csv = sb.toString();
        if (Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
            csvPendiente = csv;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1001);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
            csvPendiente = csv;
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1002);
            return;
        }
        guardarEnDescargas(csv);
    }

    private String campoCsv(String v) {
        if (v == null) return "";
        if (v.contains(";") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    private void guardarEnDescargas(String csv) {
        final String nombre = "gastos_mi_bolsillo_" + fmtFecha(System.currentTimeMillis()).replace("/", "-") + ".csv";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, nombre);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                ContentResolver cr = getContentResolver();
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    toast(getString(R.string.msg_no_crear_archivo));
                    return;
                }
                OutputStream os = cr.openOutputStream(uri);
                os.write(csv.getBytes("UTF-8"));
                os.close();
                postGuardar(uri, nombre);
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, nombre);
                OutputStream os = new FileOutputStream(f);
                os.write(csv.getBytes("UTF-8"));
                os.close();
                toast(getString(R.string.msg_archivo_guardado, nombre));
                MediaScannerConnection.scanFile(this, new String[]{f.getAbsolutePath()},
                        new String[]{"text/csv"}, new MediaScannerConnection.OnScanCompletedListener() {
                            public void onScanCompleted(String path, final Uri uri) {
                                if (uri != null) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            mostrarAvisoExportacion(uri, nombre);
                                            publicarNotificacion(uri, nombre);
                                        }
                                    });
                                }
                            }
                        });
            }
        } catch (Exception e) {
            toast(getString(R.string.msg_no_guardar, e.getMessage()));
        }
    }

    private void postGuardar(Uri uri, String nombre) {
        toast(getString(R.string.msg_archivo_guardado, nombre));
        mostrarAvisoExportacion(uri, nombre);
        publicarNotificacion(uri, nombre);
    }

    // ---- Limpiar historial ----
    private void dialogoLimpiarHistorial() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_limpiar_t))
                .setMessage(getString(R.string.msg_limpiar_conf))
                .setPositiveButton(getString(R.string.btn_borrar_todo), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        limpiarHistorial();
                    }
                })
                .setNegativeButton(getString(R.string.btn_cancelar), null)
                .show();
    }

    private void limpiarHistorial() {
        Store.limpiarGastos();
        toast(getString(R.string.msg_historial_borrado));
        if (GitHub.isConfigured()) {
            syncEnHilo(new SyncTask() {
                public String run() { return Store.pushGastos(); }
            }, null);
        }
        showLista();
    }

    private void preguntarBorrarOtras() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_mantener_t))
                .setMessage(getString(R.string.msg_mantener))
                .setPositiveButton(getString(R.string.btn_borrar_hist), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        limpiarHistorial();
                    }
                })
                .setNegativeButton(getString(R.string.btn_mantener), null)
                .show();
    }

    private void mostrarAvisoExportacion(final Uri uri, String nombre) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dlg_export_t))
                .setMessage(getString(R.string.msg_export, nombre))
                .setPositiveButton(getString(R.string.btn_abrir), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(uri, "text/csv");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(i);
                        } catch (Exception e) {
                            toast(getString(R.string.msg_no_app_csv));
                        }
                        preguntarBorrarOtras();
                    }
                })
                .setNeutralButton(getString(R.string.btn_compartir), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            Intent i = new Intent(Intent.ACTION_SEND);
                            i.setType("text/csv");
                            i.putExtra(Intent.EXTRA_STREAM, uri);
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(i, "Compartir hoja de cálculo"));
                        } catch (Exception e) {
                            toast(getString(R.string.msg_no_compartir));
                        }
                        preguntarBorrarOtras();
                    }
                })
                .setNegativeButton(getString(R.string.btn_cerrar), new DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        preguntarBorrarOtras();
                    }
                })
                .show();
    }

    private void publicarNotificacion(Uri uri, String nombre) {
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            Intent ver = new Intent(Intent.ACTION_VIEW);
            ver.setDataAndType(uri, "text/csv");
            ver.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            PendingIntent pi = PendingIntent.getActivity(this, 200, ver,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b;
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(
                        "exportar", "Exportación de gastos", NotificationManager.IMPORTANCE_DEFAULT));
                b = new Notification.Builder(this, "exportar");
            } else {
                b = new Notification.Builder(this);
            }
            Notification n = b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(getString(R.string.notif_titulo))
                    .setContentText(getString(R.string.notif_texto, nombre))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            nm.notify(200, n);
        } catch (Exception e) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean concedido = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == 1001) {
            if (concedido && csvPendiente != null) {
                guardarEnDescargas(csvPendiente);
            } else if (!concedido) {
                toast(getString(R.string.msg_sin_permiso_alm));
            }
        } else if (requestCode == 1002 && csvPendiente != null) {
            guardarEnDescargas(csvPendiente);
        } else if (requestCode == 1003) {
            if (concedido && fotoPendientePermiso) {
                tomarFoto();
            } else if (!concedido) {
                toast(getString(R.string.msg_sin_permiso_alm));
            }
            fotoPendientePermiso = false;
        }
        csvPendiente = null;
    }

    // Traduce códigos de error de Store a texto según el idioma
    private String msgError(String cod) {
        if (cod == null) return null;
        if ("vacio".equals(cod)) return getString(R.string.msg_correo_vacio);
        if ("invalido".equals(cod)) return getString(R.string.msg_correo_invalido);
        if ("en_uso".equals(cod)) return getString(R.string.msg_correo_en_uso);
        if ("no_cuenta".equals(cod)) return getString(R.string.msg_no_cuenta);
        if ("sin_pregunta".equals(cod)) return getString(R.string.msg_sin_pregunta);
        if ("respuesta_mala".equals(cod)) return getString(R.string.msg_respuesta_mala);
        if ("pass_vacia".equals(cod)) return getString(R.string.msg_pass_vacia);
        if ("sin_config".equals(cod)) return getString(R.string.msg_pegar_token);
        return cod;
    }

    private void alternarContrasena(EditText campo) {
        if (campo.getTransformationMethod() == null) {
            campo.setTransformationMethod(PasswordTransformationMethod.getInstance());
        } else {
            campo.setTransformationMethod(null);
        }
        campo.setSelection(campo.getText().length());
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
