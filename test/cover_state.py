"""Run Player's actual cover callbacks on a JVM with a fake handler and decoder."""
from pathlib import Path
import sys
player=(Path(__file__).resolve().parents[1]/'src/Player.java').read_text()
def portion(a,b): return player[player.index(a):player.index(b,player.index(a))]
assert '.setLargeIcon(cover)' in player and 'METADATA_KEY_ALBUM_ART,cover' in player
assert '++revision;' in portion('void clear()', 'void fail()')
src='''
import java.util.*;
import java.util.concurrent.*;
public class PlaybackCheck {
 static class Uri {}
 static class Bitmap {String key;Bitmap(String k){key=k;}}
 static class CoverLoader {
  static Bitmap load(PlaybackCheck p, Uri u,String token){return new Bitmap(token);}
 }
 static class Handler {
  BlockingQueue<Runnable> tasks=new LinkedBlockingQueue<>();
  void post(Runnable r){tasks.add(r);}
  Runnable next()throws Exception{return tasks.poll(3,TimeUnit.SECONDS);}
 }
 PlaybackCheck live=this;
 Handler handler=new Handler();
 Track song;
 ExecutorService artwork=Executors.newSingleThreadExecutor();
 Future<?> artworkTask;
 int revision;
 Bitmap cover;
 List<Track> songs;
 String shown;
 void metadata(){shown=song.title+":"+(cover==null?"-":cover.key);}
 void publish(){}
''' +portion('static class Track','static volatile List')+portion('private void requestCover','void load(Track')+'''
 void run()throws Exception{
  song=new Track(1,"One","A","Album","first",new Uri());
  requestCover();
  Runnable late=handler.next();
  song=new Track(2,"Two","A","Album","next",new Uri());
  requestCover();handler.next().run();late.run();
  assert shown.equals("Two:next");
  songs=List.of(new Track(2,"Two","A","Album","edited",song.uri));
  refreshTags();assert shown.equals("Two:-");handler.next().run();assert shown.equals("Two:edited");
  songs=List.of(new Track(2,"Changed","A","Album","edited",song.uri));
  refreshTags();assert shown.equals("Changed:edited");
  songs=List.of(new Track(2,"Changed","A","Album","",song.uri));
  refreshTags();handler.next().run();assert shown.equals("Changed:");
  requestCover();Runnable pending=handler.next();live=null;shown="stopped";pending.run();assert shown.equals("stopped");
  System.out.println("Stale image, cover-only edit, title edit, reset and service shutdown passed");
 }
 public static void main(String[] args)throws Exception{
  PlaybackCheck p=new PlaybackCheck();
  try{p.run();}finally{p.artwork.shutdownNow();}
 }
}
'''
Path(sys.argv[1]).write_text(src)
