package com.example.medireminder;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final int DEFAULT_HOUR = 8;
    private static final int DEFAULT_MINUTE = 0;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.notification_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    private RecyclerView reminderList;
    private View emptyState;
    private TextView textSectionTitle;
    private TextView textReminderCount;
    private final ArrayList<Reminder> reminders = new ArrayList<>();
    private ReminderAdapter adapter;
    private boolean exactAlarmPromptShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View main = findViewById(R.id.main);
        reminderList = findViewById(R.id.reminder_list);
        emptyState = findViewById(R.id.empty_state);
        textSectionTitle = findViewById(R.id.text_section_title);
        textReminderCount = findViewById(R.id.text_reminder_count);
        View buttonAddReminder = findViewById(R.id.button_add_reminder);

        ViewCompat.setOnApplyWindowInsetsListener(main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        reminders.addAll(ReminderStore.load(this));
        adapter = new ReminderAdapter(reminders, position -> {
            Reminder removed = reminders.remove(position);
            ReminderScheduler.cancel(this, removed);
            ReminderStore.replaceAll(this, reminders);
            adapter.notifyItemRemoved(position);
            updateDashboard();
        });
        reminderList.setAdapter(adapter);
        buttonAddReminder.setOnClickListener(v -> showAddReminderDialog());
        updateDashboard();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ReminderScheduler.scheduleAll(this, reminders);
    }

    private void showAddReminderDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_reminder, null);
        TextInputLayout layoutName = dialogView.findViewById(R.id.layout_name);
        TextInputEditText editName = dialogView.findViewById(R.id.edit_name);
        MaterialButton buttonTime = dialogView.findViewById(R.id.button_time);
        TextView textDaysError = dialogView.findViewById(R.id.text_days_error);
        Chip[] chips = dayChips(dialogView);
        final int[] hour = {DEFAULT_HOUR};
        final int[] minute = {DEFAULT_MINUTE};

        buttonTime.setText(Reminder.formatTime(this, hour[0], minute[0]));
        buttonTime.setOnClickListener(v -> {
            TimePickerDialog timePicker = new TimePickerDialog(
                    this,
                    (view, selectedHour, selectedMinute) -> {
                        hour[0] = selectedHour;
                        minute[0] = selectedMinute;
                        buttonTime.setText(Reminder.formatTime(this, selectedHour, selectedMinute));
                    },
                    hour[0],
                    minute[0],
                    DateFormat.is24HourFormat(this));
            timePicker.show();
        });

        for (Chip chip : chips) {
            chip.setOnCheckedChangeListener((button, isChecked) -> {
                if (isChecked) {
                    textDaysError.setVisibility(View.GONE);
                }
            });
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_reminder)
                .setView(dialogView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = editName.getText() == null ? "" : editName.getText().toString().trim();
                    int daysMask = readDaysMask(chips);
                    boolean valid = true;

                    if (name.isEmpty()) {
                        layoutName.setError(getString(R.string.name_required));
                        editName.requestFocus();
                        valid = false;
                    } else {
                        layoutName.setError(null);
                    }

                    if (daysMask == 0) {
                        textDaysError.setVisibility(View.VISIBLE);
                        valid = false;
                    } else {
                        textDaysError.setVisibility(View.GONE);
                    }

                    if (!valid) {
                        return;
                    }

                    Reminder reminder = new Reminder(
                            ReminderStore.nextId(this), name, hour[0], minute[0], daysMask);
                    reminders.add(0, reminder);
                    ReminderStore.replaceAll(this, reminders);
                    ReminderScheduler.schedule(this, reminder);
                    adapter.notifyItemInserted(0);
                    reminderList.scrollToPosition(0);
                    updateDashboard();
                    dialog.dismiss();
                    promptExactAlarmPermission();
                }));
        dialog.show();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void promptExactAlarmPermission() {
        if (exactAlarmPromptShown || ReminderScheduler.canScheduleExact(this)) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        exactAlarmPromptShown = true;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.exact_alarm_title)
                .setMessage(R.string.exact_alarm_message)
                .setPositiveButton(R.string.exact_alarm_settings, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateDashboard() {
        boolean empty = reminders.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        textSectionTitle.setVisibility(empty ? View.GONE : View.VISIBLE);
        reminderList.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            textReminderCount.setText(R.string.no_reminders_scheduled);
        } else {
            textReminderCount.setText(getResources().getQuantityString(
                    R.plurals.reminder_count, reminders.size(), reminders.size()));
        }
    }

    @NonNull
    private Chip[] dayChips(@NonNull View dialogView) {
        return new Chip[]{
                dialogView.findViewById(R.id.chip_mon),
                dialogView.findViewById(R.id.chip_tue),
                dialogView.findViewById(R.id.chip_wed),
                dialogView.findViewById(R.id.chip_thu),
                dialogView.findViewById(R.id.chip_fri),
                dialogView.findViewById(R.id.chip_sat),
                dialogView.findViewById(R.id.chip_sun)
        };
    }

    private int readDaysMask(@NonNull Chip[] chips) {
        int mask = 0;
        for (int i = 0; i < chips.length; i++) {
            if (chips[i].isChecked()) {
                mask |= 1 << i;
            }
        }
        return mask;
    }
}
