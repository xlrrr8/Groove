package in.xlrrr8.groove;

import android.content.*;
import android.graphics.*;
import android.net.*;
import android.os.SystemClock;
import android.webkit.WebResourceResponse;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Smart {
 private final Home home;
 private final SharedPreferences prefs;
 private final File dir;
 private final ExecutorService jobs=Executors.newSingleThreadExecutor();
 private Future<?> task;
 private volatile boolean running;
 private volatile String status="Ready";
 private long last;
 private long resumeAfter;
 private volatile int generation;
 private volatile Map<Long,JSONArray> songs=Collections.emptyMap();
 private static final String MB="https://musicbrainz.org/ws/2/recording/";
 Smart(Home h){
  home=h;prefs=h.getSharedPreferences("smart",0);
  dir=new File(h.getFilesDir(),"smart_art");dir.mkdirs();
 }
 void destroy(){stop();jobs.shutdownNow();}
 void stop(){
  generation++;
  if(task!=null)task.cancel(true);
  running=false;status="Scan stopped";
 }
 private boolean on(String key){return prefs.getBoolean(key,key.equals("covers"));}
 String field(long id,String k,String value){
  String text=prefs.getString(k+id,"");
  return text.isEmpty()?value:text;
 }
 WebResourceResponse image(long id)throws IOException{
  String name=field(id,"cover","");
  if(name.isEmpty())return null;
  File f=new File(dir,id+".jpg");
  return f.isFile()?new WebResourceResponse("image/jpeg",null,new FileInputStream(f)):null;
 }
 void forget(long id){
  SharedPreferences.Editor e=prefs.edit();
  for(String k:new String[]{"cover","title","artist","album","review","applied"})e.remove(k+id);
  e.putBoolean("seen"+id,true).apply();
  new File(dir,id+".jpg").delete();
 }
 void library(JSONArray list){
  Map<Long,JSONArray> next=new LinkedHashMap<>();
  for(int i=0;i<list.length();i++){
   JSONArray t=list.optJSONArray(i);next.put(t.optLong(0),t);
  }
  songs=next;
  if(on("auto")&&!running&&home.active&&SystemClock.elapsedRealtime()>=resumeAfter&&online()){
   for(long id:next.keySet())if(!on("seen"+id)){start("new",0);break;}
  }
 }
 String state(){
  try{
   JSONObject obj=new JSONObject().put("status",status).put("running",running);
   JSONArray pending=new JSONArray(),done=new JSONArray();
   for(long id:songs.keySet()){
    if(on("applied"+id))done.put(id);
    String raw=prefs.getString("review"+id,"");
    if(!raw.isEmpty())pending.put(new JSONObject(raw).put("id",id));
   }
   return obj.put("pending",pending).put("done",done).put("auto",on("auto")).put("wifi",on("wifi"))
    .put("covers",on("covers")).put("key",prefs.contains("client")).put("user",prefs.contains("user")).toString();
  }catch(Exception e){return "{}";}
 }
 void update(){
  if(!home.isDestroyed())home.view.evaluateJavascript("smartUpdate("+state()+")",null);
 }
 void action(String op,long id,String value){
  if(op.equals("stop")){stop();resumeAfter=SystemClock.elapsedRealtime()+60000;home.scan();update();return;}
  if(running){status="Finish or stop the current scan first.";update();return;}
  SharedPreferences.Editor e=prefs.edit();
  switch(op){
   case "auto":case "wifi":case "covers":
    if(op.equals("auto")&&!on("auto")){
     if(songs.isEmpty()&&home.checkSelfPermission(home.permission)!=0){status="Allow music access first.";break;}
     for(long n:songs.keySet())e.putBoolean("seen"+n,true);
    }
    e.putBoolean(op,!on(op)).apply();status="Settings saved";break;
   case "keys":
    String[] keys=value.split(":",-1);
    if(keys.length!=2||!value.matches("[A-Za-z0-9_-]{0,128}:[A-Za-z0-9_-]{0,128}")){status="Check the keys and try again.";break;}
    if(keys[0].isEmpty()&&keys[1].isEmpty()){status="Paste a key before saving.";break;}
    if(!keys[0].isEmpty())e.putString("client",keys[0]);
    if(!keys[1].isEmpty())e.putString("user",keys[1]);
    e.apply();status="Keys saved on this phone";break;
   case "clear":e.remove("client").remove("user").apply();status="Using title and artist lookup";break;
   case "undo":forget(id);home.scan();status="Automatic changes removed";break;
   case "skip":e.remove("review"+id).apply();status="Suggestion dismissed";break;
   case "all":case "one":case "apply":start(op,id);return;
   default:return;
  }
  update();
 }
 private boolean online(){
  ConnectivityManager cm=home.getSystemService(ConnectivityManager.class);
  NetworkCapabilities c=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return c!=null&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&(!on("wifi")||c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
 }
 private void start(String op,long id){
  if(!online()){status=on("wifi")?"Connect to Wi-Fi and retry.":"Connect to the internet and retry.";update();return;}
  List<JSONArray> queue=new ArrayList<>();
  for(JSONArray t:songs.values()){
   long n=t.optLong(0);
   if(op.equals("all")||n==id||(op.equals("new")&&!on("seen"+n)))queue.add(t);
  }
  if(queue.isEmpty()){status="No songs available";update();return;}
  int ticket=++generation;
  running=true;status="Starting lookup…";update();
  task=jobs.submit(()->{
   int applied=0,review=0,miss=0,artMiss=0,processed=0;
   String report;
   try{
    for(JSONArray t:queue){
     if(Thread.interrupted())throw new InterruptedException();
     long n=t.optLong(0);if(!songs.containsKey(n))continue;
     if(home.edits.manual(n,"title")&&(home.edits.manual(n,"cover")||!on("covers"))){
      prefs.edit().putBoolean("seen"+n,true).remove("review"+n).apply();
      if(queue.size()==1)throw new Problem("Manual edits are protected. Restore original details in Edit song to replace them.");
      miss++;continue;
     }
     status="Checking "+(++processed)+" of "+queue.size()+" · "+t.optString(1);
     home.main.post(()->{if(ticket==generation&&!home.isDestroyed())home.view.evaluateJavascript("smartProgress("+JSONObject.quote(status)+")",null);});
     JSONObject m=op.equals("apply")?new JSONObject(prefs.getString("review"+n,"{}")):lookup(t);
     if(Thread.interrupted())throw new InterruptedException();
     if(m==null||!m.has("title")){prefs.edit().remove("review"+n).apply();miss++;}
     else if(!op.equals("apply")&&(!m.optBoolean("sure")||op.equals("one"))){
      prefs.edit().putString("review"+n,m.toString()).apply();review++;
     }else{
      if(!apply(n,m))artMiss++;
      applied++;
     }
     prefs.edit().putBoolean("seen"+n,true).apply();
    }
    report=applied+" applied · "+review+" to review · "+miss+" unmatched"+(artMiss>0?" · "+artMiss+" covers unavailable":"");
   }catch(InterruptedException ex){return;}
    catch(Problem ex){report=ex.getMessage();}
    catch(Exception ex){report="Lookup interrupted. Check the network or retry later.";}
   final boolean refresh=applied>0,failed=!report.contains(" applied");
   final String message=report;
   home.main.post(()->{
    if(ticket!=generation||home.isDestroyed())return;
    if(failed)resumeAfter=SystemClock.elapsedRealtime()+60000;
    status=message;running=false;update();
    if(refresh)home.scan();
   });
  });
 }

 private boolean apply(long id,JSONObject result)throws Exception{
  String release=result.optString("release","");
  boolean fetch=on("covers")&&!home.edits.manual(id,"cover");
  boolean got=false;
  if(fetch&&Matches.uuid(release)){
   try{
    byte[] bytes=request("https://coverartarchive.org/release/"+release+"/front-500",null,true);
    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
    BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
    if(opts.outHeight>0&&opts.outWidth>0&&opts.outHeight<=2048&&opts.outWidth<=2048){
     opts.inJustDecodeBounds=false;
     Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
     if(b!=null){
      File temp=new File(dir,id+".tmp");
      try(FileOutputStream out=new FileOutputStream(temp)){got=b.compress(Bitmap.CompressFormat.JPEG,90,out);}
      finally{b.recycle();}
      got=got&&temp.renameTo(new File(dir,id+".jpg"));
     }
    }
   }catch(Problem ex){throw ex;}catch(IOException ignored){}
  }
  if(Thread.interrupted())throw new InterruptedException();
  if(!songs.containsKey(id))return false;
  SharedPreferences.Editor e=prefs.edit();
  for(String key:new String[]{"title","artist","album"}){
   String v=result.optString(key,"").trim();
   if(!v.isEmpty()&&v.length()<=500&&!home.edits.manual(id,key))e.putString(key+id,v);
  }
  if(got)e.putString("cover"+id,"smart"+System.currentTimeMillis());
  else if(!result.optString("album","").equals(field(id,"album",""))){
   e.remove("cover"+id);
   new File(dir,id+".jpg").delete();
  }
  e.remove("review"+id).putBoolean("applied"+id,true).apply();
  return !fetch||got;
 }
 private JSONObject lookup(JSONArray t)throws Exception{
  long id=t.optLong(0),ms=t.optLong(4);
  String title=t.optString(1),artist=t.optString(2),album=t.optString(3);
  JSONObject audio=null;
  if(prefs.contains("client")&&ms>=6000){
   String fp=null;
   try{fp=AudioPrint.read(home,ContentUris.withAppendedId(home.audio,id));}
   catch(InterruptedException e){throw e;}catch(Exception ignored){}
   if(fp!=null){
    String body="client="+prefs.getString("client","")+"&duration="+(ms/1000)+"&meta=recordingids&fingerprint="+fp;
    if(prefs.contains("user"))body+="&user="+prefs.getString("user","");
    JSONObject reply=json("https://api.acoustid.org/v2/lookup",body);
    if(!"ok".equals(reply.optString("status")))throw new Problem("AcoustID rejected the lookup. Check the application and user keys.");
    audio=Matches.fingerprint(reply);
   }
  }
  JSONArray list;
  if(audio!=null){
   list=new JSONArray().put(json(MB+audio.getString("id")+"?inc=artists+releases+release-groups&fmt=json",null));
  }else{
   String clean=title.replaceAll("(?i)\\.(mp3|m4a|wav|flac|ogg|aac|opus)$","").replace('_',' ').trim();
   if(!Matches.known(clean)||clean.toLowerCase(Locale.ROOT).matches("(song|audio|track|download)?[ 0-9-]+"))return null;
   String q="recording:"+quote(clean)+(Matches.known(artist)?" AND artist:"+quote(artist):"");
   list=json(MB+"?query="+URLEncoder.encode(q,"UTF-8")+"&limit=6&fmt=json",null).getJSONArray("recordings");
  }
  return Matches.select(list,title,artist,album,ms,audio);
 }
 private String quote(String s){return "\""+s.replace('\\',' ').replace('"',' ')+"\"";}
 private JSONObject json(String url,String body)throws Exception{
  return new JSONObject(new String(request(url,body,false),StandardCharsets.UTF_8));
 }
 static final class Problem extends IOException {Problem(String s){super(s);}}
 private byte[] request(String location,String post,boolean cover)throws Exception{
  for(int hop=0;hop<5;hop++){
   long wait=1150-(SystemClock.elapsedRealtime()-last);if(wait>0)Thread.sleep(wait);
   if(Thread.interrupted())throw new InterruptedException();
   if(!online())throw new Problem("Network unavailable. Check Wi-Fi settings.");
   last=SystemClock.elapsedRealtime();
   URL url=new URL(location);String host=url.getHost();
   if(!"https".equals(url.getProtocol())||(cover&&!host.endsWith(".archive.org")&&!host.equals("archive.org")&&!host.equals("coverartarchive.org")))throw new IOException();
   HttpURLConnection c=(HttpURLConnection)url.openConnection();
   try{
    c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);
    c.setRequestProperty("User-Agent","Groove/0.1.12 (https://github.com/xlrrr8/Groove)");
    if(post!=null){
     c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
     try(OutputStream out=c.getOutputStream()){out.write(post.getBytes(StandardCharsets.US_ASCII));}
    }
    int code=c.getResponseCode();
    if(code>=300&&code<400&&cover){location=new URL(url,c.getHeaderField("Location")).toString();continue;}
    if(code==429||code==503)throw new Problem("Service busy. Retry the scan later.");
    if(code!=200&&post==null)throw new IOException();
    try(InputStream in=code==200?c.getInputStream():c.getErrorStream()){
     if(in==null)throw new IOException();
     ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] block=new byte[8192];int count;
     while((count=in.read(block))!=-1){
      if(Thread.interrupted())throw new InterruptedException();
      if(buf.size()+count>4000000)throw new IOException();
      buf.write(block,0,count);
     }
     return buf.toByteArray();
    }
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
}
