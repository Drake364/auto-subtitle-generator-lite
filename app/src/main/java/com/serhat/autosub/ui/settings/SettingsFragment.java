package com.serhat.autosub.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.serhat.autosub.R;
import com.serhat.autosub.databinding.FragmentSettingsBinding;
import com.serhat.autosub.ui.main.MainViewModel;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private MainViewModel viewModel;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        prefs = requireContext().getSharedPreferences("autosub_settings", Context.MODE_PRIVATE);

        setupSceneDetection();
        
        // Configurações antigas (para não quebrar o app)
        setupOldSettings();
    }

    private void setupSceneDetection() {
        boolean isEnabled = prefs.getBoolean("scene_detection_enabled", true);
        binding.sceneDetectionSwitch.setChecked(isEnabled);
        
        String sensitivity = prefs.getString("scene_detection_sensitivity", "balanced");
        if ("low".equals(sensitivity)) binding.radioFewScenes.setChecked(true);
        else if ("high".equals(sensitivity)) binding.radioManyScenes.setChecked(true);
        else binding.radioBalancedScenes.setChecked(true);

        binding.sceneDetectionSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("scene_detection_enabled", isChecked).apply();
        });

        binding.sceneSensitivityGroup.setOnCheckedChangeListener((group, checkedId) -> {
            String value = "balanced";
            if (checkedId == R.id.radioFewScenes) value = "low";
            else if (checkedId == R.id.radioManyScenes) value = "high";
            prefs.edit().putString("scene_detection_sensitivity", value).apply();
        });
    }

    private void setupOldSettings() {
        // Mantém as configurações que você já tinha (batch format, etc)
        viewModel.getBatchFormat().observe(getViewLifecycleOwner(), format -> {
            if ("vtt".equalsIgnoreCase(format)) binding.batchVttBT.setChecked(true);
            else binding.batchSrtBT.setChecked(true);
        });
        binding.batchFormatToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) viewModel.setBatchFormat(checkedId == R.id.batchVttBT ? "vtt" : "srt");
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
