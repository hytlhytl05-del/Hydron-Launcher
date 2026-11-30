package com.hydron.launcher;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import android.os.SystemClock;

/** Microsoft public-client device authorization. Credentials stay on Microsoft pages.
 * Requires Hydron's own registered, Minecraft-approved public client ID. */
final class MicrosoftAuth {
 static final String OAUTH="https://login.microsoftonline.com/consumers/oauth2/v2.0/";
 static final String MC="https://api.minecraftservices.com/";
 static final class AuthError extends IOException { AuthError(String message){super(message);} }
 static final class Session {
  final String name,id,token; final long expires;
  Session(String n,String i,String t,long e){name=n;id=i;token=t;expires=e;}
  boolean valid(){return SystemClock.elapsedRealtime()<expires;}
 }
 static final class Device {
  final String code,user,uri;final long expires;final int interval;
  Device(JSONObject o)throws Exception{
   code=o.getString("device_code");user=o.getString("user_code");
   URL url=new URL(o.getString("verification_uri"));
   if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||
      (url.getPort()!=-1&&url.getPort()!=443)||
      !(url.getHost().equalsIgnoreCase("microsoft.com")||url.getHost().equalsIgnoreCase("www.microsoft.com")||url.getHost().equalsIgnoreCase("login.microsoftonline.com")||url.getHost().equalsIgnoreCase("login.live.com")))
    throw new AuthError("Microsoft verification address was unexpected.");
   uri=url.toExternalForm();
   expires=SystemClock.elapsedRealtime()+1000L*Math.min(1800,Math.max(1,o.getInt("expires_in")));
   interval=Math.max(1,o.optInt("interval",5));
  }
 }
 static final class Response {
  final int status;final JSONObject data;
  Response(int s,JSONObject d){status=s;data=d;}
 }
 static String form(String... args)throws Exception{
  StringBuilder b=new StringBuilder();
  for(int i=0;i<args.length;i+=2){if(i>0)b.append('&');b.append(URLEncoder.encode(args[i],"UTF-8")).append('=').append(URLEncoder.encode(args[i+1],"UTF-8"));}
  return b.toString();
 }
 static Response request(String address,String contentType,String body,String bearer)throws Exception{
  if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");
  HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);
  c.setRequestProperty("Accept","application/json");
  if(bearer!=null)c.setRequestProperty("Authorization","Bearer "+bearer);
  try{
   if(body!=null){byte[] bytes=body.getBytes(StandardCharsets.UTF_8);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type",contentType);c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}finally{java.util.Arrays.fill(bytes,(byte)0);}}
   int status=c.getResponseCode();InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();
   if(stream==null)return new Response(status,new JSONObject());
   try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[4096];int n;
    while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");if(out.size()+n>1024*1024)throw new AuthError("Authentication response too large.");out.write(buf,0,n);}
    JSONObject data;try{data=new JSONObject(out.toString("UTF-8"));}catch(JSONException ex){data=new JSONObject();}
    return new Response(status,data);
   }
  }finally{c.disconnect();}
 }
 static JSONObject success(Response r,String stage)throws AuthError{
  if(r.status<200||r.status>=300){
   if(stage.equals("Minecraft")&&r.status==403)throw new AuthError("Minecraft rejected this app registration (HTTP 403). Hydron requires its own approved client ID.");
   if(stage.equals("Xbox XSTS"))throw new AuthError("Xbox authorization refused. Check account and family permissions in your Microsoft account.");
   if(stage.equals("Minecraft profile")&&r.status==404)throw new AuthError("No Minecraft Java profile found. A valid Java Edition entitlement and profile are required.");
   throw new AuthError(stage+" failed (HTTP "+r.status+").");
  }
  return r.data;
 }
 static Device begin(String id)throws Exception{
  if(!id.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new AuthError("Invalid application client ID.");
  return new Device(success(request(OAUTH+"devicecode","application/x-www-form-urlencoded",form("client_id",id,"scope","XboxLive.signin"),null),"Microsoft device authorization"));
 }
 static JSONObject post(String url,JSONObject body,String stage)throws Exception{
  return success(request(url,"application/json",body.toString(),null),stage);
 }
 static Session complete(String id,Device device)throws Exception{
  int interval=device.interval;String msa=null;
  while(SystemClock.elapsedRealtime()<device.expires){
   Thread.sleep(interval*1000L);
   if(SystemClock.elapsedRealtime()>=device.expires)break;
   Response r=request(OAUTH+"token","application/x-www-form-urlencoded",form("client_id",id,"grant_type","urn:ietf:params:oauth:grant-type:device_code","device_code",device.code),null);
   if(r.status==200){msa=r.data.getString("access_token");break;}
   String error=r.data.optString("error");
   if("authorization_pending".equals(error))continue;
   if("slow_down".equals(error)||r.status==429){interval=Math.min(120,interval+5);continue;}
   throw new AuthError("Microsoft sign-in was cancelled, expired, or refused (HTTP "+r.status+").");
  }
  if(msa==null)throw new AuthError("Microsoft sign-in expired.");
  JSONObject xbl=post("https://user.auth.xboxlive.com/user/authenticate",
   new JSONObject().put("Properties",new JSONObject().put("AuthMethod","RPS").put("SiteName","user.auth.xboxlive.com").put("RpsTicket","d="+msa)).put("RelyingParty","http://auth.xboxlive.com").put("TokenType","JWT"),"Xbox Live");
  JSONObject xsts=post("https://xsts.auth.xboxlive.com/xsts/authorize",
   new JSONObject().put("Properties",new JSONObject().put("SandboxId","RETAIL").put("UserTokens",new JSONArray().put(xbl.getString("Token")))).put("RelyingParty","rp://api.minecraftservices.com/").put("TokenType","JWT"),"Xbox XSTS");
  String uhs=xsts.getJSONObject("DisplayClaims").getJSONArray("xui").getJSONObject(0).getString("uhs");
  JSONObject mc=post(MC+"authentication/login_with_xbox",new JSONObject().put("identityToken","XBL3.0 x="+uhs+";"+xsts.getString("Token")),"Minecraft");
  String token=mc.getString("access_token");
  long expires=SystemClock.elapsedRealtime()+Math.max(0,mc.optLong("expires_in",0)-60)*1000L;
  JSONObject ent=success(request(MC+"entitlements/mcstore",null,null,token),"Minecraft entitlement");
  JSONArray items=ent.getJSONArray("items");boolean javaEntitlement=false;
  for(int i=0;i<items.length();i++){String n=items.getJSONObject(i).optString("name");if(n.equals("product_minecraft")||n.equals("game_minecraft"))javaEntitlement=true;}
  if(!javaEntitlement)throw new AuthError("Minecraft Java entitlement could not be verified.");
  JSONObject profile=success(request(MC+"minecraft/profile",null,null,token),"Minecraft profile");
  String name=profile.getString("name"),uuid=profile.getString("id");
  if(!name.matches("[A-Za-z0-9_]{1,16}")||!uuid.matches("(?i)[0-9a-f]{32}")||token.isEmpty()||expires<=SystemClock.elapsedRealtime())throw new AuthError("Invalid Minecraft profile or expired session.");
  return new Session(name,uuid,token,expires);
 }
}
