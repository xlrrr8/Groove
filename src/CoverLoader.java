package in.xlrrr8.groove;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.Size;
import java.io.File;
import java.io.IOException;

final class CoverLoader {
    private static final int SIDE=384;

    private static Bitmap decode(ImageDecoder.Source source)throws IOException {
        return ImageDecoder.decodeBitmap(source,(decoder,info,src)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            double scale=Math.min(1.0,SIDE/(double)Math.max(w,h));
            decoder.setTargetSize(Math.max(1,(int)(scale*w)),Math.max(1,(int)(scale*h)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB));
        });
    }

    static Bitmap load(Context context,Uri track,String token){
        if(!token.isEmpty()){
            File file=new File(new File(context.getFilesDir(),"covers"),token);
            try{return decode(ImageDecoder.createSource(file));}
            catch(IOException|RuntimeException ignored){}
        }
        if(Thread.currentThread().isInterrupted())return null;
        try{
            Bitmap image=context.getContentResolver().loadThumbnail(track,new Size(SIDE,SIDE),null);
            if(image!=null){
                int w=image.getWidth(),h=image.getHeight();
                double scale=SIDE/(double)Math.max(w,h);
                if(scale<1)image=Bitmap.createScaledBitmap(image,Math.max(1,(int)(scale*w)),Math.max(1,(int)(scale*h)),true);
                return image.getConfig()==Bitmap.Config.ARGB_8888?image:image.copy(Bitmap.Config.ARGB_8888,false);
            }
        }catch(IOException|RuntimeException ignored){}
        if(Thread.currentThread().isInterrupted())return null;
        try{return decode(ImageDecoder.createSource(context.getAssets(),"hills.png"));}
        catch(IOException|RuntimeException ignored){return null;}
    }
}
