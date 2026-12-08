package xyz.kisde.kisdetweaks.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SoundGains {
    private SoundGains() {}

    public static float get(List<String> entries, String id) {
        for (String entry : entries) {
            int separator = separatorFor(entry, id);
            if (separator < 0) continue;
            try {
                float gain = Float.parseFloat(entry.substring(separator + 1).trim());
                if (Float.isFinite(gain) && gain >= 0F && gain <= 1F) return gain;
            } catch (NumberFormatException ignored) {
                // An invalid setting leaves playback at its default gain.
            }
            break;
        }
        return 1F;
    }

    public static List<String> replace(List<String> entries, String id, float gain) {
        List<String> result = new ArrayList<>();
        for (String entry : entries) {
            if (separatorFor(entry, id) < 0) result.add(entry);
        }
        if (gain < 0.999F) result.add(id + "=" + String.format(Locale.ROOT, "%.2f", gain));
        return result;
    }

    private static int separatorFor(String entry, String id) {
        int separator = entry.lastIndexOf('=');
        return separator > 0 && entry.substring(0, separator).trim().equals(id) ? separator : -1;
    }
}
