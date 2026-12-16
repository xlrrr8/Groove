package in.xlrrr8.groove;
import org.json.*;
public class AcoustTest{
 public static void main(String[] args)throws Exception{
  JSONObject rep=new JSONObject().put("status","error");
  for(int code:new int[]{4,6,21,99}){
   rep.put("error",new JSONObject().put("code",code).put("message","sensitive"));
   String msg=Acoust.check(rep);
   assert !msg.contains("sensitive")&&msg.contains(""+code);
   if(code==4)assert msg.startsWith("Application key rejected");
   if(code==6)assert msg.startsWith("User key rejected");
   if(code==99)assert !msg.contains("rejected");
  }
  rep.put("status","ok");
  for(String state:new String[]{"unknown","pending","approved","revoked","declined","expired","other"}){
   rep.put("key",new JSONObject().put("state",state));
   String msg=Acoust.check(rep);
   assert msg.startsWith("Both keys accepted")==state.equals("approved");
   if(state.equals("unknown"))assert msg.contains("User key rejected");
  }
  System.out.println("Key status and error handling passed");
 }
}
