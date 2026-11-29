package com.hydron.launcher;
import android.app.Activity;
import android.os.Bundle;
import android.opengl.GLSurfaceView;
import android.opengl.GLES30;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.concurrent.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class EngineActivity extends Activity {
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private TextView status,graphicsStatus;private Button javaTest;private GLSurfaceView surface;
 private boolean started;
 private static native String bootJava25(String home,String cache);
 @Override public void onCreate(Bundle b){super.onCreate(b);
  LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(12,8,12,8);layout.setBackgroundColor(0xff101d2c);
  TextView title=new TextView(this);title.setText("Hydron — Java 25 / OpenGL ES");title.setTextSize(22);title.setTextColor(0xffffffff);layout.addView(title);
  LinearLayout actions=new LinearLayout(this);javaTest=new Button(this);javaTest.setText("تنزيل Java 25 واختبار JVM (38–39 MB)");javaTest.setOnClickListener(v->testJava());actions.addView(javaTest,new LinearLayout.LayoutParams(0,-2,1));
  Button back=new Button(this);back.setText("رجوع");back.setOnClickListener(v->finish());actions.addView(back);layout.addView(actions);
  status=new TextView(this);status.setText("اختبار Java حقيقي مستقل؛ لا يشغّل Minecraft بعد.");status.setTextColor(-1);status.setTextIsSelectable(true);layout.addView(status);
  graphicsStatus=new TextView(this);graphicsStatus.setTextColor(-1);graphicsStatus.setText("Initializing OpenGL ES test...");layout.addView(graphicsStatus);
  surface=new GLSurfaceView(this);surface.setEGLContextClientVersion(3);surface.setRenderer(new ProbeRenderer());surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);layout.addView(surface,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
 }
 void testJava(){if(started)return;started=true;javaTest.setEnabled(false);
  io.execute(()->{try{
   File home=RuntimeInstaller.install(getFilesDir(),m->runOnUiThread(()->status.setText(m)));
   runOnUiThread(()->status.setText("Starting OpenJDK JVM in engine process..."));
   System.loadLibrary("hydronengine");String result=bootJava25(home.getAbsolutePath(),getCacheDir().getAbsolutePath());
   runOnUiThread(()->status.setText(result));
  }catch(Exception|LinkageError e){runOnUiThread(()->status.setText("Java test failed: "+e.getClass().getSimpleName()+": "+e.getMessage()));}});
 }
 private final class ProbeRenderer implements GLSurfaceView.Renderer{
  long start,last;int frames;String info;int width,height;
  public void onSurfaceCreated(GL10 gl,EGLConfig c){start=last=System.nanoTime();frames=0;info=GLES30.glGetString(GLES30.GL_RENDERER)+" | "+GLES30.glGetString(GLES30.GL_VERSION);}
  public void onSurfaceChanged(GL10 gl,int w,int h){width=w;height=h;GLES30.glViewport(0,0,w,h);}
  public void onDrawFrame(GL10 gl){long now=System.nanoTime();float t=(now-start)/1e9f;
   GLES30.glClearColor(.07f,.13f,.20f,1);GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
   int size=Math.max(1,Math.min(width,height)/5);int x=(int)((width-size)*(.5+.45*Math.sin(t)));
   GLES30.glEnable(GLES30.GL_SCISSOR_TEST);GLES30.glScissor(x,Math.max(0,(height-size)/2),size,size);GLES30.glClearColor(.10f,.85f,.90f,1);GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);GLES30.glDisable(GLES30.GL_SCISSOR_TEST);
   frames++;if(now-last>=1000000000L){final String m=info+" | GL test FPS: "+Math.round(frames*1e9/(now-last))+" (not Minecraft FPS)";frames=0;last=now;runOnUiThread(()->graphicsStatus.setText(m));}
  }
 }
 @Override protected void onResume(){super.onResume();if(surface!=null)surface.onResume();}
 @Override protected void onPause(){if(surface!=null)surface.onPause();super.onPause();}
 @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
}
