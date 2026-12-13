package com.example.medireminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.List;

/** Schedules the next alarm for each reminder. */
public final class ReminderScheduler {

    private ReminderScheduler() {
    }

    public static void scheduleAll(@NonNull Context context, @NonNull List<Reminder> reminders) {
        for (Reminder reminder : reminders) {
            schedule(context, reminder);
        }
    }

    public static void schedule(@NonNull Context context, @NonNull Reminder reminder) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        PendingIntent pendingIntent = alarmIntent(context, reminder);
        long triggerAt = nextTriggerMillis(reminder);
        try {
            if (canScheduleExact(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            }
        } catch (SecurityException ex) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        }
    }

    public static void cancel(@NonNull Context context, @NonNull Reminder reminder) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        alarmManager.cancel(alarmIntent(context, reminder));
    }

    public static boolean canScheduleExact(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    private static long nextTriggerMillis(@NonNull Reminder reminder) {
        long now = System.currentTimeMillis();
        Calendar candidate = Calendar.getInstance();
        candidate.set(Calendar.SECOND, 0);
        candidate.set(Calendar.MILLISECOND, 0);
        candidate.set(Calendar.HOUR_OF_DAY, reminder.getHour());
        candidate.set(Calendar.MINUTE, reminder.getMinute());

        for (int dayOffset = 0; dayOffset < 8; dayOffset++) {
            Calendar day = (Calendar) candidate.clone();
            day.add(Calendar.DATE, dayOffset);
            int dayIndex = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if (reminder.isDaySelected(dayIndex) && day.getTimeInMillis() > now + 1000) {
                return day.getTimeInMillis();
            }
        }
        candidate.add(Calendar.DATE, 7);
        return candidate.getTimeInMillis();
    }

    @NonNull
    private static PendingIntent alarmIntent(@NonNull Context context, @NonNull Reminder reminder) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(ReminderReceiver.EXTRA_ID, reminder.getId());
        return PendingIntent.getBroadcast(
                context,
                reminder.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
