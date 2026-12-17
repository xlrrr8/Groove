package in.xlrrr8.groove;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;

final class ClipRequest {
 static byte[] wave(short[] pcm,int used)throws IOException{
  int rate=11025;
  if(used<rate*5)throw new IOException("Too short");
  int count=Math.min(used,rate*10),start=used-count;
  // Avoid sending silence from a quiet intro or fade.
  long best=-1;
  for(int i=0;i+count<=used;i+=rate){
   long energy=0;
   for(int j=i;j<i+count;j+=16)energy+=(long)pcm[j]*pcm[j];
   if(energy>best){start=i;best=energy;}
  }
  if(best<1000000)throw new IOException("Silent recording");
  ByteBuffer b=ByteBuffer.allocate(44+2*count).order(ByteOrder.LITTLE_ENDIAN);
  b.putInt(0x46464952).putInt(36+2*count).putInt(0x45564157).putInt(0x20746d66).putInt(16);
  b.putShort((short)1).putShort((short)1).putInt(rate).putInt(rate*2).putShort((short)2).putShort((short)16);
  b.putInt(0x61746164).putInt(2*count);
  for(int i=start;i<start+count;i++)b.putShort(pcm[i]);
  return b.array();
 }
 static byte[] body(String boundary,byte[] wave)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  String part="--"+boundary+"\r\nContent-Disposition: form-data; name=";
  out.write((part+"\"api_token\"\r\n\r\ntest\r\n"+part+"\"return\"\r\n\r\napple_music,deezer,musicbrainz\r\n"+
    part+"\"file\"; filename=\"sample.wav\"\r\nContent-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
  out.write(wave);
  out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.US_ASCII));
  return out.toByteArray();
 }
}
