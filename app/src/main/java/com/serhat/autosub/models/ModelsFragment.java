package com.serhat.autosub.models;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.serhat.autosub.databinding.FragmentModelsBinding;
import com.serhat.autosub.ui.main.MainViewModel;

public class ModelsFragment extends Fragment {
    private FragmentModelsBinding binding;
    private MainViewModel viewModel;
    private ModelAdapter modelAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentModelsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        
        setupRecyclerView();
        setupSearchAndFilters();
        observeViewModel();
        
        viewModel.loadCatalog();
    }

    private void setupRecyclerView() {
        modelAdapter = new ModelAdapter(viewModel.getModelManager());
        modelAdapter.setListener(new ModelAdapter.ModelActionListener() {
            @Override
            public void onUse(VoskModelInfo modelInfo) {
                viewModel.selectModel(modelInfo);
            }

            @Override
            public void onDownload(VoskModelInfo modelInfo) {
                viewModel.startModelDownload(modelInfo);
            }

            @Override
            public void onCancelDownload(VoskModelInfo modelInfo) {
                viewModel.cancelActiveDownload();
            }

            @Override
            public void onPauseDownload(VoskModelInfo modelInfo) {
                viewModel.pauseActiveDownload();
            }

            @Override
            public void onResumeDownload(VoskModelInfo modelInfo) {
                viewModel.startModelDownload(modelInfo); 
            }

            @Override
            public void onDelete(VoskModelInfo modelInfo) {
                viewModel.confirmDeleteModel(modelInfo);
            }

            @Override
            public void onCancelQueuedDownload(VoskModelInfo modelInfo) {
                viewModel.cancelQueuedDownload(modelInfo.getId());
            }
        });

        binding.modelsRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.modelsRecyclerView.setAdapter(modelAdapter);
    }

    private void setupSearchAndFilters() {
        binding.modelSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.refreshModels(s.toString(), binding.modelFilterChips.getCheckedChipId());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.modelFilterChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                viewModel.refreshModels(binding.modelSearchInput.getText().toString(), checkedIds.get(0));
            }
        });
    }

    private void observeViewModel() {
        viewModel.getCatalogModels().observe(getViewLifecycleOwner(), models -> {
            if (models != null) {
                modelAdapter.submit(
                        models,
                        viewModel.getSelectedModelInfo().getValue() != null ? viewModel.getSelectedModelInfo().getValue().getId() : "",
                        viewModel.getActiveDownloadModelId().getValue(),
                        viewModel.getActiveDownloadProgress().getValue(),
                        viewModel.getActiveDownloadSpeedText().getValue(),
                        viewModel.getActiveDownloadEtaText().getValue(),
                        viewModel.getActiveDownloadPaused().getValue(),
                        viewModel.getQueuedDownloadModelIds().getValue(),
                        false, false, 0, "", false, false
                );
            }
        });

        viewModel.getModelReady().observe(getViewLifecycleOwner(), ready -> {
            binding.modelLoadingContainer.setVisibility(View.GONE);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
