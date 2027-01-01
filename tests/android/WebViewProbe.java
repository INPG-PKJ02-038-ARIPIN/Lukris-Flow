package studio.lukris.probe;
import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.*;
import android.webkit.*;
import android.widget.TextView;

/** Standalone WebView renderer control. No app code, bridges, media or external requests. */
public final class WebViewProbe extends Activity {
 private WebView view;
 private void result(String value){
  Log.i("FlowProbe",value);
  TextView status=new TextView(this);
  status.setText(value);
  setContentView(status);
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  boolean js=getIntent().getBooleanExtra("js",false);
  Log.i("FlowProbe","start "+WebView.getCurrentWebViewPackage().versionName+" js="+js);
  view=new WebView(this);
  setContentView(view);
  view.getSettings().setJavaScriptEnabled(js);
  view.setWebViewClient(new WebViewClient(){
   @Override public void onPageFinished(WebView v,String url){
    Log.i("FlowProbe","finished "+v.getTitle());
    if(js)v.evaluateJavascript("document.body.innerText",x->Log.i("FlowProbe","result "+x));
   }
   @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail info){
    ((ViewGroup)v.getParent()).removeView(v);v.destroy();view=null;
    result("lost "+info.didCrash());return true;
   }
  });
  view.loadData("<title>Control</title><body>Static<script>document.body.textContent='Ready'</script></body>","text/html","UTF-8");
 }
 @Override public void onDestroy(){
  if(view!=null){((ViewGroup)view.getParent()).removeView(view);view.destroy();view=null;}
  super.onDestroy();
 }
}
