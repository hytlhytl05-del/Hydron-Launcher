package com.hydron.launcher;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.file.Path;

/** Prepares only the official client JAR; no native renderer or game boot yet. */
final class ClientPreparation {
 static Path download(File files,String version,MicrosoftAuth.Session session,VerifiedFiles.Progress progress)throws Exception{
  if(session==null||!session.valid())throw new IOException("Sign in with an entitled Microsoft account first.");
  if(!version.matches("[A-Za-z0-9._-]{1,80}")||version.equals(".")||version.equals(".."))throw new IOException("Invalid version ID.");
  JSONArray entries=Versions.fetch(Versions.MANIFEST).getJSONArray("versions");
  JSONObject entry=null;
  for(int i=0;i<entries.length();i++){JSONObject v=entries.getJSONObject(i);if(version.equals(v.optString("id"))&&"release".equals(v.optString("type"))){entry=v;break;}}
  if(entry==null)throw new IOException("This version is not in Mojang's official release catalog. Select another version.");
  JSONObject metadata=Versions.fetch(entry.getString("url"));
  if(!version.equals(metadata.getString("id")))throw new IOException("Version metadata mismatch.");
  JSONObject client=metadata.getJSONObject("downloads").getJSONObject("client");
  long size=client.getLong("size");
  if(size<=0||size>1024L*1024*1024)throw new IOException("Unexpected client size.");
  Path root=new File(files,"game").toPath();
  Path destination=VerifiedFiles.safePath(root,"versions/"+version+"/"+version+".jar");
  if(!session.valid())throw new IOException("Microsoft session expired.");
  VerifiedFiles.fetch(new URL(client.getString("url")),destination,size,client.getString("sha1"),progress);
  return destination;
 }
}
