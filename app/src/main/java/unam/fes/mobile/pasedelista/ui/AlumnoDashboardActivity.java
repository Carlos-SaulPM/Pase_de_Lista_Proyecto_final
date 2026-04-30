package unam.fes.mobile.pasedelista.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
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

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.json.JSONObject;

import java.util.List;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.adapter.MateriaAdapter;
import unam.fes.mobile.pasedelista.api.RetrofitClient;
import unam.fes.mobile.pasedelista.ble.AnuncianteBeacon;
import unam.fes.mobile.pasedelista.models.AsistenciaResponse;
import unam.fes.mobile.pasedelista.models.AsistenciaQRRequest;
import unam.fes.mobile.pasedelista.models.Materia;
import unam.fes.mobile.pasedelista.socket.SocketManager;
import unam.fes.mobile.pasedelista.utils.AndroidIdUtil;
import unam.fes.mobile.pasedelista.utils.TokenManager;

public class AlumnoDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AlumnoDashboard";
    private static final int PERMISSION_REQUEST_CODE = 101;

private TextView textNombre;
private RecyclerView rvMaterias;
private LinearLayout layoutEsperando;
private LinearLayout layoutSesionActiva;
private TextView textMatriculaDisplay;
private TextView textBeaconEstado;
private Button btnActivarBeacon;
private LinearLayout layoutAsistenciaExitosa;
private TextView textEstadoAsistencia;
private TextView textMetodoAsistencia;
private Button btnScanQR;
private TextView textLogs;

private TokenManager tokenManager;
private SocketManager socketManager;
private AnuncianteBeacon anuncianteBeacon;
private MateriaAdapter materiaAdapter;

    private boolean beaconActivo = false;
    private boolean asistenciaRegistrada = false;
    private int sesionActualId = -1;

    private final String[] PERMISSIONS = {
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT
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

    private final ActivityResultLauncher<Intent> qrScannerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                IntentResult scanResult = IntentIntegrator.parseActivityResult(
                        result.getResultCode(), result.getData());
                if (scanResult != null) {
                    if (scanResult.getContents() != null) {
                        processQRContent(scanResult.getContents());
                    }
                }
            });

@Override
protected void onCreate(Bundle savedInstanceState) {
super.onCreate(savedInstanceState);
setContentView(R.layout.activity_alumno_dashboard);

tokenManager = new TokenManager(this);
socketManager = new SocketManager();
anuncianteBeacon = new AnuncianteBeacon(this);

initViews();
setupListeners();
checkPermissions();
setupSocket();
loadMateriasInscritas();
}

private void initViews() {
textNombre = findViewById(R.id.textNombre);
rvMaterias = findViewById(R.id.rv_materias);
layoutEsperando = findViewById(R.id.layoutEsperando);
layoutSesionActiva = findViewById(R.id.layoutSesionActiva);
textMatriculaDisplay = findViewById(R.id.textMatriculaDisplay);
textBeaconEstado = findViewById(R.id.textBeaconEstado);
btnActivarBeacon = findViewById(R.id.btnActivarBeacon);
layoutAsistenciaExitosa = findViewById(R.id.layoutAsistenciaExitosa);
textEstadoAsistencia = findViewById(R.id.textEstadoAsistencia);
textMetodoAsistencia = findViewById(R.id.textMetodoAsistencia);
btnScanQR = findViewById(R.id.btnScanQR);
textLogs = findViewById(R.id.textLogs);

textNombre.setText("Alumno: " + tokenManager.getNombre());
textMatriculaDisplay.setText("Matrícula: " + tokenManager.getMatricula());

setupRecyclerView();
}

private void setupRecyclerView() {
materiaAdapter = new MateriaAdapter(true); // true = para alumno (sin botón de iniciar)
materiaAdapter.setListener(new MateriaAdapter.OnMateriaClickListener() {
@Override
public void onIniciarAsistencia(Materia materia) {
// Alumnos no inician sesiones, solo los profesores
Toast.makeText(AlumnoDashboardActivity.this, "Esperando a que el profesor inicie la sesión...", Toast.LENGTH_SHORT).show();
}
});
rvMaterias.setLayoutManager(new LinearLayoutManager(this));
rvMaterias.setAdapter(materiaAdapter);
}

    private void setupListeners() {
        btnActivarBeacon.setOnClickListener(v -> toggleBeacon());
        btnScanQR.setOnClickListener(v -> iniciarEscaneoQR());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_student, menu);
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
        stopBeacon();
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

