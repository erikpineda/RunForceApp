package com.uth.runforce.ui.ranking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.model.RankingEntrada;
import com.uth.runforce.util.UnidadesUtils;

import java.util.ArrayList;
import java.util.List;

public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.ViewHolder> {

    private final List<RankingEntrada> entradas = new ArrayList<>();
    private int miUsuarioId = -1;

    public void actualizar(List<RankingEntrada> nuevas, int miUsuarioId) {
        this.miUsuarioId = miUsuarioId;
        entradas.clear();
        entradas.addAll(nuevas);
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return entradas.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ranking, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RankingEntrada entrada = entradas.get(position);
        int posicion = position + 1;
        boolean esUsuarioActual = entrada.getUsuarioId() == miUsuarioId;

        holder.textPosicion.setText(String.valueOf(posicion));
        holder.textIniciales.setText(entrada.iniciales());
        holder.textNombre.setText(entrada.getNombreCompleto() + (esUsuarioActual ? " (tú)" : ""));
        holder.textKm.setText(UnidadesUtils.formatear(
                holder.itemView.getContext(), UnidadesUtils.parseKm(entrada.getKmTotales()), 0));

        int colorTexto = ContextCompat.getColor(holder.itemView.getContext(), R.color.rf_bg);
        int colorDim = ContextCompat.getColor(holder.itemView.getContext(), R.color.rf_dim);

        switch (posicion) {
            case 1:
                holder.container.setBackgroundResource(R.drawable.bg_card_border_gold);
                holder.textPosicion.setBackgroundResource(R.drawable.bg_circle_gold);
                holder.textPosicion.setTextColor(colorTexto);
                break;
            case 2:
                holder.container.setBackgroundResource(R.drawable.bg_card_border_silver);
                holder.textPosicion.setBackgroundResource(R.drawable.bg_circle_silver);
                holder.textPosicion.setTextColor(colorTexto);
                break;
            case 3:
                holder.container.setBackgroundResource(R.drawable.bg_card_border_bronze);
                holder.textPosicion.setBackgroundResource(R.drawable.bg_circle_bronze);
                holder.textPosicion.setTextColor(colorTexto);
                break;
            default:
                holder.container.setBackgroundResource(R.drawable.bg_card_flat);
                holder.textPosicion.setBackgroundResource(R.drawable.bg_icon_circle_surface2);
                holder.textPosicion.setTextColor(colorDim);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return entradas.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View container;
        final TextView textPosicion;
        final TextView textIniciales;
        final TextView textNombre;
        final TextView textKm;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            container = itemView;
            textPosicion = itemView.findViewById(R.id.textPosicion);
            textIniciales = itemView.findViewById(R.id.textIniciales);
            textNombre = itemView.findViewById(R.id.textNombre);
            textKm = itemView.findViewById(R.id.textKm);
        }
    }
}
