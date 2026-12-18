package com.sysnote.utility.preload;

import android.annotation.SuppressLint;
import android.app.ZygotePreload;
import android.content.pm.ApplicationInfo;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;

@SuppressLint("NewApi")
public class WorkerPreload implements ZygotePreload {
    public static final String TAG = "SysNotePreload";

    private static native void forkWorkerDaemon(String ksudPath, String packageName);

    @Override
    public void doPreload(@NonNull ApplicationInfo appInfo) {
        File f = new File(appInfo.nativeLibraryDir, "libnotectl.so");
        try {
            System.loadLibrary("notecore");
            Log.d(TAG, "starting preload worker");
            forkWorkerDaemon(f.getAbsolutePath(), appInfo.packageName);
        } catch (Throwable t) {
            Log.e(TAG, "failed to late load", t);
        }
    }
}
