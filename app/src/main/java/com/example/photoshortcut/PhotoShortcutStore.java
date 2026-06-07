package com.example.photoshortcut;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;

import java.util.Map;

final class PhotoShortcutStore {
    private static final String PREFS_NAME = "photo_shortcut_widgets";
    private static final String URI_KEY_PREFIX = "widget_uri_";
    private static final String CROP_KEY_PREFIX = "widget_crop_";

    private PhotoShortcutStore() {
    }

    static Uri getImageUri(Context context, int appWidgetId) {
        String uriString = getPreferences(context).getString(uriKeyFor(appWidgetId), null);
        return uriString == null ? null : Uri.parse(uriString);
    }

    static PhotoCrop getCrop(Context context, int appWidgetId) {
        return PhotoCrop.parse(getPreferences(context).getString(cropKeyFor(appWidgetId), null));
    }

    static boolean saveWidget(Context context, int appWidgetId, Uri uri, PhotoCrop crop) {
        SharedPreferences preferences = getPreferences(context);
        String previousUri = preferences.getString(uriKeyFor(appWidgetId), null);

        boolean saved = preferences.edit()
                .putString(uriKeyFor(appWidgetId), uri.toString())
                .putString(cropKeyFor(appWidgetId), crop.serialize())
                .commit();

        if (saved && previousUri != null && !previousUri.equals(uri.toString())) {
            releaseReadPermissionIfUnused(context, previousUri);
        }
        return saved;
    }

    static void moveWidgetImage(Context context, int oldWidgetId, int newWidgetId) {
        SharedPreferences preferences = getPreferences(context);
        String oldUriKey = uriKeyFor(oldWidgetId);
        String oldCropKey = cropKeyFor(oldWidgetId);
        String uriString = preferences.getString(oldUriKey, null);
        if (uriString == null) {
            return;
        }

        SharedPreferences.Editor editor = preferences.edit()
                .remove(oldUriKey)
                .remove(oldCropKey)
                .putString(uriKeyFor(newWidgetId), uriString);
        String cropString = preferences.getString(oldCropKey, null);
        if (cropString != null) {
            editor.putString(cropKeyFor(newWidgetId), cropString);
        }
        editor.apply();
    }

    static void removeWidget(Context context, int appWidgetId) {
        SharedPreferences preferences = getPreferences(context);
        String uriString = preferences.getString(uriKeyFor(appWidgetId), null);

        preferences.edit()
                .remove(uriKeyFor(appWidgetId))
                .remove(cropKeyFor(appWidgetId))
                .apply();

        if (uriString != null) {
            releaseReadPermissionIfUnused(context, uriString);
        }
    }

    private static SharedPreferences getPreferences(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String uriKeyFor(int appWidgetId) {
        return URI_KEY_PREFIX + appWidgetId;
    }

    private static String cropKeyFor(int appWidgetId) {
        return CROP_KEY_PREFIX + appWidgetId;
    }

    static void releaseImageUriIfUnused(Context context, Uri uri) {
        releaseReadPermissionIfUnused(context, uri.toString());
    }

    private static void releaseReadPermissionIfUnused(Context context, String uriString) {
        if (isStoredByAnyWidget(context, uriString)) {
            return;
        }

        try {
            context.getContentResolver().releasePersistableUriPermission(
                    Uri.parse(uriString),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (RuntimeException ignored) {
            // The grant may already be gone after provider cleanup, restore, or manual revocation.
        }
    }

    private static boolean isStoredByAnyWidget(Context context, String uriString) {
        for (Map.Entry<String, ?> entry : getPreferences(context).getAll().entrySet()) {
            Object value = entry.getValue();
            if (entry.getKey().startsWith(URI_KEY_PREFIX) && uriString.equals(value)) {
                return true;
            }
        }
        return false;
    }
}
