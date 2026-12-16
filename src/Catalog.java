package in.xlrrr8.groove;

import org.json.*;
import java.util.*;
import java.net.URLEncoder;
import java.io.IOException;

final class Catalog {
 interface Source {JSONObject get(String url)throws Exception;}
 static final String MB="https://musicbrainz.org/ws/2/recording/";
 static final class Unavailable extends IOException {
  Unavailable(String msg){super(msg);}
 }
 private final Source source;
 private final boolean fallback;
 Catalog(Source source,boolean fallback){this.source=source;this.fallback=fallback;}
 static String clean(String text){
  return text.replace('_',' ').replaceAll("(?i)\\.(mp3|m4a|wav|flac|ogg|aac|opus|webm)$","")
   .replaceAll("(?i)\\b(?:www\\.)?[a-z0-9-]+\\.(?:com|in|net|org|cc|me)\\b"," ")
   .replaceAll("(?i)\\b(?:(?:official\\s+)?(?:music\\s+|lyric(?:al)?\\s+)?(?:video|audio)(?:\\s+song)?|official lyrics|lyrics|(?:128|192|256|320)\\s*kbps|(?:720|1080|2160)p|4k|hd)\\b"," ")
   .replaceAll("\\[[a-zA-Z0-9_-]{11}\\]$"," ")
   .replaceAll("[\\[(]\\s*[\\]\\)]"," ").replaceAll("^\\s*\\d{1,2}[.) -]+(?=\\p{L})","")
   .replaceAll("\\s+"," ").replaceAll("^[ |–—-]+|[ |–—-]+$","").trim();
 }
 static boolean useful(String title){
  return Matches.known(title)&&!Matches.norm(title).matches("(song|audio|track|download|aud|ptt)?[0-9]{5,}|(song|audio|track|download)[0-9]*");
 }
 static String base(String s){
  return Matches.norm(s.replaceAll("(?i)\\s*[(\\[]?(?:feat\\.|ft\\.|featuring)\\s+[^)\\]]+[\\]\\)]?",""));
 }
 static String quote(String s){return "\""+s.replace('\\',' ').replace('"',' ')+"\"";}
 static String encode(String s)throws Exception{return URLEncoder.encode(s,"UTF-8").replace("+","%20");}
 static JSONObject direct(JSONObject reply,JSONObject audio,String album,long ms)throws Exception{
  JSONArray results=reply.getJSONArray("results");
  for(int i=0;i<results.length();i++){
   JSONArray recs=results.getJSONObject(i).optJSONArray("recordings");
   for(int j=0;recs!=null&&j<recs.length();j++){
    JSONObject r=recs.getJSONObject(j);
    if(!audio.getString("id").equals(r.optString("id")))continue;
    String title=r.optString("title",""),who="";
    JSONArray artists=r.optJSONArray("artists");
    for(int k=0;artists!=null&&k<artists.length();k++){
     JSONObject a=artists.getJSONObject(k);
     who+=a.optString("name","")+(k+1<artists.length()?a.optString("joinphrase",", "):"");
    }
    if(!Matches.known(title)||!Matches.known(who))continue;
    JSONArray groups=r.optJSONArray("releasegroups");
    String label="",id="";int best=-1;Set<String> labels=new HashSet<>();
    for(int k=0;groups!=null&&k<groups.length();k++){
     JSONObject g=groups.getJSONObject(k);
     String name=g.optString("title","");
     if(!Matches.known(name)||!Matches.uuid(g.optString("id")))continue;
     int rank=Matches.norm(name).equals(Matches.norm(album))?3:"Album".equals(g.optString("type"))?2:1;
     labels.add(Matches.norm(name));
     if(rank>best){best=rank;label=name;id=g.getString("id");}
    }
    long length=r.optLong("duration",0)*1000;
    boolean sure=audio.optBoolean("sure")&&(length<=0||Math.abs(length-ms)<=6000)
     &&(best==3||label.isEmpty()||(!Matches.known(album)&&labels.size()==1));
    return new JSONObject().put("title",title).put("artist",who).put("album",label)
     .put("group",id).put("audio",true).put("sure",sure);
   }
  }
  return null;
 }
 JSONObject search(String raw,String tag,String album,long ms)throws Exception{
  String title=clean(raw),artist=Matches.known(tag)?clean(tag):"";
  if(!useful(title))return null;
  String[] parts=title.split("\\s+[-–—|]\\s+",3);
  String extra="";
  if(parts.length>1){
   if(Matches.norm(artist).equals(Matches.norm(parts[1])))title=parts[0];
   else if(artist.isEmpty()||Matches.norm(artist).equals(Matches.norm(parts[0]))){
    extra=parts[0];title=parts[1];
   }else title=parts[0];
  }
  String who=artist.isEmpty()?extra:artist;
  String q="recording:"+quote(title)+(who.isEmpty()?"":" AND artist:"+quote(who));
  String failure=null;
  try{
   for(int i=0;i<2;i++){
    if(i==1){
     if(who.isEmpty())break;
     q="recording:"+quote(extra.isEmpty()?title:extra);
    }
    JSONArray hits=source.get(MB+"?query="+encode(q)+"&limit=10&fmt=json").getJSONArray("recordings");
    JSONObject m=Matches.select(hits,i==1&&!extra.isEmpty()?extra:title,who,album,ms,null);
    if(m!=null){
     if(i>0||!extra.isEmpty()||!Matches.norm(raw).equals(Matches.norm(title)))m.put("sure",false);
     return m;
    }
   }
  }catch(InterruptedException e){throw e;}
  catch(Exception e){failure=e instanceof Unavailable?e.getMessage():"MusicBrainz did not respond.";}
  if(fallback){
   try{
    String term=(who+" "+title).trim();
    JSONArray hits=source.get("https://itunes.apple.com/search?term="+encode(term)+"&entity=song&limit=6&country=IN").getJSONArray("results");
    JSONObject result=apple(hits,title,who,extra,ms);
    if(result!=null)return result;
    if(failure!=null)throw new Unavailable(failure+" No iTunes match. Try another title.");
   }catch(InterruptedException|Unavailable e){throw e;}
   catch(Exception e){throw new Unavailable("iTunes search unavailable. Check your connection.");}
  }
  if(failure!=null)throw new Unavailable(failure+" Try the optional iTunes fallback.");
  return null;
 }
 static JSONObject apple(JSONArray hits,String title,String artist,String extra,long ms)throws Exception{
  int best=-1;JSONObject result=null;
  for(int i=0;i<hits.length();i++){
   JSONObject item=hits.getJSONObject(i);
   String name=item.optString("trackName",""),who=item.optString("artistName","");
   if(!Matches.known(name)||!Matches.known(who))continue;
   boolean reversed=!extra.isEmpty()&&base(extra).equals(base(name));
   if(!base(title).equals(base(name))&&!reversed)continue;
   long gap=Math.abs(ms-item.optLong("trackTimeMillis",0));
   boolean same=base(who).equals(base(reversed?title:artist));
   if(!same&&ms>0&&gap>15000)continue;
   int score=(same?8:0)+(gap<4000?4:gap<12000?1:0);
   if(score<=best)continue;
   best=score;
   result=new JSONObject().put("title",name).put("artist",who).put("album",item.optString("collectionName",""))
    .put("itunes",true).put("sure",false);
  }
  return result;
 }
}
