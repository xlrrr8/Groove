package in.xlrrr8.groove;
import android.media.*;
import android.content.Context;
import android.net.Uri;
import java.nio.*;
import java.io.*;

final class AudioPrint {
 // Decode only the first two minutes. Downmix and resample in a bounded ring buffer.
 static String read(Context context,Uri uri)throws Exception{
  AudioPrint audio=decode(context,uri,120);
  if(audio.used<Print.RATE*6)throw new IOException();
  return Print.encode(Print.raw(audio.pcm,audio.used));
 }
 static byte[] sample(Context context,Uri uri)throws Exception{
  AudioPrint audio=decode(context,uri,30);
  return AudD.wave(audio.pcm,audio.used);
 }
 private static AudioPrint decode(Context context,Uri uri,int seconds)throws Exception{
  MediaExtractor src=new MediaExtractor();MediaCodec decoder=null;
  try{
   src.setDataSource(context,uri,null);
   MediaFormat fmt=null;
   for(int i=0;i<src.getTrackCount();i++){
    MediaFormat f=src.getTrackFormat(i);
    if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){src.selectTrack(i);fmt=f;break;}
   }
   if(fmt==null)throw new IOException();
   decoder=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
   decoder.configure(fmt,null,null,0);decoder.start();
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   AudioPrint audio=new AudioPrint(seconds);
   boolean eos=false;int idle=0;
   while(audio.used<audio.pcm.length){
    if(Thread.interrupted())throw new InterruptedException();
    if(!eos){
     int i=decoder.dequeueInputBuffer(5000);
     if(i>=0){
      int n=src.readSampleData(decoder.getInputBuffer(i),0);
      eos=n<0;
      decoder.queueInputBuffer(i,0,Math.max(0,n),eos?0:src.getSampleTime(),eos?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
      if(!eos)src.advance();
     }
    }
    int o=decoder.dequeueOutputBuffer(info,10000);
    if(o<0){if(++idle>500)throw new IOException();continue;}
    idle=0;
    if(info.size>0){
     MediaFormat f=decoder.getOutputFormat(o);
     int channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
     int rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
     int enc=f.getInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);
     if(channels<1||rate<8000||rate>192000||(enc!=2&&enc!=4))throw new IOException();
     ByteBuffer b=decoder.getOutputBuffer(o).order(ByteOrder.nativeOrder());
     b.position(info.offset);b.limit(info.offset+info.size);
     while(b.remaining()>=channels*(enc==4?4:2)&&audio.used<audio.pcm.length){
      double sum=0;
      for(int j=0;j<channels;j++)sum+=enc==4?32768*b.getFloat():b.getShort();
      audio.feed(sum/channels,rate);
     }
    }
    decoder.releaseOutputBuffer(o,false);
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
   return audio;
  }finally{if(decoder!=null)decoder.release();src.release();}
 }
 private final short[] pcm;
 private AudioPrint(int seconds){pcm=new short[seconds*Print.RATE];}
 private final double[] ring=new double[128];
 private final double[][] kernel=new double[128][96];
 private int used,rate,index;
 private void feed(double sample,int inputRate){
  if(rate!=inputRate){
   rate=inputRate;
   double cutoff=.92*Math.min(1,Print.RATE/(double)rate);
   for(int phase=0;phase<128;phase++){
    double sum=0;
    for(int k=0;k<96;k++){
     double d=k-47-phase/128.0,x=Math.PI*d*cutoff;
     sum+=kernel[phase][k]=(x==0?1:Math.sin(x)/x)*(.5+.5*Math.cos(Math.PI*d/48));
    }
    for(int k=0;k<96;k++)kernel[phase][k]/=sum;
   }
  }
  ring[index++&127]=sample;
  while(used<pcm.length){
   double pos=used*(double)rate/Print.RATE;
   int start=(int)pos-47;
   if(start+96>index)break;
   double[] weights=kernel[(int)((pos-(int)pos)*128)];
   double sum=0;
   for(int k=0;k<96;k++)sum+=weights[k]*ring[(start+k)&127];
   pcm[used++]=(short)Math.max(-32768,Math.min(32767,Math.round(sum)));
  }
 }
}
