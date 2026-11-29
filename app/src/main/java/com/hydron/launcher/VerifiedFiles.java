package com.hydron.launcher;
import java.io.*;import java.net.*;import java.nio.file.*;import java.security.*;import java.util.*;
public final class VerifiedFiles{
 private static final Set<String> HOSTS=new HashSet<>(Arrays.asList("piston-data.mojang.com","piston-meta.mojang.com","libraries.minecraft.net","resources.download.minecraft.net","launcher.mojang.com"));
 public interface Progress{void bytes(long completed,long total);}
 public static Path safePath(Path root,String relative)throws IOException{Path base=root.toAbsolutePath().normalize(),p=base.resolve(relative).normalize();if(relative.isBlank()||Paths.get(relative).isAbsolute()||p.equals(base)||!p.startsWith(base))throw new IOException("Invalid file path");return p;}
 static MessageDigest digest(){try{return MessageDigest.getInstance("SHA-1");}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 static String hex(byte[] data){StringBuilder out=new StringBuilder();for(byte b:data)out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
 static void validate(long size,String sha)throws IOException{if(size<0||sha==null||!sha.matches("(?i)[0-9a-f]{40}"))throw new IOException("Invalid expected file metadata");}
 public static boolean valid(Path file,long size,String sha)throws IOException{validate(size,sha);if(!Files.isRegularFile(file)||Files.size(file)!=size)return false;MessageDigest d=digest();try(InputStream in=Files.newInputStream(file)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}return hex(d.digest()).equalsIgnoreCase(sha);}
 public static void store(InputStream in,Path file,long size,String sha,Progress progress)throws IOException{
  validate(size,sha);Path destination=file.toAbsolutePath();Files.createDirectories(destination.getParent());Path tmp=Files.createTempFile(destination.getParent(),"hydron-",".part");
  try{MessageDigest d=digest();long count=0;try(OutputStream out=Files.newOutputStream(tmp)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");if(n>size-count)throw new IOException("Unexpected file length");out.write(b,0,n);d.update(b,0,n);count+=n;if(progress!=null)progress.bytes(count,size);}}
   if(count!=size||!hex(d.digest()).equalsIgnoreCase(sha))throw new IOException("Integrity check failed");
   try{Files.move(tmp,destination,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,destination,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(tmp);}
 }
 public static void fetch(URL url,Path file,long size,String sha,Progress progress)throws IOException{
  validate(size,sha);if(!"https".equals(url.getProtocol())||!HOSTS.contains(url.getHost())||url.getUserInfo()!=null||(url.getPort()!=-1&&url.getPort()!=443))throw new IOException("Untrusted source");
  if(valid(file,size,sha)){if(progress!=null)progress.bytes(size,size);return;}
  HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("Accept-Encoding","identity");
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream()){store(in,file,size,sha,progress);}}finally{c.disconnect();}
 }
}
