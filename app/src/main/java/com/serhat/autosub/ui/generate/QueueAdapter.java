package com.serhat.autosub.ui.generate;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.serhat.autosub.databinding.ItemQueueBinding;
import com.serhat.autosub.queue.QueueItem;
import java.util.ArrayList;
import java.util.List;

public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.ViewHolder> {
    private List<QueueItem> items = new ArrayList<>();

    public void submitList(List<QueueItem> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemQueueBinding binding = ItemQueueBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        QueueItem item = items.get(position);
        holder.binding.queueTitleTV.setText(item.getDisplayName());
        holder.binding.queueStatusTV.setText(item.getStatus().toString());
    }

    @Override
    public int getItemCount() { return items.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final ItemQueueBinding binding;
        public ViewHolder(ItemQueueBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
