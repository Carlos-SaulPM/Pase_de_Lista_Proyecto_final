package unam.fes.mobile.pasedelista.models;

import com.google.gson.annotations.SerializedName;

public class ResumenAsistencia {
    @SerializedName("materia_id")
    private int materiaId;

    @SerializedName("materia_nombre")
    private String materiaNombre;

    @SerializedName("materia_clave")
    private String materiaClave;

    private int PRESENTE;
    private int RETARDO;
    private int FALTA;
    private int total;
    private String ultimo_estado;

    public int getMateriaId() { return materiaId; }
    public String getMateriaNombre() { return materiaNombre; }
    public String getMateriaClave() { return materiaClave; }
    public int getPRESENTE() { return PRESENTE; }
    public int getRETARDO() { return RETARDO; }
    public int getFALTA() { return FALTA; }
    public int getTotal() { return total; }
    public String getUltimoEstado() { return ultimo_estado; }
}
