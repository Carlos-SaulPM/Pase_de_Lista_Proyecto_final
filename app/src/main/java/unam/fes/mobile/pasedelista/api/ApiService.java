package unam.fes.mobile.pasedelista.api;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import unam.fes.mobile.pasedelista.models.AsistenciaResponse;
import unam.fes.mobile.pasedelista.models.LoginRequest;
import unam.fes.mobile.pasedelista.models.LoginResponse;
import unam.fes.mobile.pasedelista.models.Materia;
import unam.fes.mobile.pasedelista.models.Sesion;
import unam.fes.mobile.pasedelista.models.AsistenciaBLERequest;
import unam.fes.mobile.pasedelista.models.AsistenciaQRRequest;
import unam.fes.mobile.pasedelista.models.SesionRequest;
import unam.fes.mobile.pasedelista.models.ResumenAsistencia;

public interface ApiService {

    @POST("api/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("api/materias/hoy")
    Call<List<Materia>> getMateriasHoy(@Header("Authorization") String token);

    @GET("api/materias/inscritas")
    Call<List<Materia>> getMateriasInscritas(@Header("Authorization") String token);

    @POST("api/sesiones/")
    Call<Sesion> crearSesion(
            @Header("Authorization") String token,
            @Body SesionRequest request
    );

@POST("api/sesiones/{id}/cerrar")
Call<ResponseBody> cerrarSesion(
@Header("Authorization") String token,
@Path("id") int sesionId
);

@POST("api/sesiones/materia/{materia_id}/cerrar")
Call<ResponseBody> cerrarSesionByMateria(
@Header("Authorization") String token,
@Path("materia_id") int materiaId
);

@PUT("api/sesiones/{id}/qr-sync")
    Call<Sesion> sincronizarQRToken(
            @Header("Authorization") String token,
            @Path("id") int sesionId
    );

    @POST("api/asistencia/registrar-ble")
    Call<AsistenciaResponse> registrarAsistenciaBLE(
            @Header("Authorization") String token,
            @Body AsistenciaBLERequest request
    );

@POST("api/asistencia/registrar-qr")
Call<AsistenciaResponse> registrarAsistenciaQR(
@Header("Authorization") String token,
@Body AsistenciaQRRequest request
);

@GET("api/asistencias/resumen")
Call<List<ResumenAsistencia>> getResumenAsistencias(@Header("Authorization") String token);

@GET("api/asistencias/{materia_id}")
Call<List<AsistenciaResponse>> getAsistenciasByMateria(
@Header("Authorization") String token,
@Path("materia_id") int materiaId
);
}