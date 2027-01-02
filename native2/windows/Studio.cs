using System;
using System.IO;
using System.Collections.Generic;
using System.Linq;
using System.Reflection;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Controls;
using System.Windows.Threading;
using System.Windows.Input;
using System.Xml.Serialization;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Win32;

public class Pose {
 public int Time;
 public double X,Y,Size;
}
public class Clip {
 public List<Pose> Keys=new List<Pose>();
 public Pose At(int local){
  int t=Start+local;
  var a=Keys.LastOrDefault(k=>k.Time<=t);var b=Keys.FirstOrDefault(k=>k.Time>=t);
  if(a==null&&b==null)return new Pose{Time=t,X=X,Y=Y,Size=Size};
  if(a==null||b==null||a.Time==b.Time){var k=a??b;return new Pose{Time=t,X=k.X,Y=k.Y,Size=k.Size};}
  double f=(double)(t-a.Time)/(b.Time-a.Time);
  return new Pose{Time=t,X=a.X+(b.X-a.X)*f,Y=a.Y+(b.Y-a.Y)*f,Size=a.Size+(b.Size-a.Size)*f};
 }
 public void Upsert(Pose k){Keys.RemoveAll(v=>v.Time==k.Time);Keys.Add(k);Keys.Sort((a,b)=>a.Time.CompareTo(b.Time));}

