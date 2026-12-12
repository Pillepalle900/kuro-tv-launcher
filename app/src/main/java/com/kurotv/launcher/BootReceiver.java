package com.kurotv.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        try {
            String action = intent.getAction();
            if (Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
                UserManager um = (UserManager) context.getSystemService(Context.USER_SERVICE);
                if (um != null && !um.isUserUnlocked()) {
                    return;
                }
            }
            Startup.perform(context.getApplicationContext(), action);
        } catch (Throwable ignored) {
        }
    }
}
