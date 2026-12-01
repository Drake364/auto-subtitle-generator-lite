package com.serhat.autosub.ui.generate;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.serhat.autosub.R;
import com.serhat.autosub.databinding.FragmentGenerateBinding;
import com.serhat.autosub.queue.QueueItem;
import com.serhat.autosub.ui.main.MainViewModel;

import java.util.ArrayList;
import java.util.List;

public class GenerateFragment extends Fragment {

    private FragmentGenerateBinding binding;
    private MainViewModel viewModel;
    // private QueueAdapter queueAdapter; // Se o adaptador der erro, precisaremos dele, mas vamos focar na compilação primeiro

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGenerateBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        setupListeners();
        observeViewModel();
    }

    private void setupListeners() {
        binding.changeModelBT.setOnClickListener(v -> viewModel.setActiveNavigationTab(R.id.nav_models));

        binding.addQueueFAB.setOnClickListener(v -> {
            if (Boolean.FALSE.equals(viewModel.getModelReady().getValue())) {
                Toast.makeText(requireContext(), "Modelo de voz ainda carregando...", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("video/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, 100);
        });

        binding.cancelQueueFAB.setOnClickListener(v -> viewModel.cancelCurrentQueueItem());
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == android.app.Activity.RESULT_OK && data != null) {
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    uris.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
            if (!uris.isEmpty()) {
                // Nomes padrão para evitar dependência de métodos externos que podem ter sido alterados
                viewModel.addVideosToQueue(uris, uri -> "Vídeo", uri -> false); 
            }
        }
    }

    private void observeViewModel() {
        viewModel.getModelReady().observe(getViewLifecycleOwner(), ready -> {
            binding.addQueueFAB.setEnabled(ready);
            if (ready) {
                binding.modelNameTV.setText("Pronto");
                binding.modelStatusTV.setText("Modelo carregado");
            }
        });

        viewModel.getSelectedModelInfo().observe(getViewLifecycleOwner(), info -> {
            if (info != null) {
                binding.modelNameTV.setText(info.getLanguage());
                binding.modelStatusTV.setText(info.getId());
            }
        });

        viewModel.getQueueRunning().observe(getViewLifecycleOwner(), running -> {
            binding.cancelQueueFAB.setVisibility(running ? View.VISIBLE : View.GONE);
            binding.addQueueFAB.setEnabled(!running);
        });

        viewModel.getRamUsage().observe(getViewLifecycleOwner(), ram -> {
            binding.ramUsageTV.setText(ram);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
