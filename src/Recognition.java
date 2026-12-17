package in.xlrrr8.groove;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.net.*;
import java.util.UUID;
import org.json.*;

final class Recognition {
 static JSONObject send(byte[] wave)throws Exception{
  String boundary="Groove"+UUID.randomUUID();
  byte[] payload=ClipRequest.body(boundary,wave);
  HttpURLConnection c=(HttpURLConnection)new URL("https://api.audd.io/").openConnection();
  try{
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(30000);
   c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(payload.length);
   c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
   try(OutputStream stream=c.getOutputStream()){stream.write(payload);}
   int code=c.getResponseCode();
   if(code==429)throw new IOException("AudD limit reached. Try again tomorrow.");
   if(code==401||code==403)throw new IOException("AudD denied the request. Try again later.");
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

 private static byte[] artwork(JSONObject result)throws Exception{
  JSONObject apple=result.optJSONObject("apple_music");
  JSONObject art=apple==null?null:apple.optJSONObject("artwork");
  if(art==null)return null;
  URL url=new URL(art.optString("url").replace("{w}","1000").replace("{h}","1000"));
  if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||url.getPort()!=-1||
      !url.getHost().matches("is[0-9]+[.]mzstatic[.]com"))return null;
  HttpURLConnection c=(HttpURLConnection)url.openConnection();
  try{
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(6000);c.setReadTimeout(8000);
   if(c.getResponseCode()!=200)return null;
   try(InputStream in=c.getInputStream()){
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    byte[] block=new byte[8192];int n;
    while((n=in.read(block))!=-1){
     if(Thread.interrupted())throw new InterruptedException();
     if(out.size()+n>3000000)return null;
     out.write(block,0,n);
    }
    return out.toByteArray();
   }
  }finally{c.disconnect();}
 }

 private final Home home;
 private final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
 private java.util.concurrent.Future<?> task;
 private volatile int generation;
 Recognition(Home h){home=h;}
 void cancel(){
  generation++;
  if(task!=null)task.cancel(true);
 }
 void destroy(){cancel();io.shutdownNow();}
 void start(long id,int request){
  cancel();
  int ticket=generation;
  for(Player.Track track:Player.songs)if(track.id==id){
   task=io.submit(()->lookup(track,request,ticket));
   return;
  }
  finish(id,request,ticket,null,"Song unavailable.");
 }
 private void lookup(Player.Track track,int request,int ticket){
  String failure="Could not read enough audio. Try another song.";
  try{
   byte[] clip=AudioClip.sample(home,track.uri);
   if(ticket!=generation)return;
   failure="Could not reach AudD. Check your connection and try again.";
   JSONObject reply=send(clip);
   if(ticket!=generation)return;
   if(!"success".equals(reply.optString("status"))){
    finish(track.id,request,ticket,null,"AudD declined the request. The daily test limit may be reached.");
    return;
   }
   JSONObject result=reply.optJSONObject("result");
   if(result==null||result.isNull("title")||result.optString("title").trim().isEmpty()){
    finish(track.id,request,ticket,null,"No match found. Your details are unchanged.");
    return;
   }
   JSONObject match=new JSONObject();
   for(String key:new String[]{"title","artist","album"}){
    String value=result.isNull(key)?"":result.optString(key).trim();
    if(!value.isEmpty()&&value.length()<=500)match.put(key,value);
   }
   byte[] image=null;
   try{image=artwork(result);}catch(Exception ignored){}
   final byte[] cover=image;
   if(ticket!=generation)return;
   home.worker.execute(()->{
    if(ticket!=generation)return;
    if(cover!=null)try{
     String token=home.edits.store(android.graphics.ImageDecoder.createSource(ByteBuffer.wrap(cover)));
     if(ticket==generation){home.edits.stage(token);match.put("picture",token);}
    }catch(Exception ignored){}
    finish(track.id,request,ticket,match,"");
   });
  }catch(Exception e){
   if(e.getMessage()!=null&&e.getMessage().startsWith("AudD "))failure=e.getMessage();
   finish(track.id,request,ticket,null,failure);
  }
 }
 private void finish(long id,int request,int ticket,JSONObject match,String message){
  home.main.post(()->{
   if(ticket!=generation||home.isDestroyed())return;
   home.view.evaluateJavascript("recognitionResult("+id+","+request+","+match+","+JSONObject.quote(message)+")",null);
  });
 }
}
