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
  JSONObject track=new JSONObject().put("trackName","Song").put("artistName","Singer")
    .put("releaseDate","2024-06-10T00:00:00Z").put("primaryGenreName","Pop")
    .put("artworkUrl100","https://is1-ssl.mzstatic.com/img/100x100bb.jpg");
  JSONObject alt=new JSONObject(track.toString()).put("artistName","Other");
  java.util.List<ArtSources.Choice> covers=new java.util.ArrayList<>();
  JSONArray matches=CoverSearch.songs(new JSONObject().put("results",new JSONArray().put(track).put(track).put(alt)),covers);
  if(matches.length()!=2||covers.size()!=1||!"0".equals(matches.getJSONObject(1).getString("art"))||
    !"2024-06-10".equals(matches.getJSONObject(0).getString("releaseDate")))throw new AssertionError();
  if(args.length>0){
   covers.clear();
   JSONArray songs=CoverSearch.songs(new JSONObject(new String(Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8")),covers);
   if(songs.length()==0||songs.length()>6)throw new AssertionError();
   System.out.println(songs);
   java.util.List<ArtSources.Choice> results=CoverSearch.parse(new JSONObject(new String(Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8")));
   if(results.isEmpty()||results.size()>4)throw new AssertionError();
   for(ArtSources.Choice result:results)System.out.println(result.url);
  }
 }
}
