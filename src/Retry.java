package in.xlrrr8.groove;
import java.io.IOException;
import java.time.*;
import java.time.format.*;
import java.util.*;
final class Retry {
 interface Fetch {byte[] run()throws Exception;}
 interface Clock {long now();void pause(long ms)throws InterruptedException;}
 static final class Busy extends IOException {
  final long delay;
  Busy(String after){
   long seconds=0;
   try{seconds=Long.parseLong(after);}
   catch(Exception ignored){
    try{seconds=ZonedDateTime.parse(after,DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond()-Instant.now().getEpochSecond()+1;}
    catch(Exception unused){}
   }
   delay=Math.max(0,Math.min(86400,seconds))*1000L;
  }
 }
 private final Map<String,Long> next=new HashMap<>();
 private final Clock clock;
 Retry(Clock clock){this.clock=clock;}
 byte[] fetch(String provider,Fetch work)throws Exception{
  for(int i=0;;i++){
   long wait=next.getOrDefault(provider,0L)-clock.now();
   if(wait>6000)throw new Catalog.Unavailable(provider+" is busy. Retry in "+((wait+999)/1000)+" seconds.");
   if(wait>0)clock.pause(wait);
   next.put(provider,clock.now()+(provider.equals("iTunes")?3300:1250));
   try{return work.run();}
   catch(Busy b){
    long delay=Math.max(b.delay,i==0?2500:60000);
    next.put(provider,clock.now()+delay);
    if(i>0||delay>6000)throw new Catalog.Unavailable(provider+" is busy. Retry in "+((delay+999)/1000)+" seconds.");
   }
  }
 }
}
