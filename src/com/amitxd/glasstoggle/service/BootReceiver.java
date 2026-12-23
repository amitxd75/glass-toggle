package com.amitxd.glasstoggle.service;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import com.amitxd.glasstoggle.adb.GlassRunner;
import com.amitxd.glasstoggle.data.Prefs;

public final class BootReceiver extends BroadcastReceiver {
    private static final int JOB_ID = 4202;

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!Prefs.isAutoBootEnabled(context) || !Prefs.isBootTargetEnabled(context)) return;
        if (GlassRunner.isEnabled(context)) return;

        if (isWifiConnected(context)) {
            final PendingResult pr = goAsync();
            GlassRunner.applyAsync(context, true, false, null, (ok, msg) -> {
                if (!ok) scheduleJob(context);
                pr.finish();
                if (ok) System.exit(0);
            });
            return;
        }
        scheduleJob(context);
    }

    private static boolean isWifiConnected(Context ctx) {
        ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network n = cm.getActiveNetwork();
        if (n == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(n);
        return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }

    private static void scheduleJob(Context context) {
        JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        JobInfo job = new JobInfo.Builder(JOB_ID, new ComponentName(context, ReapplyJobService.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                .setOverrideDeadline(60000)
                .setBackoffCriteria(5000, JobInfo.BACKOFF_POLICY_LINEAR)
                .build();
        js.schedule(job);
    }
}
