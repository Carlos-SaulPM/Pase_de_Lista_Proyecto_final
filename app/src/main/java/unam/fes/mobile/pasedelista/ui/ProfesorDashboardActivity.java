package unam.fes.mobile.pasedelista.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import okhttp3.ResponseBody;
import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.adapter.AsistenciaAdapter;
import unam.fes.mobile.pasedelista.adapter.MateriaAdapter;
import unam.fes.mobile.pasedelista.api.RetrofitClient;
import unam.fes.mobile.pasedelista.ble.EscaneadorBeacon;
import unam.fes.mobile.pasedelista.models.AsistenciaBLERequest;
import unam.fes.mobile.pasedelista.models.Materia;
import unam.fes.mobile.pasedelista.models.Sesion;
import unam.fes.mobile.pasedelista.socket.SocketManager;
import unam.fes.mobile.pasedelista.utils.TokenManager;

public class ProfesorDashboardActivity extends AppCompatActivity implements MateriaAdapter.OnMateriaClickListener {

    private static final String TAG = "ProfesorDashboard";
    private static final int PERMISSION_REQUEST_CODE = 100;

    private TextView textNombre;
    private RecyclerView recyclerMaterias;
    private LinearLayout layoutSesionActiva;
    private TextView textMateriaSesion;
    private TextView textTokenQR;
    private ImageView imageQR;
    private RecyclerView recyclerAsistencias;
    private Button btnCerrarSesion;
    private TextView textLogs;

    private MateriaAdapter materiaAdapter;
    private AsistenciaAdapter asistenciaAdapter;

    private TokenManager tokenManager;
    private SocketManager socketManager;
    private EscaneadorBeacon escaneadorBeacon;

    private Sesion sesionActual;
    private Materia materiaActual;
    private String currentQrToken;
    private Handler handlerQR;
    private Runnable runnableQR;

    private final String[] PERMISSIONS = {
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
    };

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean allGranted = true;
                for (Boolean granted : result.values()) {
                    if (!granted) allGranted = false;
                }
                if (allGranted) {
                    log("Permisos BLE concedidos");
                } else {
                    log("Permisos BLE denegados");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profesor_dashboard);

        tokenManager = new TokenManager(this);
        socketManager = new SocketManager();
        escaneadorBeacon = new EscaneadorBeacon(this);

        initViews();
        setupRecyclerViews();
        setupListeners();
        checkPermissions();
        loadMaterias();
        setupSocket();
    }

    private void initViews() {
        textNombre = findViewById(R.id.textNombre);
        recyclerMaterias = findViewById(R.id.recyclerMaterias);
        layoutSesionActiva = findViewById(R.id.layoutSesionActiva);
        textMateriaSesion = findViewById(R.id.textMateriaSesion);
        textTokenQR = findViewById(R.id.textTokenQR);
        imageQR = findViewById(R.id.imageQR);
        recyclerAsistencias = findViewById(R.id.recyclerAsistencias);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        textLogs = findViewById(R.id.textLogs);

        textNombre.setText("Profesor: " + tokenManager.getNombre());
    }

