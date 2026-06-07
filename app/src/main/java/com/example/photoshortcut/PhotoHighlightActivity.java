package com.example.photoshortcut;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Bundle;
import android.util.Size;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PhotoHighlightActivity extends Activity {
    static final String EXTRA_IMAGE_URI = "image_uri";
    static final String EXTRA_INITIAL_CROP = "initial_crop";
    static final String EXTRA_SELECTED_CROP = "selected_crop";

    private static final int MAX_EDITOR_IMAGE_SIDE_PX = 2048;

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private PhotoCropImageView cropView;
    private ProgressBar progressBar;
    private Button saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_highlight);
        setResult(RESULT_CANCELED);
        applySystemBarInsets(findViewById(R.id.highlight_root));

        cropView = findViewById(R.id.highlight_crop_view);
        progressBar = findViewById(R.id.highlight_progress);
        saveButton = findViewById(R.id.highlight_save_button);
        Button cancelButton = findViewById(R.id.highlight_cancel_button);

        String uriString = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        if (uriString == null) {
            finish();
            return;
        }
        Uri imageUri = Uri.parse(uriString);
        PhotoCrop initialCrop = PhotoCrop.parse(getIntent().getStringExtra(EXTRA_INITIAL_CROP));

        saveButton.setEnabled(false);
        cancelButton.setOnClickListener(view -> finish());
        saveButton.setOnClickListener(view -> saveCrop());
        loadImage(imageUri, initialCrop);
    }

    @Override
    protected void onDestroy() {
        imageExecutor.shutdownNow();
        super.onDestroy();
    }

    private void loadImage(Uri imageUri, PhotoCrop initialCrop) {
        imageExecutor.execute(() -> {
            Bitmap bitmap = decodeBoundedBitmap(imageUri);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                if (bitmap == null) {
                    Toast.makeText(this, R.string.highlight_load_failed, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                cropView.setImage(bitmap, initialCrop);
                saveButton.setEnabled(true);
            });
        });
    }

    private Bitmap decodeBoundedBitmap(Uri imageUri) {
        try {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), imageUri);
            return ImageDecoder.decodeBitmap(source, (decoder, info, decoderSource) -> {
                decoder.setTargetSampleSize(calculateSampleSize(info.getSize()));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    private int calculateSampleSize(Size imageSize) {
        int longestSide = Math.max(imageSize.getWidth(), imageSize.getHeight());
        int sampleSize = 1;
        while (longestSide / (sampleSize * 2) >= MAX_EDITOR_IMAGE_SIDE_PX) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private void saveCrop() {
        PhotoCrop crop = cropView.getCrop();
        if (crop == null) {
            return;
        }
        setResult(
                RESULT_OK,
                new Intent().putExtra(EXTRA_SELECTED_CROP, crop.serialize())
        );
        finish();
    }

    private void applySystemBarInsets(View root) {
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + systemBars.bottom
            );
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
