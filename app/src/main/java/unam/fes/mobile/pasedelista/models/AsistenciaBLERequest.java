package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class AsistenciaBLERequest {
    @SerializedName("alumno_matricula")
    private String alumnoMatricula;

    @SerializedName("sesion_id")
    private int sesionId;

    @SerializedName("materia_id")
    private int materiaId;

    public AsistenciaBLERequest(String alumnoMatricula, int sesionId, int materiaId) {
        this.alumnoMatricula = alumnoMatricula;
        this.sesionId = sesionId;
        this.materiaId = materiaId;
    }
}