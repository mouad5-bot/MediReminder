package com.example.medireminder;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import java.util.Calendar;

/** Medication reminder. {@code daysMask} bit 0 is Monday through bit 6 Sunday. */
public class Reminder implements Parcelable {

    public static final int DAY_COUNT = 7;
    private static final int ALL_DAYS = 0b1111111;
    private static final int WEEKDAYS = 0b0011111;
    private static final int WEEKENDS = 0b1100000;

    private final int id;
    private final String name;
    private final int hour;
    private final int minute;
    private final int daysMask;

    public Reminder(int id, @NonNull String name, int hour, int minute, int daysMask) {
        this.id = id;
        this.name = name;
        this.hour = hour;
        this.minute = minute;
        this.daysMask = daysMask;
    }

    private Reminder(@NonNull Parcel in) {
        id = in.readInt();
        String parcelName = in.readString();
        name = parcelName == null ? "" : parcelName;
        hour = in.readInt();
        minute = in.readInt();
        daysMask = in.readInt();
    }

    public static final Creator<Reminder> CREATOR = new Creator<Reminder>() {
        @Override
        public Reminder createFromParcel(Parcel in) {
            return new Reminder(in);
        }

        @Override
        public Reminder[] newArray(int size) {
            return new Reminder[size];
        }
    };

    public int getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public int getDaysMask() {
        return daysMask;
    }

    public boolean isDaySelected(int dayIndex) {
        return (daysMask & (1 << dayIndex)) != 0;
    }

    @NonNull
    public String getFormattedTime(@NonNull Context context) {
        return formatTime(context, hour, minute);
    }

    @NonNull
    public static String formatTime(@NonNull Context context, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return DateFormat.getTimeFormat(context).format(calendar.getTime());
    }

    @NonNull
    public String getRepetitionLabel(@NonNull Context context) {
        if (daysMask == ALL_DAYS) {
            return context.getString(R.string.every_day);
        }
        if (daysMask == WEEKDAYS) {
            return context.getString(R.string.weekdays);
        }
        if (daysMask == WEEKENDS) {
            return context.getString(R.string.weekends);
        }

        String[] dayNames = context.getResources().getStringArray(R.array.day_short_names);
        StringBuilder label = new StringBuilder();
        int count = Math.min(DAY_COUNT, dayNames.length);
        for (int i = 0; i < count; i++) {
            if (isDaySelected(i)) {
                if (label.length() > 0) {
                    label.append(", ");
                }
                label.append(dayNames[i]);
            }
        }
        return label.toString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(name);
        dest.writeInt(hour);
        dest.writeInt(minute);
        dest.writeInt(daysMask);
    }
}
