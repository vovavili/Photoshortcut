package com.example.photoshortcut;

final class PhotoCropMath {
    private PhotoCropMath() {
    }

    static float minimumScale(float frameWidth, float frameHeight, int imageWidth, int imageHeight) {
        if (frameWidth <= 0f || frameHeight <= 0f || imageWidth <= 0 || imageHeight <= 0) {
            return 0f;
        }
        return Math.max(frameWidth / imageWidth, frameHeight / imageHeight);
    }

    static float constrainTranslation(
            float translation,
            float frameStart,
            float frameEnd,
            float scaledImageSize
    ) {
        return clamp(translation, frameEnd - scaledImageSize, frameStart);
    }

    static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
