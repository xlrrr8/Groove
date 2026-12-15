package in.xlrrr8.groove;
public class PathsTest {
  public static void main(String[] args) {
    for(String path:new String[]{"music/", "Music/Telugu/", "Download/", "DOWNLOAD/Albums/2026/"})
      if(!Paths.accepts(path))throw new AssertionError(path);
    for(String path:new String[]{null, "", "Movies/", "Downloads/", "Music2/", "Android/Music/", "Music/../Movies/", "WhatsApp/Audio/"})
      if(Paths.accepts(path))throw new AssertionError(path);
    System.out.println("Folder tests passed");
  }
}
