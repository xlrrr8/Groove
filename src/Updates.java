package in.xlrrr8.groove;

import android.app.*;
import android.net.Uri;
import android.os.Environment;
import java.io.*;
import java.net.*;
import org.json.*;

final class Updates {
    private static final String API = "https://api.github.com/repos/xlrrr8/Groove/releases/latest";
    private static final String ASSETS = "https://github.com/xlrrr8/Groove/releases/download/";

    static String installedVersion(Activity a) {
        try {
            String version = a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
            return version == null ? "" : version;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    static void check(Activity a) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String installed = installedVersion(a);
                if(installed.isEmpty())throw new IOException();
                connection = (HttpURLConnection)new URL(API).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(10000);
                connection.setUseCaches(false);
                connection.setRequestProperty("User-Agent","Groove-Android/"+installed);
                int code = connection.getResponseCode();
                if (code == 404) {
                    show(a,"No published updates yet. You have Groove "+installed+".",null);
                    return;
                }
                if (code == 403 || code == 429) {
                    show(a,"GitHub is limiting requests. Try again later.",null);
                    return;
                }
                if (code != 200) throw new IOException();
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))) {
                    String line;
                    while ((line=reader.readLine())!=null) body.append(line);
                }
                JSONObject release = new JSONObject(body.toString());
                String tag = release.getString("tag_name");
                if (!Versions.newer(tag,installed)) {
                    show(a,"Groove "+installed+" is up to date.",null);
                    return;
                }
                JSONArray files = release.getJSONArray("assets");
                for (int i=0; i<files.length(); i++) {
                    JSONObject file = files.getJSONObject(i);
                    if ("Groove.apk".equals(file.optString("name")) && file.optLong("size")>0
                            && "uploaded".equals(file.optString("state"))) {
                        show(a,"Installed Groove "+installed+". Update to "+tag+"?",tag);
                        return;
                    }
                }
                show(a,"The new APK is not ready yet. Please check again later.",null);
            } catch (Exception e) {
                show(a,"Could not check for updates. Check your connection and try again.",null);
            } finally {
                if (connection!=null) connection.disconnect();
            }
        },"GrooveUpdates").start();
    }

    private static void download(Activity a, String tag) {
        String name = "Groove-"+tag+"-"+System.currentTimeMillis()+".apk";
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(ASSETS+tag+"/Groove.apk"))
                .setTitle("Groove "+tag)
                .setMimeType("application/vnd.android.package-archive")
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            a.getSystemService(DownloadManager.class).enqueue(request);
            show(a,"Download queued. When it finishes, open "+name+" in Downloads and confirm installation.",null);
        } catch (RuntimeException e) {
            show(a,"Could not start the download. Check free space and Android Download Manager.",null);
        }
    }

    private static void show(Activity a,String message,String tag) {
        a.runOnUiThread(()->{
            if (a.isFinishing() || a.isDestroyed()) return;
            AlertDialog.Builder dialog = new AlertDialog.Builder(a).setTitle("Groove updates")
                .setMessage(message).setNegativeButton("Close",null);
            if (tag!=null) dialog.setPositiveButton("Download",(d,i)->download(a,tag));
            dialog.show();
        });
    }
}
