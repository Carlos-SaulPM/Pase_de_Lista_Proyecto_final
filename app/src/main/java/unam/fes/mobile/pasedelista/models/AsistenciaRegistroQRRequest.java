package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class AsistenciaRegistroQRRequest {
    @SerializedName("sesion_id")
    private int sesionId;

    @SerializedName("alumno_id")
    private int alumnoId;

    @SerializedName("android_id")
    private String androidId;

    @SerializedName("qr_token")
    private String qrToken;

    public AsistenciaRegistroQRRequest(int sesionId, int alumnoId, String androidId, String qrToken) {
        this.sesionId = sesionId;
        this.alumnoId = alumnoId;
        this.androidId = androidId;
        this.qrToken = qrToken;
    }
}