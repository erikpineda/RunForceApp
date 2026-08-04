package com.uth.runforce.ui.perfil;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.webkit.MimeTypeMap;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.databinding.FragmentEditarPerfilBinding;
import com.uth.runforce.model.FotoResponse;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.model.request.PerfilUpdateRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditarPerfilFragment extends Fragment {

    private FragmentEditarPerfilBinding binding;
    private Pais paisSeleccionado;

    private final ActivityResultLauncher<String> seleccionarImagen =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onImagenSeleccionada);

    public EditarPerfilFragment() {
        super(R.layout.fragment_editar_perfil);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentEditarPerfilBinding.bind(view);

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.fieldPais.setOnClickListener(v -> abrirSelectorPais());
        binding.btnCambiarFoto.setOnClickListener(v -> seleccionarImagen.launch("image/*"));
        binding.btnGuardar.setOnClickListener(v -> guardarCambios());

        cargarUsuario();
    }

    private void cargarUsuario() {
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    prellenar(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void prellenar(Usuario usuario) {
        binding.inputNombre.setText(usuario.getNombreCompleto());
        binding.textIniciales.setText(usuario.iniciales());

        if (usuario.getPesoKg() != null) {
            binding.inputPeso.setText(usuario.getPesoKg());
        }

        if (usuario.getMetaSemanalKm() != null) {
            binding.inputRachaSemanal.setText(usuario.getMetaSemanalKm());
        }

        if (!TextUtils.isEmpty(usuario.getFotoUrl())) {
            binding.imgFoto.setVisibility(View.VISIBLE);
            Glide.with(this).load(ApiClient.urlAbsoluta(usuario.getFotoUrl())).transform(new CircleCrop()).into(binding.imgFoto);
        }

        List<Pais> paises = PaisesCache.get();
        if (paises != null) {
            for (Pais pais : paises) {
                if (pais.getCodigo().equalsIgnoreCase(usuario.getPais())) {
                    seleccionarPais(pais);
                    break;
                }
            }
        }
    }

    private void abrirSelectorPais() {
        List<Pais> paises = PaisesCache.get();
        if (paises == null || paises.isEmpty()) {
            cargarPaises();
            return;
        }
        String[] nombres = new String[paises.size()];
        for (int i = 0; i < paises.size(); i++) {
            nombres[i] = paises.get(i).getBandera() + "  " + paises.get(i).getNombre();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Selecciona tu país")
                .setItems(nombres, (dialog, which) -> seleccionarPais(paises.get(which)))
                .show();
    }

    private void seleccionarPais(Pais pais) {
        paisSeleccionado = pais;
        binding.textPaisSeleccionado.setText(pais.getBandera() + "  " + pais.getNombre());
        binding.textPaisSeleccionado.setTextColor(ContextCompat.getColor(requireContext(), R.color.rf_text));
    }

    private void cargarPaises() {
        ApiClient.getApiService(requireContext()).paises().enqueue(new Callback<List<Pais>>() {
            @Override
            public void onResponse(@NonNull Call<List<Pais>> call, @NonNull Response<List<Pais>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    PaisesCache.set(response.body());
                    abrirSelectorPais();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Pais>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void onImagenSeleccionada(Uri uri) {
        if (uri == null || binding == null) return;

        binding.imgFoto.setVisibility(View.VISIBLE);
        Glide.with(this).load(uri).transform(new CircleCrop()).into(binding.imgFoto);

        String mimeType = requireContext().getContentResolver().getType(uri);
        if (TextUtils.isEmpty(mimeType) || !mimeType.startsWith("image/")) {
            mimeType = "image/jpeg";
        }

        File archivoTemporal = copiarACacheTemporal(uri, mimeType);
        if (archivoTemporal == null) {
            NotificationBanner.showError(requireActivity(), "No se pudo leer la imagen seleccionada.");
            return;
        }
        subirFoto(archivoTemporal, mimeType);
    }

    @Nullable
    private File copiarACacheTemporal(Uri uri, String mimeType) {
        String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
        if (TextUtils.isEmpty(extension)) {
            extension = "jpg";
        }
        try (InputStream entrada = requireContext().getContentResolver().openInputStream(uri)) {
            if (entrada == null) return null;
            File destino = new File(requireContext().getCacheDir(), "foto_perfil_tmp." + extension);
            try (FileOutputStream salida = new FileOutputStream(destino)) {
                byte[] buffer = new byte[8192];
                int leidos;
                while ((leidos = entrada.read(buffer)) != -1) {
                    salida.write(buffer, 0, leidos);
                }
            }
            return destino;
        } catch (Exception e) {
            return null;
        }
    }

    private void subirFoto(File archivo, String mimeType) {
        RequestBody cuerpo = RequestBody.create(MediaType.parse(mimeType), archivo);
        MultipartBody.Part parte = MultipartBody.Part.createFormData("foto", archivo.getName(), cuerpo);

        ApiClient.getApiService(requireContext()).subirFoto(parte).enqueue(new Callback<FotoResponse>() {
            @Override
            public void onResponse(@NonNull Call<FotoResponse> call, @NonNull Response<FotoResponse> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    NotificationBanner.showSuccess(requireActivity(), "Foto actualizada.");
                } else {
                    NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<FotoResponse> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void guardarCambios() {
        String nombre = binding.inputNombre.getText().toString().trim();
        String pesoTexto = binding.inputPeso.getText().toString().trim();
        String rachaTexto = binding.inputRachaSemanal.getText().toString().trim();

        if (TextUtils.isEmpty(nombre)) {
            NotificationBanner.showError(requireActivity(), "El nombre no puede estar vacío.");
            return;
        }
        if (paisSeleccionado == null) {
            NotificationBanner.showError(requireActivity(), "Selecciona tu país.");
            return;
        }

        String pesoKg = null;
        if (!TextUtils.isEmpty(pesoTexto)) {
            try {
                pesoKg = String.format(Locale.US, "%.2f", Double.parseDouble(pesoTexto));
            } catch (NumberFormatException e) {
                NotificationBanner.showError(requireActivity(), "El peso debe ser un número válido.");
                return;
            }
        }

        String metaSemanalKm = null;
        if (!TextUtils.isEmpty(rachaTexto)) {
            double metaValor;
            try {
                metaValor = Double.parseDouble(rachaTexto);
            } catch (NumberFormatException e) {
                NotificationBanner.showError(requireActivity(), "La racha semanal debe ser un número válido.");
                return;
            }
            if (metaValor < 0.1) {
                NotificationBanner.showError(requireActivity(), "La racha semanal debe ser mayor a 0 km.");
                return;
            }
            metaSemanalKm = String.format(Locale.US, "%.2f", metaValor);
        }

        setCargando(true);
        PerfilUpdateRequest request =
                new PerfilUpdateRequest(nombre, paisSeleccionado.getCodigo(), pesoKg, metaSemanalKm);
        ApiClient.getApiService(requireContext()).actualizarPerfil(request).enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (!isAdded()) return;
                setCargando(false);
                if (response.isSuccessful()) {
                    NotificationBanner.showSuccess(requireActivity(), "Perfil actualizado.");
                    NavHostFragment.findNavController(EditarPerfilFragment.this).popBackStack();
                } else {
                    NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                setCargando(false);
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void setCargando(boolean cargando) {
        binding.btnGuardar.setEnabled(!cargando);
        binding.btnGuardar.setText(cargando ? "Guardando…" : "Guardar cambios");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
