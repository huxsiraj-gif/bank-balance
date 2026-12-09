package com.siraj.mymoneysms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context ctx, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;
        final String from = parts[0].getOriginatingAddress();
        StringBuilder sb = new StringBuilder();
        for (SmsMessage m : parts) sb.append(m.getMessageBody());
        final String body = sb.toString();
        final PendingResult pr = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try { Fwd.send(ctx.getApplicationContext(), from, body); }
                finally { pr.finish(); }
            }
        }).start();
    }
}
