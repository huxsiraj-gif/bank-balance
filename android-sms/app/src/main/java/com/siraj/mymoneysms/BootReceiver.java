package com.siraj.mymoneysms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context ctx, Intent intent) {
        final PendingResult pr = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try { Fwd.flush(ctx.getApplicationContext()); } finally { pr.finish(); }
            }
        }).start();
    }
}
