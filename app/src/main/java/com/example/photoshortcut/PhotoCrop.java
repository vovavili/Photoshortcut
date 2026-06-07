package com.example.photoshortcut;

import android.graphics.Rect;
import android.graphics.RectF;

import java.util.Locale;

final class PhotoCrop {
    private static final float EPSILON = 0.0001f;

    final float left;
    final float top;
    final float right;
    final float bottom;

    private PhotoCrop(float left, float top, float right, float bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    static PhotoCrop of(float left, float top, float right, float bottom) {
        if (!Float.isFinite(left)
                || !Float.isFinite(top)
                || !Float.isFinite(right)
                || !Float.isFinite(bottom)
                || left < 0f
                || top < 0f
                || right > 1f
                || bottom > 1f
                || right - left < EPSILON
                || bottom - top < EPSILON) {
            return null;
        }
        return new PhotoCrop(left, top, right, bottom);
    }

    static PhotoCrop centeredSquare(int imageWidth, int imageHeight) {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return new PhotoCrop(0f, 0f, 1f, 1f);
        }
        if (imageWidth > imageHeight) {
            float normalizedWidth = imageHeight / (float) imageWidth;
            float left = (1f - normalizedWidth) / 2f;
            return new PhotoCrop(left, 0f, left + normalizedWidth, 1f);
        }
        if (imageHeight > imageWidth) {
            float normalizedHeight = imageWidth / (float) imageHeight;
            float top = (1f - normalizedHeight) / 2f;
            return new PhotoCrop(0f, top, 1f, top + normalizedHeight);
        }
        return new PhotoCrop(0f, 0f, 1f, 1f);
    }

    static PhotoCrop parse(String serialized) {
        if (serialized == null) {
            return null;
        }
        String[] values = serialized.split(",");
        if (values.length != 4) {
            return null;
        }
        try {
            return of(
                    Float.parseFloat(values[0]),
                    Float.parseFloat(values[1]),
                    Float.parseFloat(values[2]),
                    Float.parseFloat(values[3])
            );
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    String serialize() {
        return String.format(Locale.US, "%.7f,%.7f,%.7f,%.7f", left, top, right, bottom);
    }

    Rect toPixelRect(int imageWidth, int imageHeight) {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return new Rect();
        }
        int pixelLeft = clamp(Math.round(left * imageWidth), 0, imageWidth - 1);
        int pixelTop = clamp(Math.round(top * imageHeight), 0, imageHeight - 1);
        int pixelRight = clamp(Math.round(right * imageWidth), pixelLeft + 1, imageWidth);
        int pixelBottom = clamp(Math.round(bottom * imageHeight), pixelTop + 1, imageHeight);
        return new Rect(pixelLeft, pixelTop, pixelRight, pixelBottom);
    }

    RectF toRectF() {
        return new RectF(left, top, right, bottom);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
