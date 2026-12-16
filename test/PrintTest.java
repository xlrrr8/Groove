package in.xlrrr8.groove;
import java.nio.*;import java.nio.file.*;
public class PrintTest {
 public static void main(String[] args)throws Exception{
  byte[] bytes=Files.readAllBytes(java.nio.file.Paths.get(args[0]));
  short[] s=new short[bytes.length/2];ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s);
  System.out.print(Print.encode(Print.raw(s,s.length)));
 }
}
