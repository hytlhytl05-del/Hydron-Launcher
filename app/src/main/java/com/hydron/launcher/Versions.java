package com.hydron.launcher;
import org.json.*;import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;
final class Versions{
 static final String MANIFEST="https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
 static JSONObject fetch(String url)throws Exception{
  URL u=new URL(url);if(!u.getProtocol().equals("https")||!u.getHost().equals("piston-meta.mojang.com"))throw new IOException("Untrusted metadata host");
  HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(15000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[16384];int r;while((r=in.read(b))!=-1){if(out.size()+r>12*1024*1024)throw new IOException("Metadata too large");out.write(b,0,r);}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}finally{c.disconnect();}
 }
}
