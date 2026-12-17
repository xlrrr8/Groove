package in.xlrrr8.groove;

import java.util.*;
import java.io.*;
import java.net.*;
import org.json.*;

final class ArtSources {
    static final int LIMIT=4;
    static final class Choice {
        final String name,url;
        Choice(String name,String url){this.name=name;this.url=url;}
    }
    private static String norm(String text){
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]","");
    }
    static boolean allowed(URL url){
        if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||url.getPort()!=-1)return false;
        String host=url.getHost().toLowerCase(Locale.ROOT);
        return host.matches("is[0-9]+(-ssl)?[.]mzstatic[.]com")||
            host.equals("cdn-images.dzcdn.net")||host.equals("coverartarchive.org")||
            host.equals("archive.org")||host.endsWith(".archive.org");
    }
    private static void add(List<Choice> choices,String label,String value){
        try{
            if(!allowed(new URL(value)))return;
            for(Choice item:choices)if(item.url.equals(value))return;
            choices.add(new Choice(label,value));
        }catch(MalformedURLException ignored){}
    }
    static List<Choice> choices(JSONObject result){
        List<Choice> choices=new ArrayList<>();
        JSONObject apple=result.optJSONObject("apple_music"),dz=result.optJSONObject("deezer");
        JSONObject art=apple==null?null:apple.optJSONObject("artwork");
        if(art!=null)add(choices,"Apple Music",art.optString("url").replace("{w}","1000").replace("{h}","1000"));
        JSONObject album=dz==null?null:dz.optJSONObject("album");
        if(album!=null){
            for(String key:new String[]{"cover_xl","cover_big","cover_medium"}){
                int size=choices.size();
                add(choices,"Deezer",album.optString(key));
                if(choices.size()>size)break;
            }
        }
        JSONArray records=result.optJSONArray("musicbrainz");
        String artist=norm(result.optString("artist")),title=norm(result.optString("title")),label=norm(result.optString("album"));
        if(artist.isEmpty()||title.isEmpty())return choices;
        for(int i=0;records!=null&&i<records.length()&&choices.size()<LIMIT;i++){
            JSONObject rec=records.optJSONObject(i);
            if(rec==null||rec.optInt("score",100)<90)continue;
            String name=norm(rec.optString("title"));
            if(!name.equals(title)&&!(title.length()>5&&name.startsWith(title)))continue;
            JSONArray credits=rec.optJSONArray("artist-credit");
            boolean matches=false;
            for(int j=0;credits!=null&&j<credits.length();j++){
                JSONObject c=credits.optJSONObject(j);
                if(c!=null&&artist.equals(norm(c.optString("name"))))matches=true;
            }
            if(!matches)continue;
            JSONArray releases=rec.optJSONArray("releases");
            for(int j=0;releases!=null&&j<releases.length()&&choices.size()<LIMIT;j++){
                JSONObject r=releases.optJSONObject(j);
                if(r==null||!"Official".equalsIgnoreCase(r.optString("status","Official")))continue;
                if(!label.isEmpty()&&!norm(r.optString("title")).equals(label))continue;
                String id=r.optString("id");
                if(!id.matches("[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}"))continue;
                add(choices,"Cover Art Archive","https://coverartarchive.org/release/"+id+"/front-1200");
            }
        }
        return choices;
    }

    static byte[] download(Choice item)throws Exception{
        URL url=new URL(item.url);
        long end=System.nanoTime()+14000000000L;
        for(int i=0;i<5;i++){
            if(Thread.currentThread().isInterrupted()||!allowed(url))return null;
            int ms=(int)((end-System.nanoTime())/1000000L);
            if(ms<1)return null;
            HttpURLConnection c=(HttpURLConnection)url.openConnection();
            try{
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(Math.min(6000,ms));c.setReadTimeout(Math.min(8000,ms));
                c.setRequestProperty("User-Agent","Groove/0.1.19 (https://github.com/xlrrr8/Groove)");
                int code=c.getResponseCode();
                if(code>=300&&code<400&&c.getHeaderField("Location")!=null){
                    url=new URL(url,c.getHeaderField("Location"));continue;
                }
                if(code!=200||c.getContentLengthLong()>4000000)return null;
                try(InputStream in=c.getInputStream()){
                    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;
                    while((n=in.read(block))!=-1){
                        if(Thread.currentThread().isInterrupted()||System.nanoTime()>end||out.size()+n>4000000)return null;
                        out.write(block,0,n);
                    }
                    return out.toByteArray();
                }
            }finally{c.disconnect();}
        }
        return null;
    }
}
