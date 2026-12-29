#include "proof.h"
#include <jni.h>
#include <exception>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_com_plasmabrowser_app_ai_PlasmaAiNativeProof_nativeVersion(JNIEnv * env, jobject) {
    return env->NewStringUTF("llama.cpp b6000 CPU / Android ARM64");
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_plasmabrowser_app_ai_PlasmaAiNativeProof_nativeRun(JNIEnv * env, jobject, jstring model) {
    if (!model) return nullptr;
    const char * chars = env->GetStringUTFChars(model, nullptr);
    if (!chars) return nullptr;
    std::string path;
    try {
        path.assign(chars);
    } catch (...) {
        env->ReleaseStringUTFChars(model, chars);
        return nullptr;
    }
    env->ReleaseStringUTFChars(model, chars);
    std::string receipt;
    try {
        receipt = plasma_ai_prove(path);
    } catch (const std::exception &) {
        // Avoid logging paths or internal state; failure is never reported as success.
        receipt = "ERROR local inference failed";
    } catch (...) {
        receipt = "ERROR local inference failed";
    }
    auto bytes = env->NewByteArray(static_cast<jsize>(receipt.size()));
    if (bytes) env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(receipt.size()),
                                       reinterpret_cast<const jbyte *>(receipt.data()));
    return bytes;
}
