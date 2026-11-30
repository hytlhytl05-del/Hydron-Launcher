package com.hydron.launcher;

import android.os.Build;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.tukaani.xz.XZInputStream;

/** Pinned Android OpenJDK runtime. Not a Minecraft client or entitlement mechanism. */
final class RuntimeInstaller {
 static final String TAG="openjdk-2026.11.01-0456";
 static final String BASE="https://github.com/Project-crafting/openjdk-android-hostcraft/releases/download/"+TAG+"/";
 static final long MAX_EXPANDED=600L*1024*1024;
 interface Progress {void update(String message);}
 static File install(File files,Progress progress)throws Exception {
  String arch,sha;long size;
  if(Arrays.asList(Build.SUPPORTED_64_BIT_ABIS).contains("arm64-v8a")){
   arch="aarch64";sha="4e423dc5054e4afc7ef3fe4c64dedad78935361fecdebeef647b4ef8bbd88593";size=38005340L;
  }else if(Arrays.asList(Build.SUPPORTED_64_BIT_ABIS).contains("x86_64")){
   arch="x86_64";sha="5ae8fc8075e6d5dd39614f5f1f4c844e046c6ad389b85bba9ff511a470c90126";size=39010648L;
  }else throw new IOException("Java 25 probe supports 64-bit ARM and x86 only.");
  File base=new File(files,"runtime-"+TAG+"-"+arch);
  File home=new File(base,"java-25-openjdk");
  File marker=new File(base,"verified.sha256");
  if(home.isDirectory()&&new File(home,"lib/server/libjvm.so").isFile()&&marker.isFile()&&sha.equals(new String(Files.readAllBytes(marker.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim()))return home;
  if(files.getUsableSpace()<700L*1024*1024)throw new IOException("At least 700 MB free space required for installation.");
  File archive=File.createTempFile("java25-",".tar.xz",files);Path stage=Files.createTempDirectory(files.toPath(),"jre-stage-");
  try{
   URL u=new URL(BASE+"jre-25-"+arch+".tar.xz");HttpURLConnection c=null;
   for(int redirects=0;redirects<=5;redirects++){
    String host=u.getHost();
    if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null||!(host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")))throw new IOException("Unexpected download host");
    c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(30000);
    int status=c.getResponseCode();if(status==200)break;
    String loc=c.getHeaderField("Location");c.disconnect();c=null;
    if(status<300||status>399||loc==null)throw new IOException("Download HTTP "+status);
    u=new URL(u,loc);
   }
   if(c==null)throw new IOException("Too many redirects");
   MessageDigest md=MessageDigest.getInstance("SHA-256");long count=0;
   try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(archive)){
    byte[] b=new byte[65536];int n;long last=0;
    while((n=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();count+=n;if(count>size)throw new IOException("Archive too large");md.update(b,0,n);out.write(b,0,n);if(count-last>1024*1024){last=count;progress.update("Java 25: "+(100*count/size)+"%");}}
   }finally{c.disconnect();}
   StringBuilder hex=new StringBuilder();for(byte b:md.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
   if(count!=size||!sha.equals(hex.toString()))throw new IOException("Runtime SHA-256 mismatch");
   progress.update("Extracting verified OpenJDK...");
   unpack(archive,stage);
   Path runtime=stage.resolve("java-25-openjdk");
   if(!Files.isRegularFile(runtime.resolve("lib/server/libjvm.so"))||!Files.isRegularFile(runtime.resolve("lib/modules"))||!Files.isRegularFile(runtime.resolve("release")))throw new IOException("Incomplete JRE");
   Files.write(stage.resolve("verified.sha256"),sha.getBytes(java.nio.charset.StandardCharsets.UTF_8));
   if(base.exists())delete(base.toPath());
   Files.move(stage,base.toPath());return home;
  }finally{Files.deleteIfExists(archive.toPath());if(Files.exists(stage))delete(stage);}
 }
 static Path entryPath(Path root,String name)throws IOException{
  Path relative=Paths.get(name);Path result=root.resolve(relative).normalize();
  if(relative.isAbsolute()||!result.startsWith(root)||result.equals(root)||!result.startsWith(root.resolve("java-25-openjdk")))throw new IOException("Invalid archive path");
  return result;
 }
 static void unpack(File archive,Path stage)throws Exception{
  Map<Path,Path> links=new LinkedHashMap<>();long expanded=0;int entries=0;
  try(TarArchiveInputStream in=new TarArchiveInputStream(new XZInputStream(new BufferedInputStream(new FileInputStream(archive))))){
   TarArchiveEntry e;byte[] b=new byte[65536];
   while((e=in.getNextTarEntry())!=null){
    if(++entries>20000)throw new IOException("Too many archive entries");
    Path dst=entryPath(stage,e.getName());
    if(e.isSymbolicLink()||e.isLink()){
     Path target=e.isSymbolicLink()?dst.getParent().resolve(e.getLinkName()).normalize():entryPath(stage,e.getLinkName());
     if(!target.startsWith(stage.resolve("java-25-openjdk"))||links.containsKey(dst))throw new IOException("Unsafe runtime link");
     links.put(dst,target);continue;
    }
    if(e.isDirectory()){Files.createDirectories(dst);continue;}
    if(!e.isFile()||e.getSize()<0||e.getSize()>MAX_EXPANDED-expanded)throw new IOException("Invalid runtime entry");
    expanded+=e.getSize();Files.createDirectories(dst.getParent());
    try(OutputStream out=Files.newOutputStream(dst,StandardOpenOption.CREATE_NEW)){int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
    if(dst.getFileName().toString().endsWith(".so"))dst.toFile().setReadOnly();
   }
  }
  // All actual files are extracted before links; links cannot redirect writes.
  for(Map.Entry<Path,Path> l:links.entrySet()){
   Files.createDirectories(l.getKey().getParent());
   Files.createSymbolicLink(l.getKey(),l.getKey().getParent().relativize(l.getValue()));
  }
 }
 static void delete(Path root)throws IOException{
  try(java.util.stream.Stream<Path> s=Files.walk(root)){for(Path p:(Iterable<Path>)s.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}
 }
}
