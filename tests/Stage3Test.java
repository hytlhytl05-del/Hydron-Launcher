import com.hydron.launcher.*;
import java.io.*;import java.nio.file.*;import java.util.*;import java.net.*;
public class Stage3Test{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("hydron-verify");Path f=VerifiedFiles.safePath(dir,"versions/test.jar");String sha="a9993e364706816aba3e25717850c26c9cd0d89d";byte[] abc="abc".getBytes();
  VerifiedFiles.store(new ByteArrayInputStream(abc),f,3,sha,null);check(VerifiedFiles.valid(f,3,sha));
  try{VerifiedFiles.store(new ByteArrayInputStream("bad".getBytes()),f,3,sha,null);throw new AssertionError();}catch(IOException expected){}check(VerifiedFiles.valid(f,3,sha));
  try{VerifiedFiles.safePath(dir,"../outside");throw new AssertionError();}catch(IOException expected){}
  try{VerifiedFiles.fetch(new URL("https://example.com/test"),f,3,sha,null);throw new AssertionError();}catch(IOException expected){}
  List<String> events=new ArrayList<>();TouchInput t=new TouchInput(new TouchInput.Sink(){public void key(int k,boolean p){events.add(k+":"+p);}public void camera(float x,float y){events.add(x+","+y);}});
  t.buttonDown(1,87);check(t.stickDown(2,100,100));t.stickMove(2,130,70,50);t.cameraDown(3,2,2);t.cameraMove(3,5,6);t.up(1);t.up(2);t.releaseAll();
  check(events.equals(List.of("87:true","68:true","3.0,4.0","87:false","68:false")));
  List<String> mouse=new ArrayList<>();TouchInput m=new TouchInput(new TouchInput.Sink(){public void key(int k,boolean p){throw new AssertionError("Mouse routed to keyboard");}public void camera(float x,float y){}public void mouse(int k,boolean p){mouse.add(k+":"+p);}});
  m.buttonDown(1,ControlMap.MOUSE_BASE);m.buttonDown(2,ControlMap.MOUSE_BASE);m.up(1);m.up(2);m.buttonDown(3,ControlMap.MOUSE_BASE+1);m.releaseAll();check(mouse.equals(List.of("0:true","0:false","1:true","1:false")));
  check(ControlMap.defaults().all().stream().anyMatch(c->c.key()==ControlMap.JOYSTICK));check(KeyboardKeys.contains(ControlMap.MOUSE_BASE));check(KeyboardKeys.contains(ControlMap.JOYSTICK));
  System.out.println("PASS: verified files, joystick, keyboard and mouse routing tests");
 }
}
