#include <jni.h>
#include <string>
#include <sys/utsname.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_gfemu_app_MainActivity_getEngineInfo(JNIEnv* env, jobject /* this */) {
    struct utsname sysinfo;
    uname(&sysinfo);
    std::string status = "GFEmu Core v0.1 | Хост-архитектура: ";
    status += sysinfo.machine;
    return env->NewStringUTF(status.c_str());
}
