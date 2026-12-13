package com.example.hobbyverse.utils;

import android.content.Context;
import android.graphics.Typeface;

import androidx.core.content.ContextCompat;

import com.example.hobbyverse.R;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shared minimal styling for MPAndroidChart bar charts. */
public final class ChartUtils {

    private ChartUtils() {
    }

    /**
     * Shows hours as bars.
     * @param highlightIndex bar drawn in primary lavender (e.g. today); -1 for none
     */
    public static void showBars(BarChart chart, String[] labels, float[] hours, int highlightIndex) {
        Context ctx = chart.getContext();
        int base = ContextCompat.getColor(ctx, R.color.lilac_muted);
        int accent = ContextCompat.getColor(ctx, R.color.lavender_primary);
        int muted = ContextCompat.getColor(ctx, R.color.secondary_text);
        int grid = ContextCompat.getColor(ctx, R.color.divider);

        List<BarEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        float max = 0f;
        for (int i = 0; i < hours.length; i++) {
            entries.add(new BarEntry(i, hours[i]));
            colors.add(i == highlightIndex ? accent : base);
            max = Math.max(max, hours[i]);
        }

        BarDataSet set = new BarDataSet(entries, "");
        set.setColors(colors);
        set.setDrawValues(false);
        set.setHighlightEnabled(false);

        BarData data = new BarData(set);
        data.setBarWidth(hours.length > 12 ? 0.6f : 0.5f);

        chart.setData(data);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setNoDataText("");
        chart.setExtraBottomOffset(6f);
        chart.setFitBars(true);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setDrawAxisLine(false);
        x.setGranularity(1f);
        x.setLabelCount(labels.length);
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        x.setTextColor(muted);
        x.setTextSize(11f);
        x.setTypeface(Typeface.SANS_SERIF);

        YAxis left = chart.getAxisLeft();
        left.setAxisMinimum(0f);
        left.setAxisMaximum(max <= 0f ? 1f : max * 1.2f);
        left.setDrawAxisLine(false);
        left.setGridColor(grid);
        left.setTextColor(muted);
        left.setTextSize(10f);
        left.setLabelCount(4, false);
        left.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value == 0f) return "0";
                return (value == (int) value)
                        ? String.format(Locale.US, "%dh", (int) value)
                        : String.format(Locale.US, "%.1fh", value);
            }
        });
        chart.getAxisRight().setEnabled(false);

        chart.animateY(450);
        chart.invalidate();
    }
}
