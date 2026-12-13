package com.example.hobbyverse.activities;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.utils.ChartUtils;
import com.example.hobbyverse.utils.DateUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Weekly / monthly statistics across all hobbies, read from the sessions table. */
public class StatisticsActivity extends AppCompatActivity {

    private static final String KEY_MONTH = "show_month";
    /** Calm palette tones used for the distribution chart, in order. */
    private static final int[] SLICE_COLORS = {
            R.color.lavender_primary, R.color.green_muted, R.color.beige_warm,
            R.color.lilac_muted, R.color.leaf_indigo, R.color.leaf_bronze, R.color.leaf_silver
    };

    private boolean showMonth;
    private SessionDao sessionDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);
        sessionDao = new SessionDao(this);
        showMonth = savedInstanceState != null && savedInstanceState.getBoolean(KEY_MONTH);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        MaterialButtonToggleGroup toggle = findViewById(R.id.toggleStatsRange);
        toggle.check(showMonth ? R.id.btnStatsMonth : R.id.btnStatsWeek);
        toggle.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            showMonth = id == R.id.btnStatsMonth;
            bind();
        });
        setupPie();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_MONTH, showMonth);
    }

    private void bind() {
        String today = DateUtils.today();
        String start = showMonth ? DateUtils.startOfMonth(today) : DateUtils.startOfWeek(today);
        String end = showMonth ? DateUtils.endOfMonth(today) : DateUtils.endOfWeek(today);

        // Daily bars
        int days = DateUtils.daysBetween(start, end) + 1;
        String[] labels = showMonth ? new String[days] : getResources().getStringArray(R.array.weekday_initials);
        Map<String, Long> byDate = sessionDao.secondsByDate(start, end, 0);
        float[] hours = new float[days];
        int activeDays = 0;
        for (int i = 0; i < days; i++) {
            if (showMonth) labels[i] = (i == 0 || (i + 1) % 5 == 0) ? String.valueOf(i + 1) : "";
            Long s = byDate.get(DateUtils.addDays(start, i));
            hours[i] = s == null ? 0f : s / 3600f;
            if (s != null && s > 0) activeDays++;
        }
        ChartUtils.showBars((BarChart) findViewById(R.id.chartStatsDaily), labels, hours,
                DateUtils.daysBetween(start, today));

        long total = sessionDao.secondsBetween(start, end, 0);
        setMini(R.id.statsTotal, DateUtils.formatDuration(total), R.string.stats_time);
        setMini(R.id.statsSessions, String.valueOf(sessionDao.countBetween(start, end)), R.string.stats_sessions);
        setMini(R.id.statsActiveDays, activeDays + "/" + days, R.string.stats_active_days);

        bindDistribution(sessionDao.secondsPerHobby(start, end), total);
    }

    private void bindDistribution(Map<String, Long> perHobby, long total) {
        PieChart pie = findViewById(R.id.chartStatsPie);
        LinearLayout container = findViewById(R.id.containerComparison);
        container.removeAllViews();
        boolean empty = total <= 0;
        pie.setVisibility(empty ? View.GONE : View.VISIBLE);
        findViewById(R.id.tvStatsEmpty).setVisibility(empty ? View.VISIBLE : View.GONE);

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        LayoutInflater inflater = LayoutInflater.from(this);
        String most = null, least = null;
        long mostSecs = 0, leastSecs = 0;
        int i = 0;
        for (Map.Entry<String, Long> e : perHobby.entrySet()) {
            int color = ContextCompat.getColor(this, SLICE_COLORS[i % SLICE_COLORS.length]);
            long secs = e.getValue();
            if (secs > 0) {
                entries.add(new PieEntry(secs, e.getKey()));
                colors.add(color);
            }
            // Ranked comparison row (list is already sorted by time, descending).
            View row = inflater.inflate(R.layout.item_compare_row, container, false);
            ViewCompat.setBackgroundTintList(row.findViewById(R.id.viewCompareDot), ColorStateList.valueOf(color));
            ((TextView) row.findViewById(R.id.tvCompareName)).setText(e.getKey());
            int pct = total > 0 ? Math.round(secs * 100f / total) : 0;
            ((TextView) row.findViewById(R.id.tvCompareValue)).setText(
                    getString(R.string.fmt_compare_value, DateUtils.formatDuration(secs), pct));
            LinearProgressIndicator bar = row.findViewById(R.id.progressCompare);
            bar.setIndicatorColor(color);
            bar.setProgressCompat(pct, false);
            container.addView(row);

            if (most == null) {
                most = e.getKey();
                mostSecs = secs;
            }
            least = e.getKey();
            leastSecs = secs;
            i++;
        }

        if (!empty) {
            PieDataSet set = new PieDataSet(entries, "");
            set.setColors(colors);
            set.setDrawValues(false);
            set.setSliceSpace(2f);
            pie.setData(new PieData(set));
            pie.setCenterText(DateUtils.formatDuration(total));
            pie.animateY(500);
            pie.invalidate();
        }

        boolean hasHobbies = most != null;
        ((TextView) findViewById(R.id.tvMostPractised)).setText(hasHobbies && mostSecs > 0 ? most : getString(R.string.stats_none));
        ((TextView) findViewById(R.id.tvMostTime)).setText(hasHobbies && mostSecs > 0 ? DateUtils.formatDuration(mostSecs) : "");
        // "Least" only means something when there are at least two hobbies.
        boolean showLeast = perHobby.size() > 1;
        ((TextView) findViewById(R.id.tvLeastPractised)).setText(showLeast ? least : getString(R.string.stats_none));
        ((TextView) findViewById(R.id.tvLeastTime)).setText(showLeast ? DateUtils.formatDuration(leastSecs) : "");
    }

    private void setupPie() {
        PieChart pie = findViewById(R.id.chartStatsPie);
        pie.getDescription().setEnabled(false);
        pie.getLegend().setEnabled(false);
        pie.setDrawEntryLabels(false);
        pie.setHoleRadius(62f);
        pie.setTransparentCircleRadius(0f);
        pie.setHoleColor(Color.WHITE);
        pie.setCenterTextSize(18f);
        pie.setCenterTextColor(ContextCompat.getColor(this, R.color.charcoal_text));
        pie.setCenterTextTypeface(android.graphics.Typeface.SERIF);
        pie.setRotationEnabled(false);
        pie.setHighlightPerTapEnabled(false);
        pie.setNoDataText("");
    }

    private void setMini(int includeId, String value, @StringRes int label) {
        View v = findViewById(includeId);
        ((TextView) v.findViewById(R.id.tvMiniValue)).setText(value);
        ((TextView) v.findViewById(R.id.tvMiniLabel)).setText(label);
    }
}
