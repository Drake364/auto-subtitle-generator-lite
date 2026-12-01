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
    private QueueAdapter queueAdapter;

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

        setupRecyclerView();
        setupListeners();
        observeViewModel();
    }

    private void setupRecyclerView() {
        queueAdapter = new QueueAdapter(new QueueAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(QueueItem item) {
                viewModel.openQueueItemPreview(item);
            }

            @Override
            public void onCancelClick(QueueItem item) {
                viewModel.cancelQueueItem(item);
            }

            @Override
            public void onRemoveClick(QueueItem item) {
                viewModel.removeQueueItem(item);
            }

            @Override
            public void onRetryClick(QueueItem item) {
                viewModel.retryQueueItem(item);
            }

            @Override
            public void onExportClick(QueueItem item) {
                // Ação de exportar gerenciada em outra tela
            }

            @Override
            public void onTranslateClick(QueueItem item) {
                // Ação de traduzir
            }
        });
        binding.queueRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.queueRecyclerView.setAdapter(queueAdapter);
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
                viewModel.addVideosToQueue(uris, this::getDisplayName, this::isVerticalVideo);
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

        viewModel.getQueueItems().observe(getViewLifecycleOwner(), items -> {
            queueAdapter.submitList(items);
            updateQueueSummary(items);
        });

        viewModel.getQueueRunning().observe(getViewLifecycleOwner(), running -> {
            binding.cancelQueueFAB.setVisibility(running ? View.VISIBLE : View.GONE);
            binding.addQueueFAB.setEnabled(!running);
        });

        viewModel.getRamUsage().observe(getViewLifecycleOwner(), ram -> {
            binding.ramUsageTV.setText(ram);
        });
    }

    private void updateQueueSummary(List<QueueItem> items) {
        if (items == null) return;
        int completed = 0;
        for (QueueItem item : items) {
            if (item.getStatus() == QueueItem.Status.COMPLETED) completed++;
        }
        binding.queueSummaryTV.setText(items.size() + " vídeos - " + completed + " concluídos");
    }

    private String getDisplayName(Uri uri) {
        return "Vídeo";
    }

    private boolean isVerticalVideo(Uri uri) {
        return false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
