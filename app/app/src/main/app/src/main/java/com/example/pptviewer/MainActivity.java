package com.example.pptviewer;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.webkit.*;

public class MainActivity extends Activity {
  WebView w; Uri cur; String name = "file.pptx"; boolean ready = false; ValueCallback<Uri[]> fc;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this); setContentView(w);
    WebSettings s = w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    w.addJavascriptInterface(new Object() {
      @JavascriptInterface public void show(final boolean on) {
        runOnUiThread(new Runnable() { public void run() {
          setRequestedOrientation(on ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
          getWindow().getDecorView().setSystemUiVisibility(on ? (View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE) : 0);
          w.setKeepScreenOn(on);
        }});
      }
    }, "Android");
    w.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        String p = r.getUrl().getPath();
        try {
          if ("/index.html".equals(p)) return new WebResourceResponse("text/html", "utf-8", getAssets().open("index.html"));
          if ("/current".equals(p) && cur != null) return new WebResourceResponse("application/octet-stream", null, getContentResolver().openInputStream(cur));
        } catch (Exception e) {}
        return null;
      }
      @Override public void onPageFinished(WebView v, String u) { ready = true; push(); }
    });
    w.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (fc != null) fc.onReceiveValue(null);
        fc = cb;
        try { startActivityForResult(p.createIntent(), 1); } catch (Exception e) { fc = null; return false; }
        return true;
      }
    });
    handle(getIntent());
    w.loadUrl("https://app.local/index.html");
  }

  void handle(Intent i) {
    if (i != null && Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) {
      cur = i.getData(); name = "file.pptx";
      try (Cursor c = getContentResolver().query(cur, null, null, null, null)) {
        if (c != null && c.moveToFirst()) { int k = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (k >= 0) name = c.getString(k); }
      } catch (Exception e) { String l = cur.getLastPathSegment(); if (l != null) name = l; }
    }
  }
  void push() {
    if (ready && cur != null) w.evaluateJavascript("openUrl('/current'," + org.json.JSONObject.quote(name) + ")", null);
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handle(i); push(); }
  @Override protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 1 && fc != null) { fc.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rs, d)); fc = null; }
  }
  @Override public void onBackPressed() {
    w.evaluateJavascript("onBack()", new ValueCallback<String>() { public void onReceiveValue(String v) { if (!"1".equals(v)) finish(); } });
  }
}
