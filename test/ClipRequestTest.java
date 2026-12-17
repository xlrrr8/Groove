package in.xlrrr8.groove;
import java.io.IOException;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class ClipRequestTest {
 public static void main(String[] args)throws Exception{
  int rate=11025;
  short[] pcm=new short[rate*30];
  try{ClipRequest.wave(pcm,pcm.length);throw new AssertionError();}catch(IOException expected){}
  Arrays.fill(pcm,rate*16,pcm.length,(short)2314);
  try{ClipRequest.wave(pcm,rate*4);throw new AssertionError();}catch(IOException expected){}
  byte[] wave=ClipRequest.wave(pcm,pcm.length);
  ByteBuffer b=ByteBuffer.wrap(wave).order(ByteOrder.LITTLE_ENDIAN);
  if(wave.length!=44+20*rate||b.getInt(24)!=rate||b.getInt(40)!=20*rate||b.getShort(44)!=2314)throw new AssertionError();
  String body=new String(ClipRequest.body("boundary",wave),StandardCharsets.ISO_8859_1);
  if(!body.contains("api_token\"\r\n\r\ntest\r\n")||!body.contains("apple_music,deezer,musicbrainz")||
     !body.contains("sample.wav")||!body.endsWith("--boundary--\r\n"))throw new AssertionError();
  System.out.println("Clip length, silence, short audio, WAV and multipart checks passed");
 }
}
