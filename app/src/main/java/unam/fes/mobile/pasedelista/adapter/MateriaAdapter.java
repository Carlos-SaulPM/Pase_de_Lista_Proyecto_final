package unam.fes.mobile.pasedelista.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.models.Materia;

public class MateriaAdapter extends RecyclerView.Adapter<MateriaAdapter.MateriaViewHolder> {

private List<Materia> materias;
private OnMateriaClickListener listener;
private boolean isForStudent;
private Map<Integer, String> resumenEstados = new HashMap<>();

public interface OnMateriaClickListener {
void onIniciarAsistencia(Materia materia);
void onRegistrarAsistencia(Materia materia);
}

public MateriaAdapter() {
    this.isForStudent = false;
}

public MateriaAdapter(boolean isForStudent) {
    this.isForStudent = isForStudent;
}

public void setMaterias(List<Materia> materias) {
this.materias = materias;
notifyDataSetChanged();
}

public void setResumenEstados(Map<Integer, String> estados) {
this.resumenEstados = estados != null ? estados : new HashMap<>();
notifyDataSetChanged();
}

public void setListener(OnMateriaClickListener listener) {
this.listener = listener;
}

@NonNull
@Override
public MateriaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    int layoutRes = isForStudent ? R.layout.item_materia_alumno : R.layout.item_materia;
    View view = LayoutInflater.from(parent.getContext())
            .inflate(layoutRes, parent, false);
    return new MateriaViewHolder(view, isForStudent);
}

@Override
public void onBindViewHolder(@NonNull MateriaViewHolder holder, int position) {
    Materia materia = materias.get(position);
    holder.textNombre.setText(materia.getNombre());
    holder.textHorario.setText(materia.getHorarioCompleto());

    if (isForStudent) {
        // Profesor name
        if (materia.getProfesor() != null && materia.getProfesor().getNombre() != null) {
            holder.textProfesor.setText(materia.getProfesor().getNombre());
        }
        // Tolerance
        holder.tvTolerance.setText(materia.getTolerancia_minutos() + " min");

        // Estado circle
        String estado = resumenEstados.get(materia.getId());
        if (holder.viewEstadoAsistencia != null) {
            int color;
            if (estado == null) {
                color = ContextCompat.getColor(holder.itemView.getContext(), R.color.border_gray);
            } else if ("PRESENTE".equals(estado) || "RETARDO".equals(estado)) {
                color = ContextCompat.getColor(holder.itemView.getContext(), R.color.green_500);
            } else {
                color = ContextCompat.getColor(holder.itemView.getContext(), R.color.red);
            }
            holder.viewEstadoAsistencia.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
            holder.viewEstadoAsistencia.setVisibility(View.VISIBLE);
        }

        // Button state
        boolean yaRegistrada = estado != null;
        holder.btnRegistrarAsistencia.setEnabled(!yaRegistrada);
        holder.btnRegistrarAsistencia.setText(yaRegistrada ? "Registrada" : "Registrar Asistencia");
        holder.btnRegistrarAsistencia.setOnClickListener(v -> {
            if (listener != null && !yaRegistrada) {
                listener.onRegistrarAsistencia(materia);
            }
        });
    }

    // Profesor button
    if (holder.btnIniciar != null) {
        holder.btnIniciar.setOnClickListener(v -> {
            if (listener != null) {
                listener.onIniciarAsistencia(materia);
            }
        });
    }
}

    @Override
    public int getItemCount() {
        return materias != null ? materias.size() : 0;
    }

static class MateriaViewHolder extends RecyclerView.ViewHolder {
TextView textNombre;
TextView textHorario;
Button btnIniciar;
// Alumno views
Button btnRegistrarAsistencia;
View viewEstadoAsistencia;
TextView textProfesor;
TextView tvTolerance;

MateriaViewHolder(View itemView, boolean isForStudent) {
super(itemView);
textNombre = itemView.findViewById(R.id.textNombreMateria);
textHorario = itemView.findViewById(R.id.textHorario);
if (!isForStudent) {
    btnIniciar = itemView.findViewById(R.id.btnIniciarAsistencia);
} else {
    btnRegistrarAsistencia = itemView.findViewById(R.id.btnRegistrarAsistencia);
    viewEstadoAsistencia = itemView.findViewById(R.id.viewEstadoAsistencia);
    textProfesor = itemView.findViewById(R.id.textProfesor);
    tvTolerance = itemView.findViewById(R.id.tv_tolerance);
}
}
}
}
