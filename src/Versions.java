package in.xlrrr8.groove;

final class Versions {
    static boolean newer(String tag, String installed) {
        if (!tag.matches("v[0-9]{1,9}([.][0-9]{1,9}){2}"))
            throw new IllegalArgumentException("Unexpected release tag");
        String[] a = tag.substring(1).split("[.]");
        String[] b = installed.split("[.]");
        for (int i = 0; i < 3; i++) {
            int diff = Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i]));
            if (diff != 0) return diff > 0;
        }
        return false;
    }
}
