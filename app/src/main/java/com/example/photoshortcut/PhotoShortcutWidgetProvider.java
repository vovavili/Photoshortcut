package com.example.photoshortcut;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

public class PhotoShortcutWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_OPEN = "com.example.photoshortcut.action.OPEN_WIDGET_IMAGE";
    private static final String ACTION_CONFIGURE = "com.example.photoshortcut.action.CONFIGURE_WIDGET_IMAGE";
    private static final int OPEN_REQUEST_OFFSET = 100_000;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            return;
        }

        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(
                new android.content.ComponentName(context, PhotoShortcutWidgetProvider.class)
        );
        onUpdate(context, appWidgetManager, appWidgetIds);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            PhotoShortcutThumbnailCache.deleteThumbnail(context, appWidgetId);
            PhotoShortcutStore.removeWidget(context, appWidgetId);
        }
        super.onDeleted(context, appWidgetIds);
    }

    @Override
    public void onRestored(Context context, int[] oldWidgetIds, int[] newWidgetIds) {
        int count = Math.min(oldWidgetIds.length, newWidgetIds.length);
        for (int index = 0; index < count; index++) {
            PhotoShortcutStore.moveWidgetImage(context, oldWidgetIds[index], newWidgetIds[index]);
            PhotoShortcutThumbnailCache.moveThumbnail(context, oldWidgetIds[index], newWidgetIds[index]);
        }
        super.onRestored(context, oldWidgetIds, newWidgetIds);
        onUpdate(context, AppWidgetManager.getInstance(context), newWidgetIds);
    }

    static void updateWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return;
        }
        appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, appWidgetId));
    }

    private static RemoteViews buildRemoteViews(Context context, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_photo_shortcut);
        Uri imageUri = PhotoShortcutStore.getImageUri(context, appWidgetId);
        if (imageUri == null) {
            showConfigureState(context, views, appWidgetId, R.string.widget_select_photo);
            return views;
        }
        if (!PhotoShortcutThumbnailCache.canOpenImage(context, imageUri)) {
            PhotoShortcutThumbnailCache.deleteThumbnail(context, appWidgetId);
            showConfigureState(context, views, appWidgetId, R.string.widget_reselect_photo);
            return views;
        }

        Bitmap thumbnail = PhotoShortcutThumbnailCache.loadOrCreateRoundedThumbnail(
                context,
                appWidgetId,
                imageUri,
                PhotoShortcutStore.getCrop(context, appWidgetId)
        );
        if (thumbnail == null) {
            showOpenWithoutPreviewState(context, views, appWidgetId);
            return views;
        }

        views.setImageViewBitmap(R.id.widget_image, thumbnail);
        views.setViewVisibility(R.id.widget_label, View.GONE);
        views.setContentDescription(
                R.id.widget_root,
                context.getString(R.string.widget_photo_content_description)
        );
        views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent(context, appWidgetId));
        return views;
    }

    private static void showConfigureState(
            Context context,
            RemoteViews views,
            int appWidgetId,
            int labelResource
    ) {
        String label = context.getString(labelResource);

        views.setImageViewResource(R.id.widget_image, android.R.color.transparent);
        views.setTextViewText(R.id.widget_label, label);
        views.setViewVisibility(R.id.widget_label, View.VISIBLE);
        views.setContentDescription(R.id.widget_root, label);
        views.setOnClickPendingIntent(R.id.widget_root, configurePendingIntent(context, appWidgetId));
    }

    private static void showOpenWithoutPreviewState(
            Context context,
            RemoteViews views,
            int appWidgetId
    ) {
        String label = context.getString(R.string.widget_open_photo);
        views.setImageViewResource(R.id.widget_image, android.R.color.transparent);
        views.setTextViewText(R.id.widget_label, label);
        views.setViewVisibility(R.id.widget_label, View.VISIBLE);
        views.setContentDescription(R.id.widget_root, label);
        views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent(context, appWidgetId));
    }

    private static PendingIntent openPendingIntent(Context context, int appWidgetId) {
        Intent intent = new Intent(context, PhotoShortcutOpenImageActivity.class)
                .setAction(ACTION_OPEN + ":" + appWidgetId)
                .setData(Uri.parse("photoshortcut://widget/open/" + appWidgetId))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);

        return PendingIntent.getActivity(
                context,
                OPEN_REQUEST_OFFSET + appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static PendingIntent configurePendingIntent(Context context, int appWidgetId) {
        Intent intent = new Intent(context, PhotoShortcutConfigureActivity.class)
                .setAction(ACTION_CONFIGURE + ":" + appWidgetId)
                .setData(Uri.parse("photoshortcut://widget/configure/" + appWidgetId))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);

        return PendingIntent.getActivity(
                context,
                appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
