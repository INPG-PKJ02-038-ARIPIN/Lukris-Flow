package studio.lukris.camera;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.*;

abstract class FlowScreen extends Activity {
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  Window win=getWindow();
  if(Build.VERSION.SDK_INT>=30)win.setDecorFitsSystemWindows(false);
  View host=findViewById(android.R.id.content);
  // The container owns the safe area. WebView padding does not protect fixed HTML bars.
  host.setOnApplyWindowInsetsListener((v,insets)->{
   if(Build.VERSION.SDK_INT>=30){
    Insets safe=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
    v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
    return WindowInsets.CONSUMED;
   }
   DisplayCutout cut=insets.getDisplayCutout();
   v.setPadding(Math.max(insets.getSystemWindowInsetLeft(),cut==null?0:cut.getSafeInsetLeft()),
    Math.max(insets.getSystemWindowInsetTop(),cut==null?0:cut.getSafeInsetTop()),
    Math.max(insets.getSystemWindowInsetRight(),cut==null?0:cut.getSafeInsetRight()),
    Math.max(insets.getSystemWindowInsetBottom(),cut==null?0:cut.getSafeInsetBottom()));
   return insets.consumeSystemWindowInsets();
  });
  hideStatus();
  host.requestApplyInsets();
 }
 private void hideStatus(){
  Window win=getWindow();
  if(Build.VERSION.SDK_INT>=30){
   WindowInsetsController ctl=win.getInsetsController();
   if(ctl!=null){
    ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    ctl.hide(WindowInsets.Type.statusBars());
   }
  }else{
   win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|
    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
  }
 }
 @Override public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);
  if(focus)hideStatus();
 }
 @Override protected void onResume(){super.onResume();hideStatus();}
}
