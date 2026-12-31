package studio.lukris.camera;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;

public final class Recovery extends FlowScreen {
 TextView status;
 EditText text;
 Button choose,retry;
 volatile Thread job;
 public void onCreate(Bundle b){
  super.onCreate(b);
  ScrollView scroll=new ScrollView(this);
  LinearLayout box=new LinearLayout(this);
  box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(32,64,32,32);
  scroll.addView(box);setContentView(scroll);
  TextView title=new TextView(this);
  title.setTextSize(24);title.setText("Lukris Flow   /   Pemulihan");
  box.addView(title);
  status=new TextView(this);
  status.setTextSize(16);
  status.setPadding(0,32,0,32);
  status.setText("WebView berhenti. Perbarui Android System WebView atau coba buka editor lagi. Proyek tersimpan tetap ada.\n\nMode ringan melakukan tracking dan ekspor satu video tanpa suara hingga 320 px. Pisahkan teks dengan koma untuk membaginya sepanjang video.");
  box.addView(status);
  text=new EditText(this);text.setHint("SATU, LANGKAH, LAGI");
  text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(180)});
  box.addView(text);
  choose=new Button(this);choose.setText("Pilih video dan ekspor");
  choose.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
   .addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"),42));box.addView(choose);
  retry=new Button(this);retry.setText("Buka lagi editor lengkap");
  retry.setOnClickListener(v->{
   getSharedPreferences("Main",0).edit().remove("failedRenderer").apply();
   startActivity(new Intent(this,Main.class));finish();
  });box.addView(retry);
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if(req==42&&result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme()))
   startMovie(data.getData(),text.getText().toString());
 }
 void busy(boolean state){
  choose.setEnabled(!state);retry.setEnabled(!state);text.setEnabled(!state);
  if(state)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
 }
 void startMovie(Uri uri,String labels){
  if(job!=null)return;
  if(labels.trim().isEmpty()||labels.split(",").length==0||labels.split(",").length>24){
   text.setError("Isi 1 hingga 24 judul");return;
  }
  busy(true);status.setText("Menyiapkan video…");
  job=new Thread(()->{
   File tmp=null;Uri target=null;
   try{
    tmp=File.createTempFile("flow",".mp4",getCacheDir());
    new NativeMovie(s->runOnUiThread(()->status.setText(s))).run(this,uri,labels,tmp);
    if(Thread.interrupted())throw new InterruptedException();
    ContentValues v=new ContentValues();
    String name="Lukris-"+System.currentTimeMillis()+".mp4";
    v.put("_display_name",name);v.put("mime_type","video/mp4");v.put("relative_path","Download/Lukris");v.put("is_pending",1);
    ContentResolver cr=getContentResolver();
    target=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
    try(InputStream in=new FileInputStream(tmp);OutputStream out=cr.openOutputStream(target)){
     byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
    }
    v.clear();v.put("is_pending",0);
    if(cr.update(target,v,null,null)!=1)throw new IOException("Gagal menyimpan");
    target=null;
    android.util.Log.i("FlowNative","Saved "+name);
    runOnUiThread(()->status.setText("Tersimpan di Download/Lukris/"+name));
   }catch(Exception|LinkageError err){
    android.util.Log.e("FlowNative","Export failed",err);
    runOnUiThread(()->status.setText("Ekspor gagal. "+err.getMessage()));
   }finally{
    if(tmp!=null)tmp.delete();
    if(target!=null)try{getContentResolver().delete(target,null,null);}catch(Exception ignored){}
    runOnUiThread(()->{job=null;busy(false);});
   }
  },"FlowNative");
  job.start();
 }
 protected void onDestroy(){Thread t=job;if(t!=null)t.interrupt();super.onDestroy();}
}
