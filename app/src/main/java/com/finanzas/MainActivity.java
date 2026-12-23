package com.finanzas;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.finanzas.Store.Gasto;
import com.finanzas.Store.Usuario;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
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
    private EditText etNombreUsuario;
    private Spinner spinnerTipoPorDefecto;
    private Spinner spinnerMoneda;
    private Spinner spinnerTema;
    private EditText etMonto;
    private EditText etFecha;
    private EditText etHora;
    private EditText etNombreDescripcion;
    private Spinner spinnerTipo;
    private ListView listGastos;
    private TextView tvTotal;
    private Calendar selFecha;
    private Calendar selHora;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        contenedor = (FrameLayout) findViewById(R.id.contenedor);
        barraMenu = (LinearLayout) findViewById(R.id.barraMenu);
        Store.init(this);
        configurarMenu();
        if (Store.isLoggedIn()) {
            showInicio();
        } else {
            showLogin();
        }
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
        tvSaludo.setText("Hola, " + Store.getNombreUsuario() + " 👋");

        List<Gasto> gastos = Store.loadGastos();
        double total = 0;
        for (Gasto g : gastos) total += g.monto;

        TextView tvTotal = (TextView) findViewById(R.id.tvHomeTotal);
        tvTotal.setText(String.format(Locale.US, "%.2f", total) + " " + Store.getMoneda());

        TextView tvConteo = (TextView) findViewById(R.id.tvHomeConteo);
        tvConteo.setText(gastos.size() + (gastos.size() == 1 ? " gasto registrado" : " gastos registrados"));

        TextView tvEstado = (TextView) findViewById(R.id.tvHomeEstado);
        if (GitHub.isConfigured()) {
            tvEstado.setText("✅ respaldo activo en " + Store.prefsString("gh_repo", ""));
        } else {
            tvEstado.setText("⚪ sin respaldo todavía");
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
                    toast("Completa correo y contraseña");
                    return;
                }
                toast("Validando...");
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
                        }
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!ok) {
                                    toast("Correo o contraseña incorrectos");
                                    return;
                                }
                                toast("Sesión iniciada");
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
        btnCrearCuenta.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String nombre = etNombreRegistro.getText().toString().trim();
                String correo = etCorreoRegistro.getText().toString().trim();
                String pass = etPasswordRegistro.getText().toString();
                if (nombre.isEmpty() || correo.isEmpty() || pass.isEmpty()) {
                    toast("Completa nombre, correo y contraseña");
                    return;
                }
                if (!cbAceptaTerminos.isChecked()) {
                    toast("Debes aceptar los Términos de uso");
                    return;
                }
                if (Store.findUser(correo) != null) {
                    toast("El correo ya está registrado");
                    return;
                }
                Usuario u = new Usuario();
                u.correo = correo;
                u.nombre = nombre;
                u.password = pass;
                Store.saveUser(u);
                Store.setSession(u.correo);
                toast("Cuenta creada");
                showInicio();
                if (GitHub.isConfigured()) {
                    syncEnHilo(new SyncTask() {
                        public String run() { return Store.pushAll(); }
                    }, "Cuenta sincronizada con GitHub");
                }
            }
        });
    }


    // ---- Ajustes ----
    private void showAjustes() {
        setContent(R.layout.ajustes);
        mostrarBarra(true);
        resaltarTab(3);
        etNombreUsuario = (EditText) findViewById(R.id.etNombreUsuario);
        spinnerTipoPorDefecto = (Spinner) findViewById(R.id.spinnerTipoPorDefecto);
        spinnerMoneda = (Spinner) findViewById(R.id.spinnerMoneda);
        spinnerTema = (Spinner) findViewById(R.id.spinnerTema);
        Button btnGuardarPerfil = (Button) findViewById(R.id.btnGuardarPerfil);
        Button btnCerrarSesion = (Button) findViewById(R.id.btnCerrarSesion);

        ArrayAdapter<String> aTipo = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Store.TIPOS);
        spinnerTipoPorDefecto.setAdapter(aTipo);
        int idxTipo = 0;
        for (int i = 0; i < Store.TIPOS.length; i++) {
            if (Store.TIPOS[i].equals(Store.getTipoPorDefecto())) { idxTipo = i; break; }
        }
        spinnerTipoPorDefecto.setSelection(idxTipo);

        String[] monedas = {"USD", "COP", "MXN", "$", "€"};
        ArrayAdapter<String> aMoneda = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, monedas);
        spinnerMoneda.setAdapter(aMoneda);
        int idxMoneda = 0;
        for (int i = 0; i < monedas.length; i++) {
            if (monedas[i].equals(Store.getMoneda())) { idxMoneda = i; break; }
        }
        spinnerMoneda.setSelection(idxMoneda);

        String[] temas = {"claro", "oscuro", "automático"};
        ArrayAdapter<String> aTema = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, temas);
        spinnerTema.setAdapter(aTema);
        int idxTema = 0;
        for (int i = 0; i < temas.length; i++) {
            if (temas[i].equals(Store.getTema())) { idxTema = i; break; }
        }
        spinnerTema.setSelection(idxTema);

        etNombreUsuario.setText(Store.getNombreUsuario());

        btnGuardarPerfil.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { savePerfil(); }
        });
        btnCerrarSesion.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Cerrar sesión")
                        .setMessage("¿Quieres salir de tu cuenta? Tus datos quedan guardados en el teléfono.")
                        .setPositiveButton("Cerrar sesión", new DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int which) {
                                Store.logout();
                                showLogin();
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });
        Button btnTerminosPerfil = (Button) findViewById(R.id.btnTerminosPerfil);
        btnTerminosPerfil.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarTerminos(); }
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
            tvGhEstado.setText("Estado: ✅ respaldo activo en " + Store.prefsString("gh_repo", ""));
        } else {
            tvGhEstado.setText("Estado: ⚪ sin respaldo todavía");
        }

        btnGhProbar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast("Pega el token y el repositorio");
                    return;
                }
                toast("Probando conexión...");
                syncEnHilo(new SyncTask() {
                    public String run() { return GitHub.testConnection(); }
                }, "Conexión correcta. Ahora pulsa el Paso 2: Subir mis datos", new Runnable() {
                    public void run() {
                        tvGhEstado.setText("Estado: ✅ respaldo activo en " + Store.prefsString("gh_repo", ""));
                    }
                });
            }
        });
        btnGhSubir.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast("Pega el token y el repositorio");
                    return;
                }
                toast("Subiendo datos...");
                syncEnHilo(new SyncTask() {
                    public String run() { return Store.pushAll(); }
                }, "Datos subidos a GitHub");
            }
        });
        btnGhBajar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                guardarConfigGh(etGhToken, etGhRepo, etGhBranch);
                if (!GitHub.isConfigured()) {
                    toast("Pega el token y el repositorio");
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Descargar datos")
                        .setMessage("Esto REEMPLAZA los gastos y el perfil de este teléfono con los que tengas en GitHub. Solo hazlo si quieres recuperar una copia. ¿Continuar?")
                        .setPositiveButton("Sí, descargar", new DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int which) {
                                toast("Descargando datos...");
                                syncEnHilo(new SyncTask() {
                                    public String run() { return Store.pullAll(); }
                                }, "Datos descargados de GitHub");
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        // Aviso único para activar la sincronización
        if (!GitHub.isConfigured() && Store.prefsString("gh_aviso", "").isEmpty()) {
            Store.setPrefsString("gh_aviso", "1");
            final ScrollView svPerfil = (ScrollView) contenedor.getChildAt(0);
            new AlertDialog.Builder(this)
                    .setTitle("Respalda tus datos")
                    .setMessage("Puedes sincronizar tus usuarios, perfil y gastos con un repositorio privado de GitHub, para no perderlos si cambias de celular. Configúralo en la sección Sincronización con GitHub, más abajo.")
                    .setPositiveButton("Ir allí", new DialogInterface.OnClickListener() {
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
                    .setNegativeButton("Ahora no", null)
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
        String nombre = etNombreUsuario.getText().toString().trim();
        if (nombre.isEmpty()) nombre = Store.getNombreUsuario();
        Store.setNombreUsuario(nombre);
        String tipo = (String) spinnerTipoPorDefecto.getSelectedItem();
        Store.setTipoPorDefecto(tipo);
        String moneda = (String) spinnerMoneda.getSelectedItem();
        Store.setMoneda(moneda);
        String tema = (String) spinnerTema.getSelectedItem();
        Store.setTema(tema);
        toast("Perfil guardado");
        if (GitHub.isConfigured()) {
            syncEnHilo(new SyncTask() {
                public String run() { return Store.pushPerfil(); }
            }, null);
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
        spinnerTipo = (Spinner) findViewById(R.id.spinnerTipo);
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

        // tipo con los tipos sugeridos
        ArrayAdapter<String> aTipo = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Store.TIPOS);
        spinnerTipo.setAdapter(aTipo);
        int idxTipo = 0;
        for (int i = 0; i < Store.TIPOS.length; i++) {
            if (Store.TIPOS[i].equals(Store.getTipoPorDefecto())) { idxTipo = i; break; }
        }
        spinnerTipo.setSelection(idxTipo);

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
            toast("Ingresa un monto válido");
            return;
        }
        if (monto <= 0) {
            toast("El monto debe ser mayor que cero");
            return;
        }
        String nombre = etNombreDescripcion.getText().toString().trim();
        if (nombre.isEmpty()) {
            toast("Ingresa el nombre o descripción del gasto");
            return;
        }
        String tipo = (String) spinnerTipo.getSelectedItem();
        Gasto g = Store.newGasto();
        g.monto = monto;
        g.fecha = selFecha.getTimeInMillis();
        g.hora = selHora.getTimeInMillis();
        g.nombre = nombre;
        g.tipo = tipo;
        List<Gasto> gastos = Store.loadGastos();
        gastos.add(g);
        Store.saveGastos(gastos);
        toast("Gasto guardado");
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
        listGastos = (ListView) findViewById(R.id.listGastos);
        tvTotal = (TextView) findViewById(R.id.tvTotal);
        Button btnAnadir = (Button) findViewById(R.id.btnAnadir);

        List<Gasto> gastos = Store.loadGastos();
        double total = 0;
        for (Gasto g : gastos) total += g.monto;
        listGastos.setAdapter(new GastoAdapter(gastos));
        tvTotal.setText(String.format(Locale.US, "%.2f", total) + " " + Store.getMoneda());

        btnAnadir.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showAddGasto(); }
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
            detalle.setText(g.tipo + " · " + fmtFecha(g.fecha) + " " + fmtHora(g.hora));
            monto.setText(String.format(Locale.US, "%.2f", g.monto) + " " + Store.getMoneda());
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

    private static final String TEXTO_TERMINOS =
            "TÉRMINOS DE USO — Mi Bolsillo\n\n" +
            "1. Uso de la app\n" +
            "Mi Bolsillo es una herramienta personal y gratuita para anotar tus gastos diarios. " +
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
            "Código abierto bajo licencia MIT: github.com/MatthTorres/mi-bolsillo\n\n" +
            "Última actualización: diciembre de 2026.";

    private void mostrarTerminos() {
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        tv.setTextSize(14);
        tv.setText(TEXTO_TERMINOS);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("Términos de uso")
                .setView(sv)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
