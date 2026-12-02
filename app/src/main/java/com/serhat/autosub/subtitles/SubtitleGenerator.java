package com.serhat.autosub.subtitles;

import android.content.Context;
import android.net.Uri;
import com.serhat.autosub.models.VoskModelInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SubtitleGenerator {
    public static final int DEFAULT_MAX_WORDS_PER_SUBTITLE = 10;
    public static final int MIN_WORDS_PER_SUBTITLE = 3;
    public static final int MAX_WORDS_PER_SUBTITLE_LIMIT = 25;
    public static final boolean DEFAULT_KEEP_SENTENCES_TOGETHER = true;
    public static final String VAD_MODEL_WEBRTC = "webrtc";
    public static final String VAD_MODEL_SILERO = "silero";
    public static final String VAD_AGGRESSIVENESS_NORMAL = "normal";
    public static final String VAD_AGGRESSIVENESS_AGGRESSIVE = "aggressive";
    public static final String VAD_AGGRESSIVENESS_VERY_AGGRESSIVE = "very_aggressive";
    public static final int PROGRESS_PREPARING_AUDIO = -2;
    public static final int PROGRESS_DETECTING_LANGUAGE = -3;
    public static final int PROGRESS_TRANSLATING = -4;

    public interface ModelInitCallback { void onModelInitialized(); void onError(String errorMessage); }
    public interface SubtitleGenerationCallback {
        void onPartialSubtitlesGenerated(List<SubtitleEntry> partialSubtitles);
        void onSubtitlesGenerated(List<SubtitleEntry> entries);
        void onError(String errorMessage);
        void onProgressUpdate(int progress);
        void onCancelled();
    }
    public interface SubtitleSaveCallback { void onSubtitlesSaved(String filePath); void onError(String errorMessage); }
    public interface VideoExportCallback { void onVideoExported(String filePath); void onError(String errorMessage); void onProgressUpdate(int progress); }
    public interface TranslationCallback {
        void onTranslated(List<SubtitleEntry> subtitleEntries, String resolvedSourceLanguage, String resolvedTargetLanguage);
        void onError(String errorMessage);
        void onProgressUpdate(int progress);
    }

    // MANTIDO O "DOUBLE" ORIGINAL
    public enum SubtitleLayerMode { ORIGINAL, TRANSLATION, DOUBLE, BILINGUAL }
    public enum CondensedOutputMode { VIDEO, SRT, VTT }

    public static class ShortsSubtitleStyle {
        public final float x, y, size;
        public final boolean uppercase, wordByWord, isShorts;
        public ShortsSubtitleStyle(float x, float y, float size, boolean uppercase, boolean wordByWord, boolean isShorts) {
            this.x = x; this.y = y; this.size = size; this.uppercase = uppercase; this.wordByWord = wordByWord; this.isShorts = isShorts;
        }
    }

    // MANTIDA A ESTRUTURA COM STRING PARA O TEMPO (Como o PreviewFragment espera)
    public static class SubtitleEntry {
        private int number; 
        private String startTime; 
        private String endTime; 
        private String text; 
        private String translationText; 
        private List<WordTiming> words;
        
        public SubtitleEntry(int number, String startTime, String endTime, String text, List<WordTiming> words) {
            this.number = number; 
            this.startTime = startTime; 
            this.endTime = endTime; 
            this.text = text;
            this.words = words != null ? words : new ArrayList<>(); 
            this.translationText = "";
        }
        
        public int getNumber() { return number; } 
        public void setNumber(int number) { this.number = number; }
        public String getStartTime() { return startTime; } 
        public void setStartTime(String startTime) { this.startTime = startTime; }
        public String getEndTime() { return endTime; } 
        public void setEndTime(String endTime) { this.endTime = endTime; }
        public String getText() { return text; } 
        public void setText(String text) { this.text = text; }
        public String getTranslationText() { return translationText; } 
        public void setTranslationText(String translationText) { this.translationText = translationText; }
        public boolean hasTranslation() { return translationText != null && !translationText.isEmpty(); }
        public List<WordTiming> getWords() { return words; } 
        public void setWords(List<WordTiming> words) { this.words = words; }
    }

    public SubtitleGenerator(Context context) {}
    public void release() {}
    public void initModel(VoskModelInfo modelInfo, ModelInitCallback callback) { if (callback != null) callback.onModelInitialized(); }
    public void unloadModel() {}
    public void setMaxWordsPerSubtitle(int maxWords) {}
    public void setKeepSentencesTogether(boolean keep) {}
    public void setSuppressWhisperSdh(boolean suppress) {}
    public void setWhisperVadEnabled(boolean enabled) {}
    public void setWhisperVadModel(String model) {}
    public void setWhisperVadAggressiveness(String agg) {}
    public void setWhisperLanguage(String lang) {}
    public void setWhisperThreadCount(int count) {}
    public void setWordByWordMode(boolean enabled) {}
    public void setTranslationSettings(boolean enabled, String source, String target) {}
    
    // MÉTODO CORRIGIDO PARA RETORNAR O TIPO ESPERADO
    public VoskModelInfo getCurrentModelInfo() { return null; } 
    
    public String getResolvedTranslationSourceLanguage() { return "auto"; }
    public String getTranslationTargetLanguage() { return "en"; }
    public static String getDefaultTranslationTargetLanguage() { return "en"; }
    public static boolean hasTranslatedSubtitles(List<SubtitleEntry> entries) { return false; }
    public static boolean isScanningSpeechProgress(int progress) { return false; }
    public void cancelGeneration() {}
    
    public void generateSubtitles(Uri videoUri, String audioPath, SubtitleGenerationCallback callback) {
        if (callback != null) callback.onError("Função de geração de legenda precisa ser reimplementada com Whisper");
    }
    
    public void saveSubtitlesToFile(List<SubtitleEntry> entries, String format, Uri videoUri, File outputDir, SubtitleLayerMode layerMode, SubtitleSaveCallback callback) {
        if (callback != null) callback.onError("Função de salvar precisa ser reimplementada");
    }
    
    public void saveSubtitlesToFile(List<SubtitleEntry> entries, String format, Uri videoUri, SubtitleSaveCallback callback) {
        saveSubtitlesToFile(entries, format, videoUri, null, SubtitleLayerMode.ORIGINAL, callback);
    }
    
    public void exportVideoWithSubtitles(Uri videoUri, List<SubtitleEntry> entries, boolean burn, String fontName, ShortsSubtitleStyle style, boolean forceMp4, File outputDir, SubtitleLayerMode layerMode, VideoExportCallback callback) {
        if (callback != null) callback.onError("Função de exportar vídeo precisa ser reimplementada");
    }
    
    public void exportCondensedVideo(Uri videoUri, List<SubtitleEntry> entries, boolean useVad, boolean removeSilence, long start, long end, float crop, File outputDir, String prefix, CondensedOutputMode mode, SubtitleLayerMode layerMode, VideoExportCallback callback) {
        if (callback != null) callback.onError("Função de exportar condensado precisa ser reimplementada");
    }
    
    public void translateExistingSubtitles(List<SubtitleEntry> entries, TranslationCallback callback) {
        if (callback != null) callback.onError("Tradução precisa ser reimplementada");
    }
}
