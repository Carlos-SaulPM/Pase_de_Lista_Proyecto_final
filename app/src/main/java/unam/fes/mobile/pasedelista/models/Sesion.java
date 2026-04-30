package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class Sesion {
    @SerializedName("sesion_id")
    private int id;
    private int materia_id;
    private String estado;
    private String hora_apertura;
    private String current_qr_token;
    private String materia_nombre;

    public int getId() { return id; }
    public int getMateria_id() { return materia_id; }
    public String getEstado() { return estado; }
    public String getHora_apertura() { return hora_apertura; }
    public String getCurrent_qr_token() { return current_qr_token; }
    public String getMateria_nombre() { return materia_nombre; }

    public boolean isAbierta() { return "OPEN".equalsIgnoreCase(estado); }
}
