package com.serhat.autosub.ui.main;


import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.serhat.autosub.R;
import com.serhat.autosub.core.ApplicationPath;
import com.serhat.autosub.core.DebugLog;
import com.serhat.autosub.core.NotificationHelper;
import com.serhat.autosub.exports.ExportRecord;
import com.serhat.autosub.exports.ExportStore;
import com.serhat.autosub.models.VoskModelInfo;
import com.serhat.autosub.models.VoskModelManager;
import com.serhat.autosub.queue.QueueItem;
import com.serhat.autosub.queue.QueueStore;
import com.serhat.autosub.service.AutoSubTaskService;
import com.serhat.autosub.service.AutoSubTaskState;
import com.serhat.autosub.subtitles.SubtitleGenerator;
import com.serhat.autosub.subtitles.WordTiming;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainViewModel extends AndroidViewModel {

    public interface DisplayNameResolver {
        String resolve(Uri uri);
    }

    public interface RotationResolver {
        boolean isVertical(Uri uri);
    }

    private final VoskModelManager modelManager;
    private final SubtitleGenerator subtitleGenerator;
    private final QueueStore queueStore;
    private final ExportStore exportStore;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private static final String PREFS_SETTINGS = "autosub_settings";
    private static final String KEY_SHORTS_DONT_SHOW_AGAIN = "shorts_dont_show_again";
    private static final String KEY_SHORTS_MODE_WORD_BY_WORD = "shorts_mode_word_by_word";
    private static final String KEY_BATCH_FORMAT = "batch_format";
    private static final String KEY_SUBTITLE_MAX_WORDS = "subtitle_max_words_per_subtitle";
    private static final String KEY_KEEP_SENTENCES_TOGETHER = "keep_sentences_together";
    private static final String KEY_SUPPRESS_WHISPER_SDH = "suppress_whisper_sdh";
    private static final String KEY_WHISPER_VAD_ENABLED = "whisper_vad_enabled";
    private static final String KEY_WHISPER_VAD_MODEL = "whisper_vad_model";
    private static final String KEY_WHISPER_VAD_AGGRESSIVENESS = "whisper_vad_aggressiveness";
    private static final String KEY_WHISPER_LANGUAGE = "whisper_language";
    private static final String KEY_WHISPER_THREAD_COUNT = "whisper_thread_count";
    private static final String KEY_TRANSLATE_SUBTITLES = "translate_subtitles";
    private static final String KEY_TRANSLATION_SOURCE_LANGUAGE = "translation_source_language";
    private static final String KEY_TRANSLATION_TARGET_LANGUAGE = "translation_target_language";
    private static final String KEY_SHOW_COMPLETION_NOTIFICATIONS = "show_completion_notifications";
    private static final String KEY_SHOW_RAM_USAGE = "show_ram_usage";
    private static final String KEY_SHORTS_SMOOTH_AUTO_FRAMING = "shorts_smooth_auto_framing";
    private final android.content.SharedPreferences settingsPrefs;

    private final MutableLiveData<Boolean> modelReady = new MutableLiveData<>(false);
    private final MutableLiveData<VoskModelInfo> selectedModelInfo = new MutableLiveData<>();
    private final MutableLiveData<String> modelStatusText = new MutableLiveData<>("");
    private final MutableLiveData<String> generalStatusText = new MutableLiveData<>("Loading speech model...");
    private final MutableLiveData<List<VoskModelInfo>> catalogModels = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> activeDownloadModelId = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> activeDownloadProgress = new MutableLiveData<>(0);
    private final MutableLiveData<String> activeDownloadSpeedText = new MutableLiveData<>("");
    private final MutableLiveData<String> activeDownloadEtaText = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> activeDownloadPaused = new MutableLiveData<>(false);
    private final MutableLiveData<List<String>> queuedDownloadModelIds = new MutableLiveData<>(new ArrayList<>());

    private final List<VoskModelInfo> downloadQueue = new ArrayList<>();

    private final MutableLiveData<List<QueueItem>> queueItems = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> queueRunning = new MutableLiveData<>(false);

    private final MutableLiveData<QueueItem> selectedQueueItem = new MutableLiveData<>(null);
    private final MutableLiveData<Uri> currentVideoUri = new MutableLiveData<>(null);
    private final MutableLiveData<List<SubtitleGenerator.SubtitleEntry>> subtitleEntries = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> shortsPreviewMode = new MutableLiveData<>(false);
    private final MutableLiveData<Float> shortsCaptionX = new MutableLiveData<>(0.5f);
    private final MutableLiveData<Float> shortsCaptionY = new MutableLiveData<>(0.5f);
    private final MutableLiveData<Float> shortsCaptionScale = new MutableLiveData<>(1f);
    private final MutableLiveData<Float> subtitleCaptionX = new MutableLiveData<>(0.5f);
    private final MutableLiveData<Float> subtitleCaptionY = new MutableLiveData<>(0.88f);
    private final MutableLiveData<Float> subtitleCaptionScale = new MutableLiveData<>(1f);

    private final MutableLiveData<String> batchFormat = new MutableLiveData<>("srt");
    private final MutableLiveData<Integer> subtitleMaxWords = new MutableLiveData<>(SubtitleGenerator.DEFAULT_MAX_WORDS_PER_SUBTITLE);
    private final MutableLiveData<Boolean> keepSentencesTogether = new MutableLiveData<>(SubtitleGenerator.DEFAULT_KEEP_SENTENCES_TOGETHER);
    private final MutableLiveData<Boolean> suppressWhisperSdh = new MutableLiveData<>(true);
    private final MutableLiveData<Boolean> whisperVadEnabled = new MutableLiveData<>(false);
    private final MutableLiveData<String> whisperVadModel = new MutableLiveData<>(SubtitleGenerator.VAD_MODEL_WEBRTC);
    private final MutableLiveData<String> whisperVadAggressiveness =
            new MutableLiveData<>(SubtitleGenerator.VAD_AGGRESSIVENESS_NORMAL);
    private final MutableLiveData<String> whisperLanguage = new MutableLiveData<>("auto");
    private final MutableLiveData<Integer> whisperThreadCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> translateSubtitles = new MutableLiveData<>(false);
    private final MutableLiveData<String> translationSourceLanguage = new MutableLiveData<>("auto");
    private final MutableLiveData<String> translationTargetLanguage =
            new MutableLiveData<>(SubtitleGenerator.getDefaultTranslationTargetLanguage());
    private final MutableLiveData<Float> shortsCaptionSize = new MutableLiveData<>(30f);
    private final MutableLiveData<Boolean> shortsUppercase = new MutableLiveData<>(true);
    private final MutableLiveData<Boolean> shortsWordByWordDefault = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> skipShortsDialog = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> showCompletionNotifications = new MutableLiveData<>(true);
    private final MutableLiveData<Boolean> showRamUsage = new MutableLiveData<>(true);
    private final MutableLiveData<Boolean> shortsSmoothAutoFraming = new MutableLiveData<>(false);

    private final MutableLiveData<Integer> activeNavigationTab = new MutableLiveData<>(R.id.nav_generate);
    private final MutableLiveData<Boolean> navigateToPreviewTrigger = new MutableLiveData<>(false);
    
    private final MutableLiveData<String> ramUsage = new MutableLiveData<>("RAM: -- MB");

    private VoskModelManager.DownloadTask activeDownloadTask;
    private String currentQuery = "";
    private int currentCheckedChipId = R.id.filterAllChip;
    private boolean singleGenerationRunning = false;
    private boolean queueCancelRequested = false;
    private QueueItem activeQueueItem;
    private final Set<Long> removedActiveQueueItemIds = new HashSet<>();
    private AutoSubTaskService taskService;
    private boolean taskServiceBound = false;
    private boolean taskServiceBindingRequested = false;
    private final List<Runnable> pendingServiceActions = new ArrayList<>();

    private final AutoSubTaskService.Listener taskListener = new AutoSubTaskService.Listener() {
        @Override
        public void onTaskStateChanged(AutoSubTaskState state) {
            handler.post(() -> applyTaskState(state));
        }

        @Override
        public void onQueueItemsChanged(List<QueueItem> items) {
            handler.post(() -> {
                List<QueueItem> visibleItems = new ArrayList<>();
                if (items != null) {
                    for (QueueItem item : items) {
                        if (!isRemovedActiveQueueItem(item)) {
                            visibleItems.add(item);
                        }
                    }
                }
                queueItems.setValue(visibleItems);
                syncSelectedQueueItemFrom(visibleItems);
            });
        }

        @Override
        public void onModelStateChanged(boolean ready, VoskModelInfo selectedModel, String statusText, String generalText) {
            handler.post(() -> {
                modelReady.setValue(ready);
                selectedModelInfo.setValue(selectedModel);
                modelStatusText.setValue(statusText);
                generalStatusText.setValue(generalText);
                if (ready) {
                    startQueue();
                }
            });
        }

        @Override
        public void onCatalogShouldRefresh() {
            handler.post(() -> {
                loadCatalog();
                refreshModels(currentQuery, currentCheckedChipId);
            });
        }
    };

    private final ServiceConnection taskServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            AutoSubTaskService.LocalBinder binder = (AutoSubTaskService.LocalBinder) service;
            taskService = binder.getService();
            taskServiceBound = true;
            taskServiceBindingRequested = false;
            taskService.addListener(taskListener);
            List<Runnable> actions = new ArrayList<>(pendingServiceActions);
            pendingServiceActions.clear();
            for (Runnable action : actions) {
                action.run();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            taskServiceBound = false;
            taskServiceBindingRequested = false;
            taskService = null;
        }
    };

    public MainViewModel(@NonNull Application application) {
        super(application);
        modelManager = new VoskModelManager(application);
        subtitleGenerator = new SubtitleGenerator(application);
        queueStore = new QueueStore(application);
        exportStore = new ExportStore(application);
        settingsPrefs = application.getSharedPreferences(PREFS_SETTINGS, android.content.Context.MODE_PRIVATE);
        loadSettings();

        bindTaskService();
        loadCatalog();
        loadQueueItemsFromDb();
        startRamUsagePolling();
    }

    private void bindTaskService() {
        if (taskServiceBound || taskServiceBindingRequested) {
            return;
        }
        taskServiceBindingRequested = true;
        Intent intent = new Intent(getApplication(), AutoSubTaskService.class);
        getApplication().bindService(intent, taskServiceConnection, Context.BIND_AUTO_CREATE);
    }

    private void runWhenTaskServiceReady(boolean foregroundWork, Runnable action) {
        Runnable serviceAction = () -> {
            action.run();
        };
        if (taskServiceBound && taskService != null) {
            serviceAction.run();
        } else {
            pendingServiceActions.add(serviceAction);
            bindTaskService();
        }
    }

    private boolean useTaskService() {
        return true;
    }

    private void applyTaskState(AutoSubTaskState state) {
        if (state == null) return;
        queueRunning.setValue(state.isQueueRunning());
        activeDownloadModelId.setValue(state.getActiveDownloadModelId());
        if (state.getTaskType() == AutoSubTaskState.TaskType.MODEL_DOWNLOAD) {
            activeDownloadProgress.setValue(Math.max(0, state.getProgress()));
            activeDownloadSpeedText.setValue(state.getDownloadSpeedText());
            activeDownloadEtaText.setValue(state.getDownloadEtaText());
            activeDownloadPaused.setValue(state.isDownloadPaused());
        } else if (state.getActiveDownloadModelId() == null) {
            activeDownloadProgress.setValue(0);
            activeDownloadSpeedText.setValue("");
            activeDownloadEtaText.setValue("");
            activeDownloadPaused.setValue(false);
        }
        queuedDownloadModelIds.setValue(new ArrayList<>(state.getQueuedDownloadModelIds()));
    }

    private void syncSelectedQueueItemFrom(List<QueueItem> items) {
        QueueItem selected = selectedQueueItem.getValue();
        if (selected == null || items == null) return;
        for (QueueItem item : items) {
            if (item.getId() == selected.getId()) {
                if (selected != item) {
                    selectedQueueItem.setValue(item);
                }
                Uri currentUri = currentVideoUri.getValue();
                if (currentUri == null ? item.getVideoUri() != null : !currentUri.equals(item.getVideoUri())) {
                    currentVideoUri.setValue(item.getVideoUri());
                }
                List<SubtitleGenerator.SubtitleEntry> currentEntries = subtitleEntries.getValue();
                if (currentEntries != item.getSubtitles()
                        && !sameSubtitleContent(currentEntries, item.getSubtitles())) {
                    subtitleEntries.setValue(item.getSubtitles());
                }
                return;
            }
        }
    }

    private boolean sameSubtitleContent(List<SubtitleGenerator.SubtitleEntry> first,
                                        List<SubtitleGenerator.SubtitleEntry> second) {
        if (first == second) return true;
        if (first == null || second == null || first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            SubtitleGenerator.SubtitleEntry a = first.get(i);
            SubtitleGenerator.SubtitleEntry b = second.get(i);
            if (a == b) continue;
            if (a == null || b == null
                    || a.getNumber() != b.getNumber()
                    || !java.util.Objects.equals(a.getStartTime(), b.getStartTime())
                    || !java.util.Objects.equals(a.getEndTime(), b.getEndTime())
                    || !java.util.Objects.equals(a.getText(), b.getText())
                    || !java.util.Objects.equals(a.getTranslationText(), b.getTranslationText())
                    || a.getWords().size() != b.getWords().size()) {
                return false;
            }
        }
        return true;
    }

    public void loadQueueItemsFromDb() {
        List<QueueItem> items = queueStore.getItems();
        queueItems.setValue(items);
        startQueue();
    }

    public LiveData<Boolean> getModelReady() { return modelReady; }
    public LiveData<VoskModelInfo> getSelectedModelInfo() { return selectedModelInfo; }
    public LiveData<String> getModelStatusText() { return modelStatusText; }
    public LiveData<String> getGeneralStatusText() { return generalStatusText; }
    public LiveData<List<VoskModelInfo>> getCatalogModels() { return catalogModels; }
    public LiveData<String> getActiveDownloadModelId() { return activeDownloadModelId; }
    public LiveData<Integer> getActiveDownloadProgress() { return activeDownloadProgress; }
    public LiveData<String> getActiveDownloadSpeedText() { return activeDownloadSpeedText; }
    public LiveData<String> getActiveDownloadEtaText() { return activeDownloadEtaText; }
    public LiveData<Boolean> getActiveDownloadPaused() { return activeDownloadPaused; }
    public LiveData<List<String>> getQueuedDownloadModelIds() { return queuedDownloadModelIds; }
    
    public LiveData<List<QueueItem>> getQueueItems() { return queueItems; }
    public LiveData<Boolean> getQueueRunning() { return queueRunning; }
    
    public LiveData<QueueItem> getSelectedQueueItem() { return selectedQueueItem; }
    public LiveData<Uri> getCurrentVideoUri() { return currentVideoUri; }
    public LiveData<List<SubtitleGenerator.SubtitleEntry>> getSubtitleEntries() { return subtitleEntries; }
    public LiveData<Boolean> getShortsPreviewMode() { return shortsPreviewMode; }
    public LiveData<Float> getShortsCaptionX() { return shortsCaptionX; }
    public LiveData<Float> getShortsCaptionY() { return shortsCaptionY; }
    public LiveData<Float> getShortsCaptionScale() { return shortsCaptionScale; }
    public LiveData<Float> getSubtitleCaptionX() { return subtitleCaptionX; }
    public LiveData<Float> getSubtitleCaptionY() { return subtitleCaptionY; }
    public LiveData<Float> getSubtitleCaptionScale() { return subtitleCaptionScale; }
    
    public LiveData<String> getBatchFormat() { return batchFormat; }
    public LiveData<Integer> getSubtitleMaxWords() { return subtitleMaxWords; }
    public LiveData<Boolean> getKeepSentencesTogether() { return keepSentencesTogether; }
    public LiveData<Boolean> getSuppressWhisperSdh() { return suppressWhisperSdh; }
    public LiveData<Boolean> getWhisperVadEnabled() { return whisperVadEnabled; }
    public LiveData<String> getWhisperVadModel() { return whisperVadModel; }
    public LiveData<String> getWhisperVadAggressiveness() { return whisperVadAggressiveness; }
    public LiveData<String> getWhisperLanguage() { return whisperLanguage; }
    public LiveData<Integer> getWhisperThreadCount() { return whisperThreadCount; }
    public LiveData<Boolean> getTranslateSubtitles() { return translateSubtitles; }
    public LiveData<String> getTranslationSourceLanguage() { return translationSourceLanguage; }
    public LiveData<String> getTranslationTargetLanguage() { return translationTargetLanguage; }
    public LiveData<Float> getShortsCaptionSize() { return shortsCaptionSize; }
    public LiveData<Boolean> getShortsUppercase() { return shortsUppercase; }
    public LiveData<Boolean> getShortsWordByWordDefault() { return shortsWordByWordDefault; }
    public LiveData<Boolean> getSkipShortsDialog() { return skipShortsDialog; }
    public LiveData<Boolean> getShowCompletionNotifications() { return showCompletionNotifications; }
    public LiveData<Boolean> getShowRamUsage() { return showRamUsage; }
    public LiveData<Boolean> getShortsSmoothAutoFraming() { return shortsSmoothAutoFraming; }

    public LiveData<Integer> getActiveNavigationTab() { return activeNavigationTab; }
    public LiveData<Boolean> getNavigateToPreviewTrigger() { return navigateToPreviewTrigger; }
    public LiveData<String> getRamUsage() { return ramUsage; }

    public VoskModelManager getModelManager() { return modelManager; }

    private void loadSettings() {
        batchFormat.setValue(settingsPrefs.getString(KEY_BATCH_FORMAT, "srt"));
        int maxWords = settingsPrefs.getInt(KEY_SUBTITLE_MAX_WORDS,
                SubtitleGenerator.DEFAULT_MAX_WORDS_PER_SUBTITLE);
        subtitleMaxWords.setValue(maxWords);
        subtitleGenerator.setMaxWordsPerSubtitle(maxWords);
        boolean savedKeepSentencesTogether = settingsPrefs.getBoolean(
                KEY_KEEP_SENTENCES_TOGETHER, SubtitleGenerator.DEFAULT_KEEP_SENTENCES_TOGETHER);
        keepSentencesTogether.setValue(savedKeepSentencesTogether);
        subtitleGenerator.setKeepSentencesTogether(savedKeepSentencesTogether);
        boolean suppressSdh = settingsPrefs.getBoolean(KEY_SUPPRESS_WHISPER_SDH, true);
        suppressWhisperSdh.setValue(suppressSdh);
        subtitleGenerator.setSuppressWhisperSdh(suppressSdh);
        boolean savedWhisperVadEnabled = settingsPrefs.getBoolean(KEY_WHISPER_VAD_ENABLED, false);
        whisperVadEnabled.setValue(savedWhisperVadEnabled);
        subtitleGenerator.setWhisperVadEnabled(savedWhisperVadEnabled);
        String savedWhisperVadModel = normalizeVadModel(settingsPrefs.getString(
                KEY_WHISPER_VAD_MODEL, SubtitleGenerator.VAD_MODEL_WEBRTC));
        whisperVadModel.setValue(savedWhisperVadModel);
        subtitleGenerator.setWhisperVadModel(savedWhisperVadModel);
        String savedWhisperVadAggressiveness = normalizeVadAggressiveness(settingsPrefs.getString(
                KEY_WHISPER_VAD_AGGRESSIVENESS, SubtitleGenerator.VAD_AGGRESSIVENESS_VERY_AGGRESSIVE));
        whisperVadAggressiveness.setValue(savedWhisperVadAggressiveness);
        subtitleGenerator.setWhisperVadAggressiveness(savedWhisperVadAggressiveness);
        String savedWhisperLanguage = settingsPrefs.getString(KEY_WHISPER_LANGUAGE, "auto");
        whisperLanguage.setValue(savedWhisperLanguage);
        subtitleGenerator.setWhisperLanguage(savedWhisperLanguage);
        int savedWhisperThreadCount = settingsPrefs.getInt(KEY_WHISPER_THREAD_COUNT, 0);
        whisperThreadCount.setValue(savedWhisperThreadCount);
        subtitleGenerator.setWhisperThreadCount(savedWhisperThreadCount);
        boolean savedTranslateSubtitles = settingsPrefs.getBoolean(KEY_TRANSLATE_SUBTITLES, false);
        String savedTranslationSource = settingsPrefs.getString(KEY_TRANSLATION_SOURCE_LANGUAGE, "auto");
        String savedTranslationTarget = settingsPrefs.getString(KEY_TRANSLATION_TARGET_LANGUAGE,
                SubtitleGenerator.getDefaultTranslationTargetLanguage());
        translateSubtitles.setValue(savedTranslateSubtitles);
        translationSourceLanguage.setValue(savedTranslationSource);
        translationTargetLanguage.setValue(savedTranslationTarget);
        subtitleGenerator.setTranslationSettings(savedTranslateSubtitles, savedTranslationSource, savedTranslationTarget);
        shortsWordByWordDefault.setValue(settingsPrefs.getBoolean(KEY_SHORTS_MODE_WORD_BY_WORD, false));
        skipShortsDialog.setValue(settingsPrefs.getBoolean(KEY_SHORTS_DONT_SHOW_AGAIN, false));
        showCompletionNotifications.setValue(settingsPrefs.getBoolean(KEY_SHOW_COMPLETION_NOTIFICATIONS, true));
        showRamUsage.setValue(settingsPrefs.getBoolean(KEY_SHOW_RAM_USAGE, true));
        shortsSmoothAutoFraming.setValue(settingsPrefs.getBoolean(KEY_SHORTS_SMOOTH_AUTO_FRAMING, false));
    }

    public void setActiveNavigationTab(int id) {
        activeNavigationTab.setValue(id);
    }

    public void consumeNavigateToPreviewTrigger() {
        navigateToPreviewTrigger.setValue(false);
    }

    // === AQUI ESTÁ A CORREÇÃO DA FASE 3 ===
    public void generateSceneChapters(QueueItem item, File outputDir, float threshold, SubtitleGenerator.SceneCallback callback) {
        if (item == null) {
            callback.onError("Nenhum vídeo selecionado");
            return;
        }
        runWhenTaskServiceReady(true, () -> taskService.generateSceneChapters(item, outputDir, threshold, callback));
    }

    public void exportCondensedQueueItem(QueueItem item, boolean useVad, File outputDir,
                                         SubtitleGenerator.VideoExportCallback callback) {
        exportCondensedQueueItem(item, useVad, outputDir, SubtitleGenerator.CondensedOutputMode.VIDEO,
                SubtitleGenerator.SubtitleLayerMode.ORIGINAL, callback);
    }

    public void exportCondensedQueueItem(QueueItem item, boolean useVad, File outputDir,
                                         SubtitleGenerator.CondensedOutputMode outputMode,
                                         SubtitleGenerator.SubtitleLayerMode layerMode,
                                         SubtitleGenerator.VideoExportCallback callback) {
        if (item == null) {
            callback.onError("No queue item selected");
            return;
        }
        runWhenTaskServiceReady(true, () -> taskService.exportCondensedQueueItem(
                item, useVad, outputDir, outputMode, layerMode, callback));
    }

    public void setBatchFormat(String format) {
        batchFormat.setValue(format);
        settingsPrefs.edit().putString(KEY_BATCH_FORMAT, format == null ? "srt" : format).apply();
        refreshQueue();
    }

    public void setSubtitleMaxWords(int maxWords) {
        int boundedWords = Math.max(SubtitleGenerator.MIN_WORDS_PER_SUBTITLE,
                Math.min(SubtitleGenerator.MAX_WORDS_PER_SUBTITLE_LIMIT, maxWords));
        subtitleMaxWords.setValue(boundedWords);
        subtitleGenerator.setMaxWordsPerSubtitle(boundedWords);
        settingsPrefs.edit().putInt(KEY_SUBTITLE_MAX_WORDS, boundedWords).apply();
    }

    public void setKeepSentencesTogether(boolean keepTogether) {
        keepSentencesTogether.setValue(keepTogether);
        subtitleGenerator.setKeepSentencesTogether(keepTogether);
        settingsPrefs.edit().putBoolean(KEY_KEEP_SENTENCES_TOGETHER, keepTogether).apply();
    }

    public void setSuppressWhisperSdh(boolean suppress) {
        suppressWhisperSdh.setValue(suppress);
        subtitleGenerator.setSuppressWhisperSdh(suppress);
        settingsPrefs.edit().putBoolean(KEY_SUPPRESS_WHISPER_SDH, suppress).apply();
    }

    public void setWhisperVadEnabled(boolean enabled) {
        whisperVadEnabled.setValue(enabled);
        subtitleGenerator.setWhisperVadEnabled(enabled);
        settingsPrefs.edit().putBoolean(KEY_WHISPER_VAD_ENABLED, enabled).apply();
    }

    public void setWhisperVadModel(String model) {
        String normalizedModel = normalizeVadModel(model);
        whisperVadModel.setValue(normalizedModel);
        subtitleGenerator.setWhisperVadModel(normalizedModel);
        settingsPrefs.edit().putString(KEY_WHISPER_VAD_MODEL, normalizedModel).apply();
    }

    public void setWhisperVadAggressiveness(String aggressiveness) {
        String normalizedAggressiveness = normalizeVadAggressiveness(aggressiveness);
        whisperVadAggressiveness.setValue(normalizedAggressiveness);
        subtitleGenerator.setWhisperVadAggressiveness(normalizedAggressiveness);
        settingsPrefs.edit().putString(KEY_WHISPER_VAD_AGGRESSIVENESS, normalizedAggressiveness).apply();
    }

    public void setWhisperLanguage(String language) {
        String normalizedLanguage = language == null || language.trim().isEmpty()
                ? "auto"
                : language.trim().toLowerCase(Locale.US);
        whisperLanguage.setValue(normalizedLanguage);
        subtitleGenerator.setWhisperLanguage(normalizedLanguage);
        settingsPrefs.edit().putString(KEY_WHISPER_LANGUAGE, normalizedLanguage).apply();
    }

    public void setWhisperThreadCount(int threadCount) {
        int normalizedThreadCount = Math.max(0, threadCount);
        whisperThreadCount.setValue(normalizedThreadCount);
        subtitleGenerator.setWhisperThreadCount(normalizedThreadCount);
        settingsPrefs.edit().putInt(KEY_WHISPER_THREAD_COUNT, normalizedThreadCount).apply();
    }

    public void setTranslateSubtitles(boolean enabled) {
        translateSubtitles.setValue(enabled);
        subtitleGenerator.setTranslationSettings(enabled,
                getLiveDataValue(translationSourceLanguage, "auto"),
                getLiveDataValue(translationTargetLanguage, "en"));
        settingsPrefs.edit().putBoolean(KEY_TRANSLATE_SUBTITLES, enabled).apply();
    }

    public void setTranslationSourceLanguage(String language) {
        String normalizedLanguage = normalizeTranslationLanguage(language, "auto");
        translationSourceLanguage.setValue(normalizedLanguage);
        subtitleGenerator.setTranslationSettings(Boolean.TRUE.equals(translateSubtitles.getValue()),
                normalizedLanguage,
                getLiveDataValue(translationTargetLanguage, "en"));
        settingsPrefs.edit().putString(KEY_TRANSLATION_SOURCE_LANGUAGE, normalizedLanguage).apply();
    }

    public void setTranslationTargetLanguage(String language) {
        String normalizedLanguage = normalizeTranslationLanguage(language, "en");
        translationTargetLanguage.setValue(normalizedLanguage);
        subtitleGenerator.setTranslationSettings(Boolean.TRUE.equals(translateSubtitles.getValue()),
                getLiveDataValue(translationSourceLanguage, "auto"),
                normalizedLanguage);
        settingsPrefs.edit().putString(KEY_TRANSLATION_TARGET_LANGUAGE, normalizedLanguage).apply();
    }

    private String normalizeTranslationLanguage(String language, String fallback) {
        if (language == null || language.trim().isEmpty()) {
            return fallback;
        }
        return language.trim().toLowerCase(Locale.US);
    }

    private String normalizeVadModel(String model) {
        if (SubtitleGenerator.VAD_MODEL_SILERO.equalsIgnoreCase(model)) {
            return SubtitleGenerator.VAD_MODEL_SILERO;
        }
        return SubtitleGenerator.VAD_MODEL_WEBRTC;
    }

    private String normalizeVadAggressiveness(String aggressiveness) {
        if (SubtitleGenerator.VAD_AGGRESSIVENESS_NORMAL.equalsIgnoreCase(aggressiveness)) {
            return SubtitleGenerator.VAD_AGGRESSIVENESS_NORMAL;
        }
        if (SubtitleGenerator.VAD_AGGRESSIVENESS_AGGRESSIVE.equalsIgnoreCase(aggressiveness)) {
            return SubtitleGenerator.VAD_AGGRESSIVENESS_AGGRESSIVE;
        }
        return SubtitleGenerator.VAD_AGGRESSIVENESS_VERY_AGGRESSIVE;
    }

    private <T> T getLiveDataValue(MutableLiveData<T> liveData, T fallback) {
        T value = liveData.getValue();
        return value == null ? fallback : value;
    }

    public void setShortsCaptionSize(float size) { shortsCaptionSize.setValue(size); }
    public void setShortsUppercase(boolean uppercase) { shortsUppercase.setValue(uppercase); }
    public void setShortsWordByWordDefault(boolean enabled) {
        shortsWordByWordDefault.setValue(enabled);
        settingsPrefs.edit().putBoolean(KEY_SHORTS_MODE_WORD_BY_WORD, enabled).apply();
    }
    public void setSkipShortsDialog(boolean skip) {
        skipShortsDialog.setValue(skip);
        settingsPrefs.edit().putBoolean(KEY_SHORTS_DONT_SHOW_AGAIN, skip).apply();
    }
    public void setShowCompletionNotifications(boolean enabled) {
        showCompletionNotifications.setValue(enabled);
        settingsPrefs.edit().putBoolean(KEY_SHOW_COMPLETION_NOTIFICATIONS, enabled).apply();
    }
    public void setShowRamUsage(boolean enabled) {
        showRamUsage.setValue(enabled);
        settingsPrefs.edit().putBoolean(KEY_SHOW_RAM_USAGE, enabled).apply();
    }
    public void setShortsSmoothAutoFraming(boolean enabled) {
        shortsSmoothAutoFraming.setValue(enabled);
        settingsPrefs.edit().putBoolean(KEY_SHORTS_SMOOTH_AUTO_FRAMING, enabled).apply();
    }
    public void setShortsPreviewMode(boolean isShorts) { shortsPreviewMode.setValue(isShorts); }

    public void setShortsCaptionPosition(float x, float y) {
        float clampedX = clampNormalizedPosition(x);
        float clampedY = clampNormalizedPosition(y);
        shortsCaptionX.setValue(clampedX);
        shortsCaptionY.setValue(clampedY);
        QueueItem qItem = selectedQueueItem.getValue();
        if (qItem != null) {
            qItem.setShortsCaptionX(clampedX);
            qItem.setShortsCaptionY(clampedY);
            refreshQueue();
        }
    }

    public void setShortsCaptionScale(float scale) {
        float clampedScale = clampCaptionScale(scale);
        shortsCaptionScale.setValue(clampedScale);
        QueueItem qItem = selectedQueueItem.getValue();
        if (qItem != null) {
            qItem.setShortsCaptionScale(clampedScale);
            refreshQueue();
        }
    }

    public void setSubtitleCaptionPosition(float x, float y) {
        float clampedX = clampNormalizedPosition(x);
        float clampedY = clampNormalizedPosition(y);
        subtitleCaptionX.setValue(clampedX);
        subtitleCaptionY.setValue(clampedY);
        QueueItem qItem = selectedQueueItem.getValue();
        if (qItem != null) {
            qItem.setSubtitleCaptionX(clampedX);
            qItem.setSubtitleCaptionY(clampedY);
            qItem.setSubtitleCaptionPositionAdjusted(true);
            refreshQueue();
        }
    }

    public void setSubtitleCaptionScale(float scale) {
        float clampedScale = clampCaptionScale(scale);
        subtitleCaptionScale.setValue(clampedScale);
        QueueItem qItem = selectedQueueItem.getValue();
        if (qItem != null) {
            qItem.setSubtitleCaptionScale(clampedScale);
            qItem.setSubtitleCaptionPositionAdjusted(true);
            refreshQueue();
        }
    }

    private float clampNormalizedPosition(float value) {
        if (Float.isNaN(value)) return 0.5f;
        return Math.max(0f, Math.min(1f, value));
    }

    private float clampCaptionScale(float value) {
        if (Float.isNaN(value)) return 1f;
        return Math.max(0.5f, Math.min(3f, value));
    }

    public void loadCatalog() {
        try {
            modelManager.loadCatalog();
            refreshModels(currentQuery, currentCheckedChipId);
        } catch (IOException e) {
            generalStatusText.setValue("Error loading model catalog");
        }
    }

    public boolean isModelInstalled(String modelId) {
        return modelManager.isInstalled(modelId);
    }

    public boolean shouldUseCompatibilityMode(VoskModelInfo modelInfo) {
        return modelManager.shouldUseCompatibilityMode(modelInfo);
    }

    public void refreshModels(String query, int checkId) {
        this.currentQuery = query == null ? "" : query;
        this.currentCheckedChipId = checkId;

        List<VoskModelInfo> models = new ArrayList<>(modelManager.search(currentQuery));

        if (checkId == R.id.filterInstalledChip) {
            List<VoskModelInfo> filtered = new ArrayList<>();
            for (VoskModelInfo model : models) {
                if (modelManager.isInstalled(model.getId())) filtered.add(model);
            }
            models = filtered;
        } else if (checkId == R.id.filterMobileChip) {
            List<VoskModelInfo> filtered = new ArrayList<>();
            for (VoskModelInfo model : models) {
                if (model.isMobileRecommended()) filtered.add(model);
            }
            models = filtered;
        } else if (checkId == R.id.filterDownloadingChip) {
            List<VoskModelInfo> filtered = new ArrayList<>();
            String activeId = activeDownloadModelId.getValue();
            for (VoskModelInfo model : models) {
                boolean isDownloading = activeId != null && activeId.equals(model.getId());
                boolean isPartial = modelManager.hasPartialDownload(model.getId());
                if (isDownloading || isPartial) {
                    filtered.add(model);
                }
            }
            models = filtered;
        }

        String downloadingId = activeDownloadModelId.getValue();
        if (downloadingId != null) {
            boolean alreadyInList = false;
            for (VoskModelInfo m : models) {
                if (m.getId().equals(downloadingId)) {
                    alreadyInList = true;
                    break;
                }
            }
            if (!alreadyInList) {
                VoskModelInfo downloadingModel = modelManager.findById(downloadingId);
                if (downloadingModel != null) {
                    models.add(downloadingModel);
                }
            }
        }

        Collections.sort(models, Comparator.comparing(VoskModelInfo::getLanguage)
                .thenComparing(VoskModelInfo::getId));

        catalogModels.setValue(models);
    }

    public VoskModelManager.ModelLoadMode getModelLoadMode(VoskModelInfo modelInfo) {
        return modelManager.getModelLoadMode(modelInfo);
    }

    public void initializeSelectedModel() {
        VoskModelInfo info = modelManager.getSelectedModel();
        selectedModelInfo.setValue(info);
        if (info == null) {
            generalStatusText.setValue("No speech models are available");
            return;
        }

        if (shouldDeferHeavyModelLoad(info)) {
            VoskModelInfo fallbackModelInfo = modelManager.findById(VoskModelManager.DEFAULT_MODEL_ID);
            if (fallbackModelInfo != null) {
                modelManager.selectModel(fallbackModelInfo.getId());
                info = fallbackModelInfo;
                selectedModelInfo.setValue(info);
            }
        }

        modelReady.setValue(false);
        updateSelectedModelViews(info);
        generalStatusText.setValue("Loading speech model...");
        runWhenTaskServiceReady(true, () -> taskService.initializeSelectedModel(false));
    }

    private boolean shouldDeferHeavyModelLoad(VoskModelInfo modelInfo) {
        return modelInfo != null
                && !modelInfo.isBundled()
                && modelManager.getModelLoadMode(modelInfo) == VoskModelManager.ModelLoadMode.FULL_QUALITY
                && (modelInfo.isVeryLarge() || !modelInfo.isMobileRecommended());
    }

    private void updateSelectedModelViews(VoskModelInfo info) {
        if (info == null) return;
        selectedModelInfo.setValue(info);
        String status = info.getId() + " - " + info.getSize();
        if (info.isBundled()) status += " - Bundled";
        else if (modelManager.isInstalled(info.getId())) status += " - Downloaded";
        VoskModelManager.ModelLoadMode loadMode = modelManager.getModelLoadMode(info);
        if (loadMode != VoskModelManager.ModelLoadMode.FULL_QUALITY) {
            status += " - " + loadMode.getLabel();
        }
        modelStatusText.setValue(status);
    }

    public void selectModelInCompatibilityMode(VoskModelInfo modelInfo) {
        modelManager.setModelLoadMode(modelInfo, VoskModelManager.ModelLoadMode.COMPATIBILITY);
        selectModel(modelInfo);
    }

    public void selectModel(VoskModelInfo modelInfo) {
        modelManager.selectModel(modelInfo.getId());
        initializeSelectedModel();
    }

    public void confirmDeleteModel(VoskModelInfo modelInfo) {
        boolean wasSelected = selectedModelInfo.getValue() != null && selectedModelInfo.getValue().getId().equals(modelInfo.getId());
        modelManager.deleteModel(modelInfo.getId());
        if (wasSelected) {
            initializeSelectedModel();
        } else {
            updateSelectedModelViews(modelManager.getSelectedModel());
        }
        loadCatalog();
    }

    public void startModelDownload(VoskModelInfo modelInfo) {
        runWhenTaskServiceReady(true, () -> taskService.startModelDownload(modelInfo));
    }

    public void pauseActiveDownload() {
        runWhenTaskServiceReady(false, () -> taskService.pauseActiveDownload());
    }

    public void cancelActiveDownload() {
        runWhenTaskServiceReady(false, () -> taskService.cancelActiveDownload());
    }

    public void cancelQueuedDownload(String modelId) {
        runWhenTaskServiceReady(false, () -> taskService.cancelQueuedDownload(modelId));
    }

    public boolean shouldShowShortsDialog(List<Uri> uris, RotationResolver rotationResolver) {
        if (settingsPrefs.getBoolean(KEY_SHORTS_DONT_SHOW_AGAIN, false)) {
            return false;
        }
        for (Uri uri : uris) {
            if (rotationResolver.isVertical(uri)) {
                return true;
            }
        }
        return false;
    }

    public void setShortsTranscriptionPreferences(boolean wordByWord, boolean dontShowAgain) {
        settingsPrefs.edit()
                .putBoolean(KEY_SHORTS_MODE_WORD_BY_WORD, wordByWord)
                .putBoolean(KEY_SHORTS_DONT_SHOW_AGAIN, dontShowAgain)
                .apply();
        shortsWordByWordDefault.setValue(wordByWord);
        skipShortsDialog.setValue(dontShowAgain);
    }

    private String generateThumbnail(Uri uri, long itemId) {
        android.media.MediaMetadataRetriever retriever = new android.media.MediaMetadataRetriever();
        try {
            retriever.setDataSource(getApplication(), uri);
            android.graphics.Bitmap bitmap = retriever.getFrameAtTime(1000000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (bitmap == null) {
                bitmap = retriever.getFrameAtTime();
            }
            if (bitmap != null) {
                int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
                int x = (bitmap.getWidth() - size) / 2;
                int y = (bitmap.getHeight() - size) / 2;
                android.graphics.Bitmap cropped = android.graphics.Bitmap.createBitmap(bitmap, x, y, size, size);
                
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(cropped, 150, 150, true);
                
                if (cropped != bitmap) {
                    cropped.recycle();
                }
                
                java.io.File thumbFile = new java.io.File(getApplication().getFilesDir(), "thumb_" + itemId + ".png");
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(thumbFile)) {
                    scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, fos);
                    scaled.recycle();
                    return thumbFile.getAbsolutePath();
                }
            }
        } catch (Exception e) {
            DebugLog.e("MainViewModel", "Error generating thumbnail", e);
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {}
        }
        return "";
    }

    public void addVideosToQueue(List<Uri> uris, DisplayNameResolver nameResolver, RotationResolver rotationResolver) {
        addVideosToQueue(uris, nameResolver, rotationResolver, false);
    }

    public void addVideosToQueue(List<Uri> uris, DisplayNameResolver nameResolver,
                                 RotationResolver rotationResolver, boolean useVad) {
        new Thread(() -> {
            List<QueueItem> newItems = new ArrayList<>();
            boolean wordByWordCaptions = settingsPrefs.getBoolean(KEY_SHORTS_MODE_WORD_BY_WORD, false);
            for (Uri uri : uris) {
                QueueItem item = new QueueItem(uri, nameResolver.resolve(uri));
                item.setShortsVideo(rotationResolver.isVertical(uri) && wordByWordCaptions);
                item.setUseVad(useVad);
                long id = queueStore.addItem(item);
                item.setId(id);
                
                String thumbPath = generateThumbnail(uri, id);
                item.setThumbnailPath(thumbPath);
                
                queueStore.updateItem(item);
                newItems.add(item);
            }
            
            handler.post(() -> {
                List<QueueItem> currentList = queueItems.getValue();
                if (currentList == null) currentList = new ArrayList<>();
                currentList.addAll(0, newItems);
                queueItems.setValue(new ArrayList<>(currentList));
                startQueue();
            });
        }).start();
    }

    public void startQueue() {
        runWhenTaskServiceReady(true, () -> taskService.startQueue());
    }

    public void cancelQueueItem(QueueItem item) {
        if (item == null) return;
        runWhenTaskServiceReady(false, () -> taskService.cancelQueueItem(item));
    }

    public void cancelCurrentQueueItem() {
        runWhenTaskServiceReady(false, () -> taskService.cancelCurrentQueueItem());
    }

    public void retryQueueItem(QueueItem item) {
        item.setStatus(QueueItem.Status.PENDING);
        item.setProgress(0);
        item.setMessage("");
        item.setOutputPath("");
        item.setSrtPath("");
        item.setVttPath("");
        item.setSoftVideoPath("");
        item.setHardVideoPath("");
        item.setPreviewText("");
        item.setSubtitles(new ArrayList<>());
        item.setTranslationSourceLanguage("");
        item.setTranslationTargetLanguage("");
        item.setTranslationStatus("");
        refreshQueue();
        startQueue();
    }

    public void removeQueueItem(QueueItem item) {
        boolean removingActiveItem = isSameQueueItem(item, activeQueueItem)
                || item.getStatus() == QueueItem.Status.PROCESSING
                || item.getStatus() == QueueItem.Status.TRANSLATING;
        if (removingActiveItem) {
            removedActiveQueueItemIds.add(item.getId());
        }

        List<QueueItem> current = queueItems.getValue();
        if (current != null) {
            removeQueueItemFromList(current, item);
            queueStore.deleteItem(item.getId());
            queueItems.setValue(new ArrayList<>(current));
        }
        if (item == selectedQueueItem.getValue()) {
            clearPreview();
        }
        if (removingActiveItem) {
            runWhenTaskServiceReady(false, () -> {
                taskService.addRemovedActiveQueueItemId(item.getId());
                taskService.cancelCurrentQueueItem();
            });
        } else {
            refreshQueue();
        }
    }

    public void removeSelectedQueueItems() {
        List<QueueItem> current = queueItems.getValue();
        if (current != null) {
            List<QueueItem> toRemove = new ArrayList<>();
            List<Long> removedActiveIds = new ArrayList<>();
            boolean removingActiveItem = false;
            for (QueueItem item : current) {
                if (item.isSelected()) {
                    toRemove.add(item);
                }
            }
            if (!toRemove.isEmpty()) {
                for (QueueItem item : toRemove) {
                    if (isSameQueueItem(item, activeQueueItem)
                            || item.getStatus() == QueueItem.Status.PROCESSING
                            || item.getStatus() == QueueItem.Status.TRANSLATING) {
                        removingActiveItem = true;
                        removedActiveQueueItemIds.add(item.getId());
                        removedActiveIds.add(item.getId());
                    }
                    removeQueueItemFromList(current, item);
                    queueStore.deleteItem(item.getId());
                    if (item == selectedQueueItem.getValue()) {
                        clearPreview();
                    }
                }
                queueItems.setValue(new ArrayList<>(current));
                if (removingActiveItem) {
                    runWhenTaskServiceReady(false, () -> {
                        for (Long id : removedActiveIds) {
                            taskService.addRemovedActiveQueueItemId(id);
                        }
                        taskService.cancelCurrentQueueItem();
                    });
                    return;
                }
            }
        }
        refreshQueue();
    }

    private void removeQueueItemFromList(List<QueueItem> items, QueueItem itemToRemove) {
        if (items == null || itemToRemove == null) {
            return;
        }
        for (int i = items.size() - 1; i >= 0; i--) {
            if (isSameQueueItem(items.get(i), itemToRemove)) {
                items.remove(i);
            }
        }
    }

    private boolean isSameQueueItem(QueueItem first, QueueItem second) {
        return first != null && second != null && first.getId() == second.getId();
    }

    private boolean isRemovedActiveQueueItem(QueueItem item) {
        return item != null && removedActiveQueueItemIds.contains(item.getId());
    }

    private void finishRemovedActiveQueueItem(QueueItem item) {
        removedActiveQueueItemIds.remove(item.getId());
        if (isSameQueueItem(activeQueueItem, item)) {
            activeQueueItem = null;
        }
        queueCancelRequested = false;
        queueRunning.setValue(false);
        refreshQueue();
        startQueue();
    }

    private void refreshQueue() {
        List<QueueItem> current = queueItems.getValue();
        if (current == null) return;
        for (QueueItem item : current) {
            queueStore.updateItem(item);
        }
        queueItems.setValue(new ArrayList<>(current));
    }

    public void updateMovedExportPath(String oldPath, String newPath) {
        if (oldPath == null || newPath == null) {
            return;
        }
        exportStore.updatePath(oldPath, new File(newPath), new File(ApplicationPath.applicationPath(getApplication())));
        List<QueueItem> current = queueItems.getValue();
        if (current == null) {
            return;
        }
        boolean changed = false;
        for (QueueItem item : current) {
            if (oldPath.equals(item.getOutputPath())) {
                item.setOutputPath(newPath);
                changed = true;
            }
            if (oldPath.equals(item.getSrtPath())) {
                item.setSrtPath(newPath);
                changed = true;
            }
            if (oldPath.equals(item.getVttPath())) {
                item.setVttPath(newPath);
                changed = true;
            }
            if (oldPath.equals(item.getSoftVideoPath())) {
                item.setSoftVideoPath(newPath);
                changed = true;
            }
            if (oldPath.equals(item.getHardVideoPath())) {
                item.setHardVideoPath(newPath);
                changed = true;
            }
        }
        if (changed) {
            refreshQueue();
        }
    }

    private void registerExport(String filePath, String type, Uri sourceVideoUri, String sourceVideoName,
                                String exportKind, String format) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return;
        }
        File file = new File(filePath);
        exportStore.addFile(file,
                new File(ApplicationPath.applicationPath(getApplication())),
                type,
                selectedModelInfo.getValue(),
                sourceVideoUri == null ? "" : sourceVideoUri.toString(),
                sourceVideoName,
                exportKind,
                format);
    }

    public String getThumbnailPathForUri(String sourceVideoUri) {
        if (sourceVideoUri == null || sourceVideoUri.isEmpty()) {
            return "";
        }
        List<QueueItem> items = queueItems.getValue();
        if (items != null) {
            for (QueueItem item : items) {
                if (item.getVideoUri() != null && sourceVideoUri.equals(item.getVideoUri().toString())) {
                    return item.getThumbnailPath();
                }
            }
        }
        return "";
    }

    private String getPreviewTextHelper(List<SubtitleGenerator.SubtitleEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return "";
        }
        int start = Math.max(0, entries.size() - 2);
        StringBuilder builder = new StringBuilder();
        for (int i = start; i < entries.size(); i++) {
            if (builder.length() > 0) builder.append(" ");
            builder.append(entries.get(i).getText());
        }
        return builder.toString();
    }

    public void openQueueItemPreview(QueueItem item) {
        selectedQueueItem.setValue(item);
        currentVideoUri.setValue(item.getVideoUri());
        subtitleEntries.setValue(item.getSubtitles());
        shortsPreviewMode.setValue(item.isShortsVideo());
        shortsCaptionX.setValue(item.getShortsCaptionX());
        shortsCaptionY.setValue(item.getShortsCaptionY());
        shortsCaptionScale.setValue(item.getShortsCaptionScale());
        subtitleCaptionX.setValue(item.getSubtitleCaptionX());
        subtitleCaptionY.setValue(item.getSubtitleCaptionY());
        subtitleCaptionScale.setValue(item.getSubtitleCaptionScale());
        
        navigateToPreviewTrigger.setValue(true);
    }

    public void updateQueueItemVideoUri(QueueItem item, Uri newUri) {
        if (item != null && newUri != null) {
            item.setVideoUri(newUri);
            queueStore.updateItem(item);
            
            new Thread(() -> {
                String thumbPath = generateThumbnail(newUri, item.getId());
                item.setThumbnailPath(thumbPath);
                queueStore.updateItem(item);
                
                handler.post(() -> {
                    List<QueueItem> current = queueItems.getValue();
                    if (current != null) {
                        queueItems.setValue(new ArrayList<>(current));
                    }
                });
            }).start();

            QueueItem activePreview = selectedQueueItem.getValue();
            if (activePreview != null && activePreview.getId() == item.getId()) {
                currentVideoUri.setValue(newUri);
            }
        }
    }

    public void clearPreview() {
        selectedQueueItem.setValue(null);
        currentVideoUri.setValue(null);
        subtitleEntries.setValue(new ArrayList<>());
        shortsPreviewMode.setValue(false);
        shortsCaptionX.setValue(0.5f);
        shortsCaptionY.setValue(0.5f);
        shortsCaptionScale.setValue(1f);
        subtitleCaptionX.setValue(0.5f);
        subtitleCaptionY.setValue(0.88f);
        subtitleCaptionScale.setValue(1f);
    }

    public void persistCurrentPreviewEdits(List<SubtitleGenerator.SubtitleEntry> currentSubtitles) {
        QueueItem qItem = selectedQueueItem.getValue();
        if (qItem != null) {
            qItem.setSubtitles(currentSubtitles);
            qItem.setPreviewText(getPreviewTextHelper(currentSubtitles));
            refreshQueue();
        }
    }

    public void updateSubtitle(int position, String newText) {
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (entries != null && position >= 0 && position < entries.size()) {
            entries.get(position).setText(newText);
            subtitleEntries.setValue(new ArrayList<>(entries));
            persistCurrentPreviewEdits(entries);
        }
    }

    public void updateSubtitle(int position, String originalText, String translationText) {
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (entries != null && position >= 0 && position < entries.size()) {
            entries.get(position).setText(originalText);
            entries.get(position).setTranslationText(translationText);
            subtitleEntries.setValue(new ArrayList<>(entries));
            persistCurrentPreviewEdits(entries);
        }
    }

    public void deleteSubtitle(int position) {
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (entries != null && position >= 0 && position < entries.size()) {
            entries.remove(position);
            for (int i = position; i < entries.size(); i++) {
                entries.get(i).setNumber(i + 1);
            }
            subtitleEntries.setValue(new ArrayList<>(entries));
            persistCurrentPreviewEdits(entries);
        }
    }

    public void mergeSelectedSubtitles(Set<Integer> selectedPositions) {
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (entries == null || selectedPositions.size() < 2) return;

        List<Integer> sortedPositions = new ArrayList<>(selectedPositions);
        Collections.sort(sortedPositions);
        int startPosition = sortedPositions.get(0);
        int endPosition = sortedPositions.get(sortedPositions.size() - 1);

        SubtitleGenerator.SubtitleEntry mergedEntry = entries.get(startPosition);
        StringBuilder mergedText = new StringBuilder(mergedEntry.getText());
        StringBuilder mergedTranslation = new StringBuilder(mergedEntry.getTranslationText());
        List<WordTiming> mergedWords = new ArrayList<>(mergedEntry.getWords());

        for (int i = startPosition + 1; i <= endPosition; i++) {
            mergedText.append(" ").append(entries.get(i).getText());
            if (entries.get(i).hasTranslation()) {
                if (mergedTranslation.length() > 0) mergedTranslation.append(" ");
                mergedTranslation.append(entries.get(i).getTranslationText());
            }
            mergedWords.addAll(entries.get(i).getWords());
        }

        mergedEntry.setText(mergedText.toString());
        mergedEntry.setTranslationText(mergedTranslation.toString());
        mergedEntry.setEndTime(entries.get(endPosition).getEndTime());
        mergedEntry.setWords(mergedWords);

        for (int i = endPosition; i > startPosition; i--) {
            entries.remove(i);
        }

        for (int i = startPosition; i < entries.size(); i++) {
            entries.get(i).setNumber(i + 1);
        }

        subtitleEntries.setValue(new ArrayList<>(entries));
        persistCurrentPreviewEdits(entries);
    }

    public void deleteSelectedSubtitles(Set<Integer> selectedPositions) {
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (entries == null) return;

        List<Integer> sortedPositions = new ArrayList<>(selectedPositions);
        Collections.sort(sortedPositions, Collections.reverseOrder());

        for (int position : sortedPositions) {
            entries.remove(position);
        }

        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setNumber(i + 1);
        }

        subtitleEntries.setValue(new ArrayList<>(entries));
        persistCurrentPreviewEdits(entries);
    }

    public void saveSubtitlesInFormat(String format, SubtitleGenerator.SubtitleSaveCallback callback) {
        saveSubtitlesInFormat(format, null, callback);
    }

    public void saveSubtitlesInFormat(String format, File outputDir, SubtitleGenerator.SubtitleSaveCallback callback) {
        saveSubtitlesInFormat(format, outputDir, SubtitleGenerator.SubtitleLayerMode.ORIGINAL, callback);
    }

    public void saveSubtitlesInFormat(String format, File outputDir, SubtitleGenerator.SubtitleLayerMode layerMode,
                                      SubtitleGenerator.SubtitleSaveCallback callback) {
        Uri videoUri = currentVideoUri.getValue();
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (videoUri == null || entries == null || entries.isEmpty()) {
            callback.onError("No video or subtitles available to save");
            return;
        }

        runWhenTaskServiceReady(true, () -> taskService.savePreviewSubtitles(entries, format, videoUri, outputDir, selectedModelInfo.getValue(), layerMode,
                new SubtitleGenerator.SubtitleSaveCallback() {
                    @Override
                    public void onSubtitlesSaved(String filePath) {
                        handler.post(() -> {
                            QueueItem qItem = selectedQueueItem.getValue();
                            if (qItem != null) {
                                String f = format.toLowerCase(Locale.getDefault());
                                if ("srt".equals(f) && layerMode == SubtitleGenerator.SubtitleLayerMode.ORIGINAL) qItem.setSrtPath(filePath);
                                if ("vtt".equals(f) && layerMode == SubtitleGenerator.SubtitleLayerMode.ORIGINAL) qItem.setVttPath(filePath);
                                qItem.setOutputPath(filePath);
                                refreshQueue();
                            }
                            callback.onSubtitlesSaved(filePath);
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        handler.post(() -> callback.onError(errorMessage));
                    }
                }));
    }

    public void exportVideoWithSubtitles(boolean burnSubtitles, String fontName, SubtitleGenerator.VideoExportCallback callback) {
        exportVideoWithSubtitles(burnSubtitles, fontName, false, callback);
    }

    public void exportVideoWithSubtitles(boolean burnSubtitles, String fontName, boolean forceMp4SoftSubtitles,
                                         SubtitleGenerator.VideoExportCallback callback) {
        exportVideoWithSubtitles(burnSubtitles, fontName, forceMp4SoftSubtitles, null, callback);
    }

    public void exportVideoWithSubtitles(boolean burnSubtitles, String fontName, boolean forceMp4SoftSubtitles,
                                         File outputDir, SubtitleGenerator.VideoExportCallback callback) {
        exportVideoWithSubtitles(burnSubtitles, fontName, forceMp4SoftSubtitles, outputDir,
                SubtitleGenerator.SubtitleLayerMode.ORIGINAL, callback);
    }

    public void exportVideoWithSubtitles(boolean burnSubtitles, String fontName, boolean forceMp4SoftSubtitles,
                                         File outputDir, SubtitleGenerator.SubtitleLayerMode layerMode,
                                         SubtitleGenerator.VideoExportCallback callback) {
        Uri videoUri = currentVideoUri.getValue();
        List<SubtitleGenerator.SubtitleEntry> entries = subtitleEntries.getValue();
        if (videoUri == null || entries == null || entries.isEmpty()) {
            callback.onError("No video or subtitles available to export");
            return;
        }

        SubtitleGenerator.ShortsSubtitleStyle shortsStyle = getSelectedShortsSubtitleStyle();
        runWhenTaskServiceReady(true, () -> taskService.exportPreviewVideo(videoUri, entries, burnSubtitles, fontName,
                shortsStyle, forceMp4SoftSubtitles, outputDir, selectedModelInfo.getValue(), layerMode, new SubtitleGenerator.VideoExportCallback() {
                    @Override
                    public void onVideoExported(String filePath) {
                        handler.post(() -> {
                            QueueItem qItem = selectedQueueItem.getValue();
                            if (qItem != null) {
                                if (burnSubtitles) qItem.setHardVideoPath(filePath);
                                else qItem.setSoftVideoPath(filePath);
                                refreshQueue();
                            }
                            callback.onVideoExported(filePath);
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        handler.post(() -> callback.onError(errorMessage));
                    }

                    @Override
                    public void onProgressUpdate(int progress) {
                        handler.post(() -> callback.onProgressUpdate(progress));
                    }
                }));
    }

    private SubtitleGenerator.ShortsSubtitleStyle getSelectedShortsSubtitleStyle() {
        QueueItem item = selectedQueueItem.getValue();
        return getShortsSubtitleStyle(item);
    }

    private SubtitleGenerator.ShortsSubtitleStyle getShortsSubtitleStyle(QueueItem item) {
        if (item == null || !item.isShortsVideo()) {
            if (item == null || !item.isSubtitleCaptionPositionAdjusted()) {
                return null;
            }
            return new SubtitleGenerator.ShortsSubtitleStyle(
                    item.getSubtitleCaptionX(),
                    item.getSubtitleCaptionY(),
                    30f * item.getSubtitleCaptionScale(),
                    false,
                    false,
                    false);
        }
        Float size = shortsCaptionSize.getValue();
        Boolean uppercase = shortsUppercase.getValue();
        return new SubtitleGenerator.ShortsSubtitleStyle(
                item.getShortsCaptionX(),
                item.getShortsCaptionY(),
                (size == null ? 30f : size) * item.getShortsCaptionScale(),
                Boolean.TRUE.equals(uppercase),
                true,
                true);
    }

    public void saveSubtitlesForQueueItem(QueueItem item, String format, SubtitleGenerator.SubtitleSaveCallback callback) {
        saveSubtitlesForQueueItem(item, format, null, callback);
    }

    public void translateQueueItem(QueueItem item, SubtitleGenerator.TranslationCallback callback) {
        if (item == null || item.getSubtitles().isEmpty()) {
            callback.onError("No subtitles available to translate");
            return;
        }
        String sourceLanguage = settingsPrefs.getString(KEY_TRANSLATION_SOURCE_LANGUAGE, "auto");
        if ("auto".equalsIgnoreCase(sourceLanguage) && !item.getTranslationSourceLanguage().isEmpty()) {
            sourceLanguage = item.getTranslationSourceLanguage();
        }
        String effectiveSourceLanguage = sourceLanguage;
        runWhenTaskServiceReady(true, () -> taskService.translateQueueItem(item,
                effectiveSourceLanguage,
                settingsPrefs.getString(KEY_TRANSLATION_TARGET_LANGUAGE, "en"),
                callback));
    }

    public void saveSubtitlesForQueueItem(QueueItem item, String format, File outputDir,
                                          SubtitleGenerator.SubtitleSaveCallback callback) {
        saveSubtitlesForQueueItem(item, format, outputDir, SubtitleGenerator.SubtitleLayerMode.ORIGINAL, callback);
    }

    public void saveSubtitlesForQueueItem(QueueItem item, String format, File outputDir,
                                          SubtitleGenerator.SubtitleLayerMode layerMode,
                                          SubtitleGenerator.SubtitleSaveCallback callback) {
        Uri videoUri = item.getVideoUri();
        List<SubtitleGenerator.SubtitleEntry> entries = item.getSubtitles();
        if (videoUri == null || entries == null || entries.isEmpty()) {
            callback.onError("No video or subtitles available to save");
            return;
        }
        runWhenTaskServiceReady(true, () -> taskService.saveSubtitlesForQueueItem(item, format, outputDir, selectedModelInfo.getValue(), layerMode, callback));
    }

    public void exportVideoForQueueItem(QueueItem item, boolean burnSubtitles, String fontName, SubtitleGenerator.VideoExportCallback callback) {
        exportVideoForQueueItem(item, burnSubtitles, fontName, false, callback);
    }

    public void exportVideoForQueueItem(QueueItem item, boolean burnSubtitles, String fontName,
                                        boolean forceMp4SoftSubtitles,
                                        SubtitleGenerator.VideoExportCallback callback) {
        exportVideoForQueueItem(item, burnSubtitles, fontName, forceMp4SoftSubtitles, null, callback);
    }

    public void exportVideoForQueueItem(QueueItem item, boolean burnSubtitles, String fontName,
                                        boolean forceMp4SoftSubtitles, File outputDir,
                                        SubtitleGenerator.VideoExportCallback callback) {
        exportVideoForQueueItem(item, burnSubtitles, fontName, forceMp4SoftSubtitles, outputDir,
                SubtitleGenerator.SubtitleLayerMode.ORIGINAL, callback);
    }

    public void exportVideoForQueueItem(QueueItem item, boolean burnSubtitles, String fontName,
                                        boolean forceMp4SoftSubtitles, File outputDir,
                                        SubtitleGenerator.SubtitleLayerMode layerMode,
                                        SubtitleGenerator.VideoExportCallback callback) {
        Uri videoUri = item.getVideoUri();
        List<SubtitleGenerator.SubtitleEntry> entries = item.getSubtitles();
        if (videoUri == null || entries == null || entries.isEmpty()) {
            callback.onError("No video or subtitles available to export");
            return;
        }

        SubtitleGenerator.ShortsSubtitleStyle shortsStyle = getShortsSubtitleStyle(item);
        runWhenTaskServiceReady(true, () -> taskService.exportVideoForQueueItem(item, burnSubtitles, fontName,
                shortsStyle, forceMp4SoftSubtitles, outputDir, selectedModelInfo.getValue(), layerMode, callback));
    }

    public void batchSaveSubtitles(String format, SubtitleGenerator.SubtitleSaveCallback callback) {
        batchSaveSubtitles(format, null, callback);
    }

    public void batchSaveSubtitles(String format, File outputDir, SubtitleGenerator.SubtitleSaveCallback callback) {
        List<QueueItem> list = queueItems.getValue();
        if (list == null || list.isEmpty()) {
            callback.onError("No videos in the queue");
            return;
        }

        boolean hasSelection = false;
        for (QueueItem item : list) {
            if (item.isSelected()) {
                hasSelection = true;
                break;
            }
        }

        List<QueueItem> completedItems = new ArrayList<>();
        for (QueueItem item : list) {
            if (item.getStatus() == QueueItem.Status.COMPLETED && !item.getSubtitles().isEmpty()) {
                if (!hasSelection || item.isSelected()) {
                    completedItems.add(item);
                }
            }
        }

        if (completedItems.isEmpty()) {
            callback.onError(hasSelection ? "No completed selected items with subtitles to export" : "No completed items with subtitles to export");
            return;
        }

        runWhenTaskServiceReady(true, () -> taskService.batchSaveSubtitles(completedItems, format, outputDir, selectedModelInfo.getValue(), callback));
    }

    public void batchExportVideos(boolean burnSubtitles, String fontName, SubtitleGenerator.VideoExportCallback callback) {
        batchExportVideos(burnSubtitles, fontName, null, callback);
    }

    public void batchExportVideos(boolean burnSubtitles, String fontName, File outputDir,
                                  SubtitleGenerator.VideoExportCallback callback) {
        List<QueueItem> list = queueItems.getValue();
        if (list == null || list.isEmpty()) {
            callback.onError("No videos in the queue");
            return;
        }

        boolean hasSelection = false;
        for (QueueItem item : list) {
            if (item.isSelected()) {
                hasSelection = true;
                break;
            }
        }

        List<QueueItem> completedItems = new ArrayList<>();
        for (QueueItem item : list) {
            if (item.getStatus() == QueueItem.Status.COMPLETED && !item.getSubtitles().isEmpty()) {
                if (!hasSelection || item.isSelected()) {
                    completedItems.add(item);
                }
            }
        }

        if (completedItems.isEmpty()) {
            callback.onError(hasSelection ? "No completed selected items with subtitles to export" : "No completed items with subtitles to export");
            return;
        }

        runWhenTaskServiceReady(true, () -> taskService.batchExportVideos(completedItems, burnSubtitles, fontName,
                outputDir, selectedModelInfo.getValue(), this::getShortsSubtitleStyle, callback));
    }

    private String getDisplayNameHelper(Uri uri) {
        try (android.database.Cursor cursor = getApplication().getContentResolver().query(uri, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) {
        }
        return "Video";
    }

    @Override
    protected void onCleared() {
        if (taskServiceBound && taskService != null) {
            taskService.removeListener(taskListener);
            getApplication().unbindService(taskServiceConnection);
            taskServiceBound = false;
            taskServiceBindingRequested = false;
            taskService = null;
        }
        stopRamUsagePolling();
        super.onCleared();
    }

    private Runnable ramPollRunnable;

    private void startRamUsagePolling() {
        ramPollRunnable = new Runnable() {
            @Override
            public void run() {
                updateRamUsage();
                handler.postDelayed(this, 2500);
            }
        };
        handler.post(ramPollRunnable);
    }

    private void stopRamUsagePolling() {
        if (ramPollRunnable != null) {
            handler.removeCallbacks(ramPollRunnable);
            ramPollRunnable = null;
        }
    }

    private void updateRamUsage() {
        try {
            long javaHeap = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
            long nativeHeap = android.os.Debug.getNativeHeapAllocatedSize();
            double totalMb = (javaHeap + nativeHeap) / (1024.0 * 1024.0);
            ramUsage.postValue(String.format(Locale.getDefault(), "RAM: %.1f MB", totalMb));
        } catch (Exception ignored) {
            try {
                long usedBytes = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
                double heapMb = usedBytes / (1024.0 * 1024.0);
                ramUsage.postValue(String.format(Locale.getDefault(), "RAM: %.1f MB", heapMb));
            } catch (Exception ignoredInner) {
            }
        }
    }

    public List<File> getExistingExportsForVideo(Uri videoUri) {
        if (videoUri == null) return new ArrayList<>();
        return exportStore.getExistingExportsForVideo(videoUri.toString());
    }

    public void deleteExportsForVideo(Uri videoUri) {
        if (videoUri == null) return;
        exportStore.deleteExportsForVideo(videoUri.toString());
    }
}
