package com.limelight.nvstream.http;

import java.util.Locale;

/** Recognize the same Desktop entry in the chooser and home quick launch. */
public final class DesktopAppMatcher {
    private DesktopAppMatcher() {}

    public static boolean isDefaultName(String name) {
        return name != null && "Desktop".equalsIgnoreCase(name.trim());
    }

    public static boolean matches(String name) {
        if (name == null) return false;
        switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "desktop":
            case "remote desktop":
            case "macos desktop":
            case "데스크톱":
            case "원격 데스크톱":
                return true;
            default:
                return false;
        }
    }

    public static NvApp find(Iterable<NvApp> entries) {
        NvApp match = null;
        for (NvApp entry : entries) {
            if (entry.getAppId() <= 0) continue;
            if (isDefaultName(entry.getAppName())) return entry;
            if (match == null && matches(entry.getAppName())) match = entry;
        }
        return match;
    }
}
