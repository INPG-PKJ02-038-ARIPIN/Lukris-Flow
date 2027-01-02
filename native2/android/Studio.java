package studio.lukris.camera;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class Studio extends FlowScreen {
 static final int BG=0xff080c10,PANEL=0xff0e131c,CARD=0xff161d2a,EDGE=0xff283141,LIME=0xffa6ff09,WHITE=0xfff1f4fa,DIM=0xffa3aec1;
 final Handler ui=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 SharedPreferences db;String key;Project p;LinearLayout root;TextView title,time,play;boolean initialFit;TextureView texture;ImageView still;View overlay;Track track;FrameLayout stage;
 MediaPlayer player;int pos,loaded=-1,generation,photoAt;long photoStart;volatile boolean ready;boolean playing,snap=true,full,active;
 ArrayDeque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 LinearLayout line(boolean row){LinearLayout v=new LinearLayout(this);v.setOrientation(row?0:1);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
 <T extends View>T add(LinearLayout l,T child,int w,int h,float weight){l.addView(child,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight));return child;}
 void spacing(View v,int px){v.setPadding(dp(px),dp(px),dp(px),dp(px));}
 GradientDrawable shape(int color,int stroke,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));d.setStroke(1,stroke);return d;}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setMaxLines(2);return t;}
 TextView button(String s,Runnable f){TextView b=label(s,13,WHITE);b.setBackground(shape(CARD,EDGE,9));b.setOnClickListener(v->f.run());b.setPadding(dp(6),0,dp(6),0);return b;}
 TextView lime(String s,Runnable f){TextView b=button(s,f);b.setBackground(shape(LIME,LIME,10));b.setTextColor(BG);return b;}
 void gap(LinearLayout l,int w,int h){add(l,new View(this),w,h,0);}
 void msg(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
 void ask(String prompt,String value,java.util.function.Consumer<String> action){
  EditText e=new EditText(this);e.setText(value);e.selectAll();
  new AlertDialog.Builder(this).setTitle(prompt).setView(e).setPositiveButton("Simpan",(d,i)->action.accept(e.getText().toString().trim())).setNegativeButton("Batal",null).show();
 }
 void menu(String name,String[] options,java.util.function.IntConsumer fn){
  Dialog d=new Dialog(this);LinearLayout panel=line(false);spacing(panel,12);panel.setBackground(shape(PANEL,EDGE,18));
  LinearLayout row=add(panel,line(true),-1,48,0);add(row,label(name,18,WHITE),0,-1,1);add(row,button("×",d::dismiss),42,38,0);
  ScrollView sc=add(panel,new ScrollView(this),-1,-2,0);LinearLayout items=line(false);sc.addView(items);
  for(int i=0;i<options.length;i++){final int k=i;gap(items,0,5);add(items,button(options[i],()->{d.dismiss();fn.accept(k);}),-1,44,0);}
  d.setContentView(panel);Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);d.show();w.setLayout(-1,Math.min(dp(90+49*options.length),(int)(getResources().getDisplayMetrics().heightPixels*.78)));
 }
 @Override public void onCreate(Bundle state){super.onCreate(state);db=getSharedPreferences("studio",0);home();ui.post(ticker);}
 void save(){if(p!=null){p.modified=System.currentTimeMillis();db.edit().putString(key,p.save()).apply();}}
 void checkpoint(){undo.addLast(p.save());if(undo.size()>50)undo.removeFirst();redo.clear();}
 void history(boolean back){
  ArrayDeque<String> a=back?undo:redo,b=back?redo:undo;
  if(a.isEmpty())return;
  try{b.addLast(p.save());p=new Project(a.removeLast());refresh();}catch(Exception ex){msg("Riwayat rusak");}
 }
 void newProject(){ask("Nama proyek","Proyek "+(db.getAll().size()+1),s->{Project q=new Project();if(!s.isEmpty())q.title=s;open(UUID.randomUUID().toString(),q);});}
 int category=0;boolean fav=false;String query="";boolean grid=true,sortName;
 void home(){
  save();stop();release();p=null;root=line(false);root.setBackgroundColor(BG);setContentView(root);
  LinearLayout top=add(root,line(true),-1,58,0);spacing(top,10);top.setBackgroundColor(PANEL);
  add(top,button("☰",()->menu("Lukris Flow Native",new String[]{"Buat proyek","Impor proyek","Cari proyek","Versi 2.0 · Native Preview"},i->{if(i==0)newProject();if(i==1)importProject();if(i==2)search();})),37,36,0);
  TextView greet=add(top,label("  Selamat datang",16,WHITE),0,-1,1);greet.setGravity(Gravity.CENTER_VERTICAL);
  add(top,button("⌕",this::search),36,36,0);gap(top,8,0);TextView avatar=add(top,lime("LU",()->msg("Lukris Flow Native 2")),36,36,0);avatar.setBackground(shape(LIME,LIME,22));
  ScrollView scroll=add(root,new ScrollView(this),-1,0,1);LinearLayout body=line(false);scroll.addView(body);spacing(body,15);
  LinearLayout box=add(body,line(false),-1,-2,0);spacing(box,16);
  GradientDrawable shade=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff263910,0xff0e131b,0xff262347});shade.setCornerRadius(dp(17));shade.setStroke(1,EDGE);box.setBackground(shade);
  add(box,label("Pilih atau buat proyek",21,WHITE),-2,36,0);
  TextView desc=add(box,label("Buka proyek tersimpan atau mulai dari awal.",15,DIM),-1,48,0);desc.setGravity(Gravity.CENTER_VERTICAL);
  gap(box,0,15);add(box,lime("＋  Buat proyek baru",this::newProject),-1,48,0);gap(box,0,8);add(box,button("⇧  Impor proyek",this::importProject),-1,48,0);
  gap(body,0,30);LinearLayout tabs=add(body,line(true),-1,62,0);
  LinearLayout list=line(false);
  Runnable projects=()->scroll.smoothScrollTo(0,list.getTop()-dp(90));
  Runnable templates=()->menu("Format kanvas",new String[]{"Potret 9:16","Lanskap 16:9"},i->{Project q=new Project();q.portrait=i==0;open(UUID.randomUUID().toString(),q);});
  Runnable assets=()->{open(UUID.randomUUID().toString(),new Project());pick();};
  add(tabs,button("▱\nProyek",projects),0,-1,1);gap(tabs,7,0);add(tabs,button("▦\nTemplate",templates),0,-1,1);gap(tabs,7,0);add(tabs,button("▤\nAset",assets),0,-1,1);
  gap(body,0,25);add(body,label("Pilih Proyek   "+db.getAll().size(),16,WHITE),-2,38,0);
  LinearLayout filters=add(body,line(true),-1,34,0);
  int j=0;for(String s:new String[]{"Semua","Video","Gambar","Kanvas"}){int n=j++;TextView b=add(filters,button(s,()->{category=n;home();projects.run();}),0,-1,1);b.setTextSize(12);if(n==category)on(b);gap(filters,4,0);}
  gap(body,0,6);LinearLayout opts=add(body,line(true),-1,35,0);
  TextView favorite=add(opts,button("☆ Favorit",()->{fav=!fav;home();}),0,-1,1);if(fav)on(favorite);
  add(opts,button("⌕",this::search),40,-1,0);add(opts,button(sortName?"Nama":"Terbaru",()->{sortName=!sortName;home();}),0,-1,1);add(opts,button(grid?"☷":"▦",()->{grid=!grid;home();}),42,-1,0);
  add(body,list,-1,-2,0);
  ArrayList<Map.Entry<String,?>> records=new ArrayList<>(db.getAll().entrySet());
  records.sort((a,b)->{try{Project x=new Project(a.getValue().toString()),y=new Project(b.getValue().toString());return sortName?x.title.compareToIgnoreCase(y.title):Long.compare(y.modified,x.modified);}catch(Exception e){return 0;}});
  LinearLayout row=null;int shown=0;
  for(Map.Entry<String,?> r:records)try{
   Project q=new Project(r.getValue().toString());String id=r.getKey();
   boolean video=false;for(Project.Clip c:q.clips)if(!c.photo)video=true;
   if(fav&&!q.favorite||!q.title.toLowerCase().contains(query.toLowerCase())||category!=0&&category!=(q.clips.isEmpty()?3:video?1:2))continue;
   if(!grid||shown%2==0){gap(list,0,10);row=add(list,line(true),-1,grid?107:64,0);}else gap(row,8,0);
   TextView tile=add(row,button((q.favorite?"★  ":"")+q.title+"\n"+stamp(q.total(),q.fps),()->open(id,q)),0,-1,1);
   tile.setOnLongClickListener(v->{manage(id,q);return true;});shown++;
  }catch(Exception ignored){}
  if(shown==0)add(list,label("Belum ada proyek yang cocok",14,DIM),-1,78,0);
  LinearLayout nav=add(root,line(true),-1,60,0);nav.setBackgroundColor(PANEL);
  on(add(nav,button("⌂\nHome",()->{query="";category=0;fav=false;home();}),0,-1,1));
  add(nav,button("▱\nProyek",projects),0,-1,1);add(nav,button("▦\nTemplate",templates),0,-1,1);add(nav,button("▤\nAset",assets),0,-1,1);add(nav,button("＋\nBaru",this::newProject),0,-1,1);
 }
 void search(){ask("Cari proyek",query,s->{query=s;home();});}
 void on(TextView t){t.setTextColor(LIME);t.setBackground(shape(0xff203212,0xff526f17,8));}
 void manage(String id,Project q){
  menu(q.title,new String[]{"Ganti nama",q.favorite?"Hapus dari favorit":"Favorit","Duplikat","Hapus"},i->{
   if(i==0)ask("Nama proyek",q.title,v->{if(!v.isEmpty())q.title=v;db.edit().putString(id,q.save()).apply();home();});
   if(i==1){q.favorite=!q.favorite;db.edit().putString(id,q.save()).apply();home();}
   if(i==2){q.title+=" · Salinan";db.edit().putString(UUID.randomUUID().toString(),q.save()).apply();home();}
   if(i==3)new AlertDialog.Builder(this).setMessage("Hapus proyek ini?").setPositiveButton("Hapus",(d,x)->{db.edit().remove(id).apply();home();}).setNegativeButton("Batal",null).show();
  });
 }
 void open(String id,Project project){key=id;p=project;pos=0;initialFit=true;undo.clear();redo.clear();full=false;save();editor();}
 String stamp(int t,int r){return String.format(Locale.US,"%02d:%02d:%02d:%02d",t/3600000,t/60000%60,t/1000%60,(t%1000)*r/1000);}
 void editor(){
  stop();release();root=line(false);root.setBackgroundColor(BG);setContentView(root);
  LinearLayout top=add(root,line(true),-1,52,0);top.setBackgroundColor(PANEL);
  add(top,button("←",this::home),44,42,0).setBackgroundColor(PANEL);
  title=add(top,button(p.title,()->ask("Nama proyek",p.title,s->{checkpoint();if(!s.isEmpty())p.title=s;title.setText(p.title);save();})),0,42,1);
  title.setBackgroundColor(PANEL);
  add(top,button("☰  2D",()->menu("Proyek",new String[]{"Ekspor MP4","Simpan proyek JSON","Ubah rasio 9:16 ↔ 16:9","Audio klip"},i->{if(i==0)export();if(i==1)sendProject();if(i==2){checkpoint();p.portrait=!p.portrait;refresh();}if(i==3)mute();})),74,42,0);
  gap(top,4,0);add(top,lime("↑",this::export),38,38,0).setContentDescription("Ekspor");gap(top,5,0);
  FrameLayout area=add(root,new FrameLayout(this),-1,0,1);stage=new FrameLayout(this);area.addView(stage,new FrameLayout.LayoutParams(1,1,17));stage.setBackgroundColor(Color.BLACK);
  area.addOnLayoutChangeListener((v,l,t,r,b,a,z,x,y)->fit());
  texture=new TextureView(this);still=new ImageView(this);stage.addView(texture);stage.addView(still);
  overlay=new View(this){
   protected void onDraw(Canvas c){Project.Clip q=current();if(q!=null)q.overlay(c,getWidth(),getHeight(),pos-p.start(p.at(pos)));Paint pen=new Paint();pen.setStyle(Paint.Style.STROKE);pen.setColor(0xff84b632);pen.setStrokeWidth(2);c.drawRect(0,0,getWidth(),getHeight(),pen);}
   public boolean onTouchEvent(MotionEvent e){
    Project.Clip q=current();if(q==null){if(e.getAction()==1)pick();return true;}
    if(q.text.isEmpty())return false;
    if(e.getAction()==0){stop();checkpoint();}
    q.x=Math.max(0,Math.min(1,e.getX()/getWidth()));q.y=Math.max(0,Math.min(1,e.getY()/getHeight()));
    if(snap&&Math.abs(q.x-.5)<.025)q.x=.5f;if(snap&&Math.abs(q.y-.5)<.025)q.y=.5f;
    if(!q.keys.isEmpty()){
     float currentSize=q.pose(local())[2];
     q.keys.put(q.from+local(),new float[]{q.x,q.y,currentSize});
    }
    invalidate();if(e.getAction()==1){save();track.invalidate();}return true;
   }
  };stage.addView(overlay);
  texture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){load();}
   public void onSurfaceTextureUpdated(SurfaceTexture s){}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture s){if(texture.getSurfaceTexture()==s)release();return true;}
   public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){transform();}
  });
  LinearLayout bar=add(root,line(true),-1,43,0);bar.setBackgroundColor(PANEL);
  String[] icons={"◇","↶","↷","✂","×","▶","◀","▶|","∩","⛶"};
  Runnable[] tasks={this::keyframe,()->history(true),()->history(false),this::split,this::delete,this::toggle,()->step(-1),()->step(1),()->{snap=!snap;msg(snap?"Magnet aktif":"Magnet nonaktif");},()->{full=!full;editor();}};
  for(int i=0;i<icons.length;i++){TextView b=add(bar,button(icons[i],tasks[i]),0,40,1);b.setBackgroundColor(PANEL);b.setTextSize(16);if(i==5){play=b;b.setTextColor(LIME);}if(i==8&&snap)on(b);}
  time=add(root,label("",12,LIME),-1,24,0);time.setBackgroundColor(PANEL);
  track=new Track();if(!full){
   root.addView(track,new LinearLayout.LayoutParams(-1,(int)(getResources().getDisplayMetrics().heightPixels*.29)));
   HorizontalScrollView sc=add(root,new HorizontalScrollView(this),-1,58,0);LinearLayout tools=line(true);sc.addView(tools);
   String[] labels={"▱\nMedia","＋\nImpor","♫\nAudio","T\nTeks","☻\nStiker","◉\nFilter","✦\nEfek","▤\nSusun","✂\nBelah","◈\nKanvas","×\nHapus"};
   Runnable[] acts={this::library,this::pick,this::mute,this::text,()->menu("Stiker",new String[]{"⭐","♥","☀","✨","🔥"},i->setText(new String[]{"⭐","♥","☀","✨","🔥"}[i])),this::filters,this::fade,this::order,this::split,()->{checkpoint();p.portrait=!p.portrait;refresh();},this::delete};
   for(int i=0;i<labels.length;i++){TextView b=add(tools,button(labels[i],acts[i]),65,58,0);b.setBackgroundColor(PANEL);b.setTextSize(12);}
  }
  drawUI();
 }
 Project.Clip current(){return p==null||p.clips.isEmpty()?null:p.clips.get(p.at(pos));}
 void fit(){if(p==null||stage==null||stage.getParent()==null)return;View area=(View)stage.getParent();float a=p.portrait?9/16f:16/9f;int w=(int)Math.min(area.getWidth()-dp(10),(area.getHeight()-dp(10))*a);if(w>0&&(stage.getWidth()!=w||stage.getHeight()!=(int)(w/a)))stage.setLayoutParams(new FrameLayout.LayoutParams(w,(int)(w/a),17));}
 void transform(){
  if(!ready||player==null||texture.getWidth()==0||player.getVideoWidth()==0||player.getVideoHeight()==0)return;
  float w=texture.getWidth(),h=texture.getHeight(),a=(player.getVideoWidth()*h)/(player.getVideoHeight()*w);
  Matrix m=new Matrix();m.setScale(Math.min(a,1),Math.min(1/a,1),w/2,h/2);texture.setTransform(m);
 }
 void release(){generation++;ready=false;loaded=-1;if(player!=null){player.release();player=null;}}
 void stop(){playing=false;if(ready&&player!=null)player.pause();if(play!=null)play.setText("▶");}
 void load(){
  release();Project.Clip c=current();still.setImageDrawable(null);texture.setAlpha(0);
  if(c==null||!texture.isAvailable())return;
  loaded=p.at(pos);final int token=generation;
  Paint paint=new Paint();paint.setColorFilter(Project.filter(c.fx));texture.setLayerPaint(paint);still.setColorFilter(paint.getColorFilter());
  if(c.photo){
   worker.execute(()->{try{Bitmap b=NativeExport.image(this,Uri.parse(c.uri),1920);ui.post(()->{if(generation!=token){b.recycle();return;}still.setImageBitmap(b);ready=true;sync();});}
   catch(Exception ex){ui.post(()->{if(token==generation){stop();msg("Gambar tidak ditemukan");}});}});return;
  }
  try{
   MediaPlayer m=player=new MediaPlayer();m.setDataSource(this,Uri.parse(c.uri));
   Surface s=new Surface(texture.getSurfaceTexture());m.setSurface(s);s.release();
   m.setOnErrorListener((v,a,b)->{if(token==generation){stop();release();msg("Format tidak didukung");}return true;});
   m.setOnVideoSizeChangedListener((v,w,h)->{if(token==generation)transform();});
   m.setOnSeekCompleteListener(v->{if(token==generation){texture.setAlpha(1);transform();}});
   m.setOnPreparedListener(v->{if(token!=generation)return;ready=true;texture.setAlpha(1);transform();sync();});
   m.setOnCompletionListener(v->{if(token==generation&&playing)next();});m.prepareAsync();
  }catch(Exception e){stop();release();msg("Hubungkan kembali media melalui panel Media");}
 }
 void sync(){
  if(!ready)return;Project.Clip c=current();int t=pos-p.start(loaded);
  if(c.photo){photoAt=t;photoStart=SystemClock.elapsedRealtime();}
  else{player.setVolume(c.mute?0:1,c.mute?0:1);player.seekTo(Math.min(c.end-1,c.from+t),MediaPlayer.SEEK_CLOSEST);if(playing)player.start();}
 }
 void drawUI(){
  if(initialFit&&p.total()>0){
   int width=getResources().getDisplayMetrics().widthPixels;
   track.scale=Math.max(dp(18),Math.min(dp(540),(width-dp(94))*1000f/p.total()));initialFit=false;
  }
  time.setText(stamp(pos,p.fps));track.invalidate();overlay.invalidate();}
 void seek(int t){pos=Math.min(Math.max(0,t),p.total());if(p.at(pos)!=loaded)load();else sync();drawUI();}
 void refresh(){stop();save();title.setText(p.title);fit();release();seek(pos);}
 void next(){int n=loaded+1;if(n>=p.clips.size()){stop();seek(p.total());}else seek(p.start(n));}
 void toggle(){if(current()==null){pick();return;}if(playing)stop();else{if(pos>=p.total())seek(0);playing=true;play.setText("Ⅱ");if(loaded<0)load();else sync();}}
 void step(int d){stop();seek((int)Math.ceil((Math.round(pos*p.fps/1000d)+d)*1000d/p.fps));}
 final Runnable ticker=new Runnable(){public void run(){
  if(active&&playing&&ready&&loaded>=0){Project.Clip c=p.clips.get(loaded);int elapsed=c.photo?photoAt+(int)(SystemClock.elapsedRealtime()-photoStart):player.getCurrentPosition()-c.from;
   if(elapsed>=c.len())next();else{pos=p.start(loaded)+Math.max(elapsed,0);drawUI();}}
  ui.postDelayed(this,playing?16:160);
 }};
 void edit(java.util.function.Consumer<Project.Clip> f){Project.Clip c=current();if(c==null){msg("Tambahkan media dulu");return;}stop();checkpoint();f.accept(c);refresh();}
 int local(){return pos-p.start(p.at(pos));}
 void keyframe(){
  stop();Project.Clip c=current();
  if(c==null||c.text.isEmpty()){msg("Tambahkan teks terlebih dahulu");return;}
  int t=local(),k=c.from+t;float[] f=c.pose(t);checkpoint();
  if(c.keys.containsKey(k)){
   c.keys.remove(k);c.x=f[0];c.y=f[1];c.size=f[2];msg("Keyframe dihapus");
  }else{c.keys.put(k,f);msg("Keyframe disimpan · geser teks di waktu lain");}
  drawUI();save();
 }
 void resizeText(int i){
  edit(c->{float[] f=c.pose(local());c.size=Math.max(.02f,Math.min(.45f,f[2]+(i==1?.01f:-.01f)));
   if(!c.keys.isEmpty())c.keys.put(c.from+local(),new float[]{f[0],f[1],c.size});});
 }
 void text(){stop();if(current()==null){pick();return;}menu("Teks",new String[]{"Tulis teks","Perbesar","Perkecil","Hapus teks"},i->{if(i==0)ask("Teks",current().text,this::setText);if(i==1||i==2)resizeText(i);if(i==3)setText("");});}
 void setText(String s){edit(c->c.text=s);}
 void mute(){edit(c->{c.mute=!c.mute;msg(c.mute?"Audio dibisukan":"Audio aktif");});}
 void fade(){edit(c->{c.fade=!c.fade;msg(c.fade?"Fade masuk dan keluar":"Fade nonaktif");});}
 void filters(){stop();menu("Filter · klip aktif",Project.names,i->edit(c->c.fx=i));}
 void delete(){if(current()==null)return;edit(c->p.clips.remove(c));}
 void split(){if(current()==null)return;int i=p.at(pos),offset=pos-p.start(i);Project.Clip c=current();if(offset<100||offset>c.len()-100){msg("Geser playhead ke tengah klip");return;}
  try{Project.Clip b=new Project.Clip(c.json());checkpoint();b.from=c.end=c.from+offset;p.clips.add(i+1,b);refresh();}catch(Exception e){msg("Belah gagal");}}
 void order(){stop();if(current()==null)return;menu("Atur klip",new String[]{"Ke kiri","Ke kanan","Duplikat","Ganti media"},i->{int n=p.at(pos);if(i==3){select(15,"*/*");return;}
  int j=n+(i==0?-1:1);if(j<0||i!=2&&j>=p.clips.size())return;
  checkpoint();try{if(i==2)p.clips.add(j,new Project.Clip(current().json()));else Collections.swap(p.clips,n,j);pos=p.start(j);refresh();}catch(Exception e){msg("Gagal mengatur klip");}
 });}
 void library(){stop();String[] items=new String[p.clips.size()+1];items[0]="＋ Impor video atau foto";for(int i=1;i<items.length;i++){Project.Clip c=p.clips.get(i-1);items[i]=(c.photo?"Foto ":"Video ")+i+"   ·   "+stamp(c.len(),p.fps);}
  menu("Media",items,i->{if(i==0)pick();else seek(p.start(i-1));});}
 void pick(){stop();select(10,"*/*");}
 void select(int code,String type){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE);
  if(code==10||code==15)i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"video/*","image/*"});i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,code==10);startActivityForResult(i,code);
 }
 void importProject(){select(11,"application/json");}
 void sendProject(){startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Lukris.json"),12);}
 protected void onActivityResult(int code,int status,Intent data){
  super.onActivityResult(code,status,data);if(status!=RESULT_OK||data==null)return;
  Uri u=data.getData();ContentResolver cr=getContentResolver();
  try{
   if(code==12){try(java.io.OutputStream s=cr.openOutputStream(u,"wt")){s.write(p.save().getBytes("UTF-8"));}msg("Proyek disimpan");return;}
   if(code==11){try(java.io.InputStream s=cr.openInputStream(u);java.util.Scanner r=new java.util.Scanner(s,"UTF-8")){Project q=new Project(r.useDelimiter("\\A").next());
    for(Project.Clip c:q.clips)if(!"content".equals(Uri.parse(c.uri).getScheme())||c.duration<1||c.from<0||c.end>c.duration||c.len()<1||c.fx<0||c.fx>=Project.names.length)throw new Exception();
    new FrameClock(q.fps);open(UUID.randomUUID().toString(),q);}return;}
   ArrayList<Uri> input=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)input.add(data.getClipData().getItemAt(i).getUri());}else input.add(u);
   final Project project=p;final int replace=code==15?p.at(pos):-1;
   worker.execute(()->{
    ArrayList<Project.Clip> clips=new ArrayList<>();
    for(Uri uri:input)try{
     try{cr.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
     Project.Clip c=new Project.Clip();c.uri=uri.toString();c.photo=String.valueOf(cr.getType(uri)).startsWith("image/");c.duration=3000;
     if(!c.photo){MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,uri);c.duration=Integer.parseInt(m.extractMetadata(9));}finally{m.release();}}
     if(c.duration>0){c.end=c.duration;clips.add(c);}
    }catch(Exception ignored){}
    ui.post(()->{if(p!=project)return;if(clips.isEmpty()){msg("Media tidak terbaca");return;}checkpoint();
     if(replace>=0&&replace<p.clips.size()){p.clips.set(replace,clips.get(0));pos=p.start(replace);}else{pos=p.total();p.clips.addAll(clips);}refresh();});
   });
  }catch(Exception e){msg("File tidak kompatibel dengan Native 2");}
 }
 class Track extends View {
  float scale=dp(50),down,initial;int begin,edge;Project.Clip trim;boolean zooming;
  Paint pen=new Paint(3);ScaleGestureDetector detector;
  Track(){super(Studio.this);detector=new ScaleGestureDetector(Studio.this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   public boolean onScale(ScaleGestureDetector d){zooming=true;scale=Math.max(dp(5),Math.min(dp(5000),scale*d.getScaleFactor()));invalidate();return true;}
  });}
  void drawText(Canvas c,String s,float x,int y,int color){pen.setColor(color);pen.setTextSize(dp(10));c.drawText(s,x,dp(y),pen);}
  protected void onDraw(Canvas c){
   c.drawColor(0xff0a1018);float head=dp(79),origin=head-pos*scale/1000;int r=p.fps;
   int step=1;
   for(int candidate:new int[]{1,2,3,4,5,6,8,10,12,15,20,24,25,30,40,45,50,60,90,120}){
    if(candidate>r)break;if(r%candidate==0)step=candidate;if(step*scale/r>=dp(42))break;
   }
   if(step*scale/r<dp(42))step=(int)Math.ceil(dp(45)/scale)*r;
   for(int f=Math.max(0,(int)(-origin*r/scale/step)*step);origin+f*scale/r<getWidth();f+=step){
    float x=origin+f*scale/r;drawText(c,f%r==0?f/r+"s":"+"+f%r+"f",x,16,0xff8695aa);
    pen.setColor(EDGE);c.drawLine(x,dp(20),x,dp(29),pen);
    for(int d=1;d<5;d++){float tick=x+d*step*scale/(5*r);c.drawLine(tick,dp(24),tick,dp(29),pen);}
   }
   float x=origin;int i=0,selected=p.at(pos);
   for(Project.Clip q:p.clips){float end=x+q.len()*scale/1000;
    if(end>0&&x<getWidth()){
     pen.setColor(i==selected?0xff334720:0xff223042);c.drawRoundRect(x,dp(30),end-1,dp(86),dp(5),dp(5),pen);
     c.save();c.clipRect(x,dp(30),end-1,dp(86));drawText(c,(q.photo?"Foto ":"Video ")+(i+1),x+dp(8),51,WHITE);drawText(c,Project.names[q.fx]+(q.mute?" · bisu":""),x+dp(8),70,LIME);c.restore();
     if(i==selected){
      pen.setColor(LIME);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(1));c.drawRoundRect(x,dp(30),end-1,dp(86),dp(5),dp(5),pen);pen.setStyle(Paint.Style.FILL);
     }
     if(!q.text.isEmpty()){pen.setColor(0xff614880);c.drawRect(x,dp(89),end-1,dp(120),pen);c.save();c.clipRect(x,dp(89),end,dp(121));drawText(c,q.text,Math.max(0,x)+dp(5),109,WHITE);
      for(int frame:q.keys.keySet())drawText(c,"◆",x+(frame-q.from)*scale/1000-dp(4),119,LIME);
      c.restore();}
    }
    i++;x=end;
   }
   if(p.clips.isEmpty()){pen.setColor(0xff152117);c.drawRect(head,dp(30),getWidth(),dp(79),pen);drawText(c,"＋   Track Utama · Video & Gambar",head+dp(8),60,LIME);}
   pen.setColor(PANEL);c.drawRect(0,0,dp(68),getHeight(),pen);drawText(c,"☷   2D",dp(12),60,LIME);drawText(c,"−      ＋",dp(10),110,DIM);
   pen.setColor(LIME);c.drawRect(head-1,0,head+2,getHeight(),pen);c.drawCircle(head,dp(4),dp(6),pen);
  }
  public boolean onTouchEvent(MotionEvent e){
   detector.onTouchEvent(e);float x=e.getX();int action=e.getActionMasked();
   if(action==0){
    stop();zooming=false;down=x;begin=pos;trim=null;edge=0;
    if(x<dp(68)){if(e.getY()>dp(85)){scale=Math.min(dp(5000),Math.max(dp(5),scale*(x<dp(34)?.75f:1.33f)));invalidate();}else order();return true;}
    if(current()!=null&&e.getY()>dp(30)&&e.getY()<dp(86)){
     int k=p.at(pos);float a=dp(79)+(p.start(k)-pos)*scale/1000,b=a+current().len()*scale/1000;
     edge=Math.abs(x-a)<dp(12)?-1:Math.abs(x-b)<dp(12)?1:0;
    }
   }
   if(e.getPointerCount()>1){zooming=true;return true;}
   if(zooming||down<dp(68))return true;
   if(action==2&&current()!=null){
    if(edge!=0&&trim==null&&e.getEventTime()-e.getDownTime()>380){trim=current();initial=edge<0?trim.from:trim.end;checkpoint();}
    if(trim!=null){int d=Math.round(initial+(x-down)*1000/scale);if(edge<0)trim.from=Math.max(0,Math.min(trim.end-100,d));else trim.end=Math.min(trim.duration,Math.max(trim.from+100,d));invalidate();}
    else if(Math.abs(x-down)>dp(6)){edge=0;int t=begin+Math.round((down-x)*1000/scale);if(snap){int sum=0;for(Project.Clip q:p.clips){sum+=q.len();if(Math.abs(sum-t)*scale<dp(6)*1000){t=sum;break;}}}seek(t);}
   }
   if(action==1||action==3){
    if(trim!=null){refresh();trim=null;}else if(action==1&&Math.abs(x-down)<dp(6)){if(current()==null)pick();else seek(begin+Math.round((x-dp(79))*1000/scale));}
   }
   return true;
  }
 }
 NativeExport job;
 int slider(LinearLayout l,String name,int[] values,int at,String suffix,java.util.function.IntConsumer change){
  TextView t=add(l,label(name+"     "+values[at]+suffix,15,LIME),-1,36,0);
  SeekBar s=add(l,new SeekBar(this),-1,42,0);s.setMax(values.length-1);s.setProgress(at);s.setProgressTintList(android.content.res.ColorStateList.valueOf(LIME));s.setThumbTintList(android.content.res.ColorStateList.valueOf(LIME));
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar v){}public void onStopTrackingTouch(SeekBar v){}public void onProgressChanged(SeekBar v,int i,boolean b){t.setText(name+"     "+values[i]+suffix);change.accept(values[i]);}});
  return values[at];
 }
 void export(){
  stop();if(current()==null){msg("Tambahkan media dulu");return;}if(job!=null)return;
  Dialog d=new Dialog(this);LinearLayout l=line(false);spacing(l,16);l.setBackground(shape(PANEL,EDGE,16));
  add(l,label("Ekspor    ·    Hingga 120 FPS",18,WHITE),-1,46,0);
  add(l,label(p.title+"  ·  "+stamp(p.total(),p.fps),14,DIM),-1,50,0);
  int[] opt={720,p.fps,6};slider(l,"Resolusi",new int[]{480,720,1080},1,"p",v->opt[0]=v);
  int[] fps={24,25,30,48,50,60,90,120};slider(l,"Frame rate",fps,Arrays.binarySearch(fps,p.fps)," fps",v->opt[1]=v);
  slider(l,"Bitrate",new int[]{2,4,6,10,17,25,40},2," Mbps",v->opt[2]=v);
  add(l,label("MP4 · H.264 · audio AAC dengan format seragam",12,DIM),-1,42,0);
  add(l,lime("Ekspor ke galeri",()->{d.dismiss();p.fps=opt[1];save();drawUI();encode(opt);}),-1,48,0);
  ScrollView sc=new ScrollView(this);sc.addView(l);d.setContentView(sc);d.getWindow().setBackgroundDrawable(new ColorDrawable(0));d.show();d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels-dp(16),-2);
 }
 void encode(int[] opt){
  try{
   Project copy=new Project(p.save());final NativeExport task=job=new NativeExport();
   ProgressDialog d=new ProgressDialog(this);d.setTitle("Mengekspor MP4");d.setProgressStyle(1);d.setCancelable(false);d.setButton(-2,"Batalkan",(v,i)->task.cancelled=true);d.show();
   worker.execute(()->{
    String result;
    try{int missing=task.run(this,copy,opt[0],opt[2]*1000000,n->ui.post(()->d.setProgress(n)));result="Tersimpan di Galeri"+(missing>0?" · "+missing+" audio tidak kompatibel":"");}
    catch(Exception e){result="Ekspor · "+e.getMessage();}
    String message=result;ui.post(()->{job=null;if(!isDestroyed()){d.dismiss();msg(message);}});
   });
  }catch(Exception e){msg("Proyek belum siap");}
 }
 @Override public void onBackPressed(){if(p==null)super.onBackPressed();else if(full){full=false;editor();}else home();}
 @Override protected void onResume(){super.onResume();active=true;}
 @Override protected void onPause(){active=false;stop();save();super.onPause();}
 @Override protected void onDestroy(){if(job!=null)job.cancelled=true;ui.removeCallbacksAndMessages(null);release();worker.shutdownNow();super.onDestroy();}
}
