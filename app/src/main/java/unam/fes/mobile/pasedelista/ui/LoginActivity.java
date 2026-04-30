package unam.fes.mobile.pasedelista.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.api.RetrofitClient;
import unam.fes.mobile.pasedelista.models.LoginRequest;
import unam.fes.mobile.pasedelista.models.LoginResponse;
import unam.fes.mobile.pasedelista.utils.AndroidIdUtil;
import unam.fes.mobile.pasedelista.utils.TokenManager;

public class LoginActivity extends AppCompatActivity {

private static final String TAG = "LoginActivity";
private TextInputEditText etUsuario;
private TextInputEditText etPassword;
private MaterialButton btnLogin;
private ProgressBar progressBar;

private TokenManager tokenManager;

@Override
protected void onCreate(Bundle savedInstanceState) {
super.onCreate(savedInstanceState);
setContentView(R.layout.activity_login);

android.util.Log.d(TAG, "onCreate: setContentView called");

tokenManager = new TokenManager(this);

if (tokenManager.isLoggedIn()) {
android.util.Log.d(TAG, "User already logged in");
navigateToDashboard();
return;
}

initViews();
setupListeners();
}

private void initViews() {
etUsuario = findViewById(R.id.et_usuario);
etPassword = findViewById(R.id.et_password);
btnLogin = findViewById(R.id.btn_login);
progressBar = findViewById(R.id.progress_bar);

android.util.Log.d(TAG, "initViews: btnLogin is null? " + (btnLogin == null));
}

private void setupListeners() {
if (btnLogin != null) {
btnLogin.setOnClickListener(v -> {
android.util.Log.d(TAG, "Login button clicked");
attemptLogin();
});
android.util.Log.d(TAG, "setupListeners: click listener set");
} else {
android.util.Log.e(TAG, "setupListeners: btnLogin is null!");
}
}

private void attemptLogin() {
String usuario = etUsuario.getText().toString().trim();
String password = etPassword.getText().toString();

if (usuario.isEmpty() || password.isEmpty()) {
Toast.makeText(this, "Ingrese usuario y contraseña", Toast.LENGTH_SHORT).show();
return;
}

showLoading(true);

String androidId = AndroidIdUtil.getAndroidId(this);
LoginRequest request = new LoginRequest(usuario, password, androidId);

RetrofitClient.getApiService().login(request).enqueue(new Callback<LoginResponse>() {
@Override
public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
showLoading(false);

if (response.isSuccessful() && response.body() != null) {
LoginResponse loginResponse = response.body();

if (loginResponse.isSuccess()) {
String token = loginResponse.getToken();
int userId = loginResponse.getUsuario_id();
String rol = loginResponse.getRol();
String nombre = loginResponse.getNombre();

tokenManager.saveToken(token);
tokenManager.saveUser(userId, rol, usuario, nombre);

navigateToDashboard();
} else {
Toast.makeText(LoginActivity.this, "Error: " + loginResponse.getMensaje(), Toast.LENGTH_SHORT).show();
}
} else {
    String errorMsg = "Error de servidor: " + response.code();
    try {
        if (response.errorBody() != null) {
            String errorBodyStr = response.errorBody().string();
            org.json.JSONObject json = new org.json.JSONObject(errorBodyStr);
            if (json.has("error")) {
                errorMsg = json.getString("error");
            }
        }
    } catch (Exception ignored) {}
    Toast.makeText(LoginActivity.this, errorMsg, Toast.LENGTH_SHORT).show();
}
}

@Override
public void onFailure(Call<LoginResponse> call, Throwable t) {
showLoading(false);
Toast.makeText(LoginActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
}
});
}

private void navigateToDashboard() {
String rol = tokenManager.getRol();

Intent intent;
if (tokenManager.isProfesor()) {
intent = new Intent(this, ProfesorDashboardActivity.class);
android.util.Log.d(TAG, "Navegando a ProfesorDashboard");
} else if (tokenManager.isAlumno()) {
intent = new Intent(this, AlumnoDashboardActivity.class);
android.util.Log.d(TAG, "Navegando a AlumnoDashboard");
} else {
Toast.makeText(this, "Rol no reconocido: '" + rol + "'", Toast.LENGTH_SHORT).show();
android.util.Log.d(TAG, "Rol no reconocido: '" + rol + "'");
return;
}
startActivity(intent);
finish();
}

private void showLoading(boolean show) {
progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
btnLogin.setEnabled(!show);
}
}