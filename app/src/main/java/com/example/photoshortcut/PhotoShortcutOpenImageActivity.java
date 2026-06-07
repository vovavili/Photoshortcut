package com.example.photoshortcut;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

public class PhotoShortcutOpenImageActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int appWidgetId = readAppWidgetId(getIntent());
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        Uri imageUri = PhotoShortcutStore.getImageUri(this, appWidgetId);
        if (imageUri == null || !PhotoShortcutThumbnailCache.canOpenImage(this, imageUri)) {
            showReselectFlow(appWidgetId);
            finish();
            return;
        }

        try {
            Intent viewIntent = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(imageUri, getImageMimeType(imageUri))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            viewIntent.setClipData(ClipData.newUri(
                    getContentResolver(),
                    getString(R.string.widget_photo_content_description),
                    imageUri
            ));
            startActivity(viewIntent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.image_open_unavailable, Toast.LENGTH_SHORT).show();
        } catch (SecurityException exception) {
            showReselectFlow(appWidgetId);
        } finally {
            finish();
        }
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

    private String getImageMimeType(Uri imageUri) {
        String mimeType = getContentResolver().getType(imageUri);
        return mimeType != null && mimeType.startsWith("image/")
                ? mimeType
                : "image/*";
    }

    private void showReselectFlow(int appWidgetId) {
        PhotoShortcutThumbnailCache.deleteThumbnail(this, appWidgetId);
        PhotoShortcutWidgetProvider.updateWidget(
                this,
                AppWidgetManager.getInstance(this),
                appWidgetId
        );
        Toast.makeText(this, R.string.image_access_lost, Toast.LENGTH_SHORT).show();

        Intent configureIntent = new Intent(this, PhotoShortcutConfigureActivity.class)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        try {
            startActivity(configureIntent);
        } catch (ActivityNotFoundException ignored) {
            // The widget is already updated to a reselect state.
        }
    }
}