private void loadMateriasInscritas() {
String token = "Bearer " + tokenManager.getToken();
RetrofitClient.getApiService().getMateriasInscritas(token).enqueue(new Callback<List<Materia>>() {
@Override
public void onResponse(Call<List<Materia>> call, Response<List<Materia>> response) {
if (response.isSuccessful() && response.body() != null) {
materiaAdapter.setMaterias(response.body());
log("Cargadas " + response.body().size() + " materias inscritas");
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
runOnUiThread(() -> {
// Evitar sesiones duplicadas
if (sesionActualId == sesionId) {
    log("Sesión ya iniciada: " + materiaNombre);
    return;
}
log("Sesión detectada: " + materiaNombre);
sesionActualId = sesionId;
showSesionActiva();
iniciarBeacon();
});
}

            @Override
            public void onSesionCerrada(int sesionId) {
                runOnUiThread(() -> {
                    if (sesionId == sesionActualId) {
                        log("Sesión cerrada por el profesor");
                        stopBeacon();
                        if (!asistenciaRegistrada) {
                            resetToEsperando();
                        }
                    }
                });
            }

            @Override
            public void onAsistenciaRegistrada(int sesionId, int alumnoId, String estado, String metodo) {
                if (sesionId == sesionActualId && alumnoId == tokenManager.getUserId()) {
                    runOnUiThread(() -> {
                        log("Mi asistencia fue registrada: " + estado + " (" + metodo + ")");
                        showAsistenciaExitosa(estado, metodo);
                        stopBeacon();
                    });
                }
            }

            @Override
            public void onError(String error) {
                log("Socket error: " + error);
            }
        });
        socketManager.connect();
        socketManager.onConnect(() -> joinMateriasRooms());
    }

    private void joinMateriasRooms() {
        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().getMateriasInscritas(token).enqueue(new Callback<List<Materia>>() {
            @Override
            public void onResponse(Call<List<Materia>> call, Response<List<Materia>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (Materia m : response.body()) {
                        socketManager.joinRoom(m.getId());
                        log("Unido a materia: " + m.getNombre());
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Materia>> call, Throwable t) {
                log("Error cargando materias para socket: " + t.getMessage());
            }
        });
    }

    private void showSesionActiva() {
        if (asistenciaRegistrada) return;

        layoutEsperando.setVisibility(View.GONE);
        layoutSesionActiva.setVisibility(View.VISIBLE);
        layoutAsistenciaExitosa.setVisibility(View.GONE);
        textBeaconEstado.setText("Beacon: Inactivo");
        btnActivarBeacon.setText("ACTIVAR BEACON (BLE)");
        btnActivarBeacon.setEnabled(true);
    }

    private void resetToEsperando() {
        layoutEsperando.setVisibility(View.VISIBLE);
        layoutSesionActiva.setVisibility(View.GONE);
        layoutAsistenciaExitosa.setVisibility(View.GONE);
        beaconActivo = false;
    }

    private void toggleBeacon() {
        if (!beaconActivo) {
            iniciarBeacon();
        } else {
            stopBeacon();
        }
    }

    private void iniciarBeacon() {
        String matricula = tokenManager.getMatricula();
        String androidId = AndroidIdUtil.getAndroidId(this);
        String payload = matricula + "|" + androidId;

        log("Iniciando beacon con payload: " + payload);

        boolean iniciado = anuncianteBeacon.iniciarAnuncio(payload);
        if (iniciado) {
            beaconActivo = true;
            textBeaconEstado.setText("Beacon: ACTIVO - Transmitiendo");
            btnActivarBeacon.setText("DETENER BEACON");
            log("Beacon iniciado correctamente");
        } else {
            log("Error al iniciar beacon");
            Toast.makeText(this, "Error al iniciar beacon BLE", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopBeacon() {
        if (beaconActivo) {
            anuncianteBeacon.detenerAnuncio();
            beaconActivo = false;
            textBeaconEstado.setText("Beacon: Inactivo");
            btnActivarBeacon.setText("ACTIVAR BEACON (BLE)");
            log("Beacon detenido");
        }
    }

    private void showAsistenciaExitosa(String estado, String metodo) {
        asistenciaRegistrada = true;
        layoutEsperando.setVisibility(View.GONE);
        layoutSesionActiva.setVisibility(View.GONE);
        layoutAsistenciaExitosa.setVisibility(View.VISIBLE);
        textEstadoAsistencia.setText(estado);
        textMetodoAsistencia.setText("Método: " + metodo);
    }

    private void iniciarEscaneoQR() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
        integrator.setPrompt("Escanea el QR del profesor");
        integrator.setCameraId(0);
        integrator.setBeepEnabled(true);
        integrator.setBarcodeImageEnabled(false);
        qrScannerLauncher.launch(integrator.createScanIntent());
    }

    private void processQRContent(String qrContent) {
        try {
            JSONObject qrData = new JSONObject(qrContent);
            int sesionId = qrData.getInt("sesion_id");
            int materiaId = qrData.getInt("materia_id");
            String qrToken = qrData.getString("qr_token");

            log("QR escaneado - Sesión: " + sesionId + ", Materia: " + materiaId);

            String androidId = AndroidIdUtil.getAndroidId(this);
            String matricula = tokenManager.getMatricula();

            String token = "Bearer " + tokenManager.getToken();
            AsistenciaQRRequest request = new AsistenciaQRRequest(
                    matricula, qrToken, androidId, sesionId, materiaId
            );
            RetrofitClient.getApiService().registrarAsistenciaQR(token, request)
                    .enqueue(new Callback<AsistenciaResponse>() {
                        @Override
                        public void onResponse(Call<AsistenciaResponse> call, Response<AsistenciaResponse> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                AsistenciaResponse ar = response.body();
                                if (ar.isSuccess()) {
                                    log("Asistencia QR exitosa: " + ar.getEstado());
                                    showAsistenciaExitosa(ar.getEstado(), "QR");
                                } else {
                                    log("Error: " + ar.getMensaje());
                                    Toast.makeText(AlumnoDashboardActivity.this, ar.getMensaje(), Toast.LENGTH_SHORT).show();
                                }
                            }
                        }

                        @Override
                        public void onFailure(Call<AsistenciaResponse> call, Throwable t) {
                            log("Error QR: " + t.getMessage());
                        }
                    });

        } catch (Exception e) {
            log("Error parseando QR: " + e.getMessage());
            Toast.makeText(this, "QR inválido", Toast.LENGTH_SHORT).show();
        }
    }

    private void log(String message) {
        String current = textLogs.getText().toString();
        textLogs.setText(current + "\n> " + message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopBeacon();
        socketManager.disconnect();
    }
}