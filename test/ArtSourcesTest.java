package in.xlrrr8.groove;
import java.util.*;
import java.net.*;
import org.json.*;
public class ArtSourcesTest {
 public static void main(String[] args)throws Exception{
  for(String s:new String[]{"http://is1-ssl.mzstatic.com/a","https://archive.org.evil.com/","https://user@archive.org/","https://archive.org:123/","https://evil.com/"})
   if(ArtSources.allowed(new URL(s)))throw new AssertionError(s);
  for(String s:new String[]{"https://is1-ssl.mzstatic.com/","https://is2.mzstatic.com/","https://ia12.us.archive.org/","https://cdn-images.dzcdn.net/"})
   if(!ArtSources.allowed(new URL(s)))throw new AssertionError(s);
  JSONObject dz=new JSONObject().put("album",new JSONObject().put("cover_big","https://cdn-images.dzcdn.net/image.jpg"));
  assert ArtSources.choices(new JSONObject().put("deezer",dz)).size()==1;
  assert ArtSources.choices(new JSONObject()).isEmpty();
  if(args.length==0)return;
  JSONObject obj=new JSONObject(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8")).getJSONObject("result");
  List<ArtSources.Choice> items=ArtSources.choices(obj);
  assert items.size()>=3 && items.size()<=4;
  for(int i=0;i<items.size();i++)System.out.println(i+" "+items.get(i).name+" "+items.get(i).url);
 }
}