 public string Path="",Text="";public int Start,End,Duration,Fx;public bool Mute,Fade,Photo;public double X=.5,Y=.75,Size=.075;
 public int Length{get{return End-Start;}}
 public Clip Copy(){var c=(Clip)MemberwiseClone();c.Keys=Keys.Select(k=>new Pose{Time=k.Time,X=k.X,Y=k.Y,Size=k.Size}).ToList();return c;}
}
public class Sequence{
 public string Name="Timeline 1";
 public List<Clip> Clips=new List<Clip>();
 public int Time;
 public int Total{get{return Clips.Sum(c=>c.Length);}}
 public int Offset(int n){return Clips.Take(n).Sum(c=>c.Length);}
 public int Index{get{int t=Time;for(int i=0;i<Clips.Count;i++)if((t-=Clips[i].Length)<0)return i;return Clips.Count-1;}}
 public Clip Current{get{return Index<0?null:Clips[Index];}}
}
public class Session{
 public List<Sequence> Tracks=new List<Sequence>();
 public int Selected,Fps=30,ShortSide=720,Bitrate=6;public bool Portrait;
}
class Entry{
 [System.Runtime.CompilerServices.MethodImpl(System.Runtime.CompilerServices.MethodImplOptions.NoInlining)] static void Boot(){new Application().Run(new Studio());}
 [STAThread] public static void Main(){InstallResolver();Boot();}
 public static void InstallResolver(){
  AppDomain.CurrentDomain.AssemblyResolve+=(sender,e)=>{
   if(new AssemblyName(e.Name).Name!="MediaFoundation")return null;
   using(var s=Assembly.GetExecutingAssembly().GetManifestResourceStream("MediaFoundation.dll")){
    byte[] data=new byte[s.Length];using(var reader=new BinaryReader(s))return Assembly.Load(reader.ReadBytes(data.Length));
   }
  };
 }
}
class Studio:Window{
 Session data=new Session();Sequence seq{get{return data.Tracks[data.Selected];}}
 string path;Stack<string> undo=new Stack<string>(),redo=new Stack<string>();
 StackPanel media,props,tabs;Canvas lanes;ScrollViewer scroll;Image picture=new Image();TextBlock stamp,status;Button play;
 MediaPlayer audio=new MediaPlayer();Clip playingClip;bool running,scrub;double zoom=72;long started;int origin;
 DispatcherTimer timer=new DispatcherTimer();CancellationTokenSource cancel;
 Native.FrameReader decoder;Clip loaded;int last=-1;bool dirty;
 static Brush B(string hex){return (Brush)new BrushConverter().ConvertFromString("#"+hex);}
 Brush lime=B("A6FF09"),panel=B("101620"),ink=B("EAF0F9"),muted=B("96A4BB");
 T put<T>(Panel p,T v)where T:UIElement{p.Children.Add(v);return v;}
 StackPanel row(Panel p){return put(p,new StackPanel{Orientation=Orientation.Horizontal});}
 TextBlock label(Panel p,string text,int size=13){return put(p,new TextBlock{Text=text,FontSize=size,Foreground=ink,Margin=new Thickness(7),VerticalAlignment=VerticalAlignment.Center,TextWrapping=TextWrapping.Wrap});}
 Button btn(Panel p,string text,Action fn,bool green=false){
  var b=put(p,new Button{Content=text,Foreground=green?Brushes.Black:ink,Background=green?lime:B("1A2330"),BorderThickness=new Thickness(0),Padding=new Thickness(10,7,10,7),Margin=new Thickness(3),MinHeight=30});
  b.Click+=(s,e)=>Guard(fn);return b;
 }
 void Guard(Action f){try{f();}catch(Exception e){if(Environment.GetEnvironmentVariable("FLOW_SMOKE")=="1")throw;MessageBox.Show(e.Message,"Lukris Flow");}}
 public Studio(){
  Title="Lukris Flow Native 2  /  Preview";Width=1320;Height=820;MinWidth=990;MinHeight=660;Background=B("080C10");Foreground=ink;FontFamily=new FontFamily("Segoe UI");FontSize=13;
  data.Tracks.Add(new Sequence());var root=new DockPanel();Content=root;
  var top=row(root);DockPanel.SetDock(top,Dock.Top);top.Background=panel;
  label(top,"◈   Lukris Flow",17).Foreground=lime;
  btn(top,"Baru",()=>{if(Leave()){data=new Session();data.Tracks.Add(new Sequence());path=null;Reset();}});
  btn(top,"Buka",Open);btn(top,"Simpan",()=>Save(false));btn(top,"Simpan sebagai",()=>Save(true));btn(top,"↶",()=>History(undo,redo));btn(top,"↷",()=>History(redo,undo));
  btn(top,"9:16 / 16:9",()=>Edit(()=>data.Portrait=!data.Portrait));btn(top,"Ekspor MP4",Export,true);
  status=label(root,"Impor video atau gambar untuk memulai.");DockPanel.SetDock(status,Dock.Bottom);status.Foreground=muted;
  var down=put(root,new DockPanel{Height=245,Background=panel});DockPanel.SetDock(down,Dock.Bottom);
  var actions=row(down);DockPanel.SetDock(actions,Dock.Top);
  btn(actions,"＋ Timeline",()=>Edit(()=>{data.Tracks.Add(new Sequence{Name="Timeline "+(data.Tracks.Count+1)});data.Selected=data.Tracks.Count-1;}));
  btn(actions,"Belah",Split);btn(actions,"Duplikat",()=>With(c=>seq.Clips.Insert(seq.Index+1,c.Copy())));btn(actions,"Hapus",()=>With(c=>seq.Clips.Remove(c)));
  btn(actions,"←",()=>Move(-1));btn(actions,"→",()=>Move(1));
  btn(actions,"−",()=>Zoom(.7));btn(actions,"＋",()=>Zoom(1.4));
  var ts=put(down,new ScrollViewer{Height=51,HorizontalScrollBarVisibility=ScrollBarVisibility.Auto,VerticalScrollBarVisibility=ScrollBarVisibility.Disabled});DockPanel.SetDock(ts,Dock.Top);
  tabs=new StackPanel{Orientation=Orientation.Horizontal};ts.Content=tabs;
  scroll=put(down,new ScrollViewer{HorizontalScrollBarVisibility=ScrollBarVisibility.Auto,VerticalScrollBarVisibility=ScrollBarVisibility.Auto});
  lanes=new Canvas{Background=B("0B1018"),Height=142};scroll.Content=lanes;
  lanes.MouseLeftButtonDown+=(s,e)=>{Pause();scrub=true;lanes.CaptureMouse();Seek((int)(e.GetPosition(lanes).X*1000/zoom));};
  lanes.MouseMove+=(s,e)=>{if(scrub)Seek((int)(e.GetPosition(lanes).X*1000/zoom));};lanes.MouseLeftButtonUp+=(s,e)=>{scrub=false;lanes.ReleaseMouseCapture();Refresh();};
  scroll.PreviewMouseWheel+=(s,e)=>{if(Keyboard.Modifiers==ModifierKeys.Control){Zoom(e.Delta>0?1.25:.8);e.Handled=true;}};
  var left=put(root,new DockPanel{Width=230,Background=panel,Margin=new Thickness(3)});DockPanel.SetDock(left,Dock.Left);
  var import=btn(left,"＋  Impor media",Import,true);DockPanel.SetDock(import,Dock.Top);
  var list=put(left,new ScrollViewer{VerticalScrollBarVisibility=ScrollBarVisibility.Auto});media=new StackPanel();list.Content=media;
  var right=put(root,new ScrollViewer{Width=246,Background=panel,Margin=new Thickness(3),VerticalScrollBarVisibility=ScrollBarVisibility.Auto});DockPanel.SetDock(right,Dock.Right);props=new StackPanel();right.Content=props;
  var center=put(root,new DockPanel());var controls=row(center);DockPanel.SetDock(controls,Dock.Bottom);controls.HorizontalAlignment=HorizontalAlignment.Center;
  btn(controls,"|◀",()=>Step(-1));play=btn(controls,"▶",Toggle,true);btn(controls,"▶|",()=>Step(1));stamp=label(controls,"00:00:00:00");stamp.Foreground=lime;
  put(center,picture);picture.Stretch=Stretch.Uniform;
  picture.MouseLeftButtonDown+=(s,e)=>{if(seq.Current==null)return;Pause();Mark();picture.CaptureMouse();};
  picture.MouseMove+=(s,e)=>{if(!picture.IsMouseCaptured||seq.Current==null)return;var pt=e.GetPosition(picture);seq.Current.X=Math.Max(0,Math.Min(1,pt.X/picture.ActualWidth));seq.Current.Y=Math.Max(0,Math.Min(1,pt.Y/picture.ActualHeight));var clip=seq.Current;
   if(clip.Keys.Count>0){var k=clip.At(Local());k.X=clip.X;k.Y=clip.Y;clip.Upsert(k);}
   last=-1;Render();};
  picture.MouseLeftButtonUp+=(s,e)=>{picture.ReleaseMouseCapture();Timeline();};
  timer.Interval=TimeSpan.FromMilliseconds(15);timer.Tick+=(s,e)=>{if(!running)return;int t=origin+(int)(DateTime.UtcNow.Ticks/10000-started);if(t>=seq.Total){Pause();Seek(seq.Total);}else Seek(t);};timer.Start();
  PreviewKeyDown+=(s,e)=>{if(Keyboard.FocusedElement is TextBox)return;if(e.Key==Key.Space){Toggle();e.Handled=true;}if(e.Key==Key.Left)Step(-1);if(e.Key==Key.Right)Step(1);};
  Closing+=(s,e)=>{if(cancel!=null){cancel.Cancel();e.Cancel=true;return;}if(!Leave()){e.Cancel=true;return;}DisposeReader();audio.Close();Native.Stop();};
  Loaded+=(s,e)=>Guard(()=>{Native.Start();Refresh();});
 }
 string XML(){using(var w=new StringWriter()){new XmlSerializer(typeof(Session)).Serialize(w,data);return w.ToString();}}
 Session Parse(string xml){using(var r=new StringReader(xml)){var q=(Session)new XmlSerializer(typeof(Session)).Deserialize(r);
  if(q.Selected<0||q.Selected>=q.Tracks.Count||!new[]{24,25,30,48,50,60,90,120}.Contains(q.Fps)||!new[]{480,720,1080}.Contains(q.ShortSide)||q.Bitrate<1||q.Bitrate>80)throw new InvalidDataException();
  foreach(var c in q.Tracks.SelectMany(t=>t.Clips))if(c.Start<0||c.End>c.Duration||c.Length<1||c.Fx<0||c.Fx>=Native.Names.Length||!System.IO.Path.IsPathRooted(c.Path)||c.Path.StartsWith(@"\\"))throw new InvalidDataException();return q;}}
 bool Leave(){Pause();if(!dirty)return true;var a=MessageBox.Show("Simpan perubahan proyek?","Lukris Flow",MessageBoxButton.YesNoCancel);return a==MessageBoxResult.No||a==MessageBoxResult.Yes&&Save(false);}
 bool Save(bool other){
  string dest=path;if(other||dest==null){var d=new SaveFileDialog{Filter="Lukris Native|*.flow2"};if(d.ShowDialog()!=true)return false;dest=d.FileName;}
  try{File.WriteAllText(dest+".tmp",XML(),System.Text.Encoding.Unicode);if(File.Exists(dest))File.Replace(dest+".tmp",dest,null);else File.Move(dest+".tmp",dest);path=dest;dirty=false;status.Text="Tersimpan · "+path;return true;}catch(Exception e){MessageBox.Show(e.Message);return false;}
 }
 void Open(){if(!Leave())return;var d=new OpenFileDialog{Filter="Lukris Native|*.flow2"};if(d.ShowDialog()!=true)return;data=Parse(File.ReadAllText(d.FileName));path=d.FileName;Reset();}
 void Reset(){undo.Clear();redo.Clear();dirty=false;Refresh();}
 void Mark(){undo.Push(XML());redo.Clear();dirty=true;}
 void History(Stack<string>a,Stack<string>b){if(a.Count==0)return;Pause();b.Push(XML());data=Parse(a.Pop());dirty=true;Refresh();}
 void Edit(Action f){Pause();Mark();f();Refresh();}
 void With(Action<Clip> f){if(seq.Current!=null)Edit(()=>f(seq.Current));}
 void Import(){
  var dlg=new OpenFileDialog{Filter="Video dan gambar|*.mp4;*.mov;*.wmv;*.m4v;*.jpg;*.jpeg;*.png;*.bmp",Multiselect=true};if(dlg.ShowDialog()!=true)return;
  var list=dlg.FileNames.Select(Native.Probe).ToList();Edit(()=>{seq.Time=seq.Total;seq.Clips.AddRange(list);});
 }
 void Split(){if(seq.Current==null)return;int off=seq.Time-seq.Offset(seq.Index);if(off<100||off>seq.Current.Length-100)return;
  int index=seq.Index;With(c=>{var right=c.Copy();right.Start=c.End=c.Start+off;seq.Clips.Insert(index+1,right);});}
 void Move(int dir){int a=seq.Index,b=a+dir;if(a<0||b<0||b>=seq.Clips.Count)return;With(c=>{seq.Clips.RemoveAt(a);seq.Clips.Insert(b,c);seq.Time=seq.Offset(b);});}
 void Zoom(double k){zoom=Math.Max(3,Math.Min(4000,zoom*k));Timeline();scroll.ScrollToHorizontalOffset(Math.Max(0,seq.Time*zoom/1000-scroll.ViewportWidth*.4));}
 void Pause(){running=false;play.Content="▶";audio.Pause();playingClip=null;}
 void Toggle(){if(running){Pause();return;}if(seq.Total==0)return;if(seq.Time>=seq.Total)seq.Time=0;origin=seq.Time;started=DateTime.UtcNow.Ticks/10000;play.Content="Ⅱ";running=true;}
 void Step(int n){Pause();Seek((int)Math.Ceiling((Math.Round(seq.Time*data.Fps/1000d)+n)*1000d/data.Fps));}
 void Seek(int t){int prev=seq.Index;seq.Time=Math.Max(0,Math.Min(seq.Total,t));if(prev!=seq.Index&&!scrub)Inspector();Render();Position();}
 void DisposeReader(){if(decoder!=null)decoder.Dispose();decoder=null;loaded=null;last=-1;}
 void Render(){
  var c=seq.Current;if(c==null){DisposeReader();picture.Source=null;return;}
  try{
   if(loaded!=c){DisposeReader();decoder=new Native.FrameReader(c);loaded=c;}
   int t=seq.Time-seq.Offset(seq.Index);
   if(running&&playingClip!=c){audio.Close();playingClip=c;if(!c.Mute&&!c.Photo){audio.Open(new Uri(c.Path));audio.Position=TimeSpan.FromMilliseconds(c.Start+t);audio.Play();}}
   int f=(int)(t*data.Fps/1000L);if(f==last)return;last=f;
   picture.Source=decoder.Image(t,data.Portrait?360:640,data.Portrait?640:360);
  }catch(Exception e){Pause();picture.Source=null;status.Text="Media · "+e.Message;}
 }
 void Refresh(){last=-1;seq.Time=Math.Min(seq.Time,seq.Total);tabs.Children.Clear();media.Children.Clear();
  for(int i=0;i<data.Tracks.Count;i++){int n=i;btn(tabs,data.Tracks[n].Name,()=>{Pause();data.Selected=n;Refresh();},n==data.Selected);}
  label(media,"MEDIA   /   "+seq.Clips.Count).Foreground=lime;
  for(int i=0;i<seq.Clips.Count;i++){int n=i;var c=seq.Clips[i];btn(media,System.IO.Path.GetFileName(c.Path),()=>{Pause();Seek(seq.Offset(n));Refresh();},i==seq.Index);}
  Inspector();Timeline();Render();
 }
 int Local(){return seq.Time-seq.Offset(seq.Index);}
 void ResizeText(double by){
  With(c=>{var k=c.At(Local());c.Size=k.Size=Math.Max(.02,Math.Min(.35,k.Size+by));if(c.Keys.Count>0)c.Upsert(k);});
 }
 void Inspector(){props.Children.Clear();label(props,"Properti klip",17).Foreground=lime;var c=seq.Current;
  if(c==null){label(props,"Pilih klip untuk mengatur teks dan efek.");return;}
  label(props,System.IO.Path.GetFileName(c.Path));label(props,"Teks · geser di player");
  var text=put(props,new TextBox{Text=c.Text,Padding=new Thickness(7),Margin=new Thickness(5)});btn(props,"Terapkan teks",()=>With(q=>q.Text=text.Text));
  btn(props,"◇   Tambah / hapus keyframe",()=>With(q=>{
   var k=q.At(Local());if(q.Keys.RemoveAll(v=>v.Time==k.Time)==0)q.Upsert(k);
   else{q.X=k.X;q.Y=k.Y;q.Size=k.Size;}
  }));
  var row1=row(props);btn(row1,"A−",()=>ResizeText(-.01));btn(row1,"A+",()=>ResizeText(.01));
  btn(row1,c.Mute?"Bersuara":"Bisukan",()=>With(q=>q.Mute=!q.Mute));btn(props,c.Fade?"Matikan fade":"Fade masuk dan keluar",()=>With(q=>q.Fade=!q.Fade));
  btn(props,"Potong awal di playhead",()=>{int n=seq.Index,t=seq.Time-seq.Offset(n);if(t<c.Length-100)With(q=>{q.Start+=t;seq.Time=seq.Offset(n);});});
  btn(props,"Potong akhir di playhead",()=>{int t=seq.Time-seq.Offset(seq.Index);if(t>=100)With(q=>q.End=q.Start+t);});
  btn(props,"Pulihkan durasi",()=>With(q=>{q.Start=0;q.End=q.Duration;}));
  btn(props,"Hubungkan ulang",()=>{var d=new OpenFileDialog();if(d.ShowDialog()==true){var r=Native.Probe(d.FileName);if(r.Duration<c.End||r.Photo!=c.Photo)throw new Exception("Durasi atau jenis file tidak sesuai");DisposeReader();With(q=>q.Path=r.Path);}});
  label(props,"Filter").Foreground=lime;var wrap=put(props,new WrapPanel());for(int i=0;i<Native.Names.Length;i++){int n=i;btn(wrap,Native.Names[i],()=>With(q=>q.Fx=n),c.Fx==n);}
 }
 Border head;
 void Timeline(){
  lanes.Children.Clear();lanes.Width=Math.Max(800,seq.Total*zoom/1000+160);int step=1;while(step*zoom/data.Fps<54)step*=2;
  for(long f=0;f*zoom/data.Fps<lanes.Width&&f/step<3000;f+=step){var t=label(lanes,(f/data.Fps)+"s "+(f%data.Fps)+"f",10);t.Foreground=muted;Canvas.SetLeft(t,f*zoom/data.Fps);}
  double x=0;
  foreach(var c in seq.Clips){
   double w=c.Length*zoom/1000;var tile=put(lanes,new Border{Width=Math.Max(1,w-2),Height=61,Background=B("23372B"),BorderBrush=c==seq.Current?lime:panel,BorderThickness=new Thickness(1),Child=new TextBlock{Text=System.IO.Path.GetFileName(c.Path)+"\n"+Native.Names[c.Fx],Foreground=ink,Margin=new Thickness(8)}});Canvas.SetLeft(tile,x);Canvas.SetTop(tile,30);
   if(c.Text!=""){var tx=put(lanes,new TextBlock{Width=w,Height=30,Text=c.Text,Foreground=ink,Background=B("65508B")});Canvas.SetLeft(tx,x);Canvas.SetTop(tx,95);
    foreach(var k in c.Keys.Where(k=>k.Time>=c.Start&&k.Time<=c.End)){
     var marker=put(lanes,new TextBlock{Text="◆",Foreground=lime});Canvas.SetTop(marker,113);Canvas.SetLeft(marker,x+zoom*(k.Time-c.Start)/1000-5);
    }}x+=w;
  }
  head=put(lanes,new Border{Width=2,Height=140,Background=lime});Position();
 }
 void Position(){
  var t=TimeSpan.FromMilliseconds(seq.Time);stamp.Text=t.ToString(@"hh\:mm\:ss")+":"+((seq.Time%1000)*data.Fps/1000).ToString("00");
  double x=seq.Time*zoom/1000;Canvas.SetLeft(head,x);if(running&&(x>scroll.HorizontalOffset+scroll.ViewportWidth-8||x<scroll.HorizontalOffset))scroll.ScrollToHorizontalOffset(x);
 }
 async void Export(){
  if(cancel!=null){cancel.Cancel();return;}if(seq.Total==0)return;Pause();
  var settings=new Window{Title="Ekspor MP4",Owner=this,Width=360,Height=390,Background=panel,WindowStartupLocation=WindowStartupLocation.CenterOwner};
  var p=new StackPanel{Margin=new Thickness(15)};settings.Content=p;
  Func<string,int[],int,ComboBox> field=(name,values,selected)=>{label(p,name);return put(p,new ComboBox{ItemsSource=values,SelectedItem=selected,Height=32});};
  var resolution=field("Resolusi",new[]{480,720,1080},data.ShortSide);var fps=field("FPS",new[]{24,25,30,48,50,60,90,120},data.Fps);var rate=field("Bitrate · Mbps",new[]{2,4,6,10,17,25,40},data.Bitrate);
  btn(p,"Ekspor",()=>settings.DialogResult=true,true);if(settings.ShowDialog()!=true)return;
  data.Fps=(int)fps.SelectedItem;data.ShortSide=(int)resolution.SelectedItem;data.Bitrate=(int)rate.SelectedItem;dirty=true;Refresh();
  var dlg=new SaveFileDialog{Filter="Video MP4|*.mp4"};if(dlg.ShowDialog()!=true)return;
  if(data.Tracks.SelectMany(t=>t.Clips).Any(c=>String.Equals(c.Path,dlg.FileName,StringComparison.OrdinalIgnoreCase))){MessageBox.Show("Pilih nama berbeda dari video sumber");return;}
  var copy=Parse(XML());cancel=new CancellationTokenSource();var token=cancel.Token;
  try{await Task.Run(()=>Native.Encode(copy,dlg.FileName,n=>Dispatcher.BeginInvoke(new Action(()=>status.Text="Ekspor "+n+"% · klik Ekspor untuk membatalkan")),token));status.Text="Tersimpan · "+dlg.FileName;}
  catch(Exception e){status.Text="Ekspor · "+e.Message;}finally{cancel.Dispose();cancel=null;}
 }
}
