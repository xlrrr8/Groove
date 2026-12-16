package in.xlrrr8.groove;
import org.json.*;
import java.io.*;
import java.nio.*;
import java.nio.file.Files;
public class AudDTest {
 public static void main(String[] args)throws Exception{
  short[] pcm=new short[30*11025];
  for(int i=20*11025;i<pcm.length;i++)pcm[i]=2345;
  byte[] wav=AudD.wave(pcm,pcm.length);
  assert wav.length==220544&&ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).getShort(44)==2345;
  try{AudD.wave(new short[120000],120000);throw new AssertionError();}catch(IOException expected){}
  assert !AudD.validCover("https://cdn-images.dzcdn.net.bad.test/images/cover/file.jpg");
  assert AudD.parse(new JSONObject().put("status","success"),200000)==null;
  JSONObject r=new JSONObject(new String(Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8"));
  JSONObject m=AudD.parse(r,260000);
  assert m.getBoolean("sure")&&AudD.validCover(m.getString("art")):m;
  assert !AudD.parse(r,44000).getBoolean("sure");
  System.out.println(m);
  if(args.length>1){
   byte[] raw=Files.readAllBytes(java.nio.file.Paths.get(args[1]));
   ShortBuffer clip=ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
   short[] samples=new short[clip.remaining()];clip.get(samples);
   Files.write(java.nio.file.Paths.get("lookup/packet"),AudD.body("SampleBoundary","test",AudD.wave(samples,samples.length)));
  }
 }
}
