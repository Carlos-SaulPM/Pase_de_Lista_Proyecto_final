package unam.fes.mobile.pasedelista.socket;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

public class SocketManager {

    private static final String TAG = "SocketManager";
    private static String BASE_URL = "http://192.168.100.12:3000";

    private Socket socket;
    private SocketListener listener;
    private Runnable onConnectCallback;

    public interface SocketListener {
        void onSesionIniciada(int sesionId, String materiaNombre);
        void onSesionCerrada(int sesionId);
        void onAsistenciaRegistrada(int sesionId, int alumnoId, String estado, String metodo);
        void onError(String error);
    }

    public void setListener(SocketListener listener) {
        this.listener = listener;
    }

    public void onConnect(Runnable callback) {
        this.onConnectCallback = callback;
    }

    public void connect() {
        try {
            socket = IO.socket(BASE_URL);
            setupListeners();
            socket.connect();
            Log.i(TAG, "Conectando al servidor Socket.IO: " + BASE_URL);
        } catch (Exception e) {
            Log.e(TAG, "Error al conectar Socket.IO", e);
            if (listener != null) {
                listener.onError("Error de conexión: " + e.getMessage());
            }
        }
    }

    public void disconnect() {
        if (socket != null) {
            socket.disconnect();
            socket.off();
            socket = null;
        }
    }

    public void joinRoom(int materiaId) {
        if (socket != null) {
            socket.emit("join_materia", materiaId);
            Log.i(TAG, "Unido a la sala de materia: " + materiaId);
        }
    }

    public void joinAlumno(String matricula) {
        if (socket != null) {
            socket.emit("join_alumno", matricula);
            Log.i(TAG, "Unido a la sala de alumno: " + matricula);
        }
    }

    public void leaveRoom(int materiaId) {
        if (socket != null) {
            socket.emit("leave_materia", materiaId);
        }
    }

    private void setupListeners() {
        socket.on(Socket.EVENT_CONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                Log.i(TAG, "Socket conectado");
                if (onConnectCallback != null) {
                    onConnectCallback.run();
                }
            }
        });

        socket.on(Socket.EVENT_DISCONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                Log.i(TAG, "Socket desconectado");
            }
        });

        socket.on("sesion_iniciada", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                try {
                    JSONObject data = (JSONObject) args[0];
                    int sesionId = data.getInt("sesion_id");
                    String materiaNombre = data.optString("materia_nombre", "Materia");
                    Log.i(TAG, "Sesión iniciada: " + sesionId + " - " + materiaNombre);
                    if (listener != null) {
                        listener.onSesionIniciada(sesionId, materiaNombre);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando sesion_iniciada", e);
                }
            }
        });

        socket.on("sesion_cerrada", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                try {
                    JSONObject data = (JSONObject) args[0];
                    int sesionId = data.getInt("sesion_id");
                    Log.i(TAG, "Sesión cerrada: " + sesionId);
                    if (listener != null) {
                        listener.onSesionCerrada(sesionId);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando sesion_cerrada", e);
                }
            }
        });

        socket.on("asistencia_registrada", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                try {
                    JSONObject data = (JSONObject) args[0];
                    int sesionId = data.getInt("sesion_id");
                    int alumnoId = data.optInt("alumno_id", 0);
                    String estado = data.getString("estado");
                    String metodo = data.optString("metodo", "BLE");
                    Log.i(TAG, "Asistencia registrada - Alumno: " + alumnoId + ", Estado: " + estado);
                    if (listener != null) {
                        listener.onAsistenciaRegistrada(sesionId, alumnoId, estado, metodo);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando asistencia_registrada", e);
                }
            }
        });

        socket.on("connect_error", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                Log.e(TAG, "Socket error: " + args[0]);
                if (listener != null) {
                    listener.onError("Error de conexión");
                }
            }
        });
    }

    public static void setBaseUrl(String url) {
        BASE_URL = url;
    }
}