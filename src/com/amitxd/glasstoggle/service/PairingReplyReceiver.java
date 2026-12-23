package com.amitxd.glasstoggle.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import com.amitxd.glasstoggle.R;
import com.amitxd.glasstoggle.adb.GlassRunner;

public final class PairingReplyReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "glass_pairing";
    public static final String KEY_CODE = "pairing_code";
    public static final int NOTIF_ID = 4201;

    public static void postPairingNotification(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(nm);

        RemoteInput ri = new RemoteInput.Builder(KEY_CODE)
                .setLabel("Enter 6-digit pairing code")
                .build();

        Intent replyIntent = new Intent(ctx, PairingReplyReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                ctx, 0, replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        Notification.Action action = new Notification.Action.Builder(
                null, "Enter pairing code", pi)
                .addRemoteInput(ri)
                .build();

        Notification notif = new Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_glass)
                .setContentTitle("Glass Toggle pairing")
                .setContentText("Tap \"Enter pairing code\" once Wireless debugging dialog is open")
                .setOngoing(true)
                .addAction(action)
                .build();

        nm.notify(NOTIF_ID, notif);
    }

    private static void updateNotification(Context ctx, String title, String text, boolean done) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(nm);

        Notification notif = new Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_glass)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(done)
                .setOngoing(!done)
                .build();
        nm.notify(NOTIF_ID, notif);
    }

    private static void ensureChannel(NotificationManager nm) {
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Pairing", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Inline Wireless Debugging pairing code entry");
            nm.createNotificationChannel(ch);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        if (results == null) return;
        CharSequence cs = results.getCharSequence(KEY_CODE);
        String code = cs == null ? "" : cs.toString().replaceAll("\\D", "");
        if (code.length() != 6) {
            postPairingNotification(context);
            return;
        }

        final PendingResult pr = goAsync();
        updateNotification(context, "Glass Toggle pairing", "Pairing with code " + code + "...", false);

        GlassRunner.pairAsync(context, 0, code, (ok, msg) -> {
            updateNotification(context, ok ? "Glass Toggle paired" : "Pairing failed", msg, true);
            pr.finish();
        });
    }
}
