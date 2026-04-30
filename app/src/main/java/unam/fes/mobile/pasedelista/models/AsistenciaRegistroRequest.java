package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class AsistenciaRegistroRequest {
    @SerializedName("sesion_id")
    private int sesionId;

    @SerializedName("alumno_id")
    private int alumnoId;

    public AsistenciaRegistroRequest(int sesionId, int alumnoId) {
        this.sesionId = sesionId;
        this.alumnoId = alumnoId;
    }

    public int getSesion_id() { return sesionId; }
    public int getAlumno_id() { return alumnoId; }
}