package ru.mcplugins.tpa.manager;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {

    private static final Pattern PART = Pattern.compile("(\\d{1,7})([smhdсмчд])");
    private static final Pattern FULL = Pattern.compile("(?:\\d{1,7}[smhdсмчд])+");

    private DurationParser() {
    }

    public static long seconds(String text) {
        String value = text.toLowerCase(Locale.ROOT).replace(" ", "");
        if (!FULL.matcher(value).matches()) {
            return -1L;
        }
        long total = 0L;
        Matcher part = PART.matcher(value);
        while (part.find()) {
            long amount = Long.parseLong(part.group(1));
            total += switch (part.group(2)) {
                case "d", "д" -> amount * 86400L;
                case "h", "ч" -> amount * 3600L;
                case "m", "м" -> amount * 60L;
                default -> amount;
            };
        }
        return total > 0L ? total : -1L;
    }

    public static String format(long seconds) {
        StringBuilder out = new StringBuilder();
        long[] sizes = {86400L, 3600L, 60L, 1L};
        String[] units = {"d", "h", "m", "s"};
        long left = Math.max(0L, seconds);
        for (int i = 0; i < sizes.length; i++) {
            long amount = left / sizes[i];
            left %= sizes[i];
            if (amount > 0) {
                out.append(out.isEmpty() ? "" : " ").append(amount).append(units[i]);
            }
        }
        return out.isEmpty() ? "0s" : out.toString();
    }
}
