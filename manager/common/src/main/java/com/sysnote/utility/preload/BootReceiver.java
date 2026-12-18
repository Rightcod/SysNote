package com.sysnote.utility.preload;

import static com.sysnote.utility.preload.WorkerPreload.TAG;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        var action = intent.getAction();
        if (!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"com.sysnote.utility.preload.LAUNCH".equals(action)) {
            return;
        }
        try {
            context.startService(new Intent(context, WorkerService.class));
            Log.i(TAG, "WorkerService started from boot action: " + action);
        } catch (Throwable e) {

            Log.e(TAG, "Failed to start WorkerService from boot action: " + action, e);
        }
    }
}
