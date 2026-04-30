package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class AsistenciaResponse {
    private int id;
    private String mensaje;
    private String estado;
    private String metodo;
    private String timestamp;

    public int getId() { return id; }
    public String getMensaje() { return mensaje; }
    public String getEstado() { return estado; }
    public String getMetodo() { return metodo; }
    public String getTimestamp() { return timestamp; }

    public boolean isSuccess() { return id > 0 || estado != null; }
}
