package com.example.hobbyverse.utils;

import java.util.List;

/**
 * Pure streak arithmetic over calendar dates ("yyyy-MM-dd", local time).
 * A streak is a run of consecutive active days. The current streak is still alive when the last
 * active day is today or yesterday, so it is never reset before the user had a chance to practise today.
 */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    public static final class Result {
        public final int current;
        public final int longest;
        public final String lastActiveDate;

        Result(int current, int longest, String lastActiveDate) {
            this.current = current;
            this.longest = longest;
            this.lastActiveDate = lastActiveDate;
        }
    }

    /** @param sortedDistinctDates ascending, distinct active dates */
    public static Result compute(List<String> sortedDistinctDates, String today) {
        if (sortedDistinctDates == null || sortedDistinctDates.isEmpty()) {
            return new Result(0, 0, null);
        }
        int longest = 1;
        int run = 1;
        for (int i = 1; i < sortedDistinctDates.size(); i++) {
            int gap = DateUtils.daysBetween(sortedDistinctDates.get(i - 1), sortedDistinctDates.get(i));
            run = (gap == 1) ? run + 1 : 1;
            longest = Math.max(longest, run);
        }
        String last = sortedDistinctDates.get(sortedDistinctDates.size() - 1);
        int sinceLast = DateUtils.daysBetween(last, today);
        // Future-dated sessions (manual entry) count as active "today" for display purposes.
        int current = (sinceLast <= 1) ? run : 0;
        return new Result(current, longest, last);
    }
}
