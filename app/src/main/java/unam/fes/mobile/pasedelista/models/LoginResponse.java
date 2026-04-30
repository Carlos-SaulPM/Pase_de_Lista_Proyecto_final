package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
private String token;

@SerializedName("usuario")
private UsuarioData usuario;

public String getToken() { return token; }
public String getRol() { return usuario != null ? usuario.rol : null; }
public int getUsuario_id() { return usuario != null ? usuario.id : 0; }
public String getNombre() { return usuario != null ? usuario.nombre : null; }
public String getMensaje() { return null; }

public boolean isSuccess() { return token != null && !token.isEmpty(); }
public boolean isProfesor() { return "PROFE".equalsIgnoreCase(getRol()); }
public boolean isAlumno() { return "ALUMNO".equalsIgnoreCase(getRol()); }

private static class UsuarioData {
public int id;
public String matricula;
public String nombre;
public String rol;
@SerializedName("android_id")
public String androidId;
}
}