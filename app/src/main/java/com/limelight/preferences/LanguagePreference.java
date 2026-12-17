package com.limelight.preferences;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.AttributeSet;

import androidx.preference.ListPreference;

public final class LanguagePreference extends ListPreference {
    public LanguagePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public boolean openSystemSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                Intent intent = new Intent(Settings.ACTION_APP_LOCALE_SETTINGS);
                intent.addCategory(Intent.CATEGORY_DEFAULT);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
                getContext().startActivity(intent);
                return true;
            } catch (ActivityNotFoundException ignored) {
                // Fall back to the in-app language list.
            }
        }
        return false;
    }
}
