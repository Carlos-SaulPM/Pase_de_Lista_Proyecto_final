package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class AsistenciaQRRequest {
    @SerializedName("alumno_matricula")
    private String alumnoMatricula;

    @SerializedName("qr_token")
    private String qrToken;

    @SerializedName("android_id")
    private String androidId;

    @SerializedName("sesion_id")
    private int sesionId;

    @SerializedName("materia_id")
    private int materiaId;

    public AsistenciaQRRequest(String alumnoMatricula, String qrToken, String androidId, int sesionId, int materiaId) {
        this.alumnoMatricula = alumnoMatricula;
        this.qrToken = qrToken;
        this.androidId = androidId;
        this.sesionId = sesionId;
        this.materiaId = materiaId;
    }
}