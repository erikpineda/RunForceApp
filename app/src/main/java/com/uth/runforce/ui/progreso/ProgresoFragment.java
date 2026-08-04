package com.uth.runforce.ui.progreso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentProgresoBinding;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.DateUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProgresoFragment extends Fragment {

    private static final int MAX_PAGINAS = 25;
    private static final int MAX_SEMANAS_ATRAS = 3;

    private FragmentProgresoBinding binding;
    private ProgresoAdapter adapter;
    private String periodoActual = "semana";
    private int desplazamiento = 0;

    public ProgresoFragment() {
        super(R.layout.fragment_progreso);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentProgresoBinding.bind(view);

        adapter = new ProgresoAdapter(this::abrirDetalle);
        binding.recyclerProgreso.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerProgreso.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(this::cargarDatos);

        binding.chipSemana.setSelected(true);
        binding.chipSemana.setOnClickListener(v -> seleccionarPeriodo("semana"));
        binding.chipMes.setOnClickListener(v -> seleccionarPeriodo("mes"));
        binding.chipAnio.setOnClickListener(v -> seleccionarPeriodo("anio"));
        binding.btnPeriodoAnterior.setOnClickListener(v -> moverPeriodo(1));
        binding.btnPeriodoSiguiente.setOnClickListener(v -> moverPeriodo(-1));

        cargarDatos();
    }

    private void seleccionarPeriodo(String periodo) {
        if (periodoActual.equals(periodo)) return;
        periodoActual = periodo;
        desplazamiento = 0;

        binding.chipSemana.setSelected("semana".equals(periodo));
        binding.chipMes.setSelected("mes".equals(periodo));
        binding.chipAnio.setSelected("anio".equals(periodo));

        binding.chipSemana.setTextColor(colorChip("semana".equals(periodo)));
        binding.chipMes.setTextColor(colorChip("mes".equals(periodo)));
        binding.chipAnio.setTextColor(colorChip("anio".equals(periodo)));

        cargarDatos();
    }

    private void moverPeriodo(int delta) {
        int nuevo = desplazamiento + delta;
        if (nuevo < 0) return;
        if ("semana".equals(periodoActual) && nuevo > MAX_SEMANAS_ATRAS) return;
        desplazamiento = nuevo;
        cargarDatos();
    }

    private int colorChip(boolean seleccionado) {
        return ContextCompat.getColor(requireContext(), seleccionado ? R.color.rf_accent : R.color.rf_dim);
    }

    private void cargarDatos() {
        binding.swipeRefresh.setRefreshing(true);
        actualizarNavegador();
        String[] rango = calcularRango(periodoActual, desplazamiento);
        cargarPagina(1, rango, new ArrayList<>());
    }

    private void actualizarNavegador() {
        boolean puedeAvanzar = desplazamiento > 0;
        binding.btnPeriodoSiguiente.setEnabled(puedeAvanzar);
        binding.btnPeriodoSiguiente.setAlpha(puedeAvanzar ? 1f : 0.35f);

        boolean puedeRetroceder = !"semana".equals(periodoActual) || desplazamiento < MAX_SEMANAS_ATRAS;
        binding.btnPeriodoAnterior.setEnabled(puedeRetroceder);
        binding.btnPeriodoAnterior.setAlpha(puedeRetroceder ? 1f : 0.35f);

        switch (periodoActual) {
            case "mes":
                binding.textPeriodoRango.setVisibility(View.GONE);
                binding.textPeriodoActual.setText(capitalizar(etiquetaMes(desplazamiento)));
                break;
            case "anio":
                binding.textPeriodoRango.setVisibility(View.GONE);
                binding.textPeriodoActual.setText(etiquetaAnio(desplazamiento));
                break;
            case "semana":
            default:
                binding.textPeriodoActual.setText(etiquetaSemanaRelativa(desplazamiento));
                binding.textPeriodoRango.setVisibility(View.VISIBLE);
                binding.textPeriodoRango.setText(etiquetaRangoSemana(desplazamiento));
                break;
        }
    }

    /**
     * Calcula el rango [desde, hasta] (ambos inclusive) del período
     * seleccionado: la semana calendario de lunes a domingo, el mes
     * calendario, o el año calendario, retrocediendo "desplazamiento"
     * unidades desde el período actual.
     */
    private String[] calcularRango(String periodo, int desplazamiento) {
        Calendar inicio;
        Calendar fin;
        switch (periodo) {
            case "mes":
                inicio = medianoche(Calendar.getInstance());
                inicio.add(Calendar.MONTH, -desplazamiento);
                inicio.set(Calendar.DAY_OF_MONTH, 1);
                fin = (Calendar) inicio.clone();
                fin.add(Calendar.MONTH, 1);
                fin.add(Calendar.SECOND, -1);
                break;
            case "anio":
                inicio = medianoche(Calendar.getInstance());
                inicio.add(Calendar.YEAR, -desplazamiento);
                inicio.set(Calendar.DAY_OF_YEAR, 1);
                fin = (Calendar) inicio.clone();
                fin.add(Calendar.YEAR, 1);
                fin.add(Calendar.SECOND, -1);
                break;
            case "semana":
            default:
                inicio = lunesDeLaSemana(desplazamiento);
                fin = (Calendar) inicio.clone();
                fin.add(Calendar.DAY_OF_MONTH, 7);
                fin.add(Calendar.SECOND, -1);
                break;
        }
        return new String[]{DateUtils.formatIso(inicio.getTime()), DateUtils.formatIso(fin.getTime())};
    }

    private Calendar medianoche(Calendar base) {
        Calendar cal = (Calendar) base.clone();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal;
    }

    private Calendar lunesDeLaSemana(int desplazamiento) {
        Calendar cal = medianoche(Calendar.getInstance());
        int diaSemana = cal.get(Calendar.DAY_OF_WEEK);
        int diasDesdeElLunes = (diaSemana == Calendar.SUNDAY) ? 6 : diaSemana - Calendar.MONDAY;
        cal.add(Calendar.DAY_OF_MONTH, -diasDesdeElLunes);
        cal.add(Calendar.DAY_OF_MONTH, -7 * desplazamiento);
        return cal;
    }

    private String etiquetaSemanaRelativa(int desplazamiento) {
        switch (desplazamiento) {
            case 0:
                return "Esta semana";
            case 1:
                return "Hace 1 semana";
            default:
                return "Hace " + desplazamiento + " semanas";
        }
    }

    private String etiquetaRangoSemana(int desplazamiento) {
        Calendar lunes = lunesDeLaSemana(desplazamiento);
        Calendar domingo = (Calendar) lunes.clone();
        domingo.add(Calendar.DAY_OF_MONTH, 6);
        return DateUtils.fechaCorta(lunes.getTime()) + " - " + DateUtils.fechaCorta(domingo.getTime());
    }

    private String etiquetaMes(int desplazamiento) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -desplazamiento);
        return new SimpleDateFormat("MMMM yyyy", new Locale("es")).format(cal.getTime());
    }

    private String etiquetaAnio(int desplazamiento) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, -desplazamiento);
        return new SimpleDateFormat("yyyy", Locale.US).format(cal.getTime());
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private void cargarPagina(int pagina, String[] rango, List<Carrera> acumulado) {
        ApiClient.getApiService(requireContext()).carreras(pagina, rango[0], rango[1])
                .enqueue(new Callback<PagedResponse<Carrera>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Carrera>> call,
                                            @NonNull Response<PagedResponse<Carrera>> response) {
                        if (binding == null || !isAdded()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            finalizarCarga(acumulado);
                            return;
                        }
                        PagedResponse<Carrera> body = response.body();
                        if (body.getResults() != null) {
                            acumulado.addAll(body.getResults());
                        }
                        if (body.getNext() != null && pagina < MAX_PAGINAS) {
                            cargarPagina(pagina + 1, rango, acumulado);
                        } else {
                            finalizarCarga(acumulado);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Carrera>> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        binding.swipeRefresh.setRefreshing(false);
                        NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
                    }
                });
    }

    private void finalizarCarga(List<Carrera> carreras) {
        Collections.sort(carreras, (a, b) -> {
            java.util.Date fechaA = DateUtils.parseIso(a.getIniciadaEn());
            java.util.Date fechaB = DateUtils.parseIso(b.getIniciadaEn());
            if (fechaA == null || fechaB == null) return 0;
            return fechaB.compareTo(fechaA);
        });
        adapter.actualizar(carreras, periodoActual);
        binding.textVacio.setVisibility(carreras.isEmpty() ? View.VISIBLE : View.GONE);
        binding.recyclerProgreso.setVisibility(carreras.isEmpty() ? View.GONE : View.VISIBLE);
        binding.swipeRefresh.setRefreshing(false);
    }

    private void abrirDetalle(Carrera carrera) {
        Bundle args = new Bundle();
        args.putInt("carreraId", carrera.getId());
        NavHostFragment.findNavController(this).navigate(R.id.action_progreso_to_detalleActividad, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
