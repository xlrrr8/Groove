package in.xlrrr8.groove;
import org.json.*;
public final class MatchesTest {
 public static void main(String[] args)throws Exception{
  String id="ba000000-0000-0000-0000-00000000000a",id2=id.replace('a','f');
  JSONObject result=new JSONObject().put("score",.99).put("recordings",new JSONArray().put(new JSONObject().put("id",id)));
  JSONObject data=new JSONObject().put("results",new JSONArray().put(result));
  JSONObject audio=Matches.fingerprint(data);
  assert audio.getBoolean("sure");
  result.getJSONArray("recordings").put(new JSONObject().put("id",id2));
  assert !Matches.fingerprint(data).getBoolean("sure");
  result.put("score",.32);assert Matches.fingerprint(data)==null;
  JSONArray releases=new JSONArray().put(new JSONObject().put("id",id).put("title","Sun").put("status","Official"));
  JSONObject record=new JSONObject().put("title","Slow Tide").put("length",232000).put("releases",releases)
   .put("artist-credit",new JSONArray().put(new JSONObject().put("name","Mira Vale")));
  JSONArray list=new JSONArray().put(record);
  assert Matches.select(list,"slow tide","mira vale","Unknown",231000,null).getBoolean("sure");
  assert !Matches.select(list,"slow tide","mira vale","Unknown",260000,null).getBoolean("sure");
  assert Matches.select(list,"unknown","unknown","",232000,null)==null;
  assert Matches.select(list,"unknown","unknown","",232000,audio).getBoolean("sure");
  releases.put(new JSONObject().put("id",id2).put("title","Other"));
  assert !Matches.select(list,"unknown","unknown","",232000,audio).getBoolean("sure");
  assert Matches.select(list,"unknown","unknown","Sun",232000,audio).getBoolean("sure");
  assert !Matches.select(list.put(record),"Slow Tide","Mira Vale","Sun",232000,null).getBoolean("sure");
  System.out.println("Confidence, ambiguity, album selection, duration and rejection tests passed");
 }
}
