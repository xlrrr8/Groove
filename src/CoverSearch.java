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
    return parse(new JSONObject(out.toString("UTF-8")));
   }
  }finally{c.disconnect();}
 }
}
