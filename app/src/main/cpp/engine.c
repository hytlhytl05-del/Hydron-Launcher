#include <jni.h>
#include <dlfcn.h>
#include <stdlib.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <limits.h>

/* Android NDK headers may omit the Java SE 8 invocation version. */
#ifndef JNI_VERSION_1_8
#define JNI_VERSION_1_8 0x00010008
#endif

typedef jint (*create_vm_fn)(JavaVM **, void **, void *);
static int attempted=0;
static jstring output(JNIEnv *art,const char *s){return (*art)->NewStringUTF(art,s);}
JNIEXPORT jstring JNICALL Java_com_hydron_launcher_EngineActivity_bootJava25(JNIEnv *art,jclass cls,jstring home,jstring cache){
 (void)cls;
 if(attempted++)return output(art,"JVM already attempted. Restart engine process for a new test.");
 const char *h=(*art)->GetStringUTFChars(art,home,0),*c=(*art)->GetStringUTFChars(art,cache,0);
 if(!h||!c){if(h)(*art)->ReleaseStringUTFChars(art,home,h);if(c)(*art)->ReleaseStringUTFChars(art,cache,c);return output(art,"Path unavailable");}
 char root[PATH_MAX],tmp[PATH_MAX],file[PATH_MAX],msg[2048],homeopt[PATH_MAX+32],tmpopt[PATH_MAX+32],libpath[PATH_MAX*3];
 snprintf(root,sizeof(root),"%s",h);snprintf(tmp,sizeof(tmp),"%s",c);
 (*art)->ReleaseStringUTFChars(art,home,h);(*art)->ReleaseStringUTFChars(art,cache,c);
 setenv("JAVA_HOME",root,1);setenv("HOME",root,1);setenv("TMPDIR",tmp,1);
 snprintf(libpath,sizeof(libpath),"%s/lib:%s/lib/server:%s/lib/jli",root,root,root);
 setenv("LD_LIBRARY_PATH",libpath,1);
 const char *preload[]={"lib/libc++_shared.so","lib/libjli.so","lib/jli/libjli.so","lib/libz.so"};
 for(size_t i=0;i<sizeof(preload)/sizeof(preload[0]);i++){snprintf(file,sizeof(file),"%s/%s",root,preload[i]);if(access(file,R_OK)==0)dlopen(file,RTLD_NOW|RTLD_GLOBAL);}
 snprintf(file,sizeof(file),"%s/lib/server/libjvm.so",root);
 void *lib=dlopen(file,RTLD_NOW|RTLD_GLOBAL);
 if(!lib){snprintf(msg,sizeof(msg),"libjvm load failed: %s",dlerror());return output(art,msg);}
 create_vm_fn create=(create_vm_fn)dlsym(lib,"JNI_CreateJavaVM");
 if(!create)return output(art,"JNI_CreateJavaVM unavailable");
 snprintf(homeopt,sizeof(homeopt),"-Djava.home=%s",root);snprintf(tmpopt,sizeof(tmpopt),"-Djava.io.tmpdir=%s",tmp);
 JavaVMOption opts[]={{homeopt,0},{tmpopt,0},{"-Djava.awt.headless=true",0},{"-Xms32m",0},{"-Xmx128m",0},{"-Xint",0},{"-XX:ActiveProcessorCount=2",0}};
 JavaVMInitArgs args={.version=JNI_VERSION_1_8,.nOptions=sizeof(opts)/sizeof(opts[0]),.options=opts,.ignoreUnrecognized=JNI_FALSE};
 JavaVM *vm=NULL;JNIEnv *jvm=NULL;
 jint rc=create(&vm,(void**)&jvm,&args);
 if(rc!=JNI_OK||!vm||!jvm){snprintf(msg,sizeof(msg),"JNI_CreateJavaVM returned %d",rc);return output(art,msg);}
 jclass sys=(*jvm)->FindClass(jvm,"java/lang/System");
 if(!sys||(*jvm)->ExceptionCheck(jvm)){(*jvm)->ExceptionClear(jvm);return output(art,"JVM created but System class lookup failed");}
 jmethodID get=(*jvm)->GetStaticMethodID(jvm,sys,"getProperty","(Ljava/lang/String;)Ljava/lang/String;");
 if(!get||(*jvm)->ExceptionCheck(jvm)){(*jvm)->ExceptionClear(jvm);return output(art,"JVM created but getProperty lookup failed");}
 jstring key=(*jvm)->NewStringUTF(jvm,"java.version");
 jstring ver=(jstring)(*jvm)->CallStaticObjectMethod(jvm,sys,get,key);
 if(!ver||(*jvm)->ExceptionCheck(jvm)){(*jvm)->ExceptionClear(jvm);return output(art,"JVM created but version read failed");}
 const char *v=(*jvm)->GetStringUTFChars(jvm,ver,0);
 snprintf(msg,sizeof(msg),"OpenJDK JVM executed Java code: %s (headless probe; Minecraft not started)",v?v:"unknown");
 if(v)(*jvm)->ReleaseStringUTFChars(jvm,ver,v);
 return output(art,msg);
}
