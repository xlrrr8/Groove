package in.xlrrr8.groove;

import java.io.*;
import java.net.*;
import org.json.*;
import android.app.*;
import android.content.*;
import android.net.Uri;

final class Updates {
    static final String REPO="https://github.com/xlrrr8/Groove/releases";
    static void check(Activity a) {
        new Thread(()->{
            try {
                String installed=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
                HttpURLConnection c=(HttpURLConnection)new URL("https://api.github.com/repos/xlrrr8/Groove/releases/latest").openConnection();
                c.setConnectTimeout(8000);c.setReadTimeout(10000);
                c.setRequestProperty("User-Agent","Groove-Android");
                if(c.getResponseCode()==404){show(a,"No public release found. Private releases require GitHub sign-in.",REPO);return;}
                StringBuilder body=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String line;while((line=r.readLine())!=null)body.append(line);
                }finally{c.disconnect();}
                JSONObject release=new JSONObject(body.toString());
                String tag=release.getString("tag_name");
                if(!tag.matches("v[0-9]+[.][0-9]+[.][0-9]+"))throw new IOException();
                boolean preview=a.getPackageName().endsWith(".preview");
                String[] old=installed.split("[.]"),next=tag.substring(1).split("[.]");
                int compare=0;
                for(int i=0;i<3&&compare==0;i++)compare=Integer.compare(Integer.parseInt(next[i]),Integer.parseInt(old[i]));
                if(compare<0||compare==0&&!preview){show(a,"You have the latest version.",null);return;}
                JSONArray files=release.getJSONArray("assets");
                for(int i=0;i<files.length();i++){
                    if(files.getJSONObject(i).getString("name").equals("Groove.apk")){
                        show(a,"Groove "+tag+" is available."+(preview?" This installs separately from this preview.":""),REPO+"/download/"+tag+"/Groove.apk");return;
                    }
                }
                show(a,"No APK attached to this release.",REPO);
            }catch(Exception e){show(a,"Could not check for updates. Try again later.",REPO);}
        }).start();
    }
    static void show(Activity a,String message,String url){
        a.runOnUiThread(()->{
            if(a.isFinishing()||a.isDestroyed())return;
            AlertDialog.Builder dialog=new AlertDialog.Builder(a).setTitle("Groove updates").setMessage(message).setNegativeButton("Close",null);
            if(url!=null)dialog.setPositiveButton(url.endsWith(".apk")?"Download":"View releases",(d,i)->{
                try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
                catch(ActivityNotFoundException ignored){}
            });
            dialog.show();
        });
    }
}
