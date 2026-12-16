package in.xlrrr8.groove;
import org.json.*;
import java.util.*;
final class Matches {
 static String norm(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}\\p{M}]","");}
 static boolean known(String s){
  String n=norm(s);
  return !n.isEmpty()&&!n.matches("unknown(artist|album|title)?|music|download|downloads|track[0-9]*");
 }
 static boolean uuid(String id){return id.matches("[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}");}
 static JSONObject fingerprint(JSONObject data)throws JSONException{
  JSONArray results=data.optJSONArray("results");
  Map<String,Double> scores=new LinkedHashMap<>();
  for(int i=0;results!=null&&i<results.length();i++){
   JSONObject r=results.getJSONObject(i);JSONArray rec=r.optJSONArray("recordings");
   for(int j=0;rec!=null&&j<rec.length();j++){
    String id=rec.getJSONObject(j).optString("id");
    if(uuid(id))scores.put(id,Math.max(scores.getOrDefault(id,0d),r.optDouble("score",0)));
   }
  }
  String id="";double best=0,next=0;
  for(String key:scores.keySet()){
   double score=scores.get(key);
   if(score>best){next=best;best=score;id=key;}else next=Math.max(next,score);
  }
  return best<.65?null:new JSONObject().put("id",id).put("sure",best>=.93&&best-next>=.1);
 }
 static JSONObject select(JSONArray list,String title,String artist,String album,long ms,JSONObject audio)throws JSONException{
  int best=-1,second=-1;JSONObject match=null;
  for(int i=0;i<list.length();i++){
   JSONObject rec=list.getJSONObject(i);String name=rec.optString("title","");
   JSONArray credits=rec.optJSONArray("artist-credit");String who="";
   for(int j=0;credits!=null&&j<credits.length();j++){
    JSONObject credit=credits.getJSONObject(j);
    who+=credit.optString("name","")+credit.optString("joinphrase","");
   }
   if(!known(name)||!known(who))continue;
   boolean sameTitle=norm(title).equals(norm(name)),sameArtist=norm(artist).equals(norm(who));
   long duration=rec.optLong("length",0),gap=Math.abs(ms-duration);
   boolean close=ms>0&&duration>0&&gap<=3000;
   if(audio==null&&!sameTitle&&!sameArtist&&!norm(title).contains(norm(name)))continue;
   int rank=(sameTitle?5:0)+(sameArtist?5:0)+(close?4:0);
   String release="",chosen="";int preference=-1;Set<String> albums=new HashSet<>();
   JSONArray releases=rec.optJSONArray("releases");
   for(int j=0;releases!=null&&j<releases.length();j++){
    JSONObject r=releases.getJSONObject(j);
    String label=r.optString("title",""),id=r.optString("id","");
    if(!uuid(id)||!known(label)||!"Official".equalsIgnoreCase(r.optString("status","Official")))continue;
    JSONObject group=r.optJSONObject("release-group");
    int priority=norm(album).equals(norm(label))?5:group!=null&&"Album".equals(group.optString("primary-type"))?2:1;
    albums.add(norm(label));
    if(priority>preference){release=id;chosen=label;preference=priority;}
   }
   if(preference==5)rank+=2;
   if(rank<=best){second=Math.max(second,rank);continue;}
   second=best;best=rank;
   boolean reliable=audio!=null?audio.optBoolean("sure")&&(duration<=0||ms<=0||gap<=6000):sameTitle&&sameArtist&&close;
   boolean albumSafe=preference==5||(!known(album)&&albums.size()==1);
   match=new JSONObject().put("title",name).put("artist",who).put("album",chosen)
    .put("release",release).put("audio",audio!=null).put("sure",reliable&&(albumSafe||chosen.isEmpty()));
  }
  if(match!=null&&best==second)match.put("sure",false);
  return match;
 }
}
