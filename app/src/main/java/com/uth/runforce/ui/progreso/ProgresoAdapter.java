package com.uth.runforce.ui.progreso;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.util.DateUtils;
import com.uth.runforce.util.FormatoUtils;
import com.uth.runforce.util.UnidadesUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProgresoAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TIPO_HEADER = 0;
    private static final int TIPO_CARRERA = 1;

    public interface OnCarreraClickListener {
        void onCarreraClick(Carrera carrera);
    }

    private static class Fila {
        final String header;
        final Carrera carrera;

        Fila(String header) {
            this.header = header;
            this.carrera = null;
        }

        Fila(Carrera carrera) {
            this.header = null;
            this.carrera = carrera;
        }
    }

    private final List<Fila> filas = new ArrayList<>();
    private final OnCarreraClickListener listener;

    public ProgresoAdapter(OnCarreraClickListener listener) {
        this.listener = listener;
    }

    public void actualizar(List<Carrera> carreras) {
        filas.clear();
        String headerActual = null;
        java.util.Date hoy = new java.util.Date();

        for (Carrera carrera : carreras) {
            java.util.Date fecha = DateUtils.parseIso(carrera.getIniciadaEn());
            String header = etiquetaDia(fecha, hoy);
            if (!header.equals(headerActual)) {
                filas.add(new Fila(header));
                headerActual = header;
            }
            filas.add(new Fila(carrera));
        }
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return filas.isEmpty();
    }

    private String etiquetaDia(java.util.Date fecha, java.util.Date hoy) {
        if (fecha == null) return "";
        if (DateUtils.diaLocal(fecha).equals(DateUtils.diaLocal(hoy))) {
            return "Hoy";
        }
        java.util.Calendar ayer = java.util.Calendar.getInstance();
        ayer.setTime(hoy);
        ayer.add(java.util.Calendar.DAY_OF_MONTH, -1);
        if (DateUtils.diaLocal(fecha).equals(DateUtils.diaLocal(ayer.getTime()))) {
            return "Ayer";
        }
        return new SimpleDateFormat("d 'de' MMMM", new Locale("es")).format(fecha);
    }

    @Override
    public int getItemViewType(int position) {
        return filas.get(position).header != null ? TIPO_HEADER : TIPO_CARRERA;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TIPO_HEADER) {
            return new HeaderViewHolder(inflater.inflate(R.layout.item_progreso_header, parent, false));
        }
        return new CarreraViewHolder(inflater.inflate(R.layout.item_progreso_carrera, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Fila fila = filas.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).texto.setText(fila.header);
        } else if (holder instanceof CarreraViewHolder) {
            CarreraViewHolder vh = (CarreraViewHolder) holder;
            Carrera carrera = fila.carrera;
            vh.textTitulo.setText(carrera.getTitulo() != null ? carrera.getTitulo() : "Carrera");

            java.util.Date fecha = DateUtils.parseIso(carrera.getIniciadaEn());
            String hora = fecha != null ? new SimpleDateFormat("h:mm a", Locale.US).format(fecha) : "";
            android.content.Context context = vh.itemView.getContext();
            vh.textDetalle.setText(
                    UnidadesUtils.formatear(context, UnidadesUtils.parseKm(carrera.getDistanciaKm()), 2) + " · "
                    + FormatoUtils.formatearDuracion(carrera.getDuracionSeg()) + " · " + hora);

            vh.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onCarreraClick(carrera);
            });
        }
    }

    @Override
    public int getItemCount() {
        return filas.size();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        final TextView texto;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            texto = (TextView) itemView;
        }
    }

    static class CarreraViewHolder extends RecyclerView.ViewHolder {
        final TextView textTitulo;
        final TextView textDetalle;

        CarreraViewHolder(@NonNull View itemView) {
            super(itemView);
            textTitulo = itemView.findViewById(R.id.textTitulo);
            textDetalle = itemView.findViewById(R.id.textDetalle);
        }
    }
}
