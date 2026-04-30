package unam.fes.mobile.pasedelista.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import unam.fes.mobile.pasedelista.R;

public class AsistenciaAdapter extends RecyclerView.Adapter<AsistenciaAdapter.AsistenciaViewHolder> {

    public static class AsistenciaItem {
        public String nombre;
        public String matricula;
        public String estado;

        public AsistenciaItem(String nombre, String matricula, String estado) {
            this.nombre = nombre;
            this.matricula = matricula;
            this.estado = estado;
        }
    }

    private List<AsistenciaItem> items = new ArrayList<>();

    public void addItem(AsistenciaItem item) {
        items.add(item);
        notifyItemInserted(items.size() - 1);
    }

    public void clear() {
        items.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AsistenciaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_asistencia, parent, false);
        return new AsistenciaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AsistenciaViewHolder holder, int position) {
        AsistenciaItem item = items.get(position);
        holder.textNombre.setText(item.nombre);
        holder.textMatricula.setText(item.matricula);
        holder.textEstado.setText(item.estado);

        if ("PRESENTE".equals(item.estado)) {
            holder.textEstado.setTextColor(0xFF4CAF50);
        } else if ("RETARDO".equals(item.estado)) {
            holder.textEstado.setTextColor(0xFFFF9800);
        } else {
            holder.textEstado.setTextColor(0xFFF44336);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AsistenciaViewHolder extends RecyclerView.ViewHolder {
        TextView textNombre;
        TextView textMatricula;
        TextView textEstado;

        AsistenciaViewHolder(View itemView) {
            super(itemView);
            textNombre = itemView.findViewById(R.id.textNombreAlumno);
            textMatricula = itemView.findViewById(R.id.textMatricula);
            textEstado = itemView.findViewById(R.id.textEstado);
        }
    }
}