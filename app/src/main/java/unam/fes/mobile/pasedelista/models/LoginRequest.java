package unam.fes.mobile.pasedelista.models;

public class LoginRequest {
    private String matricula;
    private String password;
    private String android_id;

    public LoginRequest(String matricula, String password, String android_id) {
        this.matricula = matricula;
        this.password = password;
        this.android_id = android_id;
    }

    public String getMatricula() { return matricula; }
    public String getPassword() { return password; }
    public String getAndroid_id() { return android_id; }
}