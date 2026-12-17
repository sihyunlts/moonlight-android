package com.limelight.preferences;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

import java.util.Locale;

public final class SeekBarPreference extends DialogPreference {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String SEEKBAR = "http://schemas.moonlight-stream.com/apk/res/seekbar";

    private final int defaultValue, min, max, step, keyStep, divisor;
    private final String suffix;

    public SeekBarPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        defaultValue = attrs.getAttributeIntValue(ANDROID, "defaultValue",
                PreferenceConfiguration.getDefaultBitrate(context));
        min = attrs.getAttributeIntValue(SEEKBAR, "min", 1);
        max = attrs.getAttributeIntValue(ANDROID, "max", 100);
        step = attrs.getAttributeIntValue(SEEKBAR, "step", 1);
        keyStep = attrs.getAttributeIntValue(SEEKBAR, "keyStep", step);
        divisor = attrs.getAttributeIntValue(SEEKBAR, "divisor", 1);
        int suffixId = attrs.getAttributeResourceValue(ANDROID, "text", 0);
        suffix = suffixId != 0 ? context.getString(suffixId) : attrs.getAttributeValue(ANDROID, "text");
    }

    public int getMin() { return min; }
    public int getMax() { return max; }
    public int getStep() { return step; }
    public int getKeyStep() { return keyStep; }

    public int getProgress() { return getPersistedInt(defaultValue); }

    public void saveProgress(int value) {
        if (callChangeListener(value)) {
            persistInt(value);
            notifyChanged();
        }
    }

    public String formatProgress(int value) {
        String text = divisor == 1
                ? Integer.toString(value)
                : String.format((Locale) null, "%.1f", value / (float) divisor);
        return suffix == null ? text : text + (suffix.length() > 1 ? " " : "") + suffix;
    }
}
