package com.example.photoshortcut;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PhotoCropTest {
    private static final float DELTA = 0.00001f;

    @Test
    public void centeredSquare_landscapeCentersHorizontally() {
        PhotoCrop crop = PhotoCrop.centeredSquare(400, 200);

        assertEquals(0.25f, crop.left, DELTA);
        assertEquals(0f, crop.top, DELTA);
        assertEquals(0.75f, crop.right, DELTA);
        assertEquals(1f, crop.bottom, DELTA);
    }

    @Test
    public void centeredSquare_portraitCentersVertically() {
        PhotoCrop crop = PhotoCrop.centeredSquare(200, 400);

        assertEquals(0f, crop.left, DELTA);
        assertEquals(0.25f, crop.top, DELTA);
        assertEquals(1f, crop.right, DELTA);
        assertEquals(0.75f, crop.bottom, DELTA);
    }

    @Test
    public void serializedCropRoundTrips() {
        PhotoCrop crop = PhotoCrop.of(0.1234567f, 0.2f, 0.8f, 0.8765432f);
        PhotoCrop parsed = PhotoCrop.parse(crop.serialize());

        assertEquals(crop.left, parsed.left, DELTA);
        assertEquals(crop.top, parsed.top, DELTA);
        assertEquals(crop.right, parsed.right, DELTA);
        assertEquals(crop.bottom, parsed.bottom, DELTA);
    }

    @Test
    public void invalidCropIsRejected() {
        assertNull(PhotoCrop.of(-0.1f, 0f, 1f, 1f));
        assertNull(PhotoCrop.of(0.5f, 0f, 0.5f, 1f));
        assertNull(PhotoCrop.parse("not,a,crop"));
    }

    @Test
    public void panConstraintKeepsImageCoveringFrame() {
        assertEquals(
                20f,
                PhotoCropMath.constrainTranslation(100f, 20f, 220f, 400f),
                DELTA
        );
        assertEquals(
                -180f,
                PhotoCropMath.constrainTranslation(-300f, 20f, 220f, 400f),
                DELTA
        );
        assertEquals(
                -50f,
                PhotoCropMath.constrainTranslation(-50f, 20f, 220f, 400f),
                DELTA
        );
    }

    @Test
    public void minimumScaleCoversSquareFrame() {
        assertEquals(2f, PhotoCropMath.minimumScale(200f, 200f, 400, 100), DELTA);
        assertEquals(2f, PhotoCropMath.minimumScale(200f, 200f, 100, 400), DELTA);
    }
}
