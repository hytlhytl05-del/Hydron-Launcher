package com.hydron.launcher;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
final class ElyAuth {
 static final class Session {
  final String name,id,accessToken,clientToken;
  Session(String name,String id,String accessToken,String clientToken){this.name=name;this.id=id;this.accessToken=accessToken;this.clientToken=clientToken;}
 }
 static final class AuthException extends IOException{AuthException(String message){super(message);}}
 static Session login(String username,String password,String otp)throws Exception{
  String clientToken=UUID.randomUUID().toString();
  JSONObject payload=new JSONObject();
  payload.put("username",username);
  payload.put("password",otp.isEmpty()?password:password+":"+otp);
  payload.put("clientToken",clientToken);payload.put("requestUser",false);
  byte[] data=payload.toString().getBytes(StandardCharsets.UTF_8);
  HttpURLConnection c=(HttpURLConnection)new URL("https://authserver.ely.by/auth/authenticate").openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestMethod("POST");c.setDoOutput(true);
  c.setRequestProperty("Content-Type","application/json; charset=utf-8");c.setFixedLengthStreamingMode(data.length);
  try{
   try(OutputStream out=c.getOutputStream()){out.write(data);}
   int status=c.getResponseCode();
   if(status!=200){
    if(status==401||status==403)throw new AuthException("بيانات الحساب أو رمز التحقق غير صحيح، أو يتطلب الحساب رمز 2FA.");
    throw new AuthException("رفض خادم Ely.by تسجيل الدخول (HTTP "+status+").");
   }
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   try(InputStream in=c.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>1024*1024)throw new IOException("Response too large");bytes.write(b,0,n);}}
   JSONObject res=new JSONObject(bytes.toString("UTF-8"));JSONObject profile=res.getJSONObject("selectedProfile");
   String name=profile.getString("name"),id=profile.getString("id"),token=res.getString("accessToken");
   if(name.isEmpty()||id.isEmpty()||token.isEmpty()||!clientToken.equals(res.optString("clientToken")))throw new AuthException("استجابة غير مكتملة من Ely.by.");
   return new Session(name,id,token,clientToken);
  }finally{java.util.Arrays.fill(data,(byte)0);c.disconnect();}
 }
}
