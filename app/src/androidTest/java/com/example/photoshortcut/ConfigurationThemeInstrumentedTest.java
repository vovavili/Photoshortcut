package com.example.photoshortcut;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ConfigurationThemeInstrumentedTest {
    @Test
    public void configurationScreenUsesDifferentDayAndNightColors() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        View lightLayout = inflateConfiguration(context, Configuration.UI_MODE_NIGHT_NO);
        View darkLayout = inflateConfiguration(context, Configuration.UI_MODE_NIGHT_YES);

        assertNotEquals(backgroundColor(lightLayout), backgroundColor(darkLayout));
        assertNotEquals(titleColor(lightLayout), titleColor(darkLayout));
    }

    @Test
    public void configurationMessageKeepsSecondaryEmphasis() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        View lightLayout = inflateConfiguration(context, Configuration.UI_MODE_NIGHT_NO);
        View darkLayout = inflateConfiguration(context, Configuration.UI_MODE_NIGHT_YES);

        assertEquals(0.7f, lightLayout.findViewById(R.id.configure_message).getAlpha(), 0.001f);
        assertEquals(0.7f, darkLayout.findViewById(R.id.configure_message).getAlpha(), 0.001f);
    }

    private View inflateConfiguration(Context context, int nightMode) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightMode;
        Context configuredContext = context.createConfigurationContext(configuration);
        Context themedContext = new ContextThemeWrapper(
                configuredContext,
                R.style.Theme_PhotoShortcut_NoActionBar
        );
        return LayoutInflater.from(themedContext).inflate(
                R.layout.activity_photo_shortcut_configure,
                null
        );
    }

    private int backgroundColor(View layout) {
        return ((ColorDrawable) layout.getBackground()).getColor();
    }

    private int titleColor(View layout) {
        TextView title = layout.findViewById(R.id.configure_title);
        return title.getCurrentTextColor();
    }
}
