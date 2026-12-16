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
 private final Retry retry=new Retry(new Retry.Clock(){
  public long now(){return SystemClock.elapsedRealtime();}
  public void pause(long ms)throws InterruptedException{Thread.sleep(ms);}
 });
 private long resumeAfter;
 private volatile int generation;
 private volatile Map<Long,JSONArray> songs=Collections.emptyMap();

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
   for(long id:next.keySet())if(!on("seen"+id)){start("new",0,"");break;}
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
    .put("audd",on("audd")).put("auddUsed",usedToday()).put("personal",prefs.contains("auddToken")).put("fallback",on("fallback")).put("covers",on("covers")).put("key",prefs.contains("client")).put("user",prefs.contains("user")).toString();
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
   case "enableAudio":case "disableAudio":
    boolean enable=op.equals("enableAudio");
    e.putBoolean("audd",enable).apply();status=enable?"AudD enabled. Scan your library or hold a song.":"AudD audio uploads off";break;
   case "saveAudD":
    if(!value.matches("[a-zA-Z0-9._-]{5,180}")){status="Check the AudD token.";break;}
    e.putString("auddToken",value).apply();status="AudD token saved on this phone";break;
   case "removeAudD":
    e.remove("auddToken").apply();status="Using AudD test access";break;
   case "fallback":case "auto":case "wifi":case "covers":
    if(op.equals("auto")&&!on("auto")){
     if(songs.isEmpty()&&home.checkSelfPermission(home.permission)!=0){status="Allow music access first.";break;}
     for(long n:songs.keySet())e.putBoolean("seen"+n,true);
    }
    e.putBoolean(op,!on(op)).apply();status="Settings saved";break;
   case "verify":verify();return;
   case "keys":
    String[] keys=value.split(":",-1);
    if(keys.length!=2||!value.matches("[A-Za-z0-9_-]{0,128}:[A-Za-z0-9_-]{0,128}")){status="Check the keys and try again.";break;}
    if(keys[0].isEmpty()&&keys[1].isEmpty()){status="Paste a key before saving.";break;}
    if(!keys[0].isEmpty()&&keys[0].equals(keys[1])){status="The two keys must be different. Check Your Applications and your personal API key page.";break;}
    if(!keys[0].isEmpty())e.putString("client",keys[0]);
    if(!keys[1].isEmpty())e.putString("user",keys[1]);
    e.apply();status="Saved on this phone. Tap Check saved keys to verify.";break;
   case "clear":e.remove("client").remove("user").apply();status="Using title and artist lookup";break;
   case "undo":forget(id);home.scan();status="Automatic changes removed";break;
   case "skip":e.remove("review"+id).apply();status="Suggestion dismissed";break;
   case "listen":case "all":case "one":case "apply":start(op,id,op.equals("one")?value.trim():"");return;
   default:return;
  }
  update();
 }
 private void verify(){
  String app=prefs.getString("client",""),user=prefs.getString("user","");
  if(app.isEmpty()||user.isEmpty()||app.equals(user)){
   status=app.isEmpty()?"Save the Groove application key first.":user.isEmpty()?"Save your personal user key first.":"The two keys must be different.";
   update();return;
  }
  if(!online()){status=on("wifi")?"Connect to Wi-Fi and retry.":"Connect to the internet and retry.";update();return;}
  int ticket=++generation;
  running=true;status="Checking saved keys with AcoustID…";update();
  task=jobs.submit(()->{
   String result;
   try{result=Acoust.check(json("https://api.acoustid.org/v2/user/link_status","format=json"));}
   catch(InterruptedException ex){return;}
   catch(Catalog.Unavailable ex){result=ex.getMessage();}
   catch(Exception ex){result="Could not reach or read AcoustID. Key status is unknown.";}
   final String message=result;
   home.main.post(()->{
    if(ticket!=generation||home.isDestroyed())return;
    running=false;status=message;update();
   });
  });
 }
 private boolean online(){
  ConnectivityManager cm=home.getSystemService(ConnectivityManager.class);
  NetworkCapabilities c=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return c!=null&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&(!on("wifi")||c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
 }
 private void start(String op,long id,String hint){
  if(!online()){status=on("wifi")?"Connect to Wi-Fi and retry.":"Connect to the internet and retry.";update();return;}
  List<JSONArray> queue=new ArrayList<>();
  for(JSONArray t:songs.values()){
   long n=t.optLong(0);
   if(op.equals("all")&&(prefs.contains("review"+n)||(on("applied"+n)&&(!on("covers")||!t.optString(7).isEmpty()))))continue;
   if(op.equals("all")||n==id||(op.equals("new")&&!on("seen"+n)))queue.add(t);
  }
  if(queue.isEmpty()){status=songs.isEmpty()?"No songs available":"No remaining songs. Check pending suggestions or identify a song individually.";update();return;}
  int ticket=++generation;
  running=true;status="Starting lookup…";update();
  task=jobs.submit(()->{
   int applied=0,review=0,miss=0,artMiss=0,processed=0,deferred=0,protectedCount=0;
   String issue="";
   String report;
   try{
    for(JSONArray t:queue){
     if(Thread.interrupted())throw new InterruptedException();
     long n=t.optLong(0);if(!songs.containsKey(n))continue;
     if(home.edits.manual(n,"title")&&(home.edits.manual(n,"cover")||!on("covers"))){
      prefs.edit().putBoolean("seen"+n,true).remove("review"+n).apply();
      if(queue.size()==1)throw new Problem("Manual edits are protected. Restore original details in Edit song to replace them.");
      protectedCount++;continue;
     }
     status="Checking "+(++processed)+" of "+queue.size()+" · "+t.optString(1);
     home.main.post(()->{if(ticket==generation&&!home.isDestroyed())home.view.evaluateJavascript("smartProgress("+JSONObject.quote(status)+")",null);});
     JSONObject m;
     try{m=op.equals("apply")?new JSONObject(prefs.getString("review"+n,"{}")):recognize(t,hint,op.equals("listen"));}
     catch(Catalog.Unavailable ex){issue=ex.getMessage();deferred++;continue;}
     if(Thread.interrupted())throw new InterruptedException();
     if(m==null||!m.has("title")){prefs.edit().remove("review"+n).apply();miss++;}
     else if(!op.equals("apply")&&(!m.optBoolean("sure")||!hint.isEmpty())){
      prefs.edit().putString("review"+n,m.toString()).apply();review++;
     }else{
      if(!apply(n,m))artMiss++;
      applied++;
     }
     prefs.edit().putBoolean("seen"+n,true).apply();
    }
    report=applied+" applied · "+review+" to review · "+miss+" unmatched"+(artMiss>0?" · "+artMiss+" covers unavailable":"")
      +(protectedCount>0?" · "+protectedCount+" protected":"")+(deferred>0?" · "+deferred+" deferred. "+issue:"");
    if(queue.size()==1&&deferred==1)report=issue;
    if(queue.size()==1&&miss==1)report="No match. Hold the song, choose Identify song and enter Artist – Title"+(prefs.contains("client")?".":" or set up audio fingerprinting.");
    if(queue.size()==1&&review==1)report="Match found. Review the details below.";
   }catch(InterruptedException ex){return;}
    catch(Problem ex){report=ex.getMessage();}
    catch(Exception ex){report="Lookup interrupted. Check the network or retry later.";}
   final boolean refresh=applied>0,failed=deferred>0||!report.contains(" applied");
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
  String group=result.optString("group","");
  String art=result.optString("art","");
  List<String> sources=new ArrayList<>();
  if(AudD.validCover(art))sources.add(art);
  if(Matches.uuid(group))sources.add("https://coverartarchive.org/release-group/"+group+"/front-500");
  if(Matches.uuid(release))sources.add("https://coverartarchive.org/release/"+release+"/front-500");
  for(String src:sources){
   if(!fetch||got)break;
   try{
    byte[] bytes=request(src,null,true);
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
   }catch(InterruptedException ex){throw ex;}catch(Exception ignored){}
  }
  if(Thread.interrupted())throw new InterruptedException();
  if(!songs.containsKey(id))return false;
  SharedPreferences.Editor e=prefs.edit();
  for(String key:new String[]{"title","artist","album"}){
   String v=result.optString(key,"").trim();
   if(!v.isEmpty()&&v.length()<=500&&!home.edits.manual(id,key))e.putString(key+id,v);
  }
  if(got)e.putString("cover"+id,"smart"+System.currentTimeMillis());
  else if(!result.optString("album","").isEmpty()&&!result.optString("album","").equals(field(id,"album",""))){
   e.remove("cover"+id);
   new File(dir,id+".jpg").delete();
  }
  e.remove("review"+id).putBoolean("applied"+id,true).apply();
  return !fetch||got;
 }
 private int usedToday(){
  return java.time.LocalDate.now().toString().equals(prefs.getString("auddDay",""))?prefs.getInt("auddUsed",0):0;
 }
 private JSONObject recognize(JSONArray t,String hint,boolean direct)throws Exception{
  if(!direct&&(!on("audd")||!hint.isEmpty()))return lookup(t,hint);
  if(!on("audd"))throw new Catalog.Unavailable("Enable AudD recognition first.");
  JSONObject prior=null;
  String failure="";
  if(!direct){
   try{prior=lookup(t,hint);}
   catch(Catalog.Unavailable e){failure=e.getMessage();}
   if(prior!=null&&prior.optBoolean("sure")&&(!on("covers")||Matches.uuid(prior.optString("group"))||Matches.uuid(prior.optString("release"))))return prior;
  }
  long id=t.optLong(0);
  try{
   if(usedToday()>=AudD.LIMIT)throw new Catalog.Unavailable("Daily AudD limit reached. Try again tomorrow.");
   if(!online())throw new Catalog.Unavailable("Check your connection and Wi-Fi settings.");
   byte[] clip=AudioPrint.sample(home,ContentUris.withAppendedId(home.audio,id));
   if(Thread.interrupted())throw new InterruptedException();
   if(!on("audd")||!online()||!songs.containsKey(id))throw new Catalog.Unavailable("Audio lookup paused.");
   if(!prefs.edit().putString("auddDay",java.time.LocalDate.now().toString()).putInt("auddUsed",usedToday()+1).commit())
    throw new Catalog.Unavailable("Cannot save usage. Check free space.");
   JSONObject m=AudD.parse(AudD.send(prefs.getString("auddToken","test"),clip),t.optLong(4));
   if(m!=null){
    if(prior!=null&&prior.optBoolean("sure")&&!m.optBoolean("sure"))return prior;
    return m;
   }
   if(prior==null&&!failure.isEmpty())throw new Catalog.Unavailable("AudD found no match. "+failure);
  }catch(InterruptedException ex){throw ex;}
   catch(Catalog.Unavailable ex){if(prior==null)throw ex;}
   catch(Exception ex){if(prior==null)throw new Catalog.Unavailable("Could not decode the clip or reach AudD. Try another track.");}
  return prior;
 }
 private JSONObject lookup(JSONArray t,String hint)throws Exception{
  long id=t.optLong(0),ms=t.optLong(4);
  String title=t.optString(1),artist=t.optString(2),album=t.optString(3);
  String trouble="";
  if(!hint.isEmpty()){
   title=hint;artist="";
  }else if(prefs.contains("client")&&ms>=6000){
   try{
    String fp=AudioPrint.read(home,ContentUris.withAppendedId(home.audio,id));
    String body="duration="+(ms/1000)+"&meta=recordings+releasegroups&fingerprint="+fp;

    JSONObject reply=json("https://api.acoustid.org/v2/lookup",body);
    if(!"ok".equals(reply.optString("status")))trouble=Acoust.error(reply);
    else{
     JSONObject audio=Matches.fingerprint(reply);
     if(audio!=null){
      JSONObject found=Catalog.direct(reply,audio,album,ms);
      if(found!=null)return found;
      JSONArray list=new JSONArray().put(json(Catalog.MB+audio.getString("id")+"?inc=artists+releases+release-groups&fmt=json",null));
      found=Matches.select(list,title,artist,album,ms,audio);
      if(found!=null)return found;
     }
    }
   }catch(InterruptedException e){throw e;}
   catch(Catalog.Unavailable e){trouble=e.getMessage();}
   catch(Exception e){trouble="Fingerprint lookup failed.";}
  }
  if(!Catalog.useful(Catalog.clean(title))&&hint.isEmpty()){
   String path=t.optString(8,"");title=path.substring(path.lastIndexOf('/')+1);
  }
  Catalog catalog=new Catalog(url->json(url,null),on("fallback"));
  JSONObject result;
  try{result=catalog.search(title,artist,album,ms);}
  catch(Catalog.Unavailable e){if(!trouble.isEmpty())throw new Catalog.Unavailable(trouble+" "+e.getMessage());throw e;}
  if(result==null&&!trouble.isEmpty())throw new Catalog.Unavailable(trouble+" Try typing a song title.");
  return result;
 }
 private JSONObject json(String url,String body)throws Exception{
  return new JSONObject(new String(request(url,body,false),StandardCharsets.UTF_8));
 }
 static final class Problem extends IOException {Problem(String s){super(s);}}
 private byte[] request(String location,String post,boolean cover)throws Exception{
  String service=cover?"Cover Art Archive":post!=null?"AcoustID":location.startsWith("https://itunes.apple.com/")?"iTunes":"MusicBrainz";
  return retry.fetch(service,()->exchange(location,post,cover,service));
 }
 private byte[] exchange(String location,String post,boolean cover,String service)throws Exception{
  for(int hop=0;hop<5;hop++){

   if(Thread.interrupted())throw new InterruptedException();
   if(!online())throw new Problem("Network unavailable. Check Wi-Fi settings.");

   URL url=new URL(location);String host=url.getHost();
   if(!"https".equals(url.getProtocol())||(cover&&!AudD.validCover(location)&&!host.endsWith(".archive.org")&&!host.equals("archive.org")&&!host.equals("coverartarchive.org")))throw new IOException();
   HttpURLConnection c=(HttpURLConnection)url.openConnection();
   try{
    c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);
    c.setRequestProperty("User-Agent","Groove/0.1.15 (https://github.com/xlrrr8/Groove)");
    if(post!=null){
     if(!"api.acoustid.org".equals(host))throw new IOException();
     c.setRequestProperty("Acoustid-App-Key",prefs.getString("client",""));
     if(prefs.contains("user"))c.setRequestProperty("Acoustid-User-Key",prefs.getString("user",""));
     c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
     try(OutputStream out=c.getOutputStream()){out.write(post.getBytes(StandardCharsets.US_ASCII));}
    }
    int code=c.getResponseCode();
    if(code>=300&&code<400&&cover){location=new URL(url,c.getHeaderField("Location")).toString();continue;}
    if(code==429||code==503||code==502||code==504)throw new Retry.Busy(c.getHeaderField("Retry-After"));
    if(code==403&&post==null)throw new Catalog.Unavailable(service+" denied this request.");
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
