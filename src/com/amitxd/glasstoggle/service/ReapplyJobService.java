package com.amitxd.glasstoggle.service;

import android.app.job.JobParameters;
import android.app.job.JobService;
import com.amitxd.glasstoggle.adb.GlassRunner;
import com.amitxd.glasstoggle.data.Prefs;

public final class ReapplyJobService extends JobService {
    @Override
    public boolean onStartJob(final JobParameters params) {
        if (!Prefs.isAutoBootEnabled(this) || !Prefs.isBootTargetEnabled(this) || GlassRunner.isEnabled(this)) {
            return false;
        }
        GlassRunner.applyAsync(this, true, false, null, (ok, msg) -> {
            jobFinished(params, !ok);
            if (ok) System.exit(0);
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
