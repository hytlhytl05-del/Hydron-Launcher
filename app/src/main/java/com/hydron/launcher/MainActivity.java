package com.hydron.launcher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
 private static final int BG=0xff0b1222,CYAN=0xff29dbe5;
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private ControlMap controls;private TextView versionStatus,selectedVersion;private JSONArray catalog;
 private ElyAuth.Session elySession;private boolean offlineSelected=true;private boolean loggingIn=false;private boolean closed=false;
 private LinearLayout body;private Editor editor;private String selected="26.3";private boolean editing=false;
 private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);try{controls=loadControls();selected=getPreferences(0).getString("version","26.3");home();}catch(RuntimeException | LinkageError e){startupError(e);}}
 private void startupError(Throwable e){
  android.util.Log.e("HydronStartup","Unable to open launcher",e);
  ScrollView s=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(28),dp(20),dp(20));s.addView(l);
  TextView t=new TextView(this);t.setText("Hydron Launcher — Startup error\n"+e.getClass().getName()+": "+String.valueOf(e.getMessage()));t.setTextIsSelectable(true);l.addView(t);
  Button reset=new Button(this);reset.setText("Reset saved control layout and retry");reset.setOnClickListener(v->{getPreferences(0).edit().remove("controls").apply();recreate();});l.addView(reset);setContentView(s);
 }
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(10),dp(8),dp(10),dp(8));return t;}
 private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(0xffeffaff);b.setBackground(new PixelButton());b.setOnClickListener(v->r.run());return b;}
 private final class PixelButton extends android.graphics.drawable.Drawable{
  private final Paint paint=new Paint();
  @Override public void draw(Canvas c){Rect b=getBounds();float d=dp(2);paint.setColor(0xff10161b);c.drawRect(b.left,b.top,b.right,b.bottom,paint);paint.setColor(0xffa6b0b6);c.drawRect(b.left+d,b.top+d,b.right-d,b.bottom-d,paint);paint.setColor(0xff41494e);c.drawRect(b.left+d,b.top+d*3,b.right-d,b.bottom-d,paint);paint.setColor(0xff606c73);c.drawRect(b.left+d*2,b.top+d*2,b.right-d*2,b.bottom-d*3,paint);}
  @Override public void setAlpha(int a){paint.setAlpha(a);}
  @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
 private void add(LinearLayout to,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(4),dp(5),dp(4),dp(5));to.addView(v,p);}
 private void full(boolean on){if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(!on);WindowInsetsController c=getWindow().getInsetsController();if(c!=null){if(on){c.hide(WindowInsets.Type.systemBars());c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);}else c.show(WindowInsets.Type.systemBars());}}else getWindow().getDecorView().setSystemUiVisibility(on?5894:0);}
 private String localName(){return getPreferences(0).getString("offlineName","Player");}
 private String accountLabel(){return !offlineSelected&&elySession!=null?"Ely.by — "+elySession.name:"Offline — "+localName();}
 private void home(){
  editing=false;ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
  body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(14),dp(12),dp(14),dp(12));scroll.addView(body);setContentView(scroll);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView brand=text("H  HYDRON LAUNCHER",26,CYAN);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  top.addView(button(accountLabel(),this::accounts),new LinearLayout.LayoutParams(-2,dp(48)));add(body,top);
  LinearLayout panels=new LinearLayout(this);panels.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout left=new LinearLayout(this),right=new LinearLayout(this);left.setOrientation(1);right.setOrientation(1);
  panels.addView(left,new LinearLayout.LayoutParams(0,-2,1));panels.addView(right,new LinearLayout.LayoutParams(0,-2,1));add(body,panels);
  add(left,text("نسخة اختبار 0.4 — المحرك غير مدمج",15,0xffb9cbe0));
  add(left,button("Resource Packs — إدارة",this::packs));add(left,button("محرر الأزرار — إضافة / حذف / تغيير",this::edit));
  add(left,button("وضع الأداء — حالة الدعم",()->new AlertDialog.Builder(this).setTitle("الأداء").setMessage("FPS ودقة اللعبة وتخصيص RAM غير متاحة قبل دمج المحرك.").setPositiveButton("حسناً",null).show()));
  selectedVersion=text("Java  "+selected,23,0xffffffff);add(right,selectedVersion);add(right,button("اختيار الإصدار الرسمي",this::refreshVersions));versionStatus=text("لم تُجلب قائمة الإصدارات بعد",14,0xffb9cbe0);add(right,versionStatus);
  Button launch=button("تشغيل Minecraft — غير جاهز",()->{});launch.setEnabled(false);launch.setAlpha(.5f);add(right,launch);
  add(right,text("يلزم محرك Java وLWJGL متوافقان مع Android. الحساب المحلي أو Ely.by لا يثبت ملكية Minecraft.",14,0xffffcc8a));
  scroll.post(()->{if(!closed&&!editing)full(true);});
 }
 private void accounts(){
  new AlertDialog.Builder(this).setTitle("الحسابات — "+accountLabel()).setItems(new String[]{"Offline — ملف محلي","Ely.by — تسجيل الدخول","تسجيل خروج Ely.by"},(d,i)->{
   if(i==0)offlineDialog();
   else if(i==1)elyDialog();
   else{elySession=null;offlineSelected=true;home();toast("تم حذف جلسة Ely.by من ذاكرة التطبيق");}
  }).setNegativeButton("إغلاق",null).show();
 }
 private void offlineDialog(){
  EditText input=new EditText(this);input.setSingleLine(true);input.setText(localName());input.setHint("Player name");
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Offline — اسم الملف المحلي").setMessage("لإعدادات اللعب المحلي المسموح فقط، وليس بديلاً عن شراء اللعبة.").setView(input).setPositiveButton("حفظ",null).setNegativeButton("إلغاء",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{String n=input.getText().toString().trim();if(!n.matches("[A-Za-z0-9_]{3,16}")){input.setError("3–16 أحرف إنجليزية أو أرقام أو _");return;}getPreferences(0).edit().putString("offlineName",n).apply();offlineSelected=true;d.dismiss();home();}));d.show();
 }
 private void elyDialog(){
  if(loggingIn){toast("جاري تسجيل الدخول بالفعل");return;}
  if(elySession!=null){offlineSelected=false;home();return;}
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);
  EditText user=new EditText(this),password=new EditText(this),otp=new EditText(this);
  user.setHint("Ely.by email or username");user.setSingleLine(true);user.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
  password.setHint("Password");password.setSingleLine(true);password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  otp.setHint("2FA code (optional)");otp.setSingleLine(true);otp.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  for(EditText e:new EditText[]{user,password,otp}){e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);l.addView(e);}
  ScrollView s=new ScrollView(this);s.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("Ely.by").setMessage("يُرسل تسجيل الدخول مباشرة إلى Ely.by عبر HTTPS. كلمة المرور والجلسة لا تُحفظان على القرص.").setView(s).setPositiveButton("دخول",null).setNegativeButton("إلغاء",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{
   String u=user.getText().toString().trim(),p=password.getText().toString(),code=otp.getText().toString().trim();
   if(u.isEmpty()||p.isEmpty()){user.setError("أدخل بيانات الحساب");return;}
   if(!code.isEmpty()&&!code.matches("[0-9]{6}")){otp.setError("6 digits");return;}
   password.setText("");otp.setText("");d.dismiss();loggingIn=true;toast("جاري الاتصال بـ Ely.by");
   io.execute(()->{try{ElyAuth.Session session=ElyAuth.login(u,p,code);runOnUiThread(()->{if(closed)return;loggingIn=false;elySession=session;offlineSelected=false;home();toast("تم تسجيل الدخول إلى Ely.by");});}
    catch(Exception e){runOnUiThread(()->{if(closed)return;loggingIn=false;new AlertDialog.Builder(this).setTitle("تعذر تسجيل الدخول").setMessage(e instanceof ElyAuth.AuthException?e.getMessage():"تعذر الاتصال بخادم Ely.by. تحقق من الإنترنت.").setPositiveButton("إعادة المحاولة",(dd,ww)->elyDialog()).setNegativeButton("إغلاق",null).show();});}});
  }));d.show();
 }
 private void refreshVersions(){versionStatus.setText("جاري الاتصال بـ Mojang…");io.execute(()->{try{JSONObject json=Versions.fetch(Versions.MANIFEST);JSONArray a=json.getJSONArray("versions");runOnUiThread(()->{if(editing||isFinishing())return;catalog=a;versionStatus.setText("تم جلب "+a.length()+" إصداراً من المصدر الرسمي");chooseVersion();});}catch(Exception e){runOnUiThread(()->{if(!editing&&!isFinishing())versionStatus.setText("فشل جلب الإصدارات: "+e.getMessage());});}});}
 private void chooseVersion(){
  ArrayList<String> labels=new ArrayList<>();ArrayList<JSONObject> entries=new ArrayList<>();
  for(int i=0;i<catalog.length();i++){JSONObject v=catalog.optJSONObject(i);if(v!=null&&v.optString("type").equals("release")){labels.add(v.optString("id"));entries.add(v);}}
  new AlertDialog.Builder(this).setTitle("اختر الإصدار").setItems(labels.toArray(new String[0]),(d,i)->{
   selected=labels.get(i);getPreferences(0).edit().putString("version",selected).apply();selectedVersion.setText("Java  "+selected);String u=entries.get(i).optString("url");versionStatus.setText("جاري التحقق من متطلبات الإصدار…");
   io.execute(()->{try{JSONObject detail=Versions.fetch(u);JSONObject j=detail.optJSONObject("javaVersion");String msg="Java المطلوبة: "+(j==null?"غير محددة":j.optString("majorVersion"))+" | ملفات الإصدار متاحة في بيانات Mojang";runOnUiThread(()->{if(!editing&&selected.equals(labels.get(i)))versionStatus.setText(msg);});}catch(Exception e){runOnUiThread(()->{if(!editing)versionStatus.setText("تعذر جلب تفاصيل الإصدار: "+e.getMessage());});}});
  }).show();
 }
 private File packDir(){return new File(getFilesDir(),"game/resourcepacks");}
 private void packs(){
  File[] fs=packDir().listFiles((f,n)->n.endsWith(".zip"));if(fs==null)fs=new File[0];final File[] files=fs;String[] names=new String[fs.length];for(int i=0;i<fs.length;i++)names[i]=fs[i].getName();
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Resource Packs").setPositiveButton("استيراد ZIP",(d,w)->{Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("*/*");in.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(in,51);}).setNegativeButton("إغلاق",null);
  if(fs.length==0)b.setMessage("لا توجد حزم مستوردة. تخزّن الحزم في مجلد اللعبة الخاص بالتطبيق.");else b.setItems(names,(d,i)->new AlertDialog.Builder(this).setTitle(names[i]).setMessage("حذف الحزمة من مجلد اللعبة؟").setPositiveButton("حذف",(dd,w)->{if(!files[i].delete())toast("تعذر الحذف");packs();}).setNegativeButton("إلغاء",null).show());b.show();
 }
 @Override protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(r!=51||c!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();io.execute(()->{try{String name="pack.zip";try(Cursor cursor=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);}try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open file");File f=PackStore.install(in,packDir(),name);runOnUiThread(()->toast("تم استيراد "+f.getName()));}}catch(Exception e){runOnUiThread(()->toast("فشل الاستيراد: "+e.getMessage()));}});}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private ControlMap loadControls(){String raw=getPreferences(0).getString("controls",null);if(raw==null)return ControlMap.defaults();try{ControlMap m=new ControlMap();JSONArray a=new JSONArray(raw);for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);m.put(new ControlMap.Control(o.getString("id"),o.getString("label"),o.getInt("key"),(float)o.getDouble("x"),(float)o.getDouble("y"),(float)o.getDouble("size"),(float)o.getDouble("opacity")));}return m;}catch(Exception e){return ControlMap.defaults();}}
 private void save(){try{JSONArray a=new JSONArray();for(ControlMap.Control c:controls.all()){JSONObject o=new JSONObject();o.put("id",c.id());o.put("label",c.label());o.put("key",c.key());o.put("x",c.x());o.put("y",c.y());o.put("size",c.size());o.put("opacity",c.opacity());a.put(o);}getPreferences(0).edit().putString("controls",a.toString()).apply();}catch(Exception e){toast("تعذر الحفظ");}}
 private void edit(){editing=true;full(true);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(BG);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);for(View b:new View[]{button("+ زر",()->change(null)),button("افتراضي",()->{controls=ControlMap.defaults();save();editor.invalidate();}),button("حفظ وخروج",()->{save();full(false);home();})})bar.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));l.addView(bar);l.addView(text("اسحب الأزرار لتغيير مكانها • اضغط زرّاً لتعديله أو حذفه",14,0xffc4d6ed));editor=new Editor(this);l.addView(editor,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);}
 private void change(ControlMap.Control old){
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(18),0,dp(18),0);EditText label=new EditText(this);label.setHint("اسم الزر (مثلاً G)");label.setSingleLine();if(old!=null)label.setText(old.label());l.addView(label);
  List<KeyboardKeys.Key> keys=KeyboardKeys.all();Spinner key=new Spinner(this);String[] names=keys.stream().map(KeyboardKeys.Key::name).toArray(String[]::new);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);key.setAdapter(adapter);int initial=old==null?71:old.key();for(int i=0;i<keys.size();i++)if(keys.get(i).code()==initial){key.setSelection(i);break;}
  l.addView(text("وظيفة الزر — مفتاح الكيبورد",14,0xffffffff));l.addView(key);l.addView(text("الحجم",14,0xffffffff));SeekBar sz=new SeekBar(this);sz.setMax(26);sz.setProgress(old==null?6:Math.round(old.size()*100)-4);l.addView(sz);l.addView(text("الشفافية",14,0xffffffff));SeekBar op=new SeekBar(this);op.setMax(85);op.setProgress(old==null?50:Math.round(old.opacity()*100)-15);l.addView(op);
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(old==null?"إضافة زر":"تعديل زر").setView(l).setPositiveButton("حفظ",null).setNegativeButton("إلغاء",null);if(old!=null)b.setNeutralButton("حذف",(d,w)->{controls.remove(old.id());save();editor.invalidate();});AlertDialog dialog=b.create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{try{String s=label.getText().toString().trim();int k=keys.get(key.getSelectedItemPosition()).code();if(s.isEmpty())s=keys.get(key.getSelectedItemPosition()).name();controls.put(new ControlMap.Control(old==null?UUID.randomUUID().toString():old.id(),s,k,old==null?.5f:old.x(),old==null?.5f:old.y(),(sz.getProgress()+4)/100f,(op.getProgress()+15)/100f));save();editor.invalidate();dialog.dismiss();}catch(Exception e){label.setError("تعذر حفظ الزر");}}));dialog.show();
 }
 private class Editor extends View{
  private final Paint p=new Paint(3);private String active;private float x0,y0;private boolean moved;
  Editor(Context c){super(c);setContentDescription("محرر التحكم");}
  protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff101d2c);float min=Math.min(getWidth(),getHeight());p.setColor(0xff263a4e);p.setStrokeWidth(1);for(int i=1;i<10;i++){c.drawLine(getWidth()*i/10f,0,getWidth()*i/10f,getHeight(),p);c.drawLine(0,getHeight()*i/10f,getWidth(),getHeight()*i/10f,p);}for(ControlMap.Control b:controls.all()){float x=b.x()*getWidth(),y=b.y()*getHeight(),r=b.size()*min/2;p.setColor(0xff171d1d);p.setAlpha((int)(255*b.opacity()));c.drawRect(x-r,y-r,x+r,y+r,p);p.setColor(0xffa8b2a9);p.setAlpha((int)(255*b.opacity()));c.drawRect(x-r+dp(2),y-r+dp(2),x+r-dp(2),y+r-dp(2),p);p.setColor(0xff66766c);p.setAlpha((int)(255*b.opacity()));c.drawRect(x-r+dp(4),y-r+dp(4),x+r-dp(4),y+r-dp(5),p);p.setAlpha(255);p.setColor(0xff121b18);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(dp(10),r*.8f));c.drawText(b.label(),x,y-(p.ascent()+p.descent())/2,p);}}
  @Override public boolean onTouchEvent(MotionEvent e){float x=e.getX(),y=e.getY(),min=Math.min(getWidth(),getHeight());switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:active=null;moved=false;x0=x;y0=y;List<ControlMap.Control> cs=controls.all();for(int i=cs.size()-1;i>=0;i--){ControlMap.Control b=cs.get(i);float r=b.size()*min/2;if(Math.abs(x-b.x()*getWidth())<=r&&Math.abs(y-b.y()*getHeight())<=r){active=b.id();break;}}return true;case MotionEvent.ACTION_MOVE:if(active!=null){if(Math.hypot(x-x0,y-y0)>dp(5))moved=true;if(moved){controls.move(active,x/getWidth(),y/getHeight());invalidate();}}return true;case MotionEvent.ACTION_UP:if(active!=null){if(moved)save();else for(ControlMap.Control b:controls.all())if(b.id().equals(active)){change(b);break;}}active=null;performClick();return true;case MotionEvent.ACTION_CANCEL:if(moved)save();active=null;return true;}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
 @Override public void onBackPressed(){if(editing){save();full(false);home();}else super.onBackPressed();}
 @Override protected void onDestroy(){closed=true;elySession=null;io.shutdownNow();super.onDestroy();}
}
