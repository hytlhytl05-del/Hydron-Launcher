package com.hydron.launcher;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
public final class PackStore{
 private static final long MAX=512L*1024*1024;
 public static File install(InputStream in,File dir,String name)throws IOException{
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create folder");
  name=name.replaceAll("[^\\p{L}\\p{N}._ -]","_");
  if(name.length()>100)name=name.substring(0,100);
  if(name.isBlank()||name.equals(".")||name.equals(".."))name="pack";
  if(!name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"))name+=".zip";
  File temp=File.createTempFile("import-",".part",dir);
  try{
   try(OutputStream out=new FileOutputStream(temp)){byte[] b=new byte[65536];long n=0;int r;while((r=in.read(b))!=-1){n+=r;if(n>MAX)throw new IOException("Pack exceeds 512 MB");out.write(b,0,r);}}
   try(ZipFile z=new ZipFile(temp)){ZipEntry e=z.getEntry("pack.mcmeta");if(e==null||e.isDirectory()||e.getSize()>1024*1024)throw new IOException("Missing or invalid root pack.mcmeta");}
   File dest=new File(dir,name);int i=1;while(dest.exists())dest=new File(dir,name.substring(0,name.length()-4)+"-"+(i++)+".zip");Files.move(temp.toPath(),dest.toPath());return dest;
  }finally{Files.deleteIfExists(temp.toPath());}
 }
}
