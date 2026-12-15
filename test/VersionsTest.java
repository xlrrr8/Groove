package in.xlrrr8.groove;
public class VersionsTest {
    public static void main(String[] args) {
        if (Versions.newer("v0.1.2","0.1.2") || Versions.newer("v0.1.1","0.1.2")
                || !Versions.newer("v0.1.10","0.1.2") || !Versions.newer("v0.2.0","0.1.9"))
            throw new AssertionError();
        for (String tag : new String[]{"v0.1.2/other","v1.2","v1.0.0-beta","1.0.0"}) {
            try { Versions.newer(tag,"0.1.2"); throw new AssertionError(tag); }
            catch (IllegalArgumentException expected) {}
        }
        System.out.println("Version checks passed");
    }
}
