package in.xlrrr8.groove;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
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

 private final ExecutorService covers=Executors.newFixedThreadPool(3);
 private void fetchCovers(long id,int request,int ticket,List<ArtSources.Choice> items,boolean perRecording)throws Exception{
  ExecutorCompletionService<byte[]> queue=new ExecutorCompletionService<>(covers);
  Map<Future<byte[]>,String> tasks=new HashMap<>();
  Set<String> hashes=new HashSet<>();
  try{
   for(ArtSources.Choice item:items){
    if(ticket!=generation)return;
    tasks.put(queue.submit(()->ArtSources.download(item)),item.name);
   }
   long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(18);
   for(int i=0;i<items.size();i++){
    Future<byte[]> task=queue.poll(end-System.nanoTime(),TimeUnit.NANOSECONDS);
    if(task==null||ticket!=generation)break;
    byte[] bytes;
    try{bytes=task.get();}catch(ExecutionException ignored){continue;}
    if(bytes==null||(!perRecording&&!hashes.add(Arrays.toString(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)))))continue;
    String source=tasks.get(task);
    home.worker.execute(()->{
     if(ticket!=generation)return;
     try{
      String token=home.edits.store(android.graphics.ImageDecoder.createSource(ByteBuffer.wrap(bytes)));
      if(ticket!=generation){home.edits.clean();return;}
      home.edits.stage(id,token);
      notifyCover(id,request,ticket,token,source);
     }catch(Exception ignored){}
    });
   }
  }finally{
   for(Future<?> f:tasks.keySet())f.cancel(true);
   if(ticket==generation)home.worker.execute(()->notifyCover(id,request,ticket,"",""));
  }
 }
 private void notifyCover(long id,int request,int ticket,String token,String source){
  home.main.post(()->{
   if(ticket!=generation||home.isDestroyed())return;
   home.view.evaluateJavascript("coverResult("+id+","+request+","+JSONObject.quote(token)+","+JSONObject.quote(source)+")",null);
  });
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
 void destroy(){cancel();io.shutdownNow();covers.shutdownNow();}
 void findSongs(long id,int request,String query){
  cancel();
  int ticket=generation;
  task=io.submit(()->{
   try{
    if(query==null||query.trim().isEmpty()||query.length()>200)throw new IOException();
    List<ArtSources.Choice> covers=new ArrayList<>();
    JSONArray songs=CoverSearch.songs(CoverSearch.request(query),covers);
    if(ticket!=generation)return;
    songResult(id,request,ticket,songs,songs.length()==0?"No matches. Try a shorter title or add the artist.":"");
    if(!covers.isEmpty())fetchCovers(id,request,ticket,covers,true);
   }catch(Exception e){
    if(ticket==generation)songResult(id,request,ticket,new JSONArray(),e instanceof ProtocolException?
     "Apple search is busy. Try again later.":"Search failed. Check your connection and retry.");
   }
  });
 }
 private void songResult(long id,int request,int ticket,JSONArray songs,String message){
  home.main.post(()->{
   if(ticket!=generation||home.isDestroyed())return;
   home.view.evaluateJavascript("songResults("+id+","+request+","+songs+","+JSONObject.quote(message)+")",null);
  });
 }
 void search(long id,int request,String query){
  cancel();
  int ticket=generation;
  if(query==null||query.trim().isEmpty()||query.length()>200){
   notifyCover(id,request,ticket,"","Enter a title or artist.");
   return;
  }
  task=io.submit(()->{
   try{
    List<ArtSources.Choice> matches=CoverSearch.find(query);
    if(ticket!=generation)return;
    if(matches.isEmpty())notifyCover(id,request,ticket,"","No matches. Try a shorter title or a different spelling.");
    else fetchCovers(id,request,ticket,matches,false);
   }catch(Exception e){
    if(ticket==generation)notifyCover(id,request,ticket,"",e instanceof ProtocolException?
      "Apple search is busy. Try again later.":"Could not reach Apple. Check your connection and retry.");
   }
  });
 }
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
   List<ArtSources.Choice> choices=ArtSources.choices(result);
   match.put("loading",!choices.isEmpty());
   finish(track.id,request,ticket,match,"");
   if(!choices.isEmpty())fetchCovers(track.id,request,ticket,choices,false);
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
