package com.hydron.launcher;
import java.util.*;
public final class ControlMap {
 public static final int JOYSTICK=1000, MOUSE_BASE=1001;
 public static boolean isMouse(int code){return code>=MOUSE_BASE&&code<MOUSE_BASE+8;}
 public static final class Control{
  private final String id,label;private final int key;private final float x,y,size,opacity;
  public Control(String id,String label,int key,float x,float y,float size,float opacity){
   this.id=Objects.requireNonNull(id);this.label=Objects.requireNonNull(label);
   if(id.trim().isEmpty()||label.trim().isEmpty()||key<0||!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(size)||!Float.isFinite(opacity))throw new IllegalArgumentException("Invalid control");
   this.key=key;this.size=Math.max(.04f,Math.min(.30f,size));this.x=Math.max(this.size/2,Math.min(1-this.size/2,x));this.y=Math.max(this.size/2,Math.min(1-this.size/2,y));this.opacity=Math.max(.15f,Math.min(1,opacity));
  }
  public String id(){return id;}public String label(){return label;}public int key(){return key;}public float x(){return x;}public float y(){return y;}public float size(){return size;}public float opacity(){return opacity;}
 }
 private final LinkedHashMap<String,Control> items=new LinkedHashMap<>();
 public void put(Control c){items.put(c.id(),c);}
 public void remove(String id){items.remove(id);}
 public List<Control> all(){return new ArrayList<>(items.values());}
 public void clear(){items.clear();}
 public void move(String id,float x,float y){Control c=items.get(id);if(c!=null)put(new Control(id,c.label(),c.key(),x,y,c.size(),c.opacity()));}
 public static ControlMap defaults(){
  ControlMap m=new ControlMap();
  m.put(new Control("stick","Joystick",JOYSTICK,.14f,.73f,.30f,.65f));
  m.put(new Control("jump","↑",32,.92f,.45f,.15f,.75f));
  m.put(new Control("sneak","↓",340,.92f,.66f,.15f,.75f));
  m.put(new Control("sprint",">>",341,.80f,.55f,.15f,.75f));
  m.put(new Control("g","G",71,.70f,.84f,.15f,.75f));
  m.put(new Control("attack","⚔",MOUSE_BASE,.82f,.84f,.15f,.75f));
  m.put(new Control("use","＋",MOUSE_BASE+1,.94f,.84f,.15f,.75f));
  m.put(new Control("inventory","E",69,.52f,.10f,.11f,.75f));
  m.put(new Control("camera","F5",294,.43f,.10f,.11f,.75f));
  m.put(new Control("chat","T",84,.60f,.10f,.11f,.75f));
  m.put(new Control("menu","☰",256,.68f,.10f,.11f,.75f));return m;
 }
 public interface InputSink{void key(int glfwKey,boolean pressed);}
 public static final class InputRouter{
  private final InputSink sink;private final Map<Integer,Integer> pointers=new HashMap<>(),held=new HashMap<>();
  public InputRouter(InputSink sink){this.sink=Objects.requireNonNull(sink);}
  public void down(int pointer,int key){up(pointer);pointers.put(pointer,key);int n=held.getOrDefault(key,0);held.put(key,n+1);if(n==0)sink.key(key,true);}
  public void up(int pointer){Integer k=pointers.remove(pointer);if(k==null)return;int n=held.get(k)-1;if(n==0){held.remove(k);sink.key(k,false);}else held.put(k,n);}
  public void releaseAll(){for(int p:new ArrayList<>(pointers.keySet()))up(p);}
 }
}
