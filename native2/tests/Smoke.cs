using System;
using System.IO;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Threading;
class Smoke{
 [STAThread] static int Main(){Entry.InstallResolver();return Test();}
 [System.Runtime.CompilerServices.MethodImpl(System.Runtime.CompilerServices.MethodImplOptions.NoInlining)] static int Test(){
  try{
   Console.WriteLine("Creating WPF application");var app=new Application();
   var w=new Studio();Console.WriteLine("Window initialized"); w.Show();w.UpdateLayout();
   Console.WriteLine("WPF launched");
   var cwd=Path.GetTempPath();string png=Path.Combine(cwd,"testflow.png"),mp4=Path.Combine(cwd,"testflow.mp4");
   var vis=new DrawingVisual();using(var ctx=vis.RenderOpen()){
    ctx.DrawRectangle(Brushes.OrangeRed,null,new Rect(0,0,640,240));
    ctx.DrawRectangle(Brushes.DarkBlue,null,new Rect(0,240,640,240));
   }
   var img=new RenderTargetBitmap(640,480,96,96,PixelFormats.Pbgra32);img.Render(vis);
   var enc=new PngBitmapEncoder();enc.Frames.Add(BitmapFrame.Create(img));using(var fs=File.Create(png))enc.Save(fs);
   Session q=new Session{ShortSide=480};Sequence seq=new Sequence();q.Tracks.Add(seq);
   var c=Native.Probe(png); c.Upsert(new Pose{Time=0,X=0,Y=.8,Size=.06}); c.Upsert(new Pose{Time=500,X=1,Y=.8,Size=.06}); if(Math.Abs(c.At(250).X-.5)>.001)throw new Exception("keyframe");c.End=500;c.Text="Lukris";seq.Clips.Add(c);var b=c.Copy();b.Fx=1;seq.Clips.Add(b);
   Console.WriteLine("Rendering test composition");Native.Encode(q,mp4,i=>Console.WriteLine(i),CancellationToken.None);
   var video=Native.Probe(mp4);Console.WriteLine("Duration: "+video.Duration);if(Math.Abs(video.Duration-1000)>150)throw new Exception("duration");
   using(var reader=new Native.FrameReader(video)){
    var first=reader.Image(150,640,360);var gray=reader.Image(770,640,360);
    byte[] a=new byte[640*360*4],g=new byte[a.Length];first.CopyPixels(a,640*4,0);gray.CopyPixels(g,640*4,0);
    int k=(80*640+320)*4;Console.WriteLine("Red/blue: "+a[k+2]+"/"+a[k]+" mono: "+g[k+2]+"/"+g[k]);
    if(a[k+2]-a[k]<80||Math.Abs(g[k+2]-g[k])>18)throw new Exception("color or orientation");
   }
   seq.Clips.Clear();seq.Clips.Add(video);video.Start=100;video.End=700;
   Native.Encode(q,Path.Combine(cwd,"cut.mp4"),i=>Console.WriteLine(i),CancellationToken.None);
   w.Close();Console.WriteLine("Native render OK");return 0;
  }catch(Exception e){Console.Error.WriteLine(e);return 1;}
 }
}
