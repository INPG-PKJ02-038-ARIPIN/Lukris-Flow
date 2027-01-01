package studio.lukris.camera;
import android.webkit.JavascriptInterface;
import android.media.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.content.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public final class Export {
 final Codec encoder; final Vault v;
 static final int B=96; // Video segments share one continuous PCM timeline.
 int w,h,n,next,chunk,sound; int cursor;
 MediaMuxer output;Uri uri;ParcelFileDescriptor fd;
 int video,joined;
 TimelineAudio music;
 ByteBuffer bytes;
 Export(Codec c){encoder=c;v=c.scan.vault;}
 @JavascriptInterface public boolean hasSound(int id){return encoder.hasSound(id);}
 File file(String k){return v.path(k);}
 private int rate;
 FrameClock clock=new FrameClock(30);
 @JavascriptInterface public boolean supports(int w,int h,int fps,int bitrate){
  try{
   if(w<2||h<2||w>1920||h>1920||(w&1)!=0||(h&1)!=0)return false;
   return Codec.encoderFor(Codec.format(w,h,bitrate,new FrameClock(fps).fps))!=null;
  }catch(Exception e){return false;}
 }
 File segment(int i){return file("s"+i);}
 @JavascriptInterface public int progress(int count){
  int i=0;while(i<count&&file("f"+i).length()>4)i++;return i;
 }
 @JavascriptInterface public boolean begin(int width,int height,int count,int music,int bitrate,int fps){
  if(!supports(width,height,fps,bitrate))return false;
  clock=new FrameClock(fps);
  android.util.Log.i("FlowExport","MediaCodec "+width+"x"+height+" frames="+count+" audio="+music);
  rate=Math.max(500000,Math.min(12000000,bitrate));cancel();w=width;h=height;n=count;sound=music;next=progress(n);joined=0;chunk=0;cursor=0;
  String config=android.os.Build.FINGERPRINT+"|"+w+"|"+h+"|"+n+"|"+sound+"|"+rate+(fps==30?"":"|"+fps);
  if(!config.equals(v.get("format"))){
   boolean full=true;for(int i=0;i<n;i+=B)if(segment(i).length()==0){full=false;break;}
   if(!full)for(int i=0;i<n;i+=B)if(segment(i).exists()&&!segment(i).delete())return false;
   if(!v.set("format",config))return false;
  }
  return count>0&&count<=10000000;
 }
 @JavascriptInterface public boolean frame(int i,String image,String pcm){
  if(i!=next||i>=n||image.length()>12000000)return false;
  try{
   byte[] jpg=android.util.Base64.decode(image,0),a=android.util.Base64.decode(pcm,0);
   if(a.length!=(sound==1?clock.bytes(i):0)||jpg.length<2)return false;
   File dst=file("f"+i),tmp=new File(dst+".tmp");
   try(FileOutputStream out=new FileOutputStream(tmp)){out.write(jpg);out.write(a);}
   Vault.move(tmp,dst);next++;
   return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public int encodeStep(int start){
  int stop=Math.min(n,start+B);
  if(start!=chunk||start>=n||next<stop)return -1;
  if(segment(start).length()==0){
   File part=new File(segment(start)+".tmp");
   if(cursor==start){
    part.delete();encoder.part=part;
    if(!encoder.begin(w,h,stop-start,rate,clock))return -1;
   }
   try{
    int limit=Math.min(cursor+6,stop);
    for(;cursor<limit;cursor++){
     File f=file("f"+cursor);if(f.length()>10000000)throw new IOException();
     byte[] b=Files.readAllBytes(f.toPath());
     if(!encoder.frameBytes(cursor-start,b,b.length-(sound==1?clock.bytes(cursor):0)))throw new IOException();
    }
    if(cursor<stop)return cursor;
    if(!encoder.end())throw new IOException();
    Vault.move(part,segment(start));
   }catch(Exception e){encoder.cancel();return -1;}
  }
  cursor=chunk=stop;return stop;
 }
 @JavascriptInterface public boolean join(int start){
  if(start!=joined||chunk!=n||start>=n)return false;
  MediaExtractor ex=new MediaExtractor();
  try{
   ex.setDataSource(segment(start).getAbsolutePath());
   if(start==0){
    ContentValues cv=new ContentValues();cv.put("_display_name","Lukris-"+System.currentTimeMillis()+".mp4");cv.put("mime_type","video/mp4");cv.put("relative_path","Download/Lukris");cv.put("is_pending",1);
    uri=encoder.resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
    fd=encoder.resolver.openFileDescriptor(uri,"rw");
    output=new MediaMuxer(fd.getFileDescriptor(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    video=-1;
    bytes=ByteBuffer.allocateDirect(4194304);
   }
   int vi=-1;
   for(int t=0;t<ex.getTrackCount();t++){
    MediaFormat f=ex.getTrackFormat(t);
    // A saved 6.1 segment may also have a legacy AAC track. Reuse only AVC.
    if("video/avc".equals(f.getString("mime"))){vi=t;if(start==0)video=output.addTrack(f);ex.selectTrack(t);break;}
   }
   if(vi<0)throw new IOException();
   if(start==0){
    if(sound==1){music=new TimelineAudio(output,n,clock);music.startAudio();}
    output.start();
   }
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   int frames=0;
   while(ex.getSampleTrackIndex()==vi){
    bytes.clear();int length=ex.readSampleData(bytes,0);
    if(length<0)throw new IOException();
    int flags=ex.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC;
    if(frames==0&&flags==0)throw new IOException();
    int index=start+frames;
    info.set(0,length,clock.us(index),flags);
    output.writeSampleData(video,bytes,info);
    if(music!=null)music.frame(file("f"+index),index);
    frames++;
    if(!ex.advance())break;
   }
   if(frames!=Math.min(n-start,B))throw new IOException();
   joined+=frames;return true;
  }catch(Exception e){android.util.Log.e("Lukris","Mux",e);segment(start).delete();cancel();return false;}
  finally{ex.release();}
 }
 @JavascriptInterface public boolean end(){
  if(joined!=n||output==null)return false;
  try{
   if(music!=null){music.finish();music.close();music=null;}bytes=null;
   output.stop();output.release();output=null;fd.close();fd=null;
   ContentValues cv=new ContentValues();cv.put("is_pending",0);if(encoder.resolver.update(uri,cv,null,null)<1)throw new IOException();
   android.util.Log.i("FlowExport","MP4 saved frames="+joined+" audio="+sound);uri=null;return true;
  }catch(Exception e){android.util.Log.e("FlowExport","Finish failed",e);cancel();return false;}
 }
 @JavascriptInterface public void cancel(){
  encoder.cancel();
  if(music!=null){music.close();music=null;}bytes=null;
  try{if(output!=null)output.release();}catch(Exception e){}output=null;
  try{if(fd!=null)fd.close();}catch(Exception e){}fd=null;
  try{if(uri!=null)encoder.resolver.delete(uri,null,null);}catch(Exception e){}uri=null;
 }
}
