package com.example.photoshortcut;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class PhotoCropImageView extends View {
    private static final float MAX_SCALE_MULTIPLIER = 8f;

    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cropFrame = new RectF();
    private final Path overlayPath = new Path();
    private final ScaleGestureDetector scaleDetector;

    private Bitmap bitmap;
    private PhotoCrop initialCrop;
    private float scale;
    private float minimumScale;
    private float translationX;
    private float translationY;
    private float lastTouchX;
    private float lastTouchY;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;

    public PhotoCropImageView(Context context) {
        this(context, null);
    }

    public PhotoCropImageView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PhotoCropImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        overlayPaint.setColor(0xB3000000);
        framePaint.setColor(Color.WHITE);
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(dp(3));
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        setBackgroundColor(Color.BLACK);
    }

    void setImage(Bitmap image, PhotoCrop crop) {
        bitmap = image;
        initialCrop = crop;
        resetTransform();
        invalidate();
    }

    PhotoCrop getCrop() {
        if (bitmap == null || scale <= 0f || cropFrame.isEmpty()) {
            return null;
        }
        float left = (cropFrame.left - translationX) / scale / bitmap.getWidth();
        float top = (cropFrame.top - translationY) / scale / bitmap.getHeight();
        float right = (cropFrame.right - translationX) / scale / bitmap.getWidth();
        float bottom = (cropFrame.bottom - translationY) / scale / bitmap.getHeight();
        return PhotoCrop.of(
                clamp(left, 0f, 1f),
                clamp(top, 0f, 1f),
                clamp(right, 0f, 1f),
                clamp(bottom, 0f, 1f)
        );
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float margin = dp(24);
        float frameSize = Math.max(0f, Math.min(width - margin * 2f, height - margin * 2f));
        float left = (width - frameSize) / 2f;
        float top = (height - frameSize) / 2f;
        cropFrame.set(left, top, left + frameSize, top + frameSize);
        resetTransform();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null || cropFrame.isEmpty()) {
            return;
        }

        RectF destination = new RectF(
                translationX,
                translationY,
                translationX + bitmap.getWidth() * scale,
                translationY + bitmap.getHeight() * scale
        );
        canvas.drawBitmap(bitmap, null, destination, bitmapPaint);

        float radius = cropFrame.width() * 0.12f;
        overlayPath.reset();
        overlayPath.setFillType(Path.FillType.EVEN_ODD);
        overlayPath.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        overlayPath.addRoundRect(cropFrame, radius, radius, Path.Direction.CW);
        canvas.drawPath(overlayPath, overlayPaint);
        canvas.drawRoundRect(cropFrame, radius, radius, framePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) {
            return false;
        }

        scaleDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = event.getPointerId(0);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                int pointerIndex = event.findPointerIndex(activePointerId);
                if (pointerIndex >= 0) {
                    float x = event.getX(pointerIndex);
                    float y = event.getY(pointerIndex);
                    if (!scaleDetector.isInProgress()) {
                        translationX += x - lastTouchX;
                        translationY += y - lastTouchY;
                        constrainTransform();
                        invalidate();
                    }
                    lastTouchX = x;
                    lastTouchY = y;
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                int actionPointerIndex = event.getActionIndex();
                if (event.getPointerId(actionPointerIndex) == activePointerId) {
                    int newPointerIndex = actionPointerIndex == 0 ? 1 : 0;
                    activePointerId = event.getPointerId(newPointerIndex);
                    lastTouchX = event.getX(newPointerIndex);
                    lastTouchY = event.getY(newPointerIndex);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                return true;
            default:
                return true;
        }
    }

    private void resetTransform() {
        if (bitmap == null || cropFrame.isEmpty()) {
            return;
        }
        minimumScale = PhotoCropMath.minimumScale(
                cropFrame.width(),
                cropFrame.height(),
                bitmap.getWidth(),
                bitmap.getHeight()
        );

        PhotoCrop crop = initialCrop != null
                ? initialCrop
                : PhotoCrop.centeredSquare(bitmap.getWidth(), bitmap.getHeight());
        RectF normalizedCrop = crop.toRectF();
        float cropWidth = normalizedCrop.width() * bitmap.getWidth();
        float cropHeight = normalizedCrop.height() * bitmap.getHeight();
        scale = Math.max(
                cropFrame.width() / cropWidth,
                cropFrame.height() / cropHeight
        );
        scale = clamp(scale, minimumScale, minimumScale * MAX_SCALE_MULTIPLIER);
        translationX = cropFrame.left - normalizedCrop.left * bitmap.getWidth() * scale;
        translationY = cropFrame.top - normalizedCrop.top * bitmap.getHeight() * scale;
        constrainTransform();
        invalidate();
    }

    private void constrainTransform() {
        if (bitmap == null) {
            return;
        }
        scale = clamp(scale, minimumScale, minimumScale * MAX_SCALE_MULTIPLIER);
        float scaledWidth = bitmap.getWidth() * scale;
        float scaledHeight = bitmap.getHeight() * scale;
        translationX = PhotoCropMath.constrainTranslation(
                translationX,
                cropFrame.left,
                cropFrame.right,
                scaledWidth
        );
        translationY = PhotoCropMath.constrainTranslation(
                translationY,
                cropFrame.top,
                cropFrame.bottom,
                scaledHeight
        );
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static float clamp(float value, float minimum, float maximum) {
        return PhotoCropMath.clamp(value, minimum, maximum);
    }

    private final class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float previousScale = scale;
            scale = clamp(
                    scale * detector.getScaleFactor(),
                    minimumScale,
                    minimumScale * MAX_SCALE_MULTIPLIER
            );
            float factor = scale / previousScale;
            translationX = detector.getFocusX()
                    - (detector.getFocusX() - translationX) * factor;
            translationY = detector.getFocusY()
                    - (detector.getFocusY() - translationY) * factor;
            constrainTransform();
            invalidate();
            return true;
        }
    }
}
