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
 private MicrosoftAuth.Session microsoftSession;private boolean microsoftSelected;private Future<?> microsoftJob;private int authGeneration;private ElyAuth.Session elySession;private boolean offlineSelected=true;private boolean loggingIn=false;private boolean closed=false;
 private LinearLayout body;private Editor editor;private String selected="26.3";private boolean editing=false;private boolean testing=false;
 private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);try{controls=loadControls();selected=getPreferences(0).getString("version","26.3");accountStart();}catch(RuntimeException | LinkageError e){startupError(e);}}
 private void startupError(Throwable e){
  android.util.Log.e("HydronStartup","Unable to open launcher",e);
  ScrollView s=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(28),dp(20),dp(20));s.addView(l);
  TextView t=new TextView(this);t.setText("Hydron Launcher — Startup error\n"+e.getClass().getName()+": "+String.valueOf(e.getMessage()));t.setTextIsSelectable(true);l.addView(t);
  Button reset=new Button(this);reset.setText("Reset saved control layout and retry");reset.setOnClickListener(v->{getPreferences(0).edit().remove("controlsV5").apply();recreate();});l.addView(reset);setContentView(s);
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
 private String accountLabel(){if(microsoftSelected&&microsoftSession!=null&&microsoftSession.valid())return "Microsoft — "+microsoftSession.name;return !offlineSelected&&elySession!=null?"Ely.by — "+elySession.name:"Offline — "+localName();}
 private void home(){
  editing=false;testing=false;ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
  body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(14),dp(12),dp(14),dp(12));scroll.addView(body);setContentView(scroll);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView brand=text("H  HYDRON LAUNCHER",26,CYAN);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  top.addView(button(accountLabel(),this::accounts),new LinearLayout.LayoutParams(-2,dp(48)));add(body,top);
  LinearLayout panels=new LinearLayout(this);panels.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout left=new LinearLayout(this),right=new LinearLayout(this);left.setOrientation(1);right.setOrientation(1);
  panels.addView(left,new LinearLayout.LayoutParams(0,-2,1));panels.addView(right,new LinearLayout.LayoutParams(0,-2,1));add(body,panels);
  add(left,text("نسخة 0.6 — اختبار المحرك",15,0xffb9cbe0));
  add(left,button("اختبار Java 25 والرسوميات",()->startActivity(new Intent(this,EngineActivity.class))));
  add(left,button("Resource Packs — إدارة",this::packs));add(left,button("محرر الأزرار — إضافة / حذف / تغيير",this::edit));
  add(left,button("وضع الأداء — حالة الدعم",()->new AlertDialog.Builder(this).setTitle("الأداء").setMessage("FPS ودقة اللعبة وتخصيص RAM غير متاحة قبل دمج المحرك.").setPositiveButton("حسناً",null).show()));
  selectedVersion=text("Java  "+selected,23,0xffffffff);add(right,selectedVersion);add(right,button("اختيار الإصدار الرسمي",this::refreshVersions));versionStatus=text("لم تُجلب قائمة الإصدارات بعد",14,0xffb9cbe0);add(right,versionStatus);
  Button prepare=button("تنزيل ملف Minecraft الرسمي والتحقق منه",this::prepareClient);prepare.setEnabled(microsoftSelected&&microsoftSession!=null&&microsoftSession.valid());add(right,prepare);
  Button launch=button("تشغيل Minecraft — المحرك غير جاهز",()->{});launch.setEnabled(false);launch.setAlpha(.5f);add(right,launch);
  add(right,text("يلزم محرك Java وLWJGL متوافقان مع Android. الحساب المحلي أو Ely.by لا يثبت ملكية Minecraft.",14,0xffffcc8a));
  scroll.post(()->{if(!closed&&!editing)full(true);});
 }
 private void accountStart(){
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);
  l.setBackgroundColor(BG);l.setPadding(dp(24),dp(16),dp(24),dp(16));
  add(l,text("H  HYDRON LAUNCHER",26,CYAN));
  add(l,text("اختر نوع الحساب للمتابعة",18,0xffeffaff));
  add(l,button("Offline — ملف محلي",this::offlineDialog));
  add(l,button("Ely.by — تسجيل الدخول",this::elyDialog));
  add(l,button("Microsoft — Minecraft Java",this::microsoftDialog));
  add(l,text("تسجيل Microsoft يحتاج معرّف التطبيق المعتمد. المحرك الكامل قيد التطوير.",14,0xffffcc8a));
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(l);setContentView(scroll);full(true);
 }
 private void accounts(){
  new AlertDialog.Builder(this).setTitle("الحسابات — "+accountLabel()).setItems(new String[]{"Offline — ملف محلي","Ely.by — تسجيل الدخول","Microsoft — Minecraft Java","تسجيل خروج"},(d,i)->{
   if(i==0)offlineDialog();
   else if(i==1)elyDialog();
   else if(i==2)microsoftDialog();
   else{elySession=null;microsoftSession=null;microsoftSelected=false;offlineSelected=true;home();toast("تم حذف الجلسات من ذاكرة التطبيق");}
  }).setNegativeButton("إغلاق",null).show();
 }
 private void offlineDialog(){
  if(loggingIn){toast("أنهِ تسجيل الدخول الجاري أولاً");return;}
  EditText input=new EditText(this);input.setSingleLine(true);input.setText(localName());input.setHint("Player name");
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Offline — اسم الملف المحلي").setMessage("لإعدادات اللعب المحلي المسموح فقط، وليس بديلاً عن شراء اللعبة.").setView(input).setPositiveButton("حفظ",null).setNegativeButton("إلغاء",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{String n=input.getText().toString().trim();if(!n.matches("[A-Za-z0-9_]{3,16}")){input.setError("3–16 أحرف إنجليزية أو أرقام أو _");return;}getPreferences(0).edit().putString("offlineName",n).apply();microsoftSelected=false;offlineSelected=true;d.dismiss();home();}));d.show();
 }
 private void elyDialog(){
  if(loggingIn){toast("جاري تسجيل الدخول بالفعل");return;}
  if(elySession!=null){microsoftSelected=false;offlineSelected=false;home();return;}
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
   io.execute(()->{try{ElyAuth.Session session=ElyAuth.login(u,p,code);runOnUiThread(()->{if(closed)return;loggingIn=false;elySession=session;microsoftSelected=false;offlineSelected=false;home();toast("تم تسجيل الدخول إلى Ely.by");});}
    catch(Exception e){runOnUiThread(()->{if(closed)return;loggingIn=false;new AlertDialog.Builder(this).setTitle("تعذر تسجيل الدخول").setMessage(e instanceof ElyAuth.AuthException?e.getMessage():"تعذر الاتصال بخادم Ely.by. تحقق من الإنترنت.").setPositiveButton("إعادة المحاولة",(dd,ww)->elyDialog()).setNegativeButton("إغلاق",null).show();});}});
  }));d.show();
 }
 private void microsoftDialog(){
  if(loggingIn){toast("جاري تسجيل الدخول بالفعل");return;}
  if(microsoftSession!=null&&microsoftSession.valid()){microsoftSelected=true;home();return;}
  EditText id=new EditText(this);id.setSingleLine(true);id.setHint("Application (client) ID");
  id.setText(getPreferences(0).getString("microsoftClientId",""));
  AlertDialog config=new AlertDialog.Builder(this).setTitle("Microsoft — Minecraft Java")
   .setMessage("أدخل معرّف تطبيق Hydron العام المعتمد لخدمات Minecraft. سيتم إدخال كلمة المرور فقط في صفحة Microsoft الرسمية.")
   .setView(id).setPositiveButton("متابعة",null).setNegativeButton("إلغاء",null).create();
  config.setOnShowListener(v->config.getButton(-1).setOnClickListener(w->{
   String client=id.getText().toString().trim();
   if(!client.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")){id.setError("معرّف التطبيق غير صحيح");return;}
   getPreferences(0).edit().putString("microsoftClientId",client).apply();config.dismiss();startMicrosoft(client);
  }));config.show();
 }
 private void startMicrosoft(String client){
  loggingIn=true;final int generation=++authGeneration;
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Microsoft — Minecraft Java").setMessage("جاري طلب رمز تسجيل الدخول من Microsoft…")
   .setPositiveButton("فتح Microsoft",null).setNeutralButton("نسخ الرمز",null).setNegativeButton("إلغاء",null).create();
  dialog.setOnDismissListener(d->{if(authGeneration==generation){authGeneration++;loggingIn=false;if(microsoftJob!=null)microsoftJob.cancel(true);}});
  dialog.show();dialog.getButton(-1).setEnabled(false);dialog.getButton(-3).setEnabled(false);
  microsoftJob=io.submit(()->{
   try{
    MicrosoftAuth.Device code=MicrosoftAuth.begin(client);
    runOnUiThread(()->{if(closed||generation!=authGeneration)return;
     dialog.setMessage("أدخل الرمز على صفحة Microsoft الرسمية فقط: "+code.user+"\nلا تشارك هذا الرمز مع أي شخص.");
     dialog.getButton(-1).setEnabled(true);dialog.getButton(-3).setEnabled(true);
     dialog.getButton(-1).setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(code.uri)));}catch(ActivityNotFoundException e){toast("لا يوجد متصفح متاح");}});
     dialog.getButton(-3).setOnClickListener(v->{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText("Microsoft",code.user));});
    });
    MicrosoftAuth.Session session=MicrosoftAuth.complete(client,code);
    runOnUiThread(()->{if(closed||generation!=authGeneration)return;authGeneration++;loggingIn=false;microsoftSession=session;microsoftSelected=true;dialog.dismiss();home();toast("تم التحقق من حساب Minecraft Java");});
   }catch(Exception e){runOnUiThread(()->{if(closed||generation!=authGeneration)return;authGeneration++;loggingIn=false;dialog.dismiss();
    new AlertDialog.Builder(this).setTitle("تعذر تسجيل Microsoft").setMessage(e instanceof MicrosoftAuth.AuthError?e.getMessage():"تعذر إكمال تسجيل الدخول. تحقق من الاتصال وإعدادات التطبيق.").setPositiveButton("حسناً",null).show();});}
  });
 }
 private void prepareClient(){
  if(!microsoftSelected||microsoftSession==null||!microsoftSession.valid()){microsoftDialog();return;}
  final String version=selected;final MicrosoftAuth.Session session=microsoftSession;
  new AlertDialog.Builder(this).setTitle("تنزيل Minecraft "+version).setMessage("ينزّل ملف اللعبة الرسمي ويتحقق من SHA-1. قد يستهلك عشرات الميغابايت؛ يفضّل Wi-Fi. لا يشغّل اللعبة بعد.")
   .setPositiveButton("تنزيل",(d,w)->{
    versionStatus.setText("جاري تنزيل ملف اللعبة الرسمي…");
    io.execute(()->{try{
     final int[] last={-1};
     ClientPreparation.download(getFilesDir(),version,session,(done,total)->{int percent=(int)(100L*done/total);if(percent!=last[0]){last[0]=percent;runOnUiThread(()->{if(!closed&&!editing&&version.equals(selected))versionStatus.setText("Minecraft JAR: "+percent+"%");});}});
     runOnUiThread(()->{if(!closed&&!editing&&version.equals(selected))versionStatus.setText("تم تنزيل ملف اللعبة والتحقق منه. المحرك الكامل غير جاهز.");});
    }catch(Exception e){runOnUiThread(()->{if(!closed&&!editing&&version.equals(selected))versionStatus.setText("تعذر التحضير: "+e.getMessage());});}});
   }).setNegativeButton("إلغاء",null).show();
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
 private ControlMap loadControls(){String raw=getPreferences(0).getString("controlsV5",null);if(raw==null)return ControlMap.defaults();try{ControlMap m=new ControlMap();JSONArray a=new JSONArray(raw);for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);m.put(new ControlMap.Control(o.getString("id"),o.getString("label"),o.getInt("key"),(float)o.getDouble("x"),(float)o.getDouble("y"),(float)o.getDouble("size"),(float)o.getDouble("opacity")));}return m;}catch(Exception e){return ControlMap.defaults();}}
 private void save(){try{JSONArray a=new JSONArray();for(ControlMap.Control c:controls.all()){JSONObject o=new JSONObject();o.put("id",c.id());o.put("label",c.label());o.put("key",c.key());o.put("x",c.x());o.put("y",c.y());o.put("size",c.size());o.put("opacity",c.opacity());a.put(o);}getPreferences(0).edit().putString("controlsV5",a.toString()).apply();}catch(Exception e){toast("تعذر الحفظ");}}
 private void edit(){editing=true;testing=false;full(true);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(BG);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);for(View b:new View[]{button("+ زر",()->change(null)),button("افتراضي",()->{controls=ControlMap.defaults();save();editor.invalidate();}),button("اختبار اللمس",this::testControls),button("حفظ وخروج",()->{save();full(false);home();})})bar.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));l.addView(bar);l.addView(text("اسحب الأزرار لتغيير مكانها • اضغط زرّاً لتعديله أو حذفه",14,0xffc4d6ed));editor=new Editor(this);l.addView(editor,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);}
 private void change(ControlMap.Control old){
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(18),0,dp(18),0);EditText label=new EditText(this);label.setHint("اسم الزر (مثلاً G)");label.setSingleLine();if(old!=null)label.setText(old.label());l.addView(label);
  List<KeyboardKeys.Key> keys=KeyboardKeys.all();Spinner key=new Spinner(this);String[] names=keys.stream().map(KeyboardKeys.Key::name).toArray(String[]::new);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);key.setAdapter(adapter);int initial=old==null?71:old.key();for(int i=0;i<keys.size();i++)if(keys.get(i).code()==initial){key.setSelection(i);break;}
  l.addView(text("وظيفة الزر — كيبورد / ماوس / جويستيك",14,0xffffffff));l.addView(key);l.addView(text("الحجم",14,0xffffffff));SeekBar sz=new SeekBar(this);sz.setMax(26);sz.setProgress(old==null?6:Math.round(old.size()*100)-4);l.addView(sz);l.addView(text("الشفافية",14,0xffffffff));SeekBar op=new SeekBar(this);op.setMax(85);op.setProgress(old==null?50:Math.round(old.opacity()*100)-15);l.addView(op);
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(old==null?"إضافة زر":"تعديل زر").setView(l).setPositiveButton("حفظ",null).setNegativeButton("إلغاء",null);if(old!=null)b.setNeutralButton("حذف",(d,w)->{controls.remove(old.id());save();editor.invalidate();});AlertDialog dialog=b.create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{try{String s=label.getText().toString().trim();int k=keys.get(key.getSelectedItemPosition()).code();if(s.isEmpty())s=keys.get(key.getSelectedItemPosition()).name();controls.put(new ControlMap.Control(old==null?UUID.randomUUID().toString():old.id(),s,k,old==null?.5f:old.x(),old==null?.5f:old.y(),(sz.getProgress()+4)/100f,(op.getProgress()+15)/100f));save();editor.invalidate();dialog.dismiss();}catch(Exception e){label.setError("تعذر حفظ الزر");}}));dialog.show();
 }
 private void crosshair(Canvas c,Paint p){float x=c.getWidth()/2f,y=c.getHeight()/2f,r=dp(9);p.setColor(0xff000000);p.setStrokeWidth(dp(4));c.drawLine(x-r,y,x+r,y,p);c.drawLine(x,y-r,x,y+r,p);p.setColor(0xffffffff);p.setStrokeWidth(dp(2));c.drawLine(x-r,y,x+r,y,p);c.drawLine(x,y-r,x,y+r,p);}
 private void pixel(Canvas c,Paint p,float x,float y,float r,float opacity){
  float d=Math.max(1,r*.10f);int a=(int)(opacity*255);
  p.setColor(0xff131b18);p.setAlpha(a);c.drawRect(x-r+d,y-r,x+r-d,y+r,p);c.drawRect(x-r,y-r+d,x+r,y+r-d,p);
  p.setColor(0xffa9b4a9);p.setAlpha(a);c.drawRect(x-r+d,y-r+d,x+r-d,y+r-d,p);
  p.setColor(0xff4b594e);p.setAlpha(a);c.drawRect(x-r+d,y-r+3*d,x+r-d,y+r-d,p);
  p.setColor(0xff7b8d7d);p.setAlpha(a);c.drawRect(x-r+2*d,y-r+2*d,x+r-2*d,y+r-3*d,p);p.setAlpha(255);
 }
 private void drawControl(Canvas c,Paint p,ControlMap.Control b,float dx,float dy,boolean pressed,int w,int h){
  float x=b.x()*w,y=b.y()*h,r=b.size()*Math.min(w,h)/2;
  if(b.key()==ControlMap.JOYSTICK){pixel(c,p,x,y,r,b.opacity()*.8f);pixel(c,p,x+dx,y+dy,r*.42f,b.opacity());return;}
  pixel(c,p,x,y,r,pressed?1:b.opacity());p.setColor(0xff101a15);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(dp(10),r*.9f));c.drawText(b.label(),x,y-(p.ascent()+p.descent())/2,p);
 }
 private ControlMap.Control hit(float x,float y,int w,int h){List<ControlMap.Control> cs=controls.all();for(int i=cs.size()-1;i>=0;i--){ControlMap.Control b=cs.get(i);float r=b.size()*Math.min(w,h)/2;if(Math.abs(x-b.x()*w)<=r&&Math.abs(y-b.y()*h)<=r)return b;}return null;}
 private class Editor extends View{
  private final Paint p=new Paint(3);private String active;private float x0,y0;private boolean moved;
  Editor(Context c){super(c);setContentDescription("محرر التحكم");}
  protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff101d2c);p.setColor(0xff263a4e);p.setStrokeWidth(1);for(int i=1;i<10;i++){c.drawLine(getWidth()*i/10f,0,getWidth()*i/10f,getHeight(),p);c.drawLine(0,getHeight()*i/10f,getWidth(),getHeight()*i/10f,p);}for(ControlMap.Control b:controls.all())drawControl(c,p,b,0,0,false,getWidth(),getHeight());crosshair(c,p);}
  @Override public boolean onTouchEvent(MotionEvent e){float x=e.getX(),y=e.getY();switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:ControlMap.Control b=hit(x,y,getWidth(),getHeight());active=b==null?null:b.id();moved=false;x0=x;y0=y;return true;
   case MotionEvent.ACTION_MOVE:if(active!=null){if(Math.hypot(x-x0,y-y0)>dp(5))moved=true;if(moved){controls.move(active,x/getWidth(),y/getHeight());invalidate();}}return true;
   case MotionEvent.ACTION_UP:if(active!=null){if(moved)save();else for(ControlMap.Control item:controls.all())if(item.id().equals(active)){change(item);break;}}active=null;performClick();return true;
   case MotionEvent.ACTION_CANCEL:if(moved)save();active=null;return true;}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
 private void testControls(){
  save();editing=true;testing=true;full(true);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(BG);
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(button("رجوع للمحرر",this::edit));TextView info=text("اختبار المدخلات فقط — ليست اللعبة",15,0xffffffff);bar.addView(info,new LinearLayout.LayoutParams(0,-2,1));l.addView(bar);
  TestPad pad=new TestPad(this,info);l.addView(pad,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);
 }
 private final class TestPad extends View {
  final Paint p=new Paint(3);final TextView status;final Set<Integer> held=new HashSet<>(),mouseHeld=new HashSet<>();final Map<Integer,ControlMap.Control> pointers=new HashMap<>();
  float dx,dy;Integer joystickId;ControlMap.Control joystick;float cameraX,cameraY;
  final TouchInput input=new TouchInput(new TouchInput.Sink(){
   public void key(int code,boolean down){if(down)held.add(code);else held.remove(code);report();}
   public void mouse(int button,boolean down){if(down)mouseHeld.add(button);else mouseHeld.remove(button);report();}
   public void camera(float x,float y){cameraX+=x;cameraY+=y;report();}
  });
  TestPad(Context c,TextView status){super(c);this.status=status;setContentDescription("Touch input test");}
  void report(){if(status!=null)status.setText("Keys: "+held+" | Mouse: "+mouseHeld+" | Camera: "+Math.round(cameraX)+","+Math.round(cameraY));invalidate();}
  @Override protected void onDraw(Canvas c){c.drawColor(0xff172c35);for(ControlMap.Control b:controls.all()){boolean stick=joystick!=null&&joystick.id().equals(b.id());drawControl(c,p,b,stick?dx:0,stick?dy:0,held.contains(b.key())||(ControlMap.isMouse(b.key())&&mouseHeld.contains(b.key()-ControlMap.MOUSE_BASE)),getWidth(),getHeight());}crosshair(c,p);}
  float radius(ControlMap.Control b){return b.size()*Math.min(getWidth(),getHeight())/2;}
  void down(int id,float x,float y){ControlMap.Control b=hit(x,y,getWidth(),getHeight());if(b==null){input.cameraDown(id,x,y);return;}pointers.put(id,b);
   if(b.key()==ControlMap.JOYSTICK){if(joystickId==null&&input.stickDown(id,b.x()*getWidth(),b.y()*getHeight())){joystickId=id;joystick=b;move(id,x,y);}}else input.buttonDown(id,b.key());}
  void move(int id,float x,float y){if(Objects.equals(joystickId,id)&&joystick!=null){float r=radius(joystick);float a=x-joystick.x()*getWidth(),b=y-joystick.y()*getHeight();float len=(float)Math.hypot(a,b),factor=len>r*.55f?r*.55f/len:1;dx=a*factor;dy=b*factor;input.stickMove(id,x,y,r*.75f);}else if(!pointers.containsKey(id))input.cameraMove(id,x,y);}
  void up(int id){input.up(id);pointers.remove(id);if(Objects.equals(joystickId,id)){joystickId=null;joystick=null;dx=dy=0;}}
  void release(){input.releaseAll();pointers.clear();joystickId=null;joystick=null;dx=dy=0;invalidate();}
  @Override public boolean onTouchEvent(MotionEvent e){int a=e.getActionMasked(),i=e.getActionIndex();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN)down(e.getPointerId(i),e.getX(i),e.getY(i));else if(a==MotionEvent.ACTION_MOVE){for(int n=0;n<e.getPointerCount();n++)move(e.getPointerId(n),e.getX(n),e.getY(n));}else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP)up(e.getPointerId(i));else if(a==MotionEvent.ACTION_CANCEL)release();invalidate();return true;}
  @Override protected void onDetachedFromWindow(){release();super.onDetachedFromWindow();}
 }
 @Override public void onBackPressed(){if(testing){edit();}else if(editing){save();full(false);home();}else super.onBackPressed();}
 @Override protected void onDestroy(){closed=true;authGeneration++;elySession=null;microsoftSession=null;if(microsoftJob!=null)microsoftJob.cancel(true);io.shutdownNow();super.onDestroy();}
}
