package com.example.medireminder;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Saves reminders on the device so alarms can be restored after the app closes. */
public final class ReminderStore {

    private static final String PREFS = "medireminder_reminders";
    private static final String KEY_IDS = "ids";
    private static final String KEY_NEXT_ID = "next_id";

    private ReminderStore() {
    }

    public static int nextId(@NonNull Context context) {
        SharedPreferences prefs = prefs(context);
        int id = prefs.getInt(KEY_NEXT_ID, 1);
        prefs.edit().putInt(KEY_NEXT_ID, id + 1).commit();
        return id;
    }

    @NonNull
    public static List<Reminder> load(@NonNull Context context) {
        SharedPreferences prefs = prefs(context);
        String rawIds = prefs.getString(KEY_IDS, "");
        List<Reminder> reminders = new ArrayList<>();
        if (rawIds == null || rawIds.isEmpty()) {
            return reminders;
        }
        for (String part : rawIds.split(",")) {
            try {
                int id = Integer.parseInt(part);
                String prefix = prefix(id);
                String name = prefs.getString(prefix + "name", null);
                if (name == null) {
                    continue;
                }
                reminders.add(new Reminder(
                        id,
                        name,
                        prefs.getInt(prefix + "hour", 8),
                        prefs.getInt(prefix + "minute", 0),
                        prefs.getInt(prefix + "mask", 0)));
            } catch (NumberFormatException ignored) {
                // Skip a damaged entry and keep the rest of the schedule.
            }
        }
        return reminders;
    }

    @Nullable
    public static Reminder find(@NonNull Context context, int id) {
        for (Reminder reminder : load(context)) {
            if (reminder.getId() == id) {
                return reminder;
            }
        }
        return null;
    }

    public static void replaceAll(@NonNull Context context, @NonNull List<Reminder> reminders) {
        SharedPreferences prefs = prefs(context);
        int nextId = prefs.getInt(KEY_NEXT_ID, 1);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.putInt(KEY_NEXT_ID, nextId);
        StringBuilder ids = new StringBuilder();
        for (Reminder reminder : reminders) {
            if (ids.length() > 0) {
                ids.append(',');
            }
            ids.append(reminder.getId());
            String prefix = prefix(reminder.getId());
            editor.putString(prefix + "name", reminder.getName());
            editor.putInt(prefix + "hour", reminder.getHour());
            editor.putInt(prefix + "minute", reminder.getMinute());
            editor.putInt(prefix + "mask", reminder.getDaysMask());
        }
        editor.putString(KEY_IDS, ids.toString());
        editor.commit();
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @NonNull
    private static String prefix(int id) {
        return "r" + id + "_";
    }
}
