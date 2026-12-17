package in.xlrrr8.groove;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import java.io.*;
import java.util.*;
import org.json.*;

final class Edits {
    private final Home home;
    private final SharedPreferences data;
    private final File dir;
    private final Map<String,Long> drafts=new java.util.concurrent.ConcurrentHashMap<>();
    private long editing=-1;

    Edits(Home home){
        this.home=home;
        data=home.getSharedPreferences("music_edits",0);
        dir=new File(home.getFilesDir(),"covers");
    }
    String field(long id,String key,String original){
        return data.getString(key+id,original==null?"":original);
    }
    String cover(long id){return field(id,"cover","");}

    WebResourceResponse image(long id,String draft) throws IOException {
        if(draft!=null&&!Long.valueOf(id).equals(drafts.get(draft)))return null;
        String token=draft!=null?draft:cover(id);
        if(token.isEmpty())return null;
        File file=new File(dir,token);
        return file.isFile()?new WebResourceResponse("image/jpeg",null,new FileInputStream(file)):null;
    }
    void choose(long id){
        editing=id;
        try{
            home.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),82);
        }catch(ActivityNotFoundException e){result(id,"");}
    }
    private void result(long id,String token){
        home.main.post(()->{
            if(!home.isDestroyed())home.view.evaluateJavascript("picked("+id+","+JSONObject.quote(token)+")",null);
        });
    }
    void decode(Uri uri){
        long id=editing;
        home.worker.execute(()->{
            try{
                if(uri==null || !"content".equals(uri.getScheme()))throw new IOException();
                String token=store(ImageDecoder.createSource(home.getContentResolver(),uri));
                stage(id,token);
                result(id,token);
            }catch(Exception e){result(id,"");}
        });
    }
    void stage(long id,String token){drafts.put(token,id);}
    void retainDraft(long id,String chosen){
        for(String token:new HashSet<>(drafts.keySet()))
            if(Long.valueOf(id).equals(drafts.get(token))&&!token.equals(chosen))drafts.remove(token);
        clean();
    }
    String store(ImageDecoder.Source source)throws IOException{
        String token=UUID.randomUUID().toString();
        File out=new File(dir,token);
        try{
            Bitmap bitmap=ImageDecoder.decodeBitmap(source,
                (decoder,info,src)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    double scale=Math.min(1,1024.0/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
            dir.mkdirs();
            try(FileOutputStream stream=new FileOutputStream(out)){
                if(!bitmap.compress(Bitmap.CompressFormat.JPEG,92,stream))throw new IOException();
            }finally{bitmap.recycle();}
            return token;
        }catch(IOException|RuntimeException e){out.delete();throw e;}
    }
    void clean(){
        File[] files=dir.listFiles();
        if(files==null)return;
        Set<Object> used=new HashSet<>(data.getAll().values());
        for(File f:files)if(!drafts.containsKey(f.getName())&&!used.contains(f.getName()))f.delete();
    }
    private String square(String token,int position)throws IOException{
        Bitmap image=BitmapFactory.decodeFile(new File(dir,token).getPath());
        if(image==null)throw new IOException();
        try{
            int w=image.getWidth(),h=image.getHeight(),side=Math.min(w,h);
            if(w==h)return token;
            float factor=Math.max(0,Math.min(100,position))/100f;
            Bitmap crop=Bitmap.createBitmap(image,Math.round((w-side)*factor),Math.round((h-side)*factor),side,side);
            String next=UUID.randomUUID().toString();
            File target=new File(dir,next);
            try(FileOutputStream out=new FileOutputStream(target)){
                if(!crop.compress(Bitmap.CompressFormat.JPEG,94,out))throw new IOException();
            }catch(IOException e){target.delete();throw e;}
            finally{crop.recycle();}
            return next;
        }finally{image.recycle();}
    }
    void save(long id,String raw){
        home.worker.execute(()->{
            boolean ok=false;
            try{
                JSONObject form=new JSONObject(raw);
                Set<Long> known=new HashSet<>();
                for(Player.Track t:Player.songs)known.add(t.id);
                if(!known.contains(id))throw new IOException();
                SharedPreferences.Editor edit=data.edit();
                if(form.optBoolean("reset")){
                    for(String k:new String[]{"title","artist","album","cover","releaseDate","genre"})edit.remove(k+id);
                }else{
                    for(String k:new String[]{"title","artist","album"}){
                        String v=form.getString(k).trim();
                        if(v.length()>500 || (k.equals("title")&&v.isEmpty()))throw new IOException();
                        edit.putString(k+id,v);
                    }
                    for(String key:new String[]{"releaseDate","genre"})if(form.has(key)){
                        String value=form.getString(key).trim();
                        if(value.length()>500)throw new IOException();
                        edit.putString(key+id,value);
                    }
                    String token=form.optString("picture","");
                    if(!token.isEmpty()){
                        boolean remove="original".equals(token);
                        if(!remove&&(!Long.valueOf(id).equals(drafts.get(token))||!new File(dir,token).isFile()))throw new IOException();
                        JSONArray ids=form.getJSONArray("ids");
                        if(!remove&&form.has("crop"))token=square(token,form.optInt("crop",50));
                        for(int i=0;i<ids.length();i++){
                            long target=ids.getLong(i);
                            if(!known.contains(target))continue;
                            if(remove)edit.putString("cover"+target,"");else edit.putString("cover"+target,token);
                        }
                    }
                }
                ok=edit.commit();
                if(ok){retainDraft(id,"");}
            }catch(Exception ignored){}
            final boolean saved=ok;
            home.main.post(()->{
                if(home.isDestroyed())return;
                home.view.evaluateJavascript("saved("+id+","+saved+")",null);
                if(saved)home.refreshLibrary();
            });
        });
    }
}
