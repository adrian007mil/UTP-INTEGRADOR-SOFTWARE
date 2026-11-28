package pe.edu.utp.omnimelody.shared;

import java.text.Normalizer;
import java.util.Locale;

/** Comparación de texto como la del frontend (normalizeText): sin tildes, sin mayúsculas, sin espacios extremos. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    /** true si query está vacío o aparece dentro de alguno de los textos. */
    public static boolean matches(String query, String... haystack) {
        String needle = normalize(query);
        return needle.isEmpty() || normalize(String.join(" ", haystack)).contains(needle);
    }
}
