using System;
using System.IO;
using System.Threading;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Runtime.InteropServices;
using System.Globalization;
using MediaFoundation;
using MediaFoundation.Misc;
using MediaFoundation.ReadWrite;
using K=MediaFoundation.MFAttributesClsid;
using M=MediaFoundation.MFMediaType;
using F=MediaFoundation.MFExtern;
static class Native{
 internal static readonly string[] Names={"Asli","Mono","Hangat","Sejuk","Vintage","Sepia","Kontras","Pudar","Senja","Terang","Gelap","Negatif","Pastel","Noir","Laut","Hutan","Lavender","Emas","Biru","Merah","Saturasi"};
 static readonly int[,] LUT={{100,100,100,100,0},{0,100,100,100,0},{100,115,100,85,0},{100,88,100,114,0},{65,100,92,79,16},{0,123,105,80,0},{100,124,124,124,-30},{80,86,86,86,24},{135,115,92,77,4},{100,100,100,100,25},{100,78,78,78,0},{100,-100,-100,-100,255},{65,95,95,100,23},{0,140,140,140,-48},{120,74,100,115,0},{100,83,112,81,0},{85,110,91,118,0},{100,120,108,76,0},{100,72,91,126,0},{100,125,83,85,0},{165,100,100,100,0}};
 const int Video=-4,Audio=-3;
 static void Check(HResult hr){if((int)hr<0)Marshal.ThrowExceptionForHR((int)hr);}
 static void Drop(object obj){if(obj!=null&&Marshal.IsComObject(obj))Marshal.ReleaseComObject(obj);}
 public static void Start(){Check(F.MFStartup(0x20070,MFStartup.Full));}
 public static void Stop(){F.MFShutdown();}
 static IMFSourceReader Reader(string file,bool processing){
  IMFAttributes a;Check(F.MFCreateAttributes(out a,2));
  try{if(processing)Check(a.SetUINT32(K.MF_SOURCE_READER_ENABLE_ADVANCED_VIDEO_PROCESSING,1));
   IMFSourceReader r;Check(F.MFCreateSourceReaderFromURL(file,a,out r));return r;
  }finally{Drop(a);}
 }
 public static Clip Probe(string path){
  var c=new Clip{Path=path,Photo=Array.IndexOf(new[]{".jpg",".jpeg",".bmp",".png"},Path.GetExtension(path).ToLowerInvariant())>=0};
  if(c.Photo)c.Duration=3000;
  else{var r=Reader(path,false);try{using(var v=new PropVariant()){Check(r.GetPresentationAttribute(-1,K.MF_PD_DURATION,v));c.Duration=checked((int)(v.GetULong()/10000));}}finally{Drop(r);}}
  if(c.Duration<1)throw new Exception("Durasi tidak terbaca");c.End=c.Duration;return c;
 }
 static IMFMediaType Type(Guid major,Guid subtype){
  IMFMediaType t;Check(F.MFCreateMediaType(out t));Check(t.SetGUID(K.MF_MT_MAJOR_TYPE,major));Check(t.SetGUID(K.MF_MT_SUBTYPE,subtype));return t;
 }
 static void Rewind(IMFSourceReader r,long t){using(var pv=new PropVariant(t))Check(r.SetCurrentPosition(Guid.Empty,pv));}
 static byte[] Read(IMFSourceReader r,int index,out long pts){
  for(int i=0;i<128;i++){
   int stream;MF_SOURCE_READER_FLAG flags;IMFSample sample;
   Check(r.ReadSample(index,0,out stream,out flags,out pts,out sample));
   if(sample==null){if((flags&MF_SOURCE_READER_FLAG.EndOfStream)!=0)return null;continue;}
   IMFMediaBuffer b=null;
   try{Check(sample.ConvertToContiguousBuffer(out b));IntPtr ptr;int max,n;Check(b.Lock(out ptr,out max,out n));
    try{byte[] bytes=new byte[n];Marshal.Copy(ptr,bytes,0,n);return bytes;}finally{b.Unlock();}
   }finally{Drop(b);Drop(sample);}
  }throw new IOException("Frame tidak terbaca");
 }
 static byte Channel(int c,int gray,int sat,int factor,int bias){int x=((c-gray)*sat+gray*100)*factor/10000+bias;return (byte)(x<0?0:x>255?255:x);}
 static void Filter(byte[] b,int i){
  if(i==0)return;int sat=LUT[i,0],red=LUT[i,1],green=LUT[i,2],blue=LUT[i,3],bias=LUT[i,4];
  for(int k=0;k<b.Length;k+=4){
   int y=(19*b[k]+183*b[k+1]+54*b[k+2])>>8;
   b[k]=Channel(b[k],y,sat,blue,bias);b[k+1]=Channel(b[k+1],y,sat,green,bias);b[k+2]=Channel(b[k+2],y,sat,red,bias);
  }
 }
 internal sealed class FrameReader:IDisposable{
  Clip c;IMFSourceReader r;int width,height,stride,rotation;long previous=-1,next;byte[] pending,pixels;bool end;BitmapSource photo;
  public FrameReader(Clip clip){
   c=clip;
   if(c.Photo){var img=new BitmapImage();img.BeginInit();img.CacheOption=BitmapCacheOption.OnLoad;img.UriSource=new Uri(c.Path);img.DecodePixelWidth=1920;img.EndInit();img.Freeze();photo=img;return;}
   r=Reader(c.Path,true);
   try{
    r.SetStreamSelection(-2,false);Check(r.SetStreamSelection(Video,true));
    IMFMediaType t=Type(M.Video,M.RGB32);try{Check(r.SetCurrentMediaType(Video,null,t));}finally{Drop(t);}
    Check(r.GetCurrentMediaType(Video,out t));try{long dims;Check(t.GetUINT64(K.MF_MT_FRAME_SIZE,out dims));width=(int)(dims>>32);height=(int)dims;
     t.GetUINT32(K.MF_MT_VIDEO_ROTATION,out rotation);if((int)t.GetUINT32(K.MF_MT_DEFAULT_STRIDE,out stride)<0||stride==0)stride=width*4;
    }finally{Drop(t);}
   }catch{Dispose();throw;}
  }
  BitmapSource Source(long t){
   if(photo!=null)return photo;
   if(t<previous||t-previous>9000000){Rewind(r,t);end=false;pending=pixels=null;}previous=t;
   for(;;){
    if(pending==null&&!end){pending=Read(r,Video,out next);if(pending==null)end=true;}
    if(end||pixels!=null&&next>t)break;pixels=pending;pending=null;
   }
   if(pixels==null)throw new IOException("Klip tidak memiliki frame");
   int pitch=Math.Abs(stride);if(pixels.Length<pitch*height)throw new IOException("Ukuran frame tidak sesuai");
   if(stride<0){byte[] flipped=new byte[pixels.Length];for(int y=0;y<height;y++)Buffer.BlockCopy(pixels,(height-1-y)*pitch,flipped,y*pitch,pitch);return Rotate(flipped,pitch);}
   return Rotate(pixels,pitch);
  }
  BitmapSource Rotate(byte[] a,int pitch){
   var b=BitmapSource.Create(width,height,96,96,PixelFormats.Bgr32,null,a,pitch);
   if(rotation!=0)return new TransformedBitmap(b,new RotateTransform(rotation));return b;
  }
  public BitmapSource Image(int t,int w,int h){
   BitmapSource src=Source((long)Math.Min(c.End-1,c.Start+t)*10000);double scale=Math.Min(w/(double)src.PixelWidth,h/(double)src.PixelHeight);
   var resized=new TransformedBitmap(src,new ScaleTransform(scale,scale));var b=new FormatConvertedBitmap(resized,PixelFormats.Bgr32,null,0);
   int x=b.PixelWidth,y=b.PixelHeight;byte[] raw=new byte[x*y*4];b.CopyPixels(raw,x*4,0);Filter(raw,c.Fx);
   var visual=new DrawingVisual();
   using(var g=visual.RenderOpen()){
    var area=new Rect(0,0,w,h);g.DrawRectangle(Brushes.Black,null,area);g.DrawImage(BitmapSource.Create(x,y,96,96,PixelFormats.Bgr32,null,raw,x*4),new Rect((w-x)/2,(h-y)/2,x,y));
    if(c.Text!=""){var key=c.At(t);var f=new FormattedText(c.Text,CultureInfo.InvariantCulture,FlowDirection.LeftToRight,new Typeface("Segoe UI Bold"),w*key.Size,Brushes.White,1.0);g.DrawText(f,new Point(w*key.X-f.Width/2,h*key.Y-f.Baseline));}
    if(c.Fade){g.PushOpacity(Math.Max(0,Math.Min(1,1-Math.Min(t,c.Length-t)/350d)));g.DrawRectangle(Brushes.Black,null,area);g.Pop();}
   }
   var result=new RenderTargetBitmap(w,h,96,96,PixelFormats.Pbgra32);result.Render(visual);result.Freeze();return result;
  }
  public void Dispose(){Drop(r);r=null;}
 }
 static IMFMediaType AudioType(bool compressed){
  var a=Type(M.Audio,compressed?M.AAC:M.PCM);Check(a.SetUINT32(K.MF_MT_AUDIO_NUM_CHANNELS,2));Check(a.SetUINT32(K.MF_MT_AUDIO_SAMPLES_PER_SECOND,48000));Check(a.SetUINT32(K.MF_MT_AUDIO_BITS_PER_SAMPLE,16));Check(a.SetUINT32(K.MF_MT_AUDIO_AVG_BYTES_PER_SECOND,compressed?16000:192000));if(!compressed)Check(a.SetUINT32(K.MF_MT_AUDIO_BLOCK_ALIGNMENT,4));return a;
 }
 sealed class Sound:IDisposable{
  IMFSourceReader reader;byte[] pending;long begin;bool done;
  public Sound(Clip c){
   if(c.Photo||c.Mute)return;
   reader=Reader(c.Path,true);IMFMediaType a;
   if((int)reader.GetNativeMediaType(Audio,0,out a)<0){Dispose();return;}Drop(a);
   reader.SetStreamSelection(-2,false);Check(reader.SetStreamSelection(Audio,true));a=AudioType(false);
   try{Check(reader.SetCurrentMediaType(Audio,null,a));if(c.Start>0)Rewind(reader,c.Start*10000L);}finally{Drop(a);}
  }
  public byte[] Get(long offset,int count){
   byte[] block=new byte[count*4];if(reader==null)return block;
   while(!done){
    if(pending==null){long t;pending=Read(reader,Audio,out t);if(pending==null){done=true;break;}begin=t*48/10000;}
    long end=begin+pending.Length/4,from=Math.Max(begin,offset),to=Math.Min(end,offset+count);
    if(to>from)Buffer.BlockCopy(pending,(int)(from-begin)*4,block,(int)(from-offset)*4,(int)(to-from)*4);
    if(end>=offset+count)break;pending=null;
   }return block;
  }
  public void Dispose(){Drop(reader);reader=null;}
 }
 static void Send(IMFSinkWriter sink,int index,byte[] data,long time,long duration){
  IMFMediaBuffer buf=null;IMFSample sample=null;
  try{Check(F.MFCreateMemoryBuffer(data.Length,out buf));IntPtr ptr;int max,len;Check(buf.Lock(out ptr,out max,out len));
   try{Marshal.Copy(data,0,ptr,data.Length);}finally{buf.Unlock();}
   Check(buf.SetCurrentLength(data.Length));Check(F.MFCreateSample(out sample));Check(sample.AddBuffer(buf));Check(sample.SetSampleTime(time));Check(sample.SetSampleDuration(duration));Check(sink.WriteSample(index,sample));
  }finally{Drop(sample);Drop(buf);}
 }
 static IMFMediaType VideoType(Session q,int w,int h,bool encoded){
  var t=Type(M.Video,encoded?M.H264:M.RGB32);
  Check(t.SetUINT64(K.MF_MT_FRAME_SIZE,((long)w<<32)+h));Check(t.SetUINT64(K.MF_MT_FRAME_RATE,((long)q.Fps<<32)+1));Check(t.SetUINT64(K.MF_MT_PIXEL_ASPECT_RATIO,4294967297L));Check(t.SetUINT32(K.MF_MT_INTERLACE_MODE,2));
  if(encoded)Check(t.SetUINT32(K.MF_MT_AVG_BITRATE,q.Bitrate*1000000));else Check(t.SetUINT32(K.MF_MT_DEFAULT_STRIDE,w*4));
  return t;
 }
 static int Stream(IMFSinkWriter sink,IMFMediaType output,IMFMediaType input){
  int id;try{Check(sink.AddStream(output,out id));Check(sink.SetInputMediaType(id,input,null));return id;}finally{Drop(output);Drop(input);}
 }
 public static void Encode(Session q,string file,Action<int> progress,CancellationToken token){
  int s=q.ShortSide,l=(s*16/9+1)&~1,w=q.Portrait?s:l,h=q.Portrait?l:s;
  string tmp=file+"."+Guid.NewGuid().ToString("N")+".mp4";IMFSinkWriter writer=null;
  try{
   Check(F.MFCreateSinkWriterFromURL(tmp,null,null,out writer));
   int v=Stream(writer,VideoType(q,w,h,true),VideoType(q,w,h,false));
   int a=Stream(writer,AudioType(true),AudioType(false));Check(writer.BeginWriting());
   long i=0,start=0;int total=q.Tracks[q.Selected].Total;
   foreach(var c in q.Tracks[q.Selected].Clips){
    using(var r=new FrameReader(c))using(var sound=new Sound(c)){
     while(i*1000<(start+c.Length)*q.Fps){
      token.ThrowIfCancellationRequested();long pts=i*10000000/q.Fps,d=(i+1)*10000000/q.Fps-pts;
      var img=r.Image((int)(i*1000/q.Fps-start),w,h);
      byte[] bytes=new byte[w*h*4];img.CopyPixels(bytes,w*4,0);Send(writer,v,bytes,pts,d);
      long sample=i*48000/q.Fps;int count=(int)((i+1)*48000/q.Fps-sample);
      Send(writer,a,sound.Get(sample+(c.Start-start)*48,count),pts,d);
      if(i%10==0)progress((int)(i*100000/q.Fps/total));i++;
     }
    }start+=c.Length;
   }
   Check(writer.Finalize_());Drop(writer);writer=null;token.ThrowIfCancellationRequested();
   if(File.Exists(file))File.Replace(tmp,file,null);else File.Move(tmp,file);
  }finally{Drop(writer);if(File.Exists(tmp))File.Delete(tmp);}
 }
}