private void setupRecyclerViews() {
materiaAdapter = new MateriaAdapter(false); // false = para profesor
materiaAdapter.setListener(this);
recyclerMaterias.setLayoutManager(new LinearLayoutManager(this));
recyclerMaterias.setAdapter(materiaAdapter);

asistenciaAdapter = new AsistenciaAdapter();
recyclerAsistencias.setLayoutManager(new LinearLayoutManager(this));
recyclerAsistencias.setAdapter(asistenciaAdapter);
}

    private void setupListeners() {
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_professor, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

private void logout() {
    // Cerrar sesión si hay una activa
    if (sesionActual != null) {
        cerrarSesion();
    }
    stopSesionUI();
    socketManager.disconnect();
    tokenManager.clear();
    Intent intent = new Intent(this, LoginActivity.class);
    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    startActivity(intent);
    finish();
}

    private void checkPermissions() {
        boolean needsPermission = false;
        for (String permission : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                needsPermission = true;
                break;
            }
        }
        if (needsPermission) {
            permissionLauncher.launch(PERMISSIONS);
        }
    }

    private void loadMaterias() {
        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().getMateriasHoy(token).enqueue(new Callback<List<Materia>>() {
            @Override
            public void onResponse(Call<List<Materia>> call, Response<List<Materia>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    materiaAdapter.setMaterias(response.body());
                    log("Cargadas " + response.body().size() + " materias");
                } else {
                    log("Error al cargar materias: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Materia>> call, Throwable t) {
                log("Error de conexión: " + t.getMessage());
            }
        });
    }

    private void setupSocket() {
        socketManager.setListener(new SocketManager.SocketListener() {
            @Override
            public void onSesionIniciada(int sesionId, String materiaNombre) {
                log("Sesión iniciada por otro profe: " + sesionId);
            }

            @Override
            public void onSesionCerrada(int sesionId) {
                if (sesionActual != null && sesionActual.getId() == sesionId) {
                    runOnUiThread(() -> {
                        log("Sesión cerrada");
                        stopSesionUI();
                    });
                }
            }

            @Override
            public void onAsistenciaRegistrada(int sesionId, int alumnoId, String estado, String metodo) {
                if (sesionActual != null && sesionActual.getId() == sesionId) {
                    runOnUiThread(() -> {
                        log("Asistencia: Alumno " + alumnoId + " - " + estado);
                        asistenciaAdapter.addItem(new AsistenciaAdapter.AsistenciaItem(
                                "Alumno " + alumnoId, "" + alumnoId, estado));
                    });
                }
            }

            @Override
            public void onError(String error) {
                log("Socket error: " + error);
            }
        });
        socketManager.connect();
    }

@Override
public void onIniciarAsistencia(Materia materia) {
this.materiaActual = materia;
// Intentar cerrar sesión existente antes de iniciar una nueva
cerrarSesionExistente(materia.getId());
}

@Override
public void onRegistrarAsistencia(Materia materia) {
// Profesores no registran asistencia, solo alumnos
Toast.makeText(this, "Los profesores inician la sesión, no registran asistencia", Toast.LENGTH_SHORT).show();
}

private void cerrarSesionExistente(int materiaId) {
String token = "Bearer " + tokenManager.getToken();
RetrofitClient.getApiService().cerrarSesionByMateria(token, materiaId)
.enqueue(new Callback<ResponseBody>() {
@Override
public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
// Sin importar el resultado, intentar iniciar nueva sesión
log("Sesión anterior cerrada o no existía");
iniciarSesion(materiaId);
}

@Override
public void onFailure(Call<ResponseBody> call, Throwable t) {
// Si falla, intentar iniciar de todos modos
log("Error cerrando sesión anterior, intentando iniciar...");
iniciarSesion(materiaId);
}
});
}

