package com.serhat.autosub.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.serhat.autosub.R;
import com.serhat.autosub.databinding.FragmentSettingsBinding;
import com.serhat.autosub.ui.main.MainViewModel;

import java.util.Arrays;
import java.util.List;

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
        setupOldSettings();
    }

    // ==========================================
    // FASE 3: DETECÇÃO DE CENA
    // ==========================================
    private void setupSceneDetection() {
        if (binding.sceneDetectionSwitch == null) return;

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

    // ==========================================
    // CONFIGURAÇÕES ANTIGAS (RESTAURADAS)
    // ==========================================
    private void setupOldSettings() {
        // Batch Format
        viewModel.getBatchFormat().observe(getViewLifecycleOwner(), format -> {
            if ("vtt".equalsIgnoreCase(format)) binding.batchVttBT.setChecked(true);
            else binding.batchSrtBT.setChecked(true);
        });
        binding.batchFormatToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) viewModel.setBatchFormat(checkedId == R.id.batchVttBT ? "vtt" : "srt");
        });

        // Max Words Slider
        viewModel.getSubtitleMaxWords().observe(getViewLifecycleOwner(), maxWords -> {
            binding.subtitleWordsSlider.setValue(maxWords);
            binding.subtitleWordsValueTV.setText(maxWords + " words");
        });
        binding.subtitleWordsSlider.addOnChangeListener((slider, value, fromUser) -> {
            int words = (int) value;
            binding.subtitleWordsValueTV.setText(words + " words");
            if (fromUser) viewModel.setSubtitleMaxWords(words);
        });

        // Switches
        viewModel.getKeepSentencesTogether().observe(getViewLifecycleOwner(), binding.keepSentencesTogetherSwitch::setChecked);
        binding.keepSentencesTogetherSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setKeepSentencesTogether(isChecked));

        viewModel.getSuppressWhisperSdh().observe(getViewLifecycleOwner(), binding.suppressWhisperSdhSwitch::setChecked);
        binding.suppressWhisperSdhSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setSuppressWhisperSdh(isChecked));

        viewModel.getWhisperVadEnabled().observe(getViewLifecycleOwner(), binding.whisperVadSwitch::setChecked);
        binding.whisperVadSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setWhisperVadEnabled(isChecked));

        viewModel.getTranslateSubtitles().observe(getViewLifecycleOwner(), binding.translateSubtitlesSwitch::setChecked);
        binding.translateSubtitlesSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setTranslateSubtitles(isChecked));

        viewModel.getShowCompletionNotifications().observe(getViewLifecycleOwner(), binding.completionNotificationsSwitch::setChecked);
        binding.completionNotificationsSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setShowCompletionNotifications(isChecked));

        viewModel.getShowRamUsage().observe(getViewLifecycleOwner(), binding.showRamUsageSwitch::setChecked);
        binding.showRamUsageSwitch.setOnCheckedChangeListener((v, isChecked) -> viewModel.setShowRamUsage(isChecked));

        // ==========================================
        // SPINNERS (OS MENUS SUSPENSOS)
        // ==========================================

        // VAD Model
        List<String> vadModels = Arrays.asList("WebRTC", "Silero");
        setupSpinner(binding.whisperVadModelSpinner, vadModels, viewModel.getWhisperVadModel(), 
            val -> viewModel.setWhisperVadModel(val.equals("Silero") ? "silero" : "webrtc"));

        // VAD Aggressiveness
        List<String> vadAgg = Arrays.asList("Normal", "Aggressive", "Very Aggressive");
        setupSpinner(binding.whisperVadAggressivenessSpinner, vadAgg, viewModel.getWhisperVadAggressiveness(), 
            val -> viewModel.setWhisperVadAggressiveness(val.toLowerCase().replace(" ", "_")));

        // Whisper Language
        List<String> languages = Arrays.asList("Auto", "English", "Portuguese", "Spanish", "French");
        setupSpinner(binding.whisperLanguageSpinner, languages, viewModel.getWhisperLanguage(), 
            val -> viewModel.setWhisperLanguage(val.equals("Auto") ? "auto" : val.substring(0, 2).toLowerCase()));

        // Whisper Threads (AQUI ESTAVA O ERRO, AGORA CORRIGIDO)
        List<String> threads = Arrays.asList("Auto", "1", "2", "4", "6", "8");
        setupSpinner(binding.whisperThreadCountSpinner, threads, viewModel.getWhisperThreadCount(), 
            val -> viewModel.setWhisperThreadCount(val.equals("Auto") ? 0 : Integer.parseInt(val)));

        // Translation Source
        List<String> transSource = Arrays.asList("Auto", "English", "Portuguese", "Spanish");
        setupSpinner(binding.translationSourceLanguageSpinner, transSource, viewModel.getTranslationSourceLanguage(), 
            val -> viewModel.setTranslationSourceLanguage(val.equals("Auto") ? "auto" : val.substring(0, 2).toLowerCase()));

        // Translation Target
        List<String> transTarget = Arrays.asList("Portuguese", "English", "Spanish");
        setupSpinner(binding.translationTargetLanguageSpinner, transTarget, viewModel.getTranslationTargetLanguage(), 
            val -> viewModel.setTranslationTargetLanguage(val.substring(0, 2).toLowerCase()));
    }

    // Função auxiliar (AGORA ELA ACEITA QUALQUER TIPO DE LIVEDATA E CONVERTE PARA TEXTO)
    private void setupSpinner(Spinner spinner, List<String> options, LiveData<?> liveData, OnSpinnerSelected listener) {
        if (spinner == null) return;
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        liveData.observe(getViewLifecycleOwner(), value -> {
            if (value != null) {
                String strValue = String.valueOf(value); // Converte Integer ou String para Texto de forma segura
                int pos = -1;
                for (int i = 0; i < options.size(); i++) {
                    String opt = options.get(i);
                    if (opt.equalsIgnoreCase(strValue) || (strValue.equals("auto") && opt.equals("Auto"))) {
                        pos = i;
                        break;
                    }
                }
                if (pos >= 0 && spinner.getSelectedItemPosition() != pos) {
                    spinner.setSelection(pos);
                }
            }
        });

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                listener.onSelected(options.get(position));
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private interface OnSpinnerSelected {
        void onSelected(String value);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
