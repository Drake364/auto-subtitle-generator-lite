package com.serhat.autosub.ui.generate;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.serhat.autosub.R;
import com.serhat.autosub.databinding.ItemQueueBinding;
import com.serhat.autosub.queue.QueueItem;

import java.util.ArrayList;
import java.util.List;

public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.QueueViewHolder> {

    public interface QueueActionListener {
        void onRetry(QueueItem item);
        void onRemove(QueueItem item);
        void onCancel(QueueItem item);
        void onExportVideo(QueueItem item);
        void onExportSubtitle(QueueItem item);
        void onShare(QueueItem item);
        void onPlay(QueueItem item);
        void onPreview(QueueItem item);
        void onTranslate(QueueItem item);
        void onCreateShorts(QueueItem item);
        void onTalkOnly(QueueItem item);
        void onRemoveSilence(QueueItem item);
        void onSelectionChanged();
        void onLongPress(QueueItem item);
    }

    private List<QueueItem> items = new ArrayList<>();
    private QueueActionListener listener;
    private boolean selectionMode = false;

    public void setItems(List<QueueItem> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setListener(QueueActionListener listener) {
        this.listener = listener;
    }

    public void setSelectionMode(boolean enabled) {
        this.selectionMode = enabled;
        if (!enabled) {
            for (QueueItem item : items) {
                item.setSelected(false);
            }
        }
        notifyDataSetChanged();
    }

    public int getSelectedCount() {
        int count = 0;
        for (QueueItem item : items) {
            if (item.isSelected()) count++;
        }
        return count;
    }

    public void selectAllVisible() {
        for (QueueItem item : items) {
            item.setSelected(true);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QueueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemQueueBinding binding = ItemQueueBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new QueueViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull QueueViewHolder holder, int position) {
        QueueItem item = items.get(position);
        ItemQueueBinding binding = holder.binding;

        binding.queueTitleTV.setText(item.getDisplayName());
        binding.queueStatusTV.setText(item.getMessage());
        
        // Progresso
        if (item.getProgress() >= 0) {
            binding.queueProgress.setVisibility(View.VISIBLE);
            binding.queueProgress.setProgress(item.getProgress());
        } else {
            binding.queueProgress.setVisibility(View.GONE);
        }

        // Lógica de Seleção
        binding.queueSelectCB.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        binding.queueSelectCB.setOnCheckedChangeListener(null);
        binding.queueSelectCB.setChecked(item.isSelected());
        binding.queueSelectCB.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setSelected(isChecked);
            if (listener != null) listener.onSelectionChanged();
        });

        // Visibilidade dos botões baseada no status
        boolean isProcessing = item.getStatus() == QueueItem.Status.PROCESSING || item.getStatus() == QueueItem.Status.EXPORTING || item.getStatus() == QueueItem.Status.TRANSLATING;
        boolean isCompleted = item.getStatus() == QueueItem.Status.COMPLETED;
        boolean isFailed = item.getStatus() == QueueItem.Status.FAILED || item.getStatus() == QueueItem.Status.CANCELLED;

        binding.queueCancelBT.setVisibility(isProcessing ? View.VISIBLE : View.GONE);
        binding.queueRetryBT.setVisibility(isFailed ? View.VISIBLE : View.GONE);
        binding.queueExportVideoBT.setVisibility(isCompleted ? View.VISIBLE : View.GONE);
        binding.queueExportSubtitleBT.setVisibility(isCompleted ? View.VISIBLE : View.GONE);
        binding.queuePlayBT.setVisibility(isCompleted ? View.VISIBLE : View.GONE);
        binding.queueShareBT.setVisibility(isCompleted ? View.VISIBLE : View.GONE);
        
        // Botão de Shorts (Mantido para a interface original, mas com o listener de aviso)
        binding.queueCreateShortsBT.setVisibility(isCompleted ? View.VISIBLE : View.GONE);

        // Listeners
        binding.queueCancelBT.setOnClickListener(v -> { if (listener != null) listener.onCancel(item); });
        binding.queueRetryBT.setOnClickListener(v -> { if (listener != null) listener.onRetry(item); });
        binding.queueRemoveBT.setOnClickListener(v -> { if (listener != null) listener.onRemove(item); });
        binding.queueExportVideoBT.setOnClickListener(v -> { if (listener != null) listener.onExportVideo(item); });
        binding.queueExportSubtitleBT.setOnClickListener(v -> { if (listener != null) listener.onExportSubtitle(item); });
        binding.queueShareBT.setOnClickListener(v -> { if (listener != null) listener.onShare(item); });
        binding.queuePlayBT.setOnClickListener(v -> { if (listener != null) listener.onPlay(item); });
        binding.queueEditBT.setOnClickListener(v -> { if (listener != null) listener.onPreview(item); });
        binding.queueTranslateBT.setOnClickListener(v -> { if (listener != null) listener.onTranslate(item); });
        binding.queueCreateShortsBT.setOnClickListener(v -> { if (listener != null) listener.onCreateShorts(item); });

        holder.itemView.setOnClickListener(v -> {
            if (selectionMode) {
                binding.queueSelectCB.setChecked(!binding.queueSelectCB.isChecked());
            } else {
                if (listener != null) listener.onPreview(item);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (!selectionMode && listener != null) {
                listener.onLongPress(item);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class QueueViewHolder extends RecyclerView.ViewHolder {
        public final ItemQueueBinding binding;
        public QueueViewHolder(ItemQueueBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
