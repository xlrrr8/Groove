package in.xlrrr8.groove;
import android.app.*;
import android.content.*;
import android.media.*;
import android.graphics.Bitmap;
import java.util.concurrent.*;
import android.media.session.*;
import android.os.*;
import android.net.Uri;
import java.util.*;
import java.time.LocalDate;
import org.json.*;

public class Player extends Service {
    static class Track {
        final long id; final String title,artist,album,cover; final Uri uri;
        Track(long i,String t,String a,String b,String c,Uri u){id=i;title=t;artist=a;album=b;cover=c;uri=u;}
    }
    static volatile List<Track> songs=Collections.emptyList();
    static Player live;
    static final UpNext upNext=new UpNext();
    static String error="";
    Track song;
    MediaSession session;
    private final ExecutorService artwork=Executors.newSingleThreadExecutor();
    private Future<?> artworkTask;
    private int revision;
    private Bitmap cover;
    MediaPlayer mp;
    AudioManager audio;
    AudioFocusRequest focus;
    boolean ready,playing;
    long tick;
    int seekTarget=-1;
    SharedPreferences stats;
    Handler handler=new Handler(Looper.getMainLooper());
    Runnable timer=new Runnable(){public void run(){account(); handler.postDelayed(this,3000);}};
    BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate(); live=this;
        stats=getSharedPreferences("groove",0);
        audio=getSystemService(AudioManager.class);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setOnAudioFocusChangeListener(change->{if(change<0)pause();}).build();
        registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("music","Playback",NotificationManager.IMPORTANCE_LOW));
        session=new MediaSession(this,"Groove");
        session.setCallback(new MediaSession.Callback(){
            public void onPlay(){resumeMusic();}
            public void onPause(){pause();}
            public void onStop(){stopSelf();}
            public void onSkipToNext(){skip(1);}
            public void onSkipToPrevious(){skip(-1);}
            public void onSeekTo(long pos){seek((int)pos);}
        });
        session.setActive(true);
        handler.post(timer);
    }
    public int onStartCommand(Intent i,int flags,int start){
        String cmd=i.getAction();
        if("play".equals(cmd)){
            long id=i.getLongExtra("id",-1);
            for(Track t:songs)if(t.id==id){upNext.remove(id);load(t);return START_NOT_STICKY;}
            stopSelf();
        }else if("toggle".equals(cmd)){if(playing)pause();else resumeMusic();}
        else skip("prev".equals(cmd)?-1:1);
        return START_NOT_STICKY;
    }
    void account(){
        if(!playing)return;
        long now=SystemClock.elapsedRealtime(),delta=now-tick;
        tick=now;
        String day="day"+LocalDate.now(),key="time"+song.id;
        stats.edit().putLong(day,stats.getLong(day,0)+delta)
            .putLong(key,stats.getLong(key,0)+delta)
            .putLong("total",stats.getLong("total",0)+delta).apply();
    }
    void clear(){
        ++revision;
        if(artworkTask!=null)artworkTask.cancel(true);
        cover=null;
        account(); playing=false; ready=false; seekTarget=-1;
        if(mp!=null){mp.release();mp=null;}
    }
    void fail(){error="Unable to play this file. Try another track.";clear();stopSelf();}
    private void metadata(){
        MediaMetadata.Builder info=new MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE,song.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST,song.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM,song.album);
        if(ready)info.putLong(MediaMetadata.METADATA_KEY_DURATION,mp.getDuration());
        if(cover!=null)info.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,cover);
        session.setMetadata(info.build());
    }
    private void requestCover(){
        final int ticket=++revision;
        if(artworkTask!=null)artworkTask.cancel(true);
        final Track target=song;
        artworkTask=artwork.submit(()->{
            Bitmap result=CoverLoader.load(this,target.uri,target.cover);
            if(result==null||Thread.currentThread().isInterrupted())return;
            handler.post(()->{
                // An old decode may finish after a skip, a cover edit or shutdown.
                if(ticket!=revision||live!=this)return;
                cover=result;
                metadata();
                publish();
            });
        });
    }
    void refreshTags(){
        if(song==null)return;
        for(Track t:songs)if(t.id==song.id){
            boolean changed=!t.cover.equals(song.cover);
            if(!changed&&t.title.equals(song.title)&&t.artist.equals(song.artist)&&t.album.equals(song.album))return;
            song=t;
            if(changed)cover=null;
            metadata();
            publish();
            if(changed)requestCover();
            return;
        }
    }
    void load(Track t){
        clear(); song=t; error="";
        metadata();
        publish();
        requestCover();
        mp=new MediaPlayer();
        mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        mp.setOnErrorListener((p,w,e)->{if(p==mp)fail();return true;});
        mp.setOnSeekCompleteListener(p->{if(p==mp){seekTarget=-1;publish();}});
        mp.setOnPreparedListener(p->{
            if(p!=mp)return;
            ready=true;
            metadata();
            resumeMusic();
        });
        mp.setOnCompletionListener(p->{if(mp==p){account();playing=false;
            if(stats.getBoolean("repeat",false)) load(song);else skip(1);}});
        try{mp.setDataSource(this,t.uri);mp.prepareAsync();}catch(Exception e){fail();}
    }
    void resumeMusic(){
        if(!ready||playing)return;
        publish();
        if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){error="Audio is in use";return;}
        mp.start();playing=true;tick=SystemClock.elapsedRealtime();
        stats.edit().putLong("recent"+song.id,System.currentTimeMillis()).apply();publish();
    }
    void pause(){if(playing){account();playing=false;mp.pause();publish();audio.abandonAudioFocusRequest(focus);}}
    // Avoid flashing the old position while MediaPlayer seeks asynchronously.
    int position(){return !ready?0:seekTarget>=0?seekTarget:mp.getCurrentPosition();}
    void seek(int pos){
        if(!ready)return;
        account();
        seekTarget=Math.max(0,Math.min(pos,mp.getDuration()));
        mp.seekTo(seekTarget,MediaPlayer.SEEK_CLOSEST);
        publish();
    }
    void skip(int step){
        List<Track> q=songs;
        int n=q.size(),i=0;
        if(n==0){stopSelf();return;}
        if(step>0){
            Long id;
            while((id=upNext.take())!=null){
                for(Track t:q)if(t.id==id.longValue()){load(t);return;}
            }
        }
        for(int k=0;k<n;k++)if(q.get(k).id==song.id)i=k;
        if(n>1&&step>0&&stats.getBoolean("shuffle",false))step=1+new Random().nextInt(n-1);
        load(q.get((i+n+step)%n));
    }
    PendingIntent action(String cmd){
        return PendingIntent.getService(this,0,new Intent(this,Player.class).setAction(cmd),PendingIntent.FLAG_IMMUTABLE);
    }
    void publish(){
        session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY_PAUSE|
            PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_SEEK_TO|
            PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,
                position(),playing?1:0).build());
        Notification note=new Notification.Builder(this,"music").setSmallIcon(android.R.drawable.ic_media_play)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setLargeIcon(cover)
            .setContentTitle(song.title).setContentText(song.artist)
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE))
            .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2))
            .addAction(android.R.drawable.ic_media_previous,"Previous",action("prev"))
            .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pause":"Play",action("toggle"))
            .addAction(android.R.drawable.ic_media_next,"Next",action("next")).build();
        startForeground(1,note);
    }
    public void onDestroy(){
        clear();artwork.shutdownNow();live=null;handler.removeCallbacks(timer);session.release();
        audio.abandonAudioFocusRequest(focus);unregisterReceiver(noisy);super.onDestroy();
    }
}
