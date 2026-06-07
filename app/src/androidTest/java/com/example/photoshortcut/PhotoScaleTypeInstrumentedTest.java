package com.example.photoshortcut;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PhotoScaleTypeInstrumentedTest {
    @Test
    public void widgetImagePreservesAspectRatio() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        View layout = LayoutInflater.from(context).inflate(R.layout.widget_photo_shortcut, null);
        ImageView image = layout.findViewById(R.id.widget_image);

        assertEquals(ImageView.ScaleType.FIT_CENTER, image.getScaleType());
    }

    @Test
    public void configurationPreviewPreservesAspectRatio() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        View layout = LayoutInflater.from(context).inflate(
                R.layout.activity_photo_shortcut_configure,
                null
        );
        ImageView image = layout.findViewById(R.id.configure_preview);

        assertEquals(ImageView.ScaleType.FIT_CENTER, image.getScaleType());
    }
}
