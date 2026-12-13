package com.example.medireminder;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ReminderViewHolder> {

    public interface OnDeleteListener {
        void onDelete(int position);
    }

    private final List<Reminder> reminders;
    private final OnDeleteListener deleteListener;

    public ReminderAdapter(@NonNull List<Reminder> reminders, @NonNull OnDeleteListener deleteListener) {
        this.reminders = reminders;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ReminderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reminder, parent, false);
        return new ReminderViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ReminderViewHolder holder, int position) {
        holder.bind(reminders.get(position), deleteListener);
    }

    @Override
    public int getItemCount() {
        return reminders.size();
    }

    static class ReminderViewHolder extends RecyclerView.ViewHolder {

        private final TextView textName;
        private final TextView textTime;
        private final TextView textDays;
        private final ImageButton buttonDelete;

        ReminderViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_name);
            textTime = itemView.findViewById(R.id.text_time);
            textDays = itemView.findViewById(R.id.text_days);
            buttonDelete = itemView.findViewById(R.id.button_delete);
        }

        void bind(@NonNull Reminder reminder, @NonNull OnDeleteListener listener) {
            Context context = itemView.getContext();
            textName.setText(reminder.getName());
            textTime.setText(reminder.getFormattedTime(context));
            textDays.setText(reminder.getRepetitionLabel(context));
            buttonDelete.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onDelete(position);
                }
            });
        }
    }
}
