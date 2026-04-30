package unam.fes.mobile.pasedelista.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenManager {

    private static final String PREF_NAME = "PaseDeListaPrefs";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_ROL = "rol";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_MATRICULA = "matricula";
    private static final String KEY_NOMBRE = "nombre";

    private final SharedPreferences prefs;

    public TokenManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public void saveUser(int userId, String rol, String matricula, String nombre) {
        prefs.edit()
                .putInt(KEY_USER_ID, userId)
                .putString(KEY_ROL, rol)
                .putString(KEY_MATRICULA, matricula)
                .putString(KEY_NOMBRE, nombre)
                .apply();
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getRol() {
        return prefs.getString(KEY_ROL, null);
    }

    public String getMatricula() {
        return prefs.getString(KEY_MATRICULA, null);
    }

    public String getNombre() {
        return prefs.getString(KEY_NOMBRE, null);
    }

    public boolean isProfesor() {
        return "PROFE".equalsIgnoreCase(getRol());
    }

    public boolean isAlumno() {
        return "ALUMNO".equalsIgnoreCase(getRol());
    }

public boolean isLoggedIn() {
String token = getToken();
String rol = getRol();
return token != null && !token.isEmpty() && rol != null && !rol.isEmpty();
}

    public void clear() {
        prefs.edit().clear().apply();
    }
}