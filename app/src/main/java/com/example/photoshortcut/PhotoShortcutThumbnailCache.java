package com.example.photoshortcut;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.util.Log;
import android.util.Size;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

final class PhotoShortcutThumbnailCache {
    private static final String LOG_TAG = "PhotoShortcutThumbnail";
    private static final int THUMBNAIL_SIZE_PX = 384;
    private static final float CORNER_RADIUS_RATIO = 0.12f;
    private static final String CACHE_DIR_NAME = "photo_shortcut_thumbnails";

    private PhotoShortcutThumbnailCache() {
    }

    static Bitmap loadOrCreateRoundedThumbnail(
            Context context,
            int appWidgetId,
            Uri uri,
            PhotoCrop crop
    ) {
        File cacheFile = cacheFileFor(context, appWidgetId);
        Bitmap cachedBitmap = loadCachedBitmap(cacheFile);
        if (cachedBitmap != null) {
            return cachedBitmap;
        }

        Bitmap thumbnail = createRoundedThumbnail(context, uri, crop);
        if (thumbnail == null) {
            return null;
        }

        writeCachedBitmap(cacheFile, thumbnail);
        return thumbnail;
    }

    static boolean canOpenImage(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            return inputStream != null;
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    static void deleteThumbnail(Context context, int appWidgetId) {
        File cacheFile = cacheFileFor(context, appWidgetId);
        if (cacheFile.exists() && !cacheFile.delete()) {
            cacheFile.deleteOnExit();
        }
    }

    static void moveThumbnail(Context context, int oldWidgetId, int newWidgetId) {
        File oldFile = cacheFileFor(context, oldWidgetId);
        if (!oldFile.exists()) {
            return;
        }

        File newFile = cacheFileFor(context, newWidgetId);
        ensureParentDirectory(newFile);
        if (newFile.exists() && !newFile.delete()) {
            newFile.deleteOnExit();
        }
        if (!oldFile.renameTo(newFile)) {
            deleteThumbnail(context, oldWidgetId);
        }
    }

    private static Bitmap loadCachedBitmap(File cacheFile) {
        if (!cacheFile.exists() || cacheFile.length() == 0) {
            return null;
        }

        Bitmap bitmap = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
        if (bitmap == null && !cacheFile.delete()) {
            cacheFile.deleteOnExit();
        }
        return bitmap;
    }

    private static Bitmap createRoundedThumbnail(Context context, Uri uri, PhotoCrop crop) {
        try {
            ImageDecoder.Source source = ImageDecoder.createSource(context.getContentResolver(), uri);
            Bitmap decodedBitmap = ImageDecoder.decodeBitmap(source, (decoder, info, decoderSource) -> {
                Size size = info.getSize();
                decoder.setTargetSampleSize(calculateSampleSize(size));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
            return drawRoundedCrop(decodedBitmap, crop);
        } catch (IOException | RuntimeException exception) {
            Log.w(LOG_TAG, "Unable to decode thumbnail for " + uri, exception);
            return null;
        }
    }

    private static int calculateSampleSize(Size sourceSize) {
        int longestSide = Math.max(sourceSize.getWidth(), sourceSize.getHeight());
        int sampleSize = 1;
        while (longestSide / (sampleSize * 2) >= 2048) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private static Bitmap drawRoundedCrop(Bitmap source, PhotoCrop requestedCrop) {
        if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
            return null;
        }

        Bitmap drawableSource = source.getConfig() == Bitmap.Config.HARDWARE
                ? source.copy(Bitmap.Config.ARGB_8888, false)
                : source;
        if (drawableSource == null) {
            return null;
        }
        PhotoCrop crop = requestedCrop != null
                ? requestedCrop
                : PhotoCrop.centeredSquare(drawableSource.getWidth(), drawableSource.getHeight());
        Rect cropPixels = crop.toPixelRect(drawableSource.getWidth(), drawableSource.getHeight());

        Bitmap output = Bitmap.createBitmap(
                THUMBNAIL_SIZE_PX,
                THUMBNAIL_SIZE_PX,
                Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        BitmapShader shader = new BitmapShader(
                drawableSource,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP
        );

        float scale = Math.max(
                THUMBNAIL_SIZE_PX / (float) cropPixels.width(),
                THUMBNAIL_SIZE_PX / (float) cropPixels.height()
        );
        float dx = (THUMBNAIL_SIZE_PX - cropPixels.width() * scale) * 0.5f
                - cropPixels.left * scale;
        float dy = (THUMBNAIL_SIZE_PX - cropPixels.height() * scale) * 0.5f
                - cropPixels.top * scale;
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate(dx, dy);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);

        float radius = THUMBNAIL_SIZE_PX * CORNER_RADIUS_RATIO;
        RectF bounds = new RectF(0, 0, THUMBNAIL_SIZE_PX, THUMBNAIL_SIZE_PX);
        canvas.drawRoundRect(bounds, radius, radius, paint);
        return output;
    }

    private static void writeCachedBitmap(File cacheFile, Bitmap bitmap) {
        ensureParentDirectory(cacheFile);
        try (FileOutputStream outputStream = new FileOutputStream(cacheFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
        } catch (IOException ignored) {
            if (cacheFile.exists() && !cacheFile.delete()) {
                cacheFile.deleteOnExit();
            }
        }
    }

    private static File cacheFileFor(Context context, int appWidgetId) {
        return new File(
                new File(context.getCacheDir(), CACHE_DIR_NAME),
                "widget_" + appWidgetId + ".png"
        );
    }

    private static void ensureParentDirectory(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }
}
