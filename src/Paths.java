package in.xlrrr8.groove;
import java.util.Locale;
final class Paths {
    static boolean accepts(String path) {
        if (path == null || path.contains("../")) return false;
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.startsWith("music/") || lower.startsWith("download/");
    }
}
