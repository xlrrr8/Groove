package in.xlrrr8.groove;
import org.json.*;
import java.nio.file.Files;
public class CatalogTest {
 static class Timer implements Retry.Clock {
  long ms;
  public long now(){return ms;}
  public void pause(long delay){ms+=delay;}
 }
 public static void main(String[] args)throws Exception{
  Timer t=new Timer();Retry r=new Retry(t);
  int[] count={0};
  assert r.fetch("MusicBrainz",()->{
   if(count[0]++==0)throw new Retry.Busy("4");
   return new byte[]{42};
  })[0]==42;
  assert count[0]==2&&t.ms==4000;
  try{r.fetch("MusicBrainz",()->{throw new Retry.Busy("120");});throw new AssertionError();}
  catch(Catalog.Unavailable e){assert e.getMessage().contains("120");}
  try{r.fetch("MusicBrainz",()->{throw new AssertionError();});throw new AssertionError();}
  catch(Catalog.Unavailable expected){}
  assert r.fetch("iTunes",()->new byte[]{11})[0]==11;
  String id="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
  JSONObject rec=new JSONObject().put("id",id).put("title","Test").put("duration",234)
   .put("artists",new JSONArray().put(new JSONObject().put("name","Artist")))
   .put("releasegroups",new JSONArray().put(new JSONObject().put("id",id).put("title","Sun").put("type","Album")));
  JSONObject response=new JSONObject().put("results",new JSONArray().put(new JSONObject().put("score",1).put("recordings",new JSONArray().put(rec))));
  JSONObject direct=Catalog.direct(response,Matches.fingerprint(response),"",234000);
  assert direct.getString("group").equals(id)&&direct.getBoolean("sure");
  assert Catalog.clean("01. Starboy_(Official Video)_[320kbps].mp3").equals("Starboy"):Catalog.clean("01. Starboy_(Official Video)_[320kbps].mp3");
  assert !Catalog.useful("song_17283");
  Catalog.Source source=url->{
   if(url.startsWith(Catalog.MB))throw new Catalog.Unavailable("MusicBrainz busy");
   assert url.equals("https://itunes.apple.com/search?term=The%20Weeknd%20Starboy&entity=song&limit=6&country=IN"):url;
   return new JSONObject(new String(Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8"));
  };
  try{new Catalog(source,false).search("Starboy","The Weeknd","",230000);throw new AssertionError();}
  catch(Catalog.Unavailable e){assert e.getMessage().contains("fallback");}
  JSONObject m=new Catalog(source,true).search("The Weeknd - Starboy (Official Video).mp3","<unknown>","",230000);
  assert m.getBoolean("itunes")&&!m.getBoolean("sure")&&m.getString("artist").equals("The Weeknd")&&m.getString("album").equals("Starboy"):m;
  System.out.println("Passed backoff, cooldown, fingerprint group, filename cleanup, opt-in and fallback tests");
 }
}
