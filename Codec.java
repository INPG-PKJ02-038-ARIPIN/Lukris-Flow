package studio.lukris.camera;
import android.media.*;
import android.opengl.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.content.*;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.view.Surface;
import android.webkit.JavascriptInterface;
import java.nio.*;
import java.util.concurrent.*;
import static android.opengl.GLES20.*;
import static android.opengl.EGL14.*;

public final class Codec {
 java.io.File part;
 final Scan scan;final ContentResolver resolver;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 MediaCodec codec;MediaMuxer mux;MediaExtractor audio;
 Uri uri;ParcelFileDescriptor fd;Surface input;
 EGLDisplay display;EGLSurface surface;EGLContext context;
 int width,height,n,submitted,written,videoTrack;
 long from;boolean started;
 final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
 final FloatBuffer vertices=ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
 final BitmapFactory.Options opts=new BitmapFactory.Options();
 Codec(Scan s){scan=s;resolver=s.context.getContentResolver();vertices.put(new float[]{-1,-1,1,-1,-1,1,1,1}).position(0);opts.inMutable=true;}
 interface Task{void run() throws Exception;}
 void check(boolean ok){if(!ok)throw new IllegalStateException();}
 boolean call(Task t){
  try{return worker.submit(()->{try{t.run();return true;}catch(Throwable e){android.util.Log.e("Lukris","Export",e);release(false);return false;}}).get(30,TimeUnit.SECONDS);}
  catch(Exception e){cancel();return false;}
 }
 FrameClock clock;
 static MediaFormat format(int w,int h,int rate,int fps){
  MediaFormat f=MediaFormat.createVideoFormat("video/avc",w,h);
  f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
  f.setInteger(MediaFormat.KEY_BIT_RATE,rate);f.setInteger(MediaFormat.KEY_FRAME_RATE,fps);
  f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);f.setInteger(MediaFormat.KEY_MAX_B_FRAMES,0);
  return f;
 }
 static String encoderFor(MediaFormat f){
  return new MediaCodecList(MediaCodecList.REGULAR_CODECS).findEncoderForFormat(f);
 }
 boolean begin(int w,int h,int frames,int rate,FrameClock timing){
  return call(()->{
   release(false);check(w>=2&&h>=2&&w<=1920&&h<=1920&&frames>0);
   width=w;height=h;n=frames;submitted=written=0;videoTrack=-1;
   mux=new MediaMuxer(part.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

   clock=timing;opts.inBitmap=null;
   MediaFormat f=format(w,h,rate,clock.fps);
   String name=encoderFor(f);check(name!=null);
   codec=MediaCodec.createByCodecName(name);codec.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
   input=codec.createInputSurface();codec.start();setupGL();
  });
 }
 int shader(int type,String src){
  int s=glCreateShader(type);glShaderSource(s,src);glCompileShader(s);int[] ok=new int[1];glGetShaderiv(s,GL_COMPILE_STATUS,ok,0);check(ok[0]!=0);return s;
 }
 @JavascriptInterface public boolean hasSound(int id){
  MediaExtractor ex=new MediaExtractor();
  try{ex.setDataSource(scan.context,scan.files.get(id),null);for(int i=0;i<ex.getTrackCount();i++)if(ex.getTrackFormat(i).getString("mime").startsWith("audio/"))return true;return false;}
  catch(Exception e){return true;}finally{ex.release();}
 }
 void setupGL(){
  display=eglGetDisplay(EGL_DEFAULT_DISPLAY);int[] num=new int[2];check(eglInitialize(display,num,0,num,1));
  EGLConfig[] config=new EGLConfig[1];
  int[] a={EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_SURFACE_TYPE,EGL_WINDOW_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,0x3142,1,EGL_NONE};
  check(eglChooseConfig(display,a,0,config,0,1,num,0)&&num[0]>0);
  context=eglCreateContext(display,config[0],EGL_NO_CONTEXT,new int[]{EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE},0);
  surface=eglCreateWindowSurface(display,config[0],input,new int[]{EGL_NONE},0);
  check(eglMakeCurrent(display,surface,surface,context));
  int p=glCreateProgram();
  glAttachShader(p,shader(GL_VERTEX_SHADER,"attribute vec2 a;varying vec2 uv;void main(){gl_Position=vec4(a,0.,1.);uv=vec2(0.5+a.x*0.5,0.5-a.y*0.5);}"));
  glAttachShader(p,shader(GL_FRAGMENT_SHADER,"precision mediump float;varying vec2 uv;uniform sampler2D s;void main(){gl_FragColor=texture2D(s,uv);}"));
  glLinkProgram(p);glGetProgramiv(p,GL_LINK_STATUS,num,0);check(num[0]!=0);glUseProgram(p);
  int loc=glGetAttribLocation(p,"a");glEnableVertexAttribArray(loc);glVertexAttribPointer(loc,2,GL_FLOAT,false,0,vertices);
  glGenTextures(1,num,0);glBindTexture(GL_TEXTURE_2D,num[0]);
  glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
  glViewport(0,0,width,height);
 }
 boolean frameBytes(int index,byte[] raw,int length){
  return call(()->{
   check(index==submitted&&index<n&&length>0&&length<=raw.length);

   Bitmap b=BitmapFactory.decodeByteArray(raw,0,length,opts);
   check(b!=null&&b.getWidth()==width&&b.getHeight()==height);opts.inBitmap=b;
   drain(false);
   if(index==0)GLUtils.texImage2D(GL_TEXTURE_2D,0,b,0);else GLUtils.texSubImage2D(GL_TEXTURE_2D,0,0,0,b);
   glDrawArrays(GL_TRIANGLE_STRIP,0,4);check(glGetError()==GL_NO_ERROR);
   check(EGLExt.eglPresentationTimeANDROID(display,surface,index*1000000000L/clock.fps));
   check(eglSwapBuffers(display,surface));submitted++;drain(false);
  });
 }
 void drain(boolean end){
  long start=System.nanoTime();
  for(;;){
   int k=codec.dequeueOutputBuffer(info,end?10000:0);
   if(k==MediaCodec.INFO_TRY_AGAIN_LATER){if(!end)return;check(System.nanoTime()-start<10000000000L);continue;}
   if(k==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){videoTrack=mux.addTrack(codec.getOutputFormat());mux.start();started=true;continue;}
   if(k<0)continue;
   boolean eos=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
   try{
    if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
     check(started);ByteBuffer buf=codec.getOutputBuffer(k);buf.position(info.offset);buf.limit(info.offset+info.size);
     info.presentationTimeUs=clock.us(written);
     mux.writeSampleData(videoTrack,buf,info);written++;
    }
   }finally{codec.releaseOutputBuffer(k,false);}
   if(eos)return;
  }
 }
 @JavascriptInterface public boolean end(){
  return call(()->{
   check(submitted==n);codec.signalEndOfInputStream();drain(true);check(written==n);
   mux.stop();started=false;mux.release();mux=null;release(true);
  });
 }
 @JavascriptInterface public void cancel(){if(!worker.isShutdown())worker.execute(()->release(false));}
 void destroy(){cancel();worker.shutdown();}
 void release(boolean keep){
  if(display!=null){
   eglMakeCurrent(display,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT);
   if(surface!=null)eglDestroySurface(display,surface);
   if(context!=null)eglDestroyContext(display,context);
   eglReleaseThread();eglTerminate(display);display=null;surface=null;context=null;
  }
  try{if(opts.inBitmap!=null)opts.inBitmap.recycle();}catch(Exception e){}opts.inBitmap=null;
  try{if(codec!=null)codec.release();}catch(Exception e){}codec=null;
  if(input!=null)input.release();input=null;
  try{if(audio!=null)audio.release();}catch(Exception e){}audio=null;
  try{if(mux!=null)mux.release();}catch(Exception e){}mux=null;started=false;
  try{if(fd!=null)fd.close();}catch(Exception e){}fd=null;
  try{if(!keep&&uri!=null)resolver.delete(uri,null,null);}catch(Exception e){}uri=null;
 }
}
