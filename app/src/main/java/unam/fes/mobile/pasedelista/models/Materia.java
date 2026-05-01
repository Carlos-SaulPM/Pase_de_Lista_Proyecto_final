package unam.fes.mobile.pasedelista.models;

public class Materia {
    private int id;
    private String nombre;
    private String dias_semana;
    private String hora_inicio;
    private String hora_fin;
    private int tolerancia_minutos;
    private Profesor profesor;

    public static class Profesor {
        private int id;
        private String matricula;
        private String nombre;

        public String getNombre() { return nombre; }
        public String getMatricula() { return matricula; }
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDias_semana() { return dias_semana; }
    public String getHora_inicio() { return hora_inicio; }
    public String getHora_fin() { return hora_fin; }
    public int getTolerancia_minutos() { return tolerancia_minutos; }
    public Profesor getProfesor() { return profesor; }

    public String getHorarioCompleto() {
        return dias_semana + " " + hora_inicio + " - " + hora_fin;
    }
}
