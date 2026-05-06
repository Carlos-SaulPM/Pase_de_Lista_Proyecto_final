package unam.fes.mobile.pasedelista.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.adapter.MateriaAdapter;
import unam.fes.mobile.pasedelista.api.RetrofitClient;
import unam.fes.mobile.pasedelista.models.Materia;
import unam.fes.mobile.pasedelista.models.ResumenAsistencia;
import unam.fes.mobile.pasedelista.socket.SocketManager;
import unam.fes.mobile.pasedelista.utils.TokenManager;

public class AlumnoDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AlumnoDashboard";

    private TextView textNombre;
    private RecyclerView rvMaterias;
    private TextView textLogs;

    private TokenManager tokenManager;
    private SocketManager socketManager;
    private MateriaAdapter materiaAdapter;

    private final Map<Integer, String> resumenEstados = new HashMap<>();

    private final ActivityResultLauncher<Intent> materiaDetalleLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    int materiaId = result.getData().getIntExtra("materia_id", -1);
                    String estado = result.getData().getStringExtra("estado");
                    if (materiaId != -1 && estado != null) {
                        resumenEstados.put(materiaId, estado);
                        materiaAdapter.setResumenEstados(resumenEstados);
                    }
                }
                loadResumenAsistencias();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alumno_dashboard);

        tokenManager = new TokenManager(this);
        socketManager = new SocketManager();

        initViews();
        setupSocket();
        loadMateriasInscritas();
    }

    private void initViews() {
        textNombre = findViewById(R.id.textNombre);
        rvMaterias = findViewById(R.id.rv_materias);
        textLogs = findViewById(R.id.textLogs);

        textNombre.setText("Alumno: " + tokenManager.getNombre());

        setupRecyclerView();
    }

    private void setupRecyclerView() {
        materiaAdapter = new MateriaAdapter(true);
        materiaAdapter.setListener(new MateriaAdapter.OnMateriaClickListener() {
            @Override
            public void onIniciarAsistencia(Materia materia) {
                Toast.makeText(AlumnoDashboardActivity.this, "Esperando a que el profesor inicie la sesi\u00f3n...", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onRegistrarAsistencia(Materia materia) {
                log("Navegando a detalle de: " + materia.getNombre());
                Intent intent = new Intent(AlumnoDashboardActivity.this, MateriaDetalleActivity.class);
                intent.putExtra("materia_id", materia.getId());
                intent.putExtra("materia_nombre", materia.getNombre());
                intent.putExtra("materia_horario", materia.getHorarioCompleto());
                intent.putExtra("materia_tolerancia", materia.getTolerancia_minutos());
                if (materia.getProfesor() != null) {
                    intent.putExtra("materia_profesor", materia.getProfesor().getNombre());
                }
                materiaDetalleLauncher.launch(intent);
            }
        });
        rvMaterias.setLayoutManager(new LinearLayoutManager(this));
        rvMaterias.setAdapter(materiaAdapter);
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
        socketManager.disconnect();
        tokenManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void loadMateriasInscritas() {
        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().getMateriasInscritas(token).enqueue(new Callback<List<Materia>>() {
            @Override
            public void onResponse(Call<List<Materia>> call, Response<List<Materia>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String today = getTodaySpanishName();
                    List<Materia> filtered = new ArrayList<>();
                    for (Materia m : response.body()) {
                        if (m.getDias_semana() != null && m.getDias_semana().toUpperCase().contains(today)) {
                            filtered.add(m);
                        }
                    }
                    materiaAdapter.setMaterias(filtered);
                    log("Cargadas " + filtered.size() + "/" + response.body().size() + " materias (hoy: " + today + ")");
                    loadResumenAsistencias();
                } else {
                    log("Error al cargar materias: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Materia>> call, Throwable t) {
                log("Error de conexi\u00f3n: " + t.getMessage());
            }
        });
    }

    private String getTodaySpanishName() {
        String[] dias = {"DOMINGO", "LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO"};
        int dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        return dias[dayOfWeek - 1];
    }

    private void loadResumenAsistencias() {
        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().getResumenAsistencias(token).enqueue(new Callback<List<ResumenAsistencia>>() {
            @Override
            public void onResponse(Call<List<ResumenAsistencia>> call, Response<List<ResumenAsistencia>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    resumenEstados.clear();
                    for (ResumenAsistencia r : response.body()) {
                        String ultimo = r.getUltimoEstado();
                        if (ultimo != null) {
                            resumenEstados.put(r.getMateriaId(), ultimo);
                        }
                    }
                    materiaAdapter.setResumenEstados(resumenEstados);
                    log("Resumen asistencias actualizado: " + resumenEstados.size() + " materias con registro");
                } else {
                    log("No hay resumen de asistencias a\u00fan");
                }
            }

            @Override
            public void onFailure(Call<List<ResumenAsistencia>> call, Throwable t) {
                log("Error cargando resumen: " + t.getMessage());
            }
        });
    }

    private void setupSocket() {
        socketManager.setListener(new SocketManager.SocketListener() {
            @Override
            public void onSesionIniciada(int sesionId, String materiaNombre) {
                runOnUiThread(() -> {
                    log("Sesi\u00f3n iniciada detectada: " + materiaNombre);
                    Toast.makeText(AlumnoDashboardActivity.this, "Sesi\u00f3n iniciada: " + materiaNombre, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onSesionCerrada(int sesionId) {
                // No-op, handled by MateriaDetalleActivity
            }

        @Override
        public void onAsistenciaRegistrada(int sesionId, int alumnoId, String estado, String metodo) {
            if (alumnoId == tokenManager.getUserId()) {
                runOnUiThread(() -> {
                    log("Asistencia registrada: " + estado + " (" + metodo + ")");
                    Toast.makeText(AlumnoDashboardActivity.this, "Asistencia confirmada: " + estado, Toast.LENGTH_LONG).show();
                    loadResumenAsistencias();
                });
            }
        }

            @Override
            public void onError(String error) {
                log("Socket error: " + error);
            }
        });
        socketManager.connect();
        socketManager.onConnect(() -> {
            joinMateriasRooms();
            String matricula = tokenManager.getMatricula();
            if (matricula != null) {
                socketManager.joinAlumno(matricula);
            }
        });
    }

    private void joinMateriasRooms() {
        String token = "Bearer " + tokenManager.getToken();
        RetrofitClient.getApiService().getMateriasInscritas(token).enqueue(new Callback<List<Materia>>() {
            @Override
            public void onResponse(Call<List<Materia>> call, Response<List<Materia>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (Materia m : response.body()) {
                        socketManager.joinRoom(m.getId());
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Materia>> call, Throwable t) {
                log("Error cargando materias para socket: " + t.getMessage());
            }
        });
    }

    private void log(String message) {
        String current = textLogs.getText().toString();
        textLogs.setText(current + "\n> " + message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        socketManager.disconnect();
    }
}
