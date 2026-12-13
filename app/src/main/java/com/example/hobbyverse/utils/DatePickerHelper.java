package com.example.hobbyverse.utils;

import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentActivity;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Material date picker limited to today or earlier, speaking "yyyy-MM-dd" in and out. */
public final class DatePickerHelper {

    public interface Callback {
        void onDatePicked(String dbDate);
    }

    private DatePickerHelper() {
    }

    public static void showPastDatePicker(FragmentActivity activity, @StringRes int title,
                                          String currentDbDate, Callback callback) {
        String tag = "date_picker";
        if (activity.getSupportFragmentManager().findFragmentByTag(tag) != null) return;
        long selection = MaterialDatePicker.todayInUtcMilliseconds();
        try {
            Date d = utc().parse(currentDbDate);
            if (d != null) selection = d.getTime();
        } catch (ParseException | NullPointerException ignored) {
            // keep today
        }
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(title)
                .setSelection(selection)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now())
                        .build())
                .build();
        // The picker reports UTC midnight; format in UTC to get the calendar date the user tapped.
        picker.addOnPositiveButtonClickListener(millis -> callback.onDatePicked(utc().format(new Date(millis))));
        picker.show(activity.getSupportFragmentManager(), tag);
    }

    private static SimpleDateFormat utc() {
        SimpleDateFormat f = new SimpleDateFormat(DateUtils.DB_PATTERN, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }
}
