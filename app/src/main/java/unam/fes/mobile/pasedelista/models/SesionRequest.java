package unam.fes.mobile.pasedelista.models;

public class SesionRequest {
    private int materia_id;

    public SesionRequest(int materiaId) {
        this.materia_id = materiaId;
    }

    public int getMateria_id() { return materia_id; }
}
