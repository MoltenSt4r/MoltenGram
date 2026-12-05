package com.exteragram.messenger.utils.system;

import org.telegram.messenger.Utilities;
import org.telegram.utils.settings.SharedSettings;

import app.exteraless.utils.AppUtils;

public final class SystemUtils {

    private SystemUtils() {
    }

    public static int getRoundVideoResolution() {
        return AppUtils.getRoundVideoResolution(384);
    }

    public static int getRoundVideoBitrate() {
        return Math.max(1, SharedSettings.roundVideoVideoBitrate.get() / 1000);
    }

    public static int getRoundAudioBitrate() {
        return 64;
    }

    public static long getRoundVideoMaxDurationMs() {
        return Utilities.clamp(83886080000L / ((Math.max(1, getRoundVideoBitrate())
                + Math.max(0, getRoundAudioBitrate())) * 1024L), 60000L, 10000L);
    }
}
