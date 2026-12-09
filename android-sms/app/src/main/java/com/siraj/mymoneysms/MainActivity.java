package com.siraj.mymoneysms;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    EditText link; TextView status;
    final Handler ui = new Handler(Looper.getMainLooper());

    TextView tv(String t, int sp, boolean bold) {
        TextView v = new TextView(this); v.setText(t); v.setTextSize(sp);
        if (bold) v.setTypeface(null, android.graphics.Typeface.BOLD);
        v.setPadding(0, 12, 0, 6); return v;
    }
    Button btn(String t, View.OnClickListener l) {
        Button b = new Button(this); b.setText(t); b.setOnClickListener(l); return b;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 60, 40, 60);
        sv.addView(root);
        setContentView(sv);

        root.addView(tv("MyMoney SMS", 26, true));
        root.addView(tv("Sends every SMS you receive to your SMS Inbox in My Money & Trips. Nothing is added to your expenses until you approve it in the app.", 15, false));
        root.addView(tv("1. Paste your private link", 17, true));
        root.addView(tv("In My Money & Trips: Settings → SMS Inbox → Set up my phone → Copy link. Then paste it here.", 14, false));
        link = new EditText(this);
        link.setSingleLine(false); link.setMinLines(2);
        link.setHint("https://…/functions/v1/sms-in?key=…");
        link.setText(Fwd.link(this));
        root.addView(link);
        root.addView(btn("Paste from clipboard", new View.OnClickListener() { public void onClick(View v) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this);
                if (t != null) link.setText(t.toString().trim());
            }
        }}));
        root.addView(btn("Save link", new View.OnClickListener() { public void onClick(View v) { save(); refresh("Link saved."); } }));

        root.addView(tv("2. Allow SMS", 17, true));
        root.addView(btn("Allow SMS permission", new View.OnClickListener() { public void onClick(View v) { askSms(); } }));

        root.addView(tv("3. Keep it running", 17, true));
        root.addView(tv("Set this app's battery to Unrestricted so Android never stops it.", 14, false));
        root.addView(btn("Open battery settings", new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { }
        }}));

        root.addView(tv("4. Test", 17, true));
        root.addView(btn("Send a test message", new View.OnClickListener() { public void onClick(View v) {
            save(); refresh("Sending test…");
            new Thread(new Runnable() { public void run() {
                final boolean ok = Fwd.post(MainActivity.this, "TEST", "Test message from MyMoney SMS app. If you see this in your SMS Inbox, it works.");
                if (ok) Fwd.sp(MainActivity.this).edit().putLong("last", System.currentTimeMillis()).apply();
                ui.post(new Runnable() { public void run() { refresh(ok ? "Test sent. Check your SMS Inbox." : "Test failed. Check the link and your internet."); } });
            }}).start();
        }}));

        status = tv("", 15, false);
        root.addView(status);
        refresh(null);
    }

    void save() { Fwd.sp(this).edit().putString("link", link.getText().toString().trim()).apply(); }

    void askSms() {
        if (Build.VERSION.SDK_INT >= 23) requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, 1);
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] p, int[] r) { refresh(null); }

    @Override
    protected void onResume() {
        super.onResume();
        new Thread(new Runnable() { public void run() {
            Fwd.flush(MainActivity.this);
            ui.post(new Runnable() { public void run() { refresh(null); } });
        }}).start();
    }

    void refresh(String note) {
        boolean perm = Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean hasLink = !Fwd.link(this).isEmpty();
        long last = Fwd.sp(this).getLong("last", 0);
        StringBuilder s = new StringBuilder();
        if (note != null) s.append(note).append("\n\n");
        s.append(hasLink ? "✔ Link saved\n" : "✘ Link not saved yet\n");
        s.append(perm ? "✔ SMS permission allowed\n" : "✘ SMS permission not allowed yet\n");
        s.append(last > 0 ? "Last sent: " + DateUtils.getRelativeTimeSpanString(last) + "\n" : "Nothing sent yet\n");
        int w = Fwd.waiting(this);
        if (w > 0) s.append("Waiting to send (no internet?): " + w + "\n");
        status.setText(s.toString());
    }
}