private void iniciarSesion(int materiaId) {
String token = "Bearer " + tokenManager.getToken();

RetrofitClient.getApiService().crearSesion(token, new unam.fes.mobile.pasedelista.models.SesionRequest(materiaId))
.enqueue(new Callback<Sesion>() {
@Override
public void onResponse(Call<Sesion> call, Response<Sesion> response) {
if (response.isSuccessful() && response.body() != null) {
sesionActual = response.body();
log("Sesión iniciada: " + sesionActual.getId());
showSesionActiva();
socketManager.joinRoom(materiaId);
startQRRenewal();
} else {
// Manejar error "Ya hay una sesión abierta"
try {
if (response.errorBody() != null) {
String errorBody = response.errorBody().string();
org.json.JSONObject json = new org.json.JSONObject(errorBody);
String errorMsg = json.optString("error", "Error desconocido");
log("Error: " + errorMsg);
if (errorMsg.equals("Ya hay una sesión abierta")) {
Toast.makeText(ProfesorDashboardActivity.this, 
"Ya hay una sesión abierta. Cierra la sesión anterior primero.", 
Toast.LENGTH_LONG).show();
}
}
} catch (Exception e) {
log("Error parseando error: " + e.getMessage());
}
}
}

@Override
public void onFailure(Call<Sesion> call, Throwable t) {
log("Error: " + t.getMessage());
}
});
}

    private void showSesionActiva() {
        layoutSesionActiva.setVisibility(View.VISIBLE);
        textMateriaSesion.setText("Materia: " + materiaActual.getNombre());

        asistenciaAdapter.clear();
        escaneadorBeacon.setListener(new EscaneadorBeacon.EscuchaBeacon() {
            @Override
            public void onBeaconEncontrado(EscaneadorBeacon.BeaconDetectado beacon) {
                processBeaconPayload(beacon.payload);
            }

            @Override
            public void onBeaconEncontradoSenalDebil(EscaneadorBeacon.BeaconDetectado beacon) {
                log("Beacon señal débil: " + beacon.rssi + " dBm");
            }

            @Override
            public void onEscaneoIniciado() {
                log("Escaneo BLE iniciado");
            }

            @Override
            public void onEscaneoDetenido() {
                log("Escaneo BLE detenido");
            }

            @Override
            public void onEscaneoTimeout() {
                log("Escaneo timeout - reiniciando");
                escaneadorBeacon.iniciarEscaneo();
            }

            @Override
            public void onEscaneoError(String error) {
                log("Error escaneo: " + error);
            }
        });
        escaneadorBeacon.iniciarEscaneo();
    }

    private void processBeaconPayload(String payload) {
        try {
            String[] parts = payload.split("\\|");
            if (parts.length >= 1) {
                String matricula = parts[0].trim();
                log("Beacon detectado: " + matricula);

                String token = "Bearer " + tokenManager.getToken();
                AsistenciaBLERequest request = new AsistenciaBLERequest(
                        matricula,
                        sesionActual.getId(),
                        materiaActual.getId()
                );

                RetrofitClient.getApiService().registrarAsistenciaBLE(token, request)
                        .enqueue(new Callback<unam.fes.mobile.pasedelista.models.AsistenciaResponse>() {
                            @Override
                            public void onResponse(Call<unam.fes.mobile.pasedelista.models.AsistenciaResponse> call,
                                                   Response<unam.fes.mobile.pasedelista.models.AsistenciaResponse> response) {
                                if (response.isSuccessful() && response.body() != null) {
                                    log("Asistencia registrada: " + response.body().getEstado());
                                }
                            }

                            @Override
                            public void onFailure(Call<unam.fes.mobile.pasedelista.models.AsistenciaResponse> call, Throwable t) {
                                log("Error registro: " + t.getMessage());
                            }
                        });
            }
        } catch (Exception e) {
            log("Error parseando beacon: " + e.getMessage());
        }
    }

    private void startQRRenewal() {
        handlerQR = new Handler(Looper.getMainLooper());
        runnableQR = new Runnable() {
            @Override
            public void run() {
                if (sesionActual != null) {
                    generateNewQRToken();
                    handlerQR.postDelayed(this, 10000);
                }
            }
        };
        handlerQR.post(runnableQR);
    }

    private void generateNewQRToken() {
        currentQrToken = UUID.randomUUID().toString().substring(0, 8);
        updateQRCode();
        syncQRToken();
    }

    private void updateQRCode() {
        try {
            JSONObject qrData = new JSONObject();
            qrData.put("sesion_id", sesionActual.getId());
            qrData.put("materia_id", materiaActual.getId());
            qrData.put("qr_token", currentQrToken);

            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, String> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

            BitMatrix bitMatrix = writer.encode(qrData.toString(), BarcodeFormat.QR_CODE, 512, 512, hints);

            Bitmap bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565);
            for (int x = 0; x < 512; x++) {
                for (int y = 0; y < 512; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            imageQR.setImageBitmap(bitmap);
            textTokenQR.setText("Token QR: " + currentQrToken);
        } catch (WriterException e) {
            log("Error generando QR: " + e.getMessage());
        } catch (org.json.JSONException e) {
            log("Error JSON: " + e.getMessage());
        }
    }

    private void syncQRToken() {
        if (sesionActual == null || currentQrToken == null) return;

        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().sincronizarQRToken(token, sesionActual.getId())
                .enqueue(new Callback<Sesion>() {
                    @Override
                    public void onResponse(Call<Sesion> call, Response<Sesion> response) {
                        log("QR token sincronizado");
                    }

                    @Override
                    public void onFailure(Call<Sesion> call, Throwable t) {
                        log("Error sync QR: " + t.getMessage());
                    }
                });
    }

    private void cerrarSesion() {
        if (sesionActual == null) return;

        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().cerrarSesion(token, sesionActual.getId())
                .enqueue(new Callback<okhttp3.ResponseBody>() {
                    @Override
                    public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                        runOnUiThread(() -> {
                            log("Sesión cerrada");
                            stopSesionUI();
                        });
                    }

                    @Override
                    public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                        log("Error cerrar sesión: " + t.getMessage());
                    }
                });
    }

    private void stopSesionUI() {
        if (handlerQR != null && runnableQR != null) {
            handlerQR.removeCallbacks(runnableQR);
        }
        if (escaneadorBeacon != null) {
            escaneadorBeacon.detenerEscaneo();
        }
        if (materiaActual != null) {
            socketManager.leaveRoom(materiaActual.getId());
        }
        sesionActual = null;
        materiaActual = null;
        layoutSesionActiva.setVisibility(View.GONE);
    }

    private void log(String message) {
        String current = textLogs.getText().toString();
        textLogs.setText(current + "\n> " + message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSesionUI();
        socketManager.disconnect();
    }
}