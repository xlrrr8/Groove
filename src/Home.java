package in.xlrrr8.groove;
import android.app.*;
import android.content.*;
import android.database.*;
import android.provider.MediaStore;
import android.webkit.*;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.net.Uri;
import android.os.*;
import android.graphics.*;
import android.util.Size;
import java.io.*;
import java.util.*;
import java.time.LocalDate;
import java.util.concurrent.*;
import org.json.*;

public class Home extends Activity {
    WebView view;
    Edits edits;
    final Recognition recognition=new Recognition(this);
    Handler main=new Handler(Looper.getMainLooper());
    ExecutorService worker=Executors.newSingleThreadExecutor();
    SharedPreferences prefs;
    Uri audio=MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
    String permission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
    boolean loaded,active;
    int generation;
    Runnable refresh=()->refreshLibrary();
    ContentObserver watcher=new ContentObserver(main){
        public void onChange(boolean b){main.removeCallbacks(refresh);main.postDelayed(refresh,650);}
    };
    Runnable ticker=new Runnable(){public void run(){if(active){state();main.postDelayed(this,600);}}};
    protected void onCreate(Bundle b){
        super.onCreate(b);
        edits=new Edits(this);
        worker.execute(edits::clean);
        prefs=getSharedPreferences("groove",0);
        // Size the WebView itself to the usable window. WebView padding does
        // not reliably change the CSS viewport on edge-to-edge Android.
        FrameLayout frame=new FrameLayout(this);
        frame.setBackgroundColor(Color.rgb(3,30,23));
        view=new WebView(this);
        frame.addView(view,new FrameLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v,i)->{
                Insets safe=i.getInsets(WindowInsets.Type.systemBars() |
                    WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(frame);
        frame.requestApplyInsets();
        view.getSettings().setJavaScriptEnabled(true);
        view.getSettings().setAllowFileAccess(false);view.getSettings().setAllowContentAccess(false);
        view.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                String path=req.getUrl().getPath();
                if("https://groove.invalid".equals(req.getUrl().getScheme()+"://"+req.getUrl().getAuthority())){
                    try{
                        if(path.startsWith("/art/")){
                            long id=Long.parseLong(path.substring(5));
                            for(Player.Track t:Player.songs)if(t.id==id){
                                WebResourceResponse custom=req.getUrl().getQueryParameter("original")!=null?null:edits.image(id,req.getUrl().getQueryParameter("draft"));
                                
                                if(custom!=null)return custom;
                                Bitmap art=getContentResolver().loadThumbnail(t.uri,new Size(600,600),null);
                                ByteArrayOutputStream out=new ByteArrayOutputStream();
                                art.compress(Bitmap.CompressFormat.JPEG,88,out);
                                return new WebResourceResponse("image/jpeg",null,new ByteArrayInputStream(out.toByteArray()));
                            }
                        }
                        if(path.matches("/(index.html|hills.png|nunito.ttf|ui.js|style.css)")){
                            String mime=path.endsWith("html")?"text/html":path.endsWith("css")?"text/css":path.endsWith("js")?"application/javascript":path.endsWith("png")?"image/png":"font/ttf";
                            return new WebResourceResponse(mime,null,getAssets().open(path.substring(1)));
                        }
                    }catch(Exception ignored){}
                }
                return new WebResourceResponse("text/plain","UTF-8",null);
            }
            public void onPageFinished(WebView v,String url){loaded=true;refreshLibrary();state();}
        });
        view.addJavascriptInterface(new Bridge(),"Groove");
        view.loadUrl("https://groove.invalid/index.html");
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==82&&result==RESULT_OK&&data!=null)edits.decode(data.getData());
    }
    protected void onResume(){
        super.onResume();active=true;ticker.run();refreshLibrary();
        getContentResolver().registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,true,watcher);
    }
    protected void onPause(){active=false;main.removeCallbacks(ticker);getContentResolver().unregisterContentObserver(watcher);super.onPause();}
    protected void onDestroy(){generation++;recognition.destroy();main.removeCallbacksAndMessages(null);worker.shutdownNow();view.destroy();super.onDestroy();}
    @Override public void onBackPressed(){
        view.evaluateJavascript("back()",handled->{
            if("false".equals(handled) && !isFinishing() && !isDestroyed()){
                stopService(new Intent(Home.this,Player.class));
                finishAndRemoveTask();
            }
        });
    }
    public void onRequestPermissionsResult(int r,String[] p,int[] g){refreshLibrary();}
    void refreshLibrary(){
        if(!loaded||isDestroyed())return;
        int request=++generation;
        if(checkSelfPermission(permission)!=0){
            Player.songs=Collections.emptyList();view.evaluateJavascript("library([], 'permission')",null);return;
        }
        worker.execute(()->{
            List<Player.Track> tracks=new ArrayList<>();JSONArray list=new JSONArray();
            String where="(relative_path LIKE ? OR relative_path LIKE ?) AND is_pending=0";
            try(Cursor c=getContentResolver().query(audio,new String[]{"_id","title","artist","album","relative_path","duration","_display_name","_size","mime_type"},
                where,new String[]{"Music/%","Download/%"},"title ASC")){
                if(c==null)throw new IOException();
                while(c.moveToNext()){
                    if(!Paths.accepts(c.getString(4)))continue;
                    long id=c.getLong(0);
                    String title=edits.field(id,"title",c.getString(1));
                    String artist=edits.field(id,"artist",c.getString(2));
                    String album=edits.field(id,"album",c.getString(3));
                    String cover=edits.cover(id);
                    tracks.add(new Player.Track(id,title,artist,album,cover,ContentUris.withAppendedId(audio,id)));
                    list.put(new JSONArray().put(id).put(title).put(artist).put(album).put(c.getLong(5))
                        .put(prefs.getLong("recent"+id,0)).put(prefs.getBoolean("fav"+id,false)).put(cover)
                        .put(c.getString(4)+c.getString(6)).put(c.getLong(7)).put(c.getString(8)));
                }
                String payload=list.toString();
                main.post(()->{if(request==generation){Player.songs=tracks;
                    Set<Long> ids=new HashSet<>();
                    for(Player.Track t:tracks)ids.add(t.id);
                    Player.upNext.retain(ids);
                    if(Player.live!=null)Player.live.refreshTags();view.evaluateJavascript("library("+payload+")",null);}});
            }catch(Exception e){main.post(()->{if(request==generation)view.evaluateJavascript("library([], 'error')",null);});}
        });
    }
    void state(){
        if(!loaded||isDestroyed())return;
        Player p=Player.live;
        JSONArray a=new JSONArray().put(p!=null&&p.song!=null?p.song.id:-1).put(p!=null&&p.playing)
            .put(p!=null?p.position():0).put(p!=null&&p.ready?p.mp.getDuration():0)
            .put(Player.error).put(prefs.getBoolean("shuffle",false)).put(prefs.getBoolean("repeat",false)).put(new JSONArray(Player.upNext.snapshot()));
        Player.error="";view.evaluateJavascript("statusUpdate("+a+")",null);
    }
    private void shareSong(Player.Track track){
        try{
            Intent send=new Intent(Intent.ACTION_SEND).setType("audio/*")
                .putExtra(Intent.EXTRA_STREAM,track.uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("Audio",track.uri));
            startActivity(Intent.createChooser(send,"Share original audio file"));
        }catch(RuntimeException e){Player.error="Could not share this audio file.";}
    }
    public class Bridge {
        @JavascriptInterface public void pinterest(String text){
            if(text==null||text.trim().isEmpty()||text.length()>260)return;
            main.post(()->{
                if(isDestroyed())return;
                Uri uri=Uri.parse("https://www.pinterest.com/search/pins/").buildUpon()
                    .appendQueryParameter("q",text.trim()).build();
                Intent open=new Intent(Intent.ACTION_VIEW,uri);
                // A browser-owned Custom Tab keeps web content separate from the local audio bridge.
                Intent service=new Intent("android.support.customtabs.action.CustomTabsService");
                for(android.content.pm.ResolveInfo info:getPackageManager().queryIntentServices(service,0)){
                    if(info.serviceInfo==null||!info.serviceInfo.exported)continue;
                    Intent tab=new Intent(open).setPackage(info.serviceInfo.packageName);
                    Bundle options=new Bundle();
                    options.putBinder("android.support.customtabs.extra.SESSION",null);
                    tab.putExtras(options);
                    try{startActivity(tab);return;}catch(ActivityNotFoundException|SecurityException ignored){}
                }
                try{startActivity(open);}
                catch(ActivityNotFoundException|SecurityException e){
                    android.widget.Toast.makeText(Home.this,"Install a browser to open Pinterest.",android.widget.Toast.LENGTH_LONG).show();
                }
            });
        }
        @JavascriptInterface public void findCover(long id,int request,String query){
            main.post(()->{
                if(!isDestroyed())recognition.search(id,request,query);
            });
        }
        @JavascriptInterface public void identify(long id,int request){
            main.post(()->{
                if(isDestroyed())return;
                if(request==0)recognition.cancel();
                else recognition.start(id,request);
            });
        }
        @JavascriptInterface public void keepCover(long id,String token){
            main.post(()->{
                if(isDestroyed())return;
                recognition.cancel();
                worker.execute(()->edits.retainDraft(id,token));
            });
        }
        @JavascriptInterface public void saveTags(long id,String raw){edits.save(id,raw);}
        @JavascriptInterface public boolean dark(){return prefs.getBoolean("dark",false);}
        @JavascriptInterface public String insights(){
            JSONArray days=new JSONArray(),ranks=new JSONArray();
            LocalDate now=LocalDate.now();
            for(int i=29;i>=0;i--)days.put(prefs.getLong("day"+now.minusDays(i),0));
            for(Player.Track t:Player.songs)ranks.put(new JSONArray().put(t.id).put(prefs.getLong("time"+t.id,0)));
            return new JSONArray().put(days).put(ranks).put(prefs.getLong("total",0)).toString();
        }
        @JavascriptInterface public void send(String cmd,long n){
            main.post(()->{
                if(isDestroyed())return;
                Player p=Player.live;
                switch(cmd){
                    case "hold":view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);break;
                    case "first":case "enqueue":case "unqueue":case "share":
                        for(Player.Track track:Player.songs)if(track.id==n){
                            if(cmd.equals("share"))shareSong(track);
                            else if(cmd.equals("unqueue"))Player.upNext.remove(n);
                            else Player.upNext.add(n,cmd.equals("first"));
                            break;
                        }
                        break;
                    case "picture":edits.choose(n);break;
                    case "grant":requestPermissions(new String[]{permission},1);break;
                    case "settings":startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));break;
                    case "updates":Updates.check(Home.this);break;
                    case "refreshLibrary":refreshLibrary();break;
                    case "play":startForegroundService(new Intent(Home.this,Player.class).setAction("play").putExtra("id",n));break;
                    case "seek":if(p!=null)p.seek((int)n);break;
                    case "toggle":if(p!=null){if(p.playing)p.pause();else p.resumeMusic();}break;
                    case "next":case "prev":if(p!=null)p.skip(cmd.equals("next")?1:-1);break;
                    case "dark":case "repeat":case "shuffle":case "fav":
                        String key=cmd.equals("fav")?"fav"+n:cmd;
                        prefs.edit().putBoolean(key,!prefs.getBoolean(key,false)).apply();break;
                }
                state();
            });
        }
    }
}
