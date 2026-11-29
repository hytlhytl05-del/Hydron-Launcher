package com.hydron.launcher;
import java.util.*;
public final class TouchInput{
 public interface Sink extends ControlMap.InputSink{void camera(float dx,float dy); default void mouse(int button,boolean pressed){}}
 private final Sink sink;private final ControlMap.InputRouter keys;
 private final Map<Integer,float[]> camera=new HashMap<>();
 private final Map<Integer,Integer> joystick=new HashMap<>();
 private Integer stickPointer;private float stickX,stickY;
 public TouchInput(Sink sink){this.sink=Objects.requireNonNull(sink);keys=new ControlMap.InputRouter((code,pressed)->{if(ControlMap.isMouse(code))sink.mouse(code-ControlMap.MOUSE_BASE,pressed);else if(code!=ControlMap.JOYSTICK)sink.key(code,pressed);});}
 public void buttonDown(int id,int key){up(id);keys.down(id,key);}
 public void cameraDown(int id,float x,float y){up(id);camera.put(id,new float[]{x,y});}
 public void cameraMove(int id,float x,float y){float[] old=camera.get(id);if(old!=null&&Float.isFinite(x)&&Float.isFinite(y)){sink.camera(x-old[0],y-old[1]);old[0]=x;old[1]=y;}}
 public boolean stickDown(int id,float x,float y){if(stickPointer!=null&&!stickPointer.equals(id))return false;up(id);stickPointer=id;stickX=x;stickY=y;return true;}
 public void stickMove(int id,float x,float y,float radius){if(!Objects.equals(stickPointer,id)||radius<=0||!Float.isFinite(x)||!Float.isFinite(y))return;float dx=(x-stickX)/radius,dy=(y-stickY)/radius;axis(0,87,83,dy);axis(1,65,68,dx);}
 private void axis(int axis,int negative,int positive,float value){int key=value<-.22f?negative:value>.22f?positive:0;int old=joystick.getOrDefault(axis,0);if(key==old)return;int virtualId=Integer.MIN_VALUE+axis;keys.up(virtualId);if(key!=0){keys.down(virtualId,key);joystick.put(axis,key);}else joystick.remove(axis);}
 public void up(int id){keys.up(id);camera.remove(id);if(Objects.equals(stickPointer,id)){keys.up(Integer.MIN_VALUE);keys.up(Integer.MIN_VALUE+1);joystick.clear();stickPointer=null;}}
 public void releaseAll(){keys.releaseAll();camera.clear();joystick.clear();stickPointer=null;}
}
