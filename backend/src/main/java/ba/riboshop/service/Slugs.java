package ba.riboshop.service;

import java.text.Normalizer;
import java.util.Locale;

public final class Slugs {
    private Slugs() {
    }

    public static String slug(String input) {
        String value = input == null ? "" : input.trim().replace('đ', 'd').replace('Đ', 'd');
        value = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        value = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return value.isBlank() ? "kategorija" : value;
    }
}
