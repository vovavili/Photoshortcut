package com.example.photoshortcut;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Provide;
import net.jqwik.api.Property;

class PhotoCropProperties {
    private static final float SERIALIZATION_DELTA = 0.0000001f;

    @Property
    void validCropsRoundTripThroughSerialization(@ForAll("validCrops") PhotoCrop crop) {
        PhotoCrop parsed = PhotoCrop.parse(crop.serialize());

        assertNotNull(parsed);
        assertEquals(crop.left, parsed.left, SERIALIZATION_DELTA);
        assertEquals(crop.top, parsed.top, SERIALIZATION_DELTA);
        assertEquals(crop.right, parsed.right, SERIALIZATION_DELTA);
        assertEquals(crop.bottom, parsed.bottom, SERIALIZATION_DELTA);
    }

    @Property
    void centeredSquareIsCenteredAndSquareInPixels(
            @ForAll("imageDimensions") int width,
            @ForAll("imageDimensions") int height
    ) {
        PhotoCrop crop = PhotoCrop.centeredSquare(width, height);
        float cropWidthPixels = (crop.right - crop.left) * width;
        float cropHeightPixels = (crop.bottom - crop.top) * height;
        float leftMarginPixels = crop.left * width;
        float rightMarginPixels = (1f - crop.right) * width;
        float topMarginPixels = crop.top * height;
        float bottomMarginPixels = (1f - crop.bottom) * height;

        assertApproximatelyEquals(cropWidthPixels, cropHeightPixels);
        assertApproximatelyEquals(leftMarginPixels, rightMarginPixels);
        assertApproximatelyEquals(topMarginPixels, bottomMarginPixels);
        assertApproximatelyEquals(Math.min(width, height), cropWidthPixels);
    }

    @Property
    void constrainedTranslationAlwaysKeepsFrameCovered(
            @ForAll("positiveFiniteFloats") float frameStart,
            @ForAll("frameSizes") float frameSize,
            @ForAll("imageOverhangs") float imageOverhang,
            @ForAll("requestedTranslations") float requestedTranslation
    ) {
        float frameEnd = frameStart + frameSize;
        float scaledImageSize = frameSize + imageOverhang;
        float result = PhotoCropMath.constrainTranslation(
                requestedTranslation,
                frameStart,
                frameEnd,
                scaledImageSize
        );

        assertTrue(result <= frameStart + tolerance(frameStart));
        assertTrue(result + scaledImageSize >= frameEnd - tolerance(frameEnd));
    }

    @Property
    void minimumScaleAlwaysCoversFrame(
            @ForAll("frameSizes") float frameWidth,
            @ForAll("frameSizes") float frameHeight,
            @ForAll("imageDimensions") int imageWidth,
            @ForAll("imageDimensions") int imageHeight
    ) {
        float scale = PhotoCropMath.minimumScale(
                frameWidth,
                frameHeight,
                imageWidth,
                imageHeight
        );

        assertTrue(imageWidth * scale >= frameWidth - tolerance(frameWidth));
        assertTrue(imageHeight * scale >= frameHeight - tolerance(frameHeight));
    }

    @Provide
    Arbitrary<PhotoCrop> validCrops() {
        Arbitrary<Float> start = Arbitraries.floats().between(0f, 0.95f);
        Arbitrary<Float> remainingFraction = Arbitraries.floats().between(0.01f, 1f);
        return Combinators.combine(start, start, remainingFraction, remainingFraction)
                .as((left, top, widthFraction, heightFraction) -> PhotoCrop.of(
                        left,
                        top,
                        left + (1f - left) * widthFraction,
                        top + (1f - top) * heightFraction
                ));
    }

    @Provide
    Arbitrary<Integer> imageDimensions() {
        return Arbitraries.integers().between(1, 100_000);
    }

    @Provide
    Arbitrary<Float> frameSizes() {
        return Arbitraries.floats().between(1f, 4_000f);
    }

    @Provide
    Arbitrary<Float> imageOverhangs() {
        return Arbitraries.floats().between(0f, 100_000f);
    }

    @Provide
    Arbitrary<Float> positiveFiniteFloats() {
        return Arbitraries.floats().between(0f, 100_000f);
    }

    @Provide
    Arbitrary<Float> requestedTranslations() {
        return Arbitraries.floats().between(-200_000f, 200_000f);
    }

    private static void assertApproximatelyEquals(float expected, float actual) {
        assertEquals(expected, actual, tolerance(expected));
    }

    private static float tolerance(float value) {
        return Math.max(0.01f, Math.abs(value) * 0.00001f);
    }
}
