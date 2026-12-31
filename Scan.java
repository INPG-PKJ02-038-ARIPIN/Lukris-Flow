package studio.lukris.camera;
import android.media.*;
import android.net.Uri;
import android.content.Context;
import android.graphics.Rect;
import android.webkit.JavascriptInterface;
import java.util.concurrent.*;
import java.nio.ByteBuffer;
import java.util.*;
public final class Scan {
 // Pack RGB+1 into an exactly representable float in each scene record.
 // Ground records retain their original world coordinates.
 static void sampleColors(Image image,Rect crop,int rot,int w,int h,byte[] bytes){
  Image.Plane[] planes=image.getPlanes();
  if(planes.length<3)return;
  ByteBuffer u=planes[1].getBuffer(),v=planes[2].getBuffer();
  java.nio.FloatBuffer row=ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
  for(int j=row.limit()-5;j>=9&&row.get(j+2)<0;j-=5){
   float a=row.get(j+3)/w,b=row.get(j+4)/h;
   int x=(crop.left+(int)((rot==90?b:rot==180?1-a:rot==270?1-b:a)*crop.width()))/2;
   int y=(crop.top+(int)((rot==90?1-a:rot==180?1-b:rot==270?a:b)*crop.height()))/2;
   int i=u.position()+y*planes[1].getRowStride()+x*planes[1].getPixelStride();
   int k=v.position()+y*planes[2].getRowStride()+x*planes[2].getPixelStride();
   if(i<0||k<0||i>=u.limit()||k>=v.limit())continue;
   int cb=(u.get(i)&255)-128,cr=(v.get(k)&255)-128,luma=298*((int)row.get(j+1)-16)+128;
   int rgb=(channel(luma+409*cr)<<16)|(channel(luma-100*cb-208*cr)<<8)|channel(luma+516*cb);
   row.put(j,rgb+1);
  }
 }
 static int channel(int value){return Math.min(255,Math.max(0,value>>8));}
 Vault vault;
 static native byte[] snapshot(long ptr);
 static native boolean restore(long ptr,byte[] data);
 static native long create(int w,int h,double x,double y,boolean extended);
 static native byte[] step(long id,ByteBuffer y,int row,int pixel,int left,int top,int w,int h,int rotation,int time,boolean save);
 static native void drop(long id);
 final Context context;
 final Map<Integer,Uri> files=new ConcurrentHashMap<>();
 int seq;
 volatile Thread thread;
 final BlockingQueue<String> queue=new ArrayBlockingQueue<>(12);
 Scan(Context c){context=c;System.loadLibrary("lukris");}
 int register(Uri uri){files.put(++seq,uri);return seq;}
 @JavascriptInterface public synchronized boolean start(int file,int w,int h,double x,double y,int frames,int spacing){
  if(thread!=null||!files.containsKey(file)||w<24||h<24||w>640||h>640||frames<1||!(x>=0&&x<=1&&y>=0&&y<=1))return false;
  queue.clear();
  thread=new Thread(()->{
   String result="done";
   try{decode(files.get(file),w,h,x,y,frames,spacing);}catch(Exception ex){result="error";}
   try{if(thread==Thread.currentThread())queue.put(result);}catch(InterruptedException ignored){}
   synchronized(this){if(thread==Thread.currentThread())thread=null;}
  },"Lukris-Tracker");
  thread.start();return true;
 }
 @JavascriptInterface public String read(){String s=queue.poll();return s==null?"":s;}
 @JavascriptInterface public synchronized void cancel(){Thread t=thread;thread=null;if(t!=null)t.interrupt();queue.clear();}
 void decode(Uri uri,int w,int h,double x,double y,int frames,int spacing)throws Exception{
  long ptr=create(w,h,x,y,frames>1800);
  int stride=Math.max(1,spacing),samples=0,last=-2,retries=0;
  long first=Long.MIN_VALUE,savedUs=-1;
  try(Journal journal=new Journal(vault.path("scan"))){
   journal.replay(data->{if(thread!=Thread.currentThread())throw new InterruptedException();queue.put(android.util.Base64.encodeToString(data,2));});
   samples=journal.count;last=journal.last;first=journal.first;savedUs=journal.pts;
   if(last>=frames-1)return;
   boolean warm=samples>0;
   if(warm&&!restore(ptr,journal.state))throw new IllegalStateException();
   while(thread==Thread.currentThread()){
   MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;
  try{
   ex.setDataSource(context,uri,null);MediaFormat format=null;String mime=null;
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat f=ex.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);
    if(m!=null&&m.startsWith("video/")){format=f;mime=m;ex.selectTrack(i);break;}
   }
   if(format==null)throw new IllegalArgumentException();
   int rot=format.getInteger(MediaFormat.KEY_ROTATION,0);format.setInteger(MediaFormat.KEY_ROTATION,0);
   format.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   codec=MediaCodec.createDecoderByType(mime);codec.configure(format,null,null,0);codec.start();
   if(savedUs>=0)ex.seekTo(savedUs,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean end=false;long progress=System.nanoTime();
   while(thread==Thread.currentThread()){
    if(System.nanoTime()-progress>6000000000L)throw new IllegalStateException();
    if(!end){
     int n=codec.dequeueInputBuffer(2500);
     if(n>=0){ByteBuffer buf=codec.getInputBuffer(n);buf.clear();int size=ex.readSampleData(buf,0);
      if(size<0){end=true;codec.queueInputBuffer(n,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);}
      else{codec.queueInputBuffer(n,0,size,ex.getSampleTime(),0);ex.advance();}
     }
    }
    int k=codec.dequeueOutputBuffer(info,2500);if(k<0)continue;
    try{
     if(info.size>0){
      if(first==Long.MIN_VALUE)first=info.presentationTimeUs;
      int time=Math.min(frames-1,(int)Math.round((info.presentationTimeUs-first)*.00003));
      if(warm&&info.presentationTimeUs>savedUs)throw new IllegalStateException();
      if((warm&&info.presentationTimeUs==savedUs)||time>=last+2||(time==frames-1&&time>last)){
       try(Image image=codec.getOutputImage(k)){
        if(image==null||image.getFormat()!=35)throw new IllegalStateException();
        Rect r=image.getCropRect();Image.Plane p=image.getPlanes()[0];
        byte[] data=step(ptr,p.getBuffer(),p.getRowStride(),p.getPixelStride(),r.left,r.top,r.width(),r.height(),rot,warm?-1:time,samples%stride==0);
        if(data==null)throw new IllegalStateException();
        if(thread!=Thread.currentThread())return;
        if(warm){warm=false;progress=System.nanoTime();continue;}
        if(data.length>36)sampleColors(image,r,rot,w,h,data);
        try{journal.save(time,first,info.presentationTimeUs,data,snapshot(ptr));}catch(java.io.IOException io){queue.put("disk");return;}
        queue.put(android.util.Base64.encodeToString(data,android.util.Base64.NO_WRAP));samples++;last=time;savedUs=info.presentationTimeUs;
       }
      }
     }
    }finally{codec.releaseOutputBuffer(k,false);}
    progress=System.nanoTime();if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
   if(thread!=Thread.currentThread())return;
   if(last<frames-2||samples==0)throw new IllegalStateException();
   return;
  }catch(InterruptedException e){throw e;}
   catch(Exception e){
    if(thread!=Thread.currentThread())return;
    if(++retries>3)throw e;
    queue.put("resume:"+Math.max(0,last+1));
   }
  finally{try{if(codec!=null)codec.release();}finally{ex.release();}}
   }
  }finally{if(ptr!=0)drop(ptr);}
 }
}
