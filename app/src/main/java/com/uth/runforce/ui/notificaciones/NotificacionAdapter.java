package com.uth.runforce.ui.notificaciones;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.model.Notificacion;
import com.uth.runforce.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class NotificacionAdapter extends RecyclerView.Adapter<NotificacionAdapter.ViewHolder> {

    public interface OnNotificacionClickListener {
        void onClick(Notificacion notificacion, int posicion);
    }

    private final List<Notificacion> notificaciones = new ArrayList<>();
    private final OnNotificacionClickListener listener;

    public NotificacionAdapter(OnNotificacionClickListener listener) {
        this.listener = listener;
    }

    public void reemplazar(List<Notificacion> nuevas) {
        notificaciones.clear();
        notificaciones.addAll(nuevas);
        notifyDataSetChanged();
    }

    public void agregarPagina(List<Notificacion> nuevas) {
        int inicio = notificaciones.size();
        notificaciones.addAll(nuevas);
        notifyItemRangeInserted(inicio, nuevas.size());
    }

    public void marcarLeida(int posicion) {
        if (posicion < 0 || posicion >= notificaciones.size()) return;
        notificaciones.get(posicion).setLeido(true);
        notifyItemChanged(posicion);
    }

    public boolean isEmpty() {
        return notificaciones.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notificacion, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Notificacion notificacion = notificaciones.get(position);
        holder.textMensaje.setText(titulo(notificacion.getTipo()));
        holder.textSubtitulo.setText(notificacion.getMensaje());
        holder.textTiempo.setText(DateUtils.tiempoRelativo(DateUtils.parseIso(notificacion.getCreadoEn())));

        int colorFondo;
        int colorIcono;
        int icono;
        switch (notificacion.getTipo() != null ? notificacion.getTipo() : "") {
            case Notificacion.TIPO_LOGRO:
                icono = R.drawable.ic_bolt;
                colorFondo = R.drawable.bg_icon_circle_accent_dim;
                colorIcono = R.color.rf_accent;
                break;
            case Notificacion.TIPO_RANKING:
                icono = R.drawable.ic_nav_ranking;
                colorFondo = R.drawable.bg_icon_btn;
                colorIcono = R.color.rf_text;
                break;
            case Notificacion.TIPO_AMISTAD:
                icono = R.drawable.ic_people;
                colorFondo = R.drawable.bg_icon_btn;
                colorIcono = R.color.rf_text;
                break;
            case Notificacion.TIPO_INACTIVIDAD:
            default:
                icono = R.drawable.ic_clock;
                colorFondo = R.drawable.bg_icon_btn;
                colorIcono = R.color.rf_text;
                break;
        }
        holder.iconoTipo.setBackgroundResource(colorFondo);
        holder.iconoTipo.setImageResource(icono);
        holder.iconoTipo.setImageTintList(
                android.content.res.ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.getContext(), colorIcono)));

        holder.container.setAlpha(notificacion.isLeido() ? 0.6f : 1f);
        holder.container.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(notificacion, holder.getBindingAdapterPosition());
            }
        });
    }

    private String titulo(String tipo) {
        if (tipo == null) return "Notificación";
        switch (tipo) {
            case Notificacion.TIPO_LOGRO:
                return "Nuevo logro desbloqueado";
            case Notificacion.TIPO_RANKING:
                return "Cambio en el ranking";
            case Notificacion.TIPO_AMISTAD:
                return "Nueva amistad";
            case Notificacion.TIPO_INACTIVIDAD:
                return "Retoma tu racha";
            default:
                return "Notificación";
        }
    }

    @Override
    public int getItemCount() {
        return notificaciones.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View container;
        final ImageView iconoTipo;
        final TextView textMensaje;
        final TextView textSubtitulo;
        final TextView textTiempo;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            container = itemView.findViewById(R.id.container);
            iconoTipo = itemView.findViewById(R.id.iconoTipo);
            textMensaje = itemView.findViewById(R.id.textMensaje);
            textSubtitulo = itemView.findViewById(R.id.textSubtitulo);
            textTiempo = itemView.findViewById(R.id.textTiempo);
        }
    }
}
