package in.xlrrr8.groove;
import java.util.Base64;
import java.io.ByteArrayOutputStream;

// Chromaprint algorithm 1. Classifier parameters by Lukas Lalinsky, see assets/Chromaprint.txt.
final class Print {
 static final int RATE=11025, N=4096, STEP=N/3;
 private static final double[][] MODEL={
  {0, 4, 3, 15, 1.98215, 2.35817, 2.63523},
  {4, 4, 6, 15, -1.03809, -0.651211, -0.282167},
  {1, 0, 4, 16, -0.298702, 0.119262, 0.558497},
  {3, 8, 2, 12, -0.105439, 0.0153946, 0.135898},
  {3, 4, 4, 8, -0.142891, 0.0258736, 0.200632},
  {4, 0, 3, 5, -0.826319, -0.590612, -0.368214},
  {1, 2, 2, 9, -0.557409, -0.233035, 0.0534525},
  {2, 7, 3, 4, -0.0646826, 0.00620476, 0.0784847},
  {2, 6, 2, 16, -0.192387, -0.029699, 0.215855},
  {2, 1, 3, 2, -0.0397818, -0.00568076, 0.0292026},
  {5, 10, 1, 15, -0.53823, -0.369934, -0.190235},
  {3, 6, 2, 10, -0.124877, 0.0296483, 0.139239},
  {2, 1, 1, 14, -0.101475, 0.0225617, 0.231971},
  {3, 5, 6, 4, -0.0799915, -0.00729616, 0.063262},
  {1, 9, 2, 12, -0.272556, 0.019424, 0.302559},
  {3, 4, 2, 14, -0.164292, -0.0321188, 0.0846339},
 };
 static int[] raw(short[] pcm,int length) throws InterruptedException {
  int count=(length-N)/STEP+1;
  if(count<20)return new int[0];
  double[] re=new double[N],im=new double[N],win=new double[N],cos=new double[N/2],sin=new double[N/2];
  int[] note=new int[N/2];
  for(int i=0;i<N;i++){
   win[i]=(.54-.46*Math.cos(2*Math.PI*i/(N-1)))/32768;
   if(i<N/2){
    cos[i]=Math.cos(2*Math.PI*i/N);sin[i]=Math.sin(2*Math.PI*i/N);
    if(i>0)note[i]=(int)Math.floor(12*Math.log(i*11025.0/N/27.5)/Math.log(2)+120)%12;
   }
  }
  double[][] bands=new double[count][12],features=new double[count-4][12];
  for(int f=0;f<count;f++){
   if(Thread.interrupted())throw new InterruptedException();
   for(int i=0;i<N;i++){
    int j=Integer.reverse(i)>>>20;
    re[j]=pcm[f*STEP+i]*win[i];im[j]=0;
   }
   for(int size=2;size<=N;size*=2){
    int half=size/2;
    for(int i=0;i<N;i+=size)for(int j=i,k=0;j<i+half;j++,k+=N/size){
     int b=j+half;
     double x=re[b]*cos[k]+im[b]*sin[k],y=im[b]*cos[k]-re[b]*sin[k];
     re[b]=re[j]-x;im[b]=im[j]-y;re[j]+=x;im[j]+=y;
    }
   }
   for(int j=10;j<Math.round(3520.0*N/RATE);j++)bands[f][note[j]]+=re[j]*re[j]+im[j]*im[j];
   if(f<4)continue;
   double[] row=features[f-4];double norm=0;
   for(int j=0;j<12;j++){
    row[j]=.25*(bands[f][j]+bands[f-4][j])+.75*(bands[f-1][j]+bands[f-3][j])+bands[f-2][j];
    norm+=row[j]*row[j];
   }
   norm=Math.sqrt(norm);
   for(int j=0;j<12;j++)row[j]=norm<.01?0:row[j]/norm;
  }
  int[] codes=new int[count-19];
  for(int i=0;i<codes.length;i++)for(double[] m:MODEL){
   int kind=(int)m[0],lo=(int)m[1],h=(int)m[2],w=(int)m[3];
   double a=0,b=0;
   for(int x=0;x<w;x++)for(int y=0;y<h;y++){
    boolean plus=kind==0 || (kind==1?y>=h/2:kind==2?x>=w/2:kind==3?(x>=w/2)!=(y>=h/2):
      kind==4?y>=h/3&&y<2*(h/3):x>=w/3&&x<2*(w/3));
    if(plus)a+=features[i+x][lo+y];else b+=features[i+x][lo+y];
   }
   double v=Math.log((1+a)/(1+b));
   codes[i]=(codes[i]<<2)|(v<m[4]?0:v<m[5]?1:v<m[6]?3:2);
  }
  return codes;
 }
 private static void pack(ByteArrayOutputStream out,byte[] values,int width){
  int bits=0,n=0;
  for(byte v:values){bits|=v<<n;n+=width;if(n>=8){out.write(bits);bits>>>=8;n-=8;}}
  if(n>0)out.write(bits);
 }
 static String encode(int[] codes){
  ByteArrayOutputStream out=new ByteArrayOutputStream(),normal=new ByteArrayOutputStream(),extra=new ByteArrayOutputStream();
  out.write(1);out.write(codes.length>>16);out.write(codes.length>>8);out.write(codes.length);
  int prev=0;
  for(int value:codes){
   int diff=value^prev,last=0;prev=value;
   while(diff!=0){
    int bit=Integer.numberOfTrailingZeros(diff)+1,d=bit-last;
    normal.write(Math.min(7,d));if(d>=7)extra.write(d-7);
    last=bit;diff&=diff-1;
   }
   normal.write(0);
  }
  pack(out,normal.toByteArray(),3);pack(out,extra.toByteArray(),5);
  return Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
 }
}
