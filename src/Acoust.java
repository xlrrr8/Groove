package in.xlrrr8.groove;
import org.json.JSONObject;

final class Acoust {
 static final String APP="Application key rejected. Copy the API key beside Groove in Your Applications.";
 static final String USER="User key rejected. Copy your current personal key from Get your user key.";
 static String error(JSONObject reply){
  JSONObject detail=reply.optJSONObject("error");
  int code=detail==null?-1:detail.optInt("code",-1);
  switch(code){
   case 4:return APP+" (4)";
   case 6:return USER+" (6)";
   case 21:return "AcoustID requires a user key. Open Audio fingerprinting and save your personal key. (21)";
   default:return code<0?"Unexpected AcoustID response. Try Check saved keys.":"AcoustID error "+code+". Try Check saved keys.";
  }
 }
 static String check(JSONObject reply){
  if(!"ok".equals(reply.optString("status")))return error(reply);
  JSONObject key=reply.optJSONObject("key");
  switch(key==null?"":key.optString("state")){
   case "approved":return "Both keys accepted. Hold a song and tap Identify song, then Find a match.";
   case "pending":return "User key awaiting approval. Finish linking on AcoustID.";
   case "unknown":case "expired":case "declined":case "revoked":return "Application key accepted. "+USER;
   default:return "Could not verify the user key. Try again later.";
  }
 }
}
