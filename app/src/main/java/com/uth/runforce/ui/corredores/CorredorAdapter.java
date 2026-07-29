package com.uth.runforce.ui.corredores;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.model.Corredor;
import com.uth.runforce.model.Pais;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CorredorAdapter extends RecyclerView.Adapter<CorredorAdapter.ViewHolder> {

    public interface OnAgregarListener {
        void onAgregar(Corredor corredor, int posicion);
    }

    private final List<Corredor> corredores = new ArrayList<>();
    private final Set<Integer> amigoIds = new HashSet<>();
    private final OnAgregarListener listener;

    public CorredorAdapter(OnAgregarListener listener) {
        this.listener = listener;
    }

    public void setAmigoIds(Set<Integer> ids) {
        amigoIds.clear();
        amigoIds.addAll(ids);
        notifyDataSetChanged();
    }

    public void reemplazar(List<Corredor> nuevos) {
        corredores.clear();
        corredores.addAll(nuevos);
        notifyDataSetChanged();
    }

    public void agregarPagina(List<Corredor> nuevos) {
        int inicio = corredores.size();
        corredores.addAll(nuevos);
        notifyItemRangeInserted(inicio, nuevos.size());
    }

    public void marcarComoAmigo(int posicion) {
        if (posicion < 0 || posicion >= corredores.size()) return;
        amigoIds.add(corredores.get(posicion).getId());
        notifyItemChanged(posicion);
    }

    public boolean isEmpty() {
        return corredores.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_corredor, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Corredor corredor = corredores.get(position);
        holder.textIniciales.setText(corredor.iniciales());
        holder.textNombre.setText(corredor.getNombreCompleto());
        Pais pais = PaisesCache.buscarPorCodigo(corredor.getPais());
        holder.textPais.setText(pais != null ? pais.getNombre() : corredor.getPais());

        boolean esAmigo = amigoIds.contains(corredor.getId());
        holder.chipAgregar.setText(esAmigo ? "Amigos" : "Agregar");
        holder.chipAgregar.setBackgroundResource(esAmigo ? R.drawable.bg_chip_grey : R.drawable.bg_chip);
        holder.chipAgregar.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                esAmigo ? R.color.rf_dim : R.color.rf_accent));
        holder.chipAgregar.setEnabled(!esAmigo);
        holder.chipAgregar.setOnClickListener(v -> {
            if (!esAmigo && listener != null) {
                listener.onAgregar(corredor, holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return corredores.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textIniciales;
        final TextView textNombre;
        final TextView textPais;
        final TextView chipAgregar;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textIniciales = itemView.findViewById(R.id.textIniciales);
            textNombre = itemView.findViewById(R.id.textNombre);
            textPais = itemView.findViewById(R.id.textPais);
            chipAgregar = itemView.findViewById(R.id.chipAgregar);
        }
    }
}
