package com.example.hobbyverse.utils;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;

import androidx.annotation.DrawableRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;

import com.example.hobbyverse.R;

/** Hobby categories with their outline icon and muted placeholder palette. */
public final class CategoryUtils {

    public static final String ART = "Art and Painting";
    public static final String MUSIC = "Music";
    public static final String READING = "Reading";
    public static final String PHOTOGRAPHY = "Photography";
    public static final String CODING = "Coding";
    public static final String COOKING = "Cooking";
    public static final String GARDENING = "Gardening";
    public static final String FITNESS = "Fitness";
    public static final String WRITING = "Writing";
    public static final String CRAFTING = "Crafting";

    public static final String[] CATEGORIES = {
            ART, MUSIC, READING, PHOTOGRAPHY, CODING, COOKING, GARDENING, FITNESS, WRITING, CRAFTING
    };

    private CategoryUtils() {
    }

    public static boolean isValid(String category) {
        if (category == null) return false;
        for (String c : CATEGORIES) if (c.equals(category)) return true;
        return false;
    }

    @DrawableRes
    public static int icon(String category) {
        if (category == null) return R.drawable.ic_leaf;
        switch (category) {
            case ART: return R.drawable.ic_cat_art;
            case MUSIC: return R.drawable.ic_cat_music;
            case READING: return R.drawable.ic_cat_reading;
            case PHOTOGRAPHY: return R.drawable.ic_cat_photography;
            case CODING: return R.drawable.ic_cat_coding;
            case COOKING: return R.drawable.ic_cat_cooking;
            case GARDENING: return R.drawable.ic_cat_gardening;
            case FITNESS: return R.drawable.ic_cat_fitness;
            case WRITING: return R.drawable.ic_cat_writing;
            case CRAFTING: return R.drawable.ic_cat_crafting;
            default: return R.drawable.ic_leaf;
        }
    }

    /** Two-stop muted gradient {light, deep} for the category. */
    public static int[] colors(String category) {
        if (category == null) return new int[]{0xFFD9CFEA, 0xFF8B7BB5};
        switch (category) {
            case ART: return new int[]{0xFFD9CFEA, 0xFF8B7BB5};
            case MUSIC: return new int[]{0xFFE2CFE0, 0xFF9C7A99};
            case READING: return new int[]{0xFFEADDCB, 0xFFB39A7C};
            case PHOTOGRAPHY: return new int[]{0xFFD3D9E1, 0xFF7D8A9C};
            case CODING: return new int[]{0xFFCCD3E4, 0xFF6F7FA6};
            case COOKING: return new int[]{0xFFEDD6C6, 0xFFC08F72};
            case GARDENING: return new int[]{0xFFD5E2D5, 0xFF8BA58C};
            case FITNESS: return new int[]{0xFFD6E6DF, 0xFF7FA195};
            case WRITING: return new int[]{0xFFE8DFD5, 0xFFA39183};
            case CRAFTING: return new int[]{0xFFEDD5DB, 0xFFB38893};
            default: return new int[]{0xFFD9CFEA, 0xFF8B7BB5};
        }
    }

    /** Clean placeholder: soft diagonal gradient with the category's outline icon centred. */
    public static Drawable placeholder(Context context, String category) {
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors(category));
        Drawable icon = AppCompatResources.getDrawable(context, icon(category));
        if (icon == null) return bg;
        icon = DrawableCompat.wrap(icon.mutate());
        DrawableCompat.setTint(icon, 0xE6FFFFFF);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{bg, icon});
        int size = Math.round(52 * context.getResources().getDisplayMetrics().density);
        layers.setLayerSize(1, size, size);
        layers.setLayerGravity(1, Gravity.CENTER);
        return layers;
    }
}
