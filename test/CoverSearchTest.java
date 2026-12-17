package in.xlrrr8.groove;
import java.nio.file.*;
import org.json.*;
public class CoverSearchTest {
 public static void main(String[] args)throws Exception{
  String url=CoverSearch.endpoint("  A & B #1  ").toString();
  if(!url.contains("term=A+%26+B+%231&")||!url.startsWith("https://itunes.apple.com/"))throw new AssertionError();
  JSONObject input=new JSONObject().put("results",new JSONArray()
    .put(new JSONObject().put("artworkUrl100","https://example.com/cover.jpg"))
    .put(new JSONObject().put("artworkUrl100","https://is1-ssl.mzstatic.com/img/100x100bb.jpg")));
  if(CoverSearch.parse(input).size()!=1||!CoverSearch.parse(input).get(0).url.endsWith("/1000x1000bb.jpg"))throw new AssertionError();
  if(args.length>0){
   java.util.List<ArtSources.Choice> results=CoverSearch.parse(new JSONObject(new String(Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8")));
   if(results.isEmpty()||results.size()>4)throw new AssertionError();
   for(ArtSources.Choice result:results)System.out.println(result.url);
  }
 }
}
