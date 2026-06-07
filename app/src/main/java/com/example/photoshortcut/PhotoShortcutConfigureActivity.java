package com.example.photoshortcut;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class PhotoShortcutConfigureActivity extends Activity {
    private static final int REQUEST_PICK_IMAGE = 1;
    private static final int REQUEST_EDIT_HIGHLIGHT = 2;
    private static final String STATE_PICKER_LAUNCHED = "picker_launched";
    private static final String STATE_EDITOR_LAUNCHED = "editor_launched";
    private static final String STATE_CANDIDATE_URI = "candidate_uri";
    private static final String STATE_CANDIDATE_IS_REPLACEMENT = "candidate_is_replacement";

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private Uri existingUri;
    private Uri candidateUri;
    private boolean candidateIsReplacement;
    private boolean pickerLaunched;
    private boolean editorLaunched;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        appWidgetId = readAppWidgetId(getIntent());
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        setContentView(R.layout.activity_photo_shortcut_configure);
        existingUri = PhotoShortcutStore.getImageUri(this, appWidgetId);
        restoreState(savedInstanceState);
        bindActions();
        renderConfiguration();

        if (existingUri == null && !pickerLaunched && !editorLaunched) {
            launchImagePicker();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_PICKER_LAUNCHED, pickerLaunched);
        outState.putBoolean(STATE_EDITOR_LAUNCHED, editorLaunched);
        outState.putBoolean(STATE_CANDIDATE_IS_REPLACEMENT, candidateIsReplacement);
        if (candidateUri != null) {
            outState.putString(STATE_CANDIDATE_URI, candidateUri.toString());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_IMAGE) {
            handleImagePickerResult(resultCode, data);
        } else if (requestCode == REQUEST_EDIT_HIGHLIGHT) {
            handleHighlightResult(resultCode, data);
        }
    }

    private void bindActions() {
        Button chooseButton = findViewById(R.id.configure_choose_button);
        Button adjustButton = findViewById(R.id.configure_adjust_button);
        chooseButton.setOnClickListener(view -> launchImagePicker());
        adjustButton.setOnClickListener(view -> {
            if (existingUri != null) {
                candidateUri = existingUri;
                candidateIsReplacement = false;
                launchHighlightEditor(existingUri, PhotoShortcutStore.getCrop(this, appWidgetId));
            }
        });
    }

    private void renderConfiguration() {
        TextView title = findViewById(R.id.configure_title);
        TextView message = findViewById(R.id.configure_message);
        ImageView preview = findViewById(R.id.configure_preview);
        Button chooseButton = findViewById(R.id.configure_choose_button);
        Button adjustButton = findViewById(R.id.configure_adjust_button);

        if (existingUri == null) {
            title.setText(R.string.configure_title);
            message.setText(R.string.configure_message);
            preview.setVisibility(View.GONE);
            adjustButton.setVisibility(View.GONE);
            chooseButton.setText(R.string.configure_choose_button);
            return;
        }

        title.setText(R.string.reconfigure_title);
        message.setText(R.string.reconfigure_message);
        chooseButton.setText(R.string.replace_image);
        adjustButton.setVisibility(View.VISIBLE);
        Bitmap thumbnail = PhotoShortcutThumbnailCache.loadOrCreateRoundedThumbnail(
                this,
                appWidgetId,
                existingUri,
                PhotoShortcutStore.getCrop(this, appWidgetId)
        );
        if (thumbnail == null) {
            preview.setVisibility(View.GONE);
        } else {
            preview.setImageBitmap(thumbnail);
            preview.setVisibility(View.VISIBLE);
        }
    }

    private void handleImagePickerResult(int resultCode, Intent data) {
        pickerLaunched = false;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (existingUri == null) {
                finish();
            }
            return;
        }

        candidateUri = data.getData();
        candidateIsReplacement = existingUri == null || !candidateUri.equals(existingUri);
        persistReadPermission(data, candidateUri);
        launchHighlightEditor(candidateUri, null);
    }

    private void handleHighlightResult(int resultCode, Intent data) {
        editorLaunched = false;
        PhotoCrop crop = data == null
                ? null
                : PhotoCrop.parse(data.getStringExtra(PhotoHighlightActivity.EXTRA_SELECTED_CROP));
        if (resultCode != RESULT_OK || candidateUri == null || crop == null) {
            discardCandidate();
            if (existingUri == null) {
                finish();
            } else {
                renderConfiguration();
            }
            return;
        }

        if (!PhotoShortcutStore.saveWidget(this, appWidgetId, candidateUri, crop)) {
            Toast.makeText(this, R.string.configuration_save_failed, Toast.LENGTH_SHORT).show();
            discardCandidate();
            return;
        }

        PhotoShortcutThumbnailCache.deleteThumbnail(this, appWidgetId);
        PhotoShortcutWidgetProvider.updateWidget(
                this,
                AppWidgetManager.getInstance(this),
                appWidgetId
        );

        Intent result = new Intent()
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        candidateUri = null;
        finish();
    }

    private void restoreState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        pickerLaunched = savedInstanceState.getBoolean(STATE_PICKER_LAUNCHED, false);
        editorLaunched = savedInstanceState.getBoolean(STATE_EDITOR_LAUNCHED, false);
        candidateIsReplacement = savedInstanceState.getBoolean(
                STATE_CANDIDATE_IS_REPLACEMENT,
                false
        );
        String candidateUriString = savedInstanceState.getString(STATE_CANDIDATE_URI);
        candidateUri = candidateUriString == null ? null : Uri.parse(candidateUriString);
    }

    private int readAppWidgetId(Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras == null) {
            return AppWidgetManager.INVALID_APPWIDGET_ID;
        }
        return extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
    }

    private void launchImagePicker() {
        pickerLaunched = true;
        Intent pickIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        try {
            startActivityForResult(pickIntent, REQUEST_PICK_IMAGE);
        } catch (ActivityNotFoundException exception) {
            pickerLaunched = false;
            Toast.makeText(this, R.string.image_picker_unavailable, Toast.LENGTH_SHORT).show();
            if (existingUri == null) {
                finish();
            }
        }
    }

    private void launchHighlightEditor(Uri imageUri, PhotoCrop initialCrop) {
        editorLaunched = true;
        Intent intent = new Intent(this, PhotoHighlightActivity.class)
                .putExtra(PhotoHighlightActivity.EXTRA_IMAGE_URI, imageUri.toString());
        if (initialCrop != null) {
            intent.putExtra(PhotoHighlightActivity.EXTRA_INITIAL_CROP, initialCrop.serialize());
        }
        startActivityForResult(intent, REQUEST_EDIT_HIGHLIGHT);
    }

    private void persistReadPermission(Intent data, Uri imageUri) {
        int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
        if (flags == 0) {
            return;
        }

        try {
            getContentResolver().takePersistableUriPermission(
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (SecurityException ignored) {
            // A temporary grant can still complete configuration; stale access is handled later.
        }
    }

    private void discardCandidate() {
        if (candidateUri != null && candidateIsReplacement) {
            PhotoShortcutStore.releaseImageUriIfUnused(this, candidateUri);
        }
        candidateUri = null;
        candidateIsReplacement = false;
    }
}
