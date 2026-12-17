package in.xlrrr8.groove;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class CoverSearch {
 static URL endpoint(String query)throws IOException{
  return new URL("https://itunes.apple.com/search?term="+URLEncoder.encode(query.trim(),"UTF-8")+"&entity=song&limit=15&country=IN");
 }
 static List<ArtSources.Choice> parse(JSONObject reply)throws JSONException{
  JSONArray rows=reply.getJSONArray("results");
  List<ArtSources.Choice> items=new ArrayList<>();
  Set<String> labels=new HashSet<>();
  for(int i=0;i<rows.length()&&items.size()<ArtSources.LIMIT;i++){
   JSONObject row=rows.optJSONObject(i);
   if(row==null)continue;
   String url=row.optString("artworkUrl100");
   if(!url.matches("https://is[0-9]+(-ssl)?[.]mzstatic[.]com/.*"))continue;
   String label=row.optString("collectionName",row.optString("trackName","Apple Music"));
   String artist=row.optString("artistName");
   if(!artist.isEmpty())label+=" · "+artist;
   if(labels.add(label))ArtSources.add(items,label,url.replace("/100x100bb.", "/1000x1000bb."));
  }
  return items;
 }
 static List<ArtSources.Choice> find(String query)throws Exception{
  return parse(request(query));
 }
 static String text(JSONObject row,String key){
  if(row.isNull(key))return "";
  String value=row.optString(key).trim();
  return value.length()>500?"":value;
 }
 static JSONArray songs(JSONObject reply,List<ArtSources.Choice> covers)throws JSONException{
  JSONArray rows=reply.getJSONArray("results"),results=new JSONArray();
  Set<String> seen=new HashSet<>();
  for(int i=0;i<rows.length()&&results.length()<6;i++){
   JSONObject row=rows.optJSONObject(i);
   if(row==null)continue;
   String title=text(row,"trackName"),artist=text(row,"artistName"),album=text(row,"collectionName");
   String date=text(row,"releaseDate");
   date=date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}.*")?date.substring(0,10):"";
   if(title.isEmpty()||artist.isEmpty()||!seen.add(Arrays.asList(title,artist,album,date).toString()))continue;
   String url=text(row,"artworkUrl100").replace("/100x100bb.", "/1000x1000bb.");
   String key="";
   if(url.matches("https://is[0-9]+(-ssl)?[.]mzstatic[.]com/.*")){
    ArtSources.add(covers,Integer.toString(covers.size()),url);
    for(ArtSources.Choice c:covers)if(c.url.equals(url))key=c.name;
   }
   results.put(new JSONObject().put("title",title).put("artist",artist).put("album",album)
     .put("releaseDate",date).put("genre",text(row,"primaryGenreName")).put("art",key));
  }
  return results;
 }
 static JSONObject request(String query)throws Exception{
  HttpURLConnection c=(HttpURLConnection)endpoint(query).openConnection();
  try{
   c.setInstanceFollowRedirects(false);
   c.setConnectTimeout(7000);c.setReadTimeout(10000);
   int code=c.getResponseCode();
   if(code==429)throw new java.net.ProtocolException("Search limit reached");
   if(code!=200)throw new IOException();
   try(InputStream in=c.getInputStream()){
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    byte[] b=new byte[8192];int n;
    while((n=in.read(b))!=-1){
     if(Thread.currentThread().isInterrupted()||out.size()+n>512000)throw new IOException();
     out.write(b,0,n);
    }
    return new JSONObject(out.toString("UTF-8"));
   }
  }finally{c.disconnect();}
 }
}
