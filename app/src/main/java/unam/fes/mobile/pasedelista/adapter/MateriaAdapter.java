package unam.fes.mobile.pasedelista.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import unam.fes.mobile.pasedelista.R;
import unam.fes.mobile.pasedelista.models.Materia;

public class MateriaAdapter extends RecyclerView.Adapter<MateriaAdapter.MateriaViewHolder> {

private List<Materia> materias;
private OnMateriaClickListener listener;
private boolean isForStudent;

public interface OnMateriaClickListener {
void onIniciarAsistencia(Materia materia);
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
    
    // Si es para alumno, no mostrar botón de iniciar sesión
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

MateriaViewHolder(View itemView, boolean isForStudent) {
super(itemView);
textNombre = itemView.findViewById(R.id.textNombreMateria);
textHorario = itemView.findViewById(R.id.textHorario);
// Solo buscar el botón si no es para alumno
if (!isForStudent) {
    btnIniciar = itemView.findViewById(R.id.btnIniciarAsistencia);
}
}
}
}