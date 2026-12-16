package in.xlrrr8.groove;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.net.*;
import java.util.UUID;
import org.json.*;

final class AudD {
 static final int LIMIT=10;
 static byte[] wave(short[] pcm,int used)throws IOException{
  int rate=11025;
  if(used<rate*5)throw new IOException("Too short");
  int count=Math.min(used,rate*10),start=used-count;
  // Avoid sending silence from a quiet intro or fade.
  long best=-1;
  for(int i=0;i+count<=used;i+=rate){
   long energy=0;
   for(int j=i;j<i+count;j+=16)energy+=(long)pcm[j]*pcm[j];
   if(energy>best){start=i;best=energy;}
  }
  if(best<1000000)throw new IOException("Silent recording");
  ByteBuffer b=ByteBuffer.allocate(44+2*count).order(ByteOrder.LITTLE_ENDIAN);
  b.putInt(0x46464952).putInt(36+2*count).putInt(0x45564157).putInt(0x20746d66).putInt(16);
  b.putShort((short)1).putShort((short)1).putInt(rate).putInt(rate*2).putShort((short)2).putShort((short)16);
  b.putInt(0x61746164).putInt(2*count);
  for(int i=start;i<start+count;i++)b.putShort(pcm[i]);
  return b.array();
 }
 static byte[] body(String boundary,String token,byte[] wave)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  String part="--"+boundary+"\r\nContent-Disposition: form-data; name=";
  out.write((part+"\"api_token\"\r\n\r\n"+token+"\r\n"+part+"\"return\"\r\n\r\nmusicbrainz,deezer\r\n"+
    part+"\"file\"; filename=\"sample.wav\"\r\nContent-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
  out.write(wave);
  out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.US_ASCII));
  return out.toByteArray();
 }
 static JSONObject send(String token,byte[] wave)throws Exception{
  String boundary="Groove"+UUID.randomUUID();
  byte[] payload=body(boundary,token,wave);
  HttpURLConnection c=(HttpURLConnection)new URL("https://api.audd.io/").openConnection();
  try{
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(30000);
   c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(payload.length);
   c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
   try(OutputStream stream=c.getOutputStream()){stream.write(payload);}
   int code=c.getResponseCode();
   if(code==429)throw new Catalog.Unavailable("AudD limit reached. Try again tomorrow.");
   if(code==401||code==403)throw new Catalog.Unavailable("AudD denied the request. Check your token.");
   if(code!=200)throw new IOException();
   try(InputStream in=c.getInputStream()){
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;
    while((n=in.read(block))!=-1){
     if(Thread.interrupted())throw new InterruptedException();
     if(out.size()+n>3000000)throw new IOException();
     out.write(block,0,n);
    }
    return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
   }
  }finally{c.disconnect();}
 }
 static boolean validCover(String url){
  return url.matches("https://cdn-images[.]dzcdn[.]net/images/cover/[a-fA-F0-9]{32}/[0-9x-]+[.]jpg");
 }
 static JSONObject parse(JSONObject reply,long ms)throws Exception{
  if(!"success".equals(reply.optString("status"))){
   JSONObject error=reply.optJSONObject("error");
   int code=error==null?0:error.optInt("error_code",0);
   throw new Catalog.Unavailable("AudD request failed ("+code+"). Check your token or recognition allowance.");
  }
  JSONObject r=reply.optJSONObject("result");if(r==null)return null;
  String title=r.optString("title",""),artist=r.optString("artist",""),album=r.isNull("album")?"":r.optString("album","");
  if(!Matches.known(title)||!Matches.known(artist))return null;
  String art="";boolean confirmed=false;
  JSONObject d=r.optJSONObject("deezer");
  if(d!=null&&d.optJSONObject("artist")!=null&&d.optJSONObject("album")!=null){
   JSONObject a=d.getJSONObject("album");
   String name=a.optString("title","");
   String base=Matches.norm(album);
   boolean same=Matches.norm(d.getJSONObject("artist").optString("name")).equals(Matches.norm(artist))
     &&Catalog.base(d.optString("title_short",d.optString("title"))).equals(Catalog.base(title));
   if(same&&(base.isEmpty()||Matches.norm(name).equals(base)||Matches.norm(name).startsWith(base+"superdeluxe")||Matches.norm(name).startsWith(base+"deluxe"))){
    art=a.optString("cover_xl",a.optString("cover_big",""));
    if(!validCover(art))art="";
    if(!album.isEmpty()&&!Matches.norm(name).equals(base))album=name;
    if(album.isEmpty())album=name;
    confirmed=ms>0&&d.optLong("duration")>0&&Math.abs(ms-d.optLong("duration")*1000)<=5000;
   }
  }
  JSONObject result=new JSONObject().put("title",title).put("artist",artist).put("album",album)
   .put("audd",true).put("art",art);
  JSONArray recordings=r.optJSONArray("musicbrainz");
  if(recordings!=null){
   JSONObject m=Matches.select(recordings,title,artist,album,ms,null);
   if(m!=null&&Catalog.base(m.optString("title")).equals(Catalog.base(title))&&Matches.norm(m.optString("artist")).equals(Matches.norm(artist))){
    if(m.optBoolean("sure"))confirmed=true;
    if(album.isEmpty()||Matches.norm(album).equals(Matches.norm(m.optString("album")))){
     result.put("release",m.optString("release",""));
     if(album.isEmpty())result.put("album",m.optString("album",""));
    }
   }
  }
  return result.put("sure",confirmed);
 }
}
