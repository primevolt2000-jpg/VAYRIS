package com.vayris.assistant;

import java.util.Locale;

/** Small deterministic parser for natural music requests. */
public final class MusicCommandParser {
    private MusicCommandParser() {}

    public static String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT)
            .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
            .replace("ة", "ه").replace("ى", "ي")
            .replaceAll("[ًٌٍَُِّْـ]", "")
            .replaceAll("[^\\p{L}\\p{N} ]", " ")
            .replaceAll("\\s+", " ").trim();
    }

    public static boolean isMusicIntent(String value) {
        String n = normalize(value);
        return n.matches(".*(?:اشغل|شغل|شغلي|شغللي|تشغل|اسمع|سمعني|هاتلي|هات|play).*")
            || n.contains("اغنيه") || n.contains("موسيقى") || n.contains("تراك")
            || n.contains("song") || n.contains("track");
    }

    public static String extractSongQuery(String value) {
        String n = normalize(value);
        String song = n.replaceFirst(
            "^(?:(?:انا|طب|طيب|لو سمحت|من فضلك|ممكن|عايز|عاوز|عاوزه|عايزك|عاوزك|نفسي|ياريت|يا ريت)\\s+)*(?:اشغل(?:لي)?|شغل(?:لي|لنا)?|شغلي|تشغل(?:لي)?|اسمع(?:لي)?|سمعني|هات(?:لي)?|play)\\s+",
            "");
        song = song.replaceFirst("^(?:اغنيه|الاغنيه|موسيقى|الموسيقى|تراك|song|track)\\s*", "");
        song = song.replaceFirst(
            "\\s+(?:على|علي|في|من)\\s+(?:سبوتيفاي|spotify|المشغل|مشغل الموسيقى|الموبايل|التليفون|الجهاز|الملفات|المشغل المحلي|الاغاني عندي)$", "");
        song = song.replaceFirst("\\s+(?:لو سمحت|من فضلك)$", "").trim();
        if (song.equals(n) && !n.matches(".*(?:اغنيه|موسيقى|تراك|song|track).*")) return "";
        if (song.matches("(?:اغنيه|الاغنيه|موسيقى|الموسيقى|تراك|song|track)")) return "";
        return song;
    }
}