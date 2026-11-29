package com.hydron.launcher;
import java.util.*;
public final class KeyboardKeys{
 public static final class Key{private final int code;private final String name;public Key(int code,String name){this.code=code;this.name=name;}public int code(){return code;}public String name(){return name;}}
 private static final List<Key> KEYS=make();
 private static List<Key> make(){
  List<Key> k=new ArrayList<>();add(k,32,"Space");add(k,39,"Apostrophe");add(k,44,"Comma");add(k,45,"Minus");add(k,46,"Period");add(k,47,"Slash");
  for(int i=0;i<10;i++)add(k,48+i,""+i);
  add(k,59,"Semicolon");add(k,61,"Equal");for(int i=0;i<26;i++)add(k,65+i,""+(char)('A'+i));
  add(k,91,"Left bracket");add(k,92,"Backslash");add(k,93,"Right bracket");add(k,96,"Grave accent");add(k,161,"World 1");add(k,162,"World 2");
  String[] nav={"Escape","Enter","Tab","Backspace","Insert","Delete","Right","Left","Down","Up","Page Up","Page Down","Home","End"};for(int i=0;i<nav.length;i++)add(k,256+i,nav[i]);
  String[] locks={"Caps Lock","Scroll Lock","Num Lock","Print Screen","Pause"};for(int i=0;i<locks.length;i++)add(k,280+i,locks[i]);
  for(int i=0;i<25;i++)add(k,290+i,"F"+(i+1));for(int i=0;i<10;i++)add(k,320+i,"Numpad "+i);
  String[] kp={"Numpad decimal","Numpad divide","Numpad multiply","Numpad subtract","Numpad add","Numpad enter","Numpad equal"};for(int i=0;i<kp.length;i++)add(k,330+i,kp[i]);
  String[] mod={"Left Shift","Left Ctrl","Left Alt","Left Super","Right Shift","Right Ctrl","Right Alt","Right Super","Menu"};for(int i=0;i<mod.length;i++)add(k,340+i,mod[i]);add(k,ControlMap.JOYSTICK,"Joystick (WASD)");for(int i=0;i<8;i++)add(k,ControlMap.MOUSE_BASE+i,i==0?"Mouse left — Attack":i==1?"Mouse right — Use":i==2?"Mouse middle":"Mouse "+(i+1));return Collections.unmodifiableList(k);
 }
 private static void add(List<Key> list,int code,String name){list.add(new Key(code,name));}
 public static List<Key> all(){return KEYS;}
 public static boolean contains(int code){return KEYS.stream().anyMatch(k->k.code()==code);}
}
