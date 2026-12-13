package com.example.hobbyverse.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.hobbyverse.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Image handling without third-party libraries.
 *
 * Picked images are copied (downscaled, EXIF-rotated, re-encoded as JPEG) into
 * {@code filesDir/images/}. Only that absolute path is stored in SQLite, so photographs remain
 * available after restarts without depending on temporary gallery URI permissions.
 */
public final class ImageUtils {

    private static final String DIR = "images";
    private static final int MAX_DIMENSION = 1600;
    private static final int JPEG_QUALITY = 88;

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    public interface ImportCallback {
        /** @param path absolute path of the stored copy, or null on failure. */
        void onImported(String path);
    }

    private ImageUtils() {
    }

    // ------------------------------------------------------------------ import

    /** Copies a picked image into internal storage on a background thread. */
    public static void importImage(Context context, Uri uri, ImportCallback callback) {
        final Context app = context.getApplicationContext();
        IO.execute(() -> {
            String path = importImageSync(app, uri);
            MAIN.post(() -> callback.onImported(path));
        });
    }

    private static String importImageSync(Context context, Uri uri) {
        File dir = new File(context.getFilesDir(), DIR);
        if (!dir.exists() && !dir.mkdirs()) return null;

        File temp = new File(dir, "tmp_" + UUID.randomUUID() + ".raw");
        try {
            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(temp)) {
                if (in == null) return null;
                byte[] buffer = new byte[16 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            }

            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(temp.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION);
            Bitmap bitmap = BitmapFactory.decodeFile(temp.getAbsolutePath(), opts);
            if (bitmap == null) return null;

            Matrix matrix = new Matrix();
            float scale = Math.min(1f, MAX_DIMENSION / (float) Math.max(bitmap.getWidth(), bitmap.getHeight()));
            if (scale < 1f) matrix.postScale(scale, scale);
            int rotation = exifRotation(temp.getAbsolutePath());
            if (rotation != 0) matrix.postRotate(rotation);
            if (!matrix.isIdentity()) {
                Bitmap transformed = Bitmap.createBitmap(bitmap, 0, 0,
                        bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (transformed != bitmap) bitmap.recycle();
                bitmap = transformed;
            }

            File output = new File(dir, "img_" + UUID.randomUUID() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(output)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            }
            bitmap.recycle();
            return output.getAbsolutePath();
        } catch (IOException | SecurityException | OutOfMemoryError | IllegalArgumentException e) {
            return null;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }
    }

    private static int exifRotation(String path) {
        try {
            int orientation = new ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    /** Largest power-of-two sample size that keeps the shorter side >= target. */
    private static int sampleSize(int width, int height, int target) {
        int sample = 1;
        while (Math.min(width, height) / (sample * 2) >= target) sample *= 2;
        return sample;
    }

    // ------------------------------------------------------------------ files

    public static boolean exists(String path) {
        return path != null && !path.isEmpty() && new File(path).isFile();
    }

    /** Deletes an image previously created by {@link #importImage}. Ignores anything else. */
    public static void delete(Context context, String path) {
        if (path == null || path.isEmpty()) return;
        File dir = new File(context.getFilesDir(), DIR);
        File file = new File(path);
        if (dir.getAbsolutePath().equals(file.getParentFile() == null ? null : file.getParentFile().getAbsolutePath())) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        for (String key : CACHE.snapshot().keySet()) {
            if (key.startsWith(path + "@")) CACHE.remove(key);
        }
    }

    // ------------------------------------------------------------------ display

    /**
     * Shows a photograph (centre-cropped) or, if missing, the category placeholder.
     * Decoding happens off the main thread; safe to use inside RecyclerView adapters.
     */
    public static void load(ImageView view, String path, String category, int targetPx) {
        view.setTag(R.id.tag_image_path, path);
        if (!exists(path)) {
            showPlaceholder(view, category);
            return;
        }
        final String key = path + "@" + targetPx;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setScaleType(ImageView.ScaleType.CENTER_CROP);
            view.setImageBitmap(cached);
            return;
        }
        showPlaceholder(view, category);
        IO.execute(() -> {
            Bitmap bitmap = decodeSampled(path, targetPx);
            if (bitmap != null) CACHE.put(key, bitmap);
            MAIN.post(() -> {
                if (bitmap != null && path.equals(view.getTag(R.id.tag_image_path))) {
                    view.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    view.setImageBitmap(bitmap);
                }
            });
        });
    }

    public static void showPlaceholder(ImageView view, String category) {
        view.setScaleType(ImageView.ScaleType.FIT_XY);
        view.setImageDrawable(CategoryUtils.placeholder(view.getContext(), category));
    }

    private static Bitmap decodeSampled(String path, int targetPx) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, Math.max(1, targetPx));
            return BitmapFactory.decodeFile(path, opts);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }
}
