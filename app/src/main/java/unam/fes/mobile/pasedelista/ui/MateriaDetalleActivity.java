package unam.fes.mobile.pasedelista.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.json.JSONObject;

import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.api.RetrofitClient;
import unam.fes.mobile.pasedelista.ble.AnuncianteBeacon;
import unam.fes.mobile.pasedelista.models.AsistenciaQRRequest;
import unam.fes.mobile.pasedelista.models.AsistenciaResponse;
import unam.fes.mobile.pasedelista.socket.SocketManager;
import unam.fes.mobile.pasedelista.utils.AndroidIdUtil;
import unam.fes.mobile.pasedelista.utils.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MateriaDetalleActivity extends AppCompatActivity {

    private static final String TAG = "MateriaDetalle";

    private TokenManager tokenManager;
    private AnuncianteBeacon anuncianteBeacon;
    private SocketManager socketManager;

    private MaterialCardView cardEstado;
    private TextView textEstadoTitulo;
    private TextView textEstadoDescripcion;
    private Button btnPasarAsistencia;
    private Button btnEscanearQR;
    private TextView textMateriaNombre;
    private TextView textMateriaProfesor;
    private TextView textMateriaHorario;
    private TextView textMateriaTolerancia;

    private int materiaId;
    private int sesionActualId = -1;
    private boolean beaconActivo = false;
    private boolean asistenciaRegistrada = false;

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
                    iniciarBeacon();
                } else {
                    Toast.makeText(this, "Permisos BLE necesarios", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> qrScannerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                IntentResult scanResult = IntentIntegrator.parseActivityResult(
                        result.getResultCode(), result.getData());
                if (scanResult != null && scanResult.getContents() != null) {
                    processQRContent(scanResult.getContents());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_materia_detalle);

        tokenManager = new TokenManager(this);
        anuncianteBeacon = new AnuncianteBeacon(this);
        socketManager = new SocketManager();

        materiaId = getIntent().getIntExtra("materia_id", -1);

        initViews();
        setupSocket();
        setupListeners();
    }

    private void initViews() {
        textMateriaNombre = findViewById(R.id.textMateriaNombre);
        textMateriaProfesor = findViewById(R.id.textMateriaProfesor);
        textMateriaHorario = findViewById(R.id.textMateriaHorario);
        textMateriaTolerancia = findViewById(R.id.textMateriaTolerancia);
        cardEstado = findViewById(R.id.cardEstado);
        textEstadoTitulo = findViewById(R.id.textEstadoTitulo);
        textEstadoDescripcion = findViewById(R.id.textEstadoDescripcion);
        btnPasarAsistencia = findViewById(R.id.btnPasarAsistencia);
        btnEscanearQR = findViewById(R.id.btnEscanearQR);

        textMateriaNombre.setText(getIntent().getStringExtra("materia_nombre"));
        String profesor = getIntent().getStringExtra("materia_profesor");
        textMateriaProfesor.setText(profesor != null ? "Prof. " + profesor : "");
        textMateriaHorario.setText(getIntent().getStringExtra("materia_horario"));
        int tolerancia = getIntent().getIntExtra("materia_tolerancia", 0);
        textMateriaTolerancia.setText("Tolerancia: " + tolerancia + " min");

        setEstadoGris();
    }

    private void setupListeners() {
        btnPasarAsistencia.setOnClickListener(v -> {
            if (asistenciaRegistrada) return;
            boolean needsPermission = false;
            for (String p : PERMISSIONS) {
                if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                    needsPermission = true;
                    break;
                }
            }
            if (needsPermission) {
                permissionLauncher.launch(PERMISSIONS);
            } else {
                iniciarBeacon();
            }
        });

        btnEscanearQR.setOnClickListener(v -> {
            if (asistenciaRegistrada) return;
            IntentIntegrator integrator = new IntentIntegrator(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Escanea el QR del profesor");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(false);
            qrScannerLauncher.launch(integrator.createScanIntent());
        });
    }

    private void setEstadoGris() {
        cardEstado.setCardBackgroundColor(ContextCompat.getColor(this, R.color.border_gray));
        textEstadoTitulo.setText("Preparado");
        textEstadoDescripcion.setText("Presiona 'Pasar Asistencia' para activar BLE");
    }

    private void setEstadoAmarillo() {
        cardEstado.setCardBackgroundColor(0xFFFFC107);
        textEstadoTitulo.setText("Esperando lectura del profesor...");
        textEstadoDescripcion.setText("Beacon activo — mantén tu dispositivo cerca");
    }

    private void setEstadoVerde(String estado, String metodo) {
        cardEstado.setCardBackgroundColor(ContextCompat.getColor(this, R.color.green_500));
        textEstadoTitulo.setText(estado);
        textEstadoDescripcion.setText("Asistencia registrada vía " + metodo);
    }

    private void setEstadoRojo(String metodo) {
        cardEstado.setCardBackgroundColor(ContextCompat.getColor(this, R.color.red));
        textEstadoTitulo.setText("FALTA");
        textEstadoDescripcion.setText("No se pudo registrar asistencia");
    }

    private void iniciarBeacon() {
        String matricula = tokenManager.getMatricula();
        String androidId = AndroidIdUtil.getAndroidId(this);
        String payload = matricula + "|" + androidId;

        boolean iniciado = anuncianteBeacon.iniciarAnuncio(payload);
        if (iniciado) {
            beaconActivo = true;
            setEstadoAmarillo();
            btnPasarAsistencia.setEnabled(false);
            Log.i(TAG, "Beacon iniciado: " + payload);
        } else {
            Toast.makeText(this, "Error al iniciar beacon BLE", Toast.LENGTH_SHORT).show();
        }
    }

    private void detenerBeacon() {
        if (beaconActivo) {
            anuncianteBeacon.detenerAnuncio();
            beaconActivo = false;
            Log.i(TAG, "Beacon detenido");
        }
    }

    private void processQRContent(String qrContent) {
        try {
            JSONObject qrData = new JSONObject(qrContent);
            int sesionId = qrData.getInt("sesion_id");
            int qrMateriaId = qrData.getInt("materia_id");
            String qrToken = qrData.getString("qr_token");

            if (qrMateriaId != materiaId) {
                Toast.makeText(this, "QR no corresponde a esta materia", Toast.LENGTH_SHORT).show();
                return;
            }

            sesionActualId = sesionId;

            String androidId = AndroidIdUtil.getAndroidId(this);
            String matricula = tokenManager.getMatricula();
            String token = "Bearer " + tokenManager.getToken();

            AsistenciaQRRequest request = new AsistenciaQRRequest(matricula, qrToken, androidId, sesionId, materiaId);
            RetrofitClient.getApiService().registrarAsistenciaQR(token, request)
                    .enqueue(new Callback<AsistenciaResponse>() {
                        @Override
                        public void onResponse(Call<AsistenciaResponse> call, Response<AsistenciaResponse> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                AsistenciaResponse ar = response.body();
                                onAsistenciaConfirmada(ar.getEstado(), "QR");
                            } else {
                                // Parse error body for "Ya tiene asistencia" with estado
                                try {
                                    String errorBody = response.errorBody() != null ? response.errorBody().string() : null;
                                    if (errorBody != null) {
                                        JSONObject errorJson = new JSONObject(errorBody);
                                        String estadoPrev = errorJson.optString("estado", null);
                                        if (estadoPrev != null) {
                                            onAsistenciaConfirmada(estadoPrev, "QR");
                                            return;
                                        }
                                        String errorMsg = errorJson.optString("error", "Error del servidor");
                                        onAsistenciaFallida(errorMsg, "QR");
                                    } else {
                                        onAsistenciaFallida("Error del servidor", "QR");
                                    }
                                } catch (Exception e) {
                                    onAsistenciaFallida("Error del servidor", "QR");
                                }
                            }
                        }

                        @Override
                        public void onFailure(Call<AsistenciaResponse> call, Throwable t) {
                            onAsistenciaFallida(t.getMessage(), "QR");
                        }
                    });

        } catch (Exception e) {
            Toast.makeText(this, "QR inválido", Toast.LENGTH_SHORT).show();
        }
    }

    private void onAsistenciaConfirmada(String estado, String metodo) {
        runOnUiThread(() -> {
            if (asistenciaRegistrada) return;
            asistenciaRegistrada = true;
            detenerBeacon();
            btnPasarAsistencia.setEnabled(false);
            btnEscanearQR.setEnabled(false);

            if ("PRESENTE".equals(estado) || "RETARDO".equals(estado)) {
                setEstadoVerde(estado, metodo);
                Toast.makeText(this, "Asistencia confirmada: " + estado, Toast.LENGTH_LONG).show();
            } else {
                setEstadoRojo(metodo);
                Toast.makeText(this, "No se pudo registrar asistencia", Toast.LENGTH_LONG).show();
            }

            Intent resultIntent = new Intent();
            resultIntent.putExtra("materia_id", materiaId);
            resultIntent.putExtra("estado", estado != null ? estado : "FALTA");
            setResult(RESULT_OK, resultIntent);

            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::finish, 3500);
        });
    }

    private void onAsistenciaFallida(String mensaje, String metodo) {
        runOnUiThread(() -> {
            String msg = mensaje != null ? mensaje : "Error desconocido";
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();

            // Send result anyway so dashboard refreshes
            Intent resultIntent = new Intent();
            resultIntent.putExtra("materia_id", materiaId);
            setResult(RESULT_OK, resultIntent);
        });
    }

    private void setupSocket() {
        socketManager.setListener(new SocketManager.SocketListener() {
            @Override
            public void onSesionIniciada(int sesionId, String materiaNombre) {
                runOnUiThread(() -> sesionActualId = sesionId);
            }

            @Override
            public void onSesionCerrada(int sesionId) {
            }

            @Override
            public void onAsistenciaRegistrada(int sesionId, int alumnoId, String estado, String metodo) {
                if (sesionId == sesionActualId && alumnoId == tokenManager.getUserId() && !asistenciaRegistrada) {
                    onAsistenciaConfirmada(estado, metodo);
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Socket error: " + error);
            }
        });
        socketManager.connect();
        socketManager.onConnect(() -> {
            socketManager.joinRoom(materiaId);
            String matricula = tokenManager.getMatricula();
            if (matricula != null) {
                socketManager.joinAlumno(matricula);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        detenerBeacon();
        socketManager.disconnect();
    }
}
