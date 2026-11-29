import com.hydron.launcher.*;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
public class CoreTest{
 static void check(boolean b){if(!b)throw new AssertionError();}
 static byte[] zip(String name)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(out)){z.putNextEntry(new ZipEntry(name));z.write("{}".getBytes());z.closeEntry();}return out.toByteArray();}
 public static void main(String[] a)throws Exception{
  check(KeyboardKeys.all().stream().map(KeyboardKeys.Key::code).distinct().count()==KeyboardKeys.all().size());for(int i=65;i<=90;i++)check(KeyboardKeys.contains(i));for(int i=290;i<=314;i++)check(KeyboardKeys.contains(i));check(KeyboardKeys.contains(348));check(!KeyboardKeys.contains(0));
  ControlMap m=ControlMap.defaults();int n=m.all().size();m.put(new ControlMap.Control("new","F",70,.5f,.5f,.1f,.5f));check(m.all().size()==n+1);m.move("new",-5,9);var x=m.all().get(n);check(x.x()>=0&&x.y()<=1&&x.key()==70);m.remove("new");check(m.all().size()==n);
  List<String> log=new ArrayList<>();var router=new ControlMap.InputRouter((k,d)->log.add(k+":"+d));router.down(1,71);router.down(2,71);router.up(1);check(log.equals(List.of("71:true")));router.releaseAll();check(log.equals(List.of("71:true","71:false")));
  File dir=Files.createTempDirectory("packs").toFile();File f=PackStore.install(new ByteArrayInputStream(zip("pack.mcmeta")),dir,"../example.zip");check(f.getCanonicalFile().getParentFile().equals(dir.getCanonicalFile()));File f2=PackStore.install(new ByteArrayInputStream(zip("pack.mcmeta")),dir,"../example.zip");check(!f.equals(f2));boolean failed=false;try{PackStore.install(new ByteArrayInputStream(zip("wrong.txt")),dir,"bad.zip");}catch(IOException e){failed=true;}check(failed);check(Objects.requireNonNull(dir.list()).length==2);System.out.println("PASS: core control and pack tests");
 }
}
