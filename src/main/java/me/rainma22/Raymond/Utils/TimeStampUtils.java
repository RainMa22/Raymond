package me.rainma22.Raymond.Utils;

import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Set;

public class TimeStampUtils {
    private static final Set<String> VALID_SUFFIXES = Set.of("H", "M", "S");

    public static float asSecond(String rawTimeStamp) throws NumberFormatException, DateTimeParseException {
        String timestampString = rawTimeStamp.toUpperCase();
        if (!VALID_SUFFIXES.contains(timestampString.substring(timestampString.length() - 1))) {
            timestampString += "S";
        }
        float seconds = (float) Duration.parse("PT" + timestampString).getSeconds();
        if (seconds < 0) {
            throw new NumberFormatException("Negative timestamp: " + rawTimeStamp);
        }
        return seconds;
    }
}
