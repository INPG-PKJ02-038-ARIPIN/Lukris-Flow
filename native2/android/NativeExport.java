package studio.lukris.camera;
import android.content.*;
import android.media.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

final class NativeExport {
 interface Progress{void update(int percent);}
 volatile boolean cancelled;
 void check()throws IOException{if(cancelled)throw new IOException("Ekspor dibatalkan");}
 static Bitmap image(Context context,Uri uri,int max)throws IOException{
  return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.getContentResolver(),uri),(d,info,src)->{
   int w=info.getSize().getWidth(),h=info.getSize().getHeight();double scale=Math.min(1,max/(double)Math.max(w,h));
   d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
  });
 }
 static int audioTrack(MediaExtractor e){for(int i=0;i<e.getTrackCount();i++)if("audio/mp4a-latm".equals(e.getTrackFormat(i).getString("mime")))return i;return -1;}
 static boolean compatible(MediaFormat a,MediaFormat b){
  return a.getInteger("sample-rate")==b.getInteger("sample-rate")&&a.getInteger("channel-count")==b.getInteger("channel-count")&&Objects.equals(a.getByteBuffer("csd-0"),b.getByteBuffer("csd-0"));
 }
 int mux(Context ctx,Project p,File input,File dest)throws Exception{
  MediaExtractor v=new MediaExtractor();MediaMuxer m=null;int skipped=0;
  try{
   v.setDataSource(input.getPath());v.selectTrack(0);
   m=new MediaMuxer(dest.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);int vi=m.addTrack(v.getTrackFormat(0)),ai=-1;
   MediaFormat af=null;
   for(Project.Clip c:p.clips)if(!c.photo&&!c.mute){
    MediaExtractor a=new MediaExtractor();
    try{a.setDataSource(ctx,Uri.parse(c.uri),null);int i=audioTrack(a);if(i>=0){af=a.getTrackFormat(i);ai=m.addTrack(af);break;}}finally{a.release();}
   }
   m.start();ByteBuffer buf=ByteBuffer.allocateDirect(8*1024*1024);MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
   long base=0,last=-1;
   for(Project.Clip c:p.clips){
    check();long end=base+c.len()*1000L;
    MediaExtractor a=new MediaExtractor();
    try{
     boolean ok=false;
     if(!c.photo&&!c.mute){
      a.setDataSource(ctx,Uri.parse(c.uri),null);int i=audioTrack(a);
      if(i>=0&&af!=null&&compatible(af,a.getTrackFormat(i))){a.selectTrack(i);a.seekTo(c.from*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);ok=true;}
      else for(int k=0;k<a.getTrackCount();k++)if(a.getTrackFormat(k).getString("mime").startsWith("audio/"))skipped++;
     }
     for(;;){
      check();long vt=v.getSampleTime(),st=ok?a.getSampleTime():-1,at=base+st-c.from*1000L;
      if(st>=0&&(at<base||at<=last)){a.advance();continue;}
      boolean hasA=st>=0&&at<end,hasV=vt>=0&&vt<end;
      if(!hasA&&!hasV)break;
      boolean sound=hasA&&(!hasV||at<vt);MediaExtractor r=sound?a:v;
      buf.clear();int n=r.readSampleData(buf,0);if(n<0)throw new IOException("Sampel rusak");
      bi.set(0,n,sound?at:vt,r.getSampleFlags()&1);m.writeSampleData(sound?ai:vi,buf,bi);if(sound)last=at;r.advance();
     }
    }finally{a.release();}
    base=end;
   }
   m.stop();return skipped;
  }finally{v.release();if(m!=null)m.release();}
 }
 int run(Context ctx,Project p,int shortSide,int bitrate,Progress progress)throws Exception{
  int longSide=(shortSide*16/9+1)&~1,w=p.portrait?shortSide:longSide,h=p.portrait?longSide:shortSide;
  FrameClock clock=new FrameClock(p.fps);int frames=(int)((p.total()*(long)p.fps+999)/1000);
  File file=File.createTempFile("flow",".mp4",ctx.getCacheDir()),finalFile=File.createTempFile("mux",".mp4",ctx.getCacheDir());
  Codec enc=new Codec(ctx);enc.part=file;Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  try{
   if(!enc.begin(w,h,frames,bitrate,clock))throw new IOException("Encoder tidak mendukung setelan ini");
   Canvas canvas=new Canvas(out);Paint paint=new Paint(3);int f=0,base=0;
   for(Project.Clip c:p.clips){
    check();MediaMetadataRetriever r=new MediaMetadataRetriever();Bitmap photo=null;
    try{
     Uri uri=Uri.parse(c.uri);
     if(c.photo)photo=image(ctx,uri,longSide);else r.setDataSource(ctx,uri);
     paint.setColorFilter(Project.filter(c.fx));
     for(;f<frames&&clock.us(f)<(base+c.len())*1000L;f++){
      check();long local=clock.us(f)-base*1000L;
      Bitmap b=c.photo?photo:r.getScaledFrameAtTime(c.from*1000L+local,MediaMetadataRetriever.OPTION_CLOSEST,w,h);
      if(b==null)throw new IOException("Frame "+f+" tidak terbaca");
      canvas.drawColor(Color.BLACK);float scale=Math.min(w/(float)b.getWidth(),h/(float)b.getHeight()),x=(w-b.getWidth()*scale)/2,y=(h-b.getHeight()*scale)/2;
      canvas.drawBitmap(b,null,new RectF(x,y,w-x,h-y),paint);if(!c.photo)b.recycle();
      c.overlay(canvas,w,h,(int)(local/1000));
      if(!enc.frame(f,out))throw new IOException("Gagal mengode frame "+f);
      if(f%5==0)progress.update((int)(f*95L/frames));
     }
    }finally{r.release();if(photo!=null)photo.recycle();}
    base+=c.len();
   }
   if(!enc.end())throw new IOException("Gagal menyelesaikan MP4");
   int lost=mux(ctx,p,file,finalFile);check();
   ContentValues values=new ContentValues();values.put("_display_name","Lukris-"+System.currentTimeMillis()+".mp4");values.put("mime_type","video/mp4");values.put("is_pending",1);
   ContentResolver cr=ctx.getContentResolver();Uri dest=cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
   if(dest==null)throw new IOException("Penyimpanan tidak tersedia");
   try{
    try(InputStream in=new FileInputStream(finalFile);OutputStream o=cr.openOutputStream(dest)){
     byte[] buf=new byte[262144];for(int n;(n=in.read(buf))!=-1;){check();o.write(buf,0,n);}
    }
    values.clear();values.put("is_pending",0);cr.update(dest,values,null,null);
   }catch(Exception e){cr.delete(dest,null,null);throw e;}
   return lost;
  }finally{enc.destroy();out.recycle();file.delete();finalFile.delete();}
 }
}
