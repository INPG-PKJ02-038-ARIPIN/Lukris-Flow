package studio.lukris.camera;
import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import java.nio.ByteBuffer;
import java.io.IOException;

// Single forward decoder per clip. The previous and next presentation frames
// bracket every output sample, including when source and export fps differ.
final class Frames implements AutoCloseable{
 static boolean emulator(){return android.os.Build.FINGERPRINT.contains("generic")||android.os.Build.MODEL.contains("sdk_gphone")||android.os.Build.HARDWARE.contains("ranchu");}
 final MediaExtractor ex=new MediaExtractor();
 final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
 MediaCodec dec;
 boolean eos,done;
 long prevTime,nextTime;
 Bitmap prev,next;
 int rotation;int[] rgba;
 Frames(Context context, Uri uri,long start)throws IOException{
  try{
   ex.setDataSource(context,uri,null);
   MediaFormat f=null;
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat candidate=ex.getTrackFormat(i);
    if(candidate.getString("mime").startsWith("video/")){f=candidate;ex.selectTrack(i);break;}
   }
   if(f==null)throw new IOException("Video tidak ditemukan");
   if(start>0)ex.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
   if(f.containsKey("rotation-degrees"))rotation=f.getInteger("rotation-degrees");
   f.setInteger("rotation-degrees",0);f.setInteger("color-format",MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   dec=emulator()&&"video/avc".equals(f.getString("mime"))?MediaCodec.createByCodecName("c2.android.avc.decoder"):MediaCodec.createDecoderByType(f.getString("mime"));
   dec.configure(f,null,null,0);dec.start();
  }catch(IOException|RuntimeException e){close();throw e;}
 }
 public void close(){if(dec!=null)dec.release();ex.release();if(prev!=null)prev.recycle();if(next!=null&&next!=prev)next.recycle();}
 static int clamp(int v){return v<0?0:Math.min(255,v>>8);}
 Bitmap convert(Image im,Bitmap reuse)throws IOException{
  if(im==null||im.getPlanes().length<3)throw new IOException("Format warna decoder tidak didukung");
  Image.Plane[] p=im.getPlanes();Rect crop=im.getCropRect();int w=crop.width(),h=crop.height();
  ByteBuffer y=p[0].getBuffer(),u=p[1].getBuffer(),v=p[2].getBuffer();
  int ys=p[0].getPixelStride(),us=p[1].getPixelStride(),vs=p[2].getPixelStride();
  if(rgba==null||rgba.length<w*h)rgba=new int[w*h];
  for(int j=0;j<h;j++){
   int row=j+crop.top,iy=y.position()+row*p[0].getRowStride(),iu=u.position()+row/2*p[1].getRowStride(),iv=v.position()+row/2*p[2].getRowStride();
   for(int i=0;i<w;i++){
    int col=i+crop.left,l=298*((y.get(iy+col*ys)&255)-16)+128;
    int a=(u.get(iu+col/2*us)&255)-128,b=(v.get(iv+col/2*vs)&255)-128;
    int off=rotation==90?i*h+h-1-j:rotation==180?w*h-1-j*w-i:rotation==270?(w-1-i)*h+j:j*w+i;
    rgba[off]=0xff000000|(clamp(l+409*b)<<16)|(clamp(l-100*a-208*b)<<8)|clamp(l+516*a);
   }
  }
  int rw=rotation%180==0?w:h,rh=rotation%180==0?h:w;
  if(reuse==null||reuse.getWidth()!=rw||reuse.getHeight()!=rh)reuse=Bitmap.createBitmap(rw,rh,Bitmap.Config.ARGB_8888);
  reuse.setPixels(rgba,0,rw,0,0,rw,rh);return reuse;
 }
 Bitmap decode(Bitmap reuse)throws IOException{
  long start=System.nanoTime();
  while(!done){
   if(System.nanoTime()-start>12000000000L)throw new IOException("Decoder tidak merespons");
   if(!eos){
    int i=dec.dequeueInputBuffer(2000);
    if(i>=0){
     ByteBuffer in=dec.getInputBuffer(i);in.clear();int n=ex.readSampleData(in,0);
     if(n<0){dec.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);eos=true;}
     else{dec.queueInputBuffer(i,0,n,ex.getSampleTime(),0);ex.advance();}
    }
   }
   int out=dec.dequeueOutputBuffer(info,3000);
   if(out>=0)try{
    done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
    if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
     nextTime=info.presentationTimeUs;
     try(Image im=dec.getOutputImage(out)){return convert(im,reuse);}
    }
   }finally{dec.releaseOutputBuffer(out,false);}
  }
  if(reuse!=null)reuse.recycle();return null;
 }
 Bitmap at(long t)throws IOException{
  if(prev==null){prev=decode(null);prevTime=nextTime;if(prev==null)throw new IOException("Tidak ada frame hasil decode");}
  if(next==null&&!done)next=decode(null);
  while(next!=null&&nextTime<=t){Bitmap old=prev;prev=next;prevTime=nextTime;next=null;next=decode(old);}
  return next!=null&&nextTime-t<t-prevTime?next:prev;
 }
}
