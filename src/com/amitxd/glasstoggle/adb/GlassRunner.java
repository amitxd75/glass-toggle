package com.amitxd.glasstoggle.adb;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.provider.Settings;
import com.amitxd.glasstoggle.data.Prefs;
import com.amitxd.glasstoggle.data.Tweak;
import io.github.muntashirakon.adb.AdbPairingRequiredException;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.SSLException;

public final class GlassRunner {
    private static final String WRITE_SECURE = "android.permission.WRITE_SECURE_SETTINGS";
    private static final String SVC_PAIR = "_adb-tls-pairing._tcp.";
    private static final String SVC_CONNECT = "_adb-tls-connect._tcp.";

    public interface Callback {
        void onDone(boolean ok, String message);
    }

    public interface ProgressListener {
        void onStep(String step);
    }

    private GlassRunner() {}

    public static boolean hasWriteSecure(Context ctx) {
        return ctx.checkSelfPermission(WRITE_SECURE) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isEnabled(Context ctx) {
        try {
            int matBlur = Settings.System.getInt(ctx.getContentResolver(), "system_material_blur_enable", 0);
            String prop = readProp("debug.systemui.gaussblur_level");
            if (prop != null) {
                return "1".equals(prop) && matBlur == 1;
            }
            return false;
        } catch (Throwable ignored) {}
        return Prefs.isBootTargetEnabled(ctx);
    }

    private static String bootstrapCommand(String pkg) {
        return "pm grant " + pkg + " " + WRITE_SECURE
                + " && dumpsys deviceidle whitelist +" + pkg
                + " && cmd appops set " + pkg + " RUN_IN_BACKGROUND allow"
                + " && cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow";
    }

    private static String readProp(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Object v = sp.getMethod("get", String.class, String.class).invoke(null, key, "");
            return v == null ? "" : v.toString().trim();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void pairAsync(final Context ctx, final int manualPort, final String code, final Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        new Thread(() -> {
            boolean ok = false;
            String msg;
            try {
                int port = manualPort > 0 ? manualPort : discoverPort(appCtx, SVC_PAIR, 10000);
                if (port <= 0) {
                    throw new IllegalStateException("Could not find pairing port. Keep the pairing dialog open.");
                }
                AdbManager mgr = AdbManager.get(appCtx);
                if (!mgr.pair("127.0.0.1", port, code.trim())) {
                    throw new IllegalStateException("Pairing failed. Check the 6-digit code.");
                }
                Prefs.setPaired(appCtx, true);

                int connectPort = discoverPort(appCtx, SVC_CONNECT, 8000);
                if (connectPort > 0 && mgr.connect("127.0.0.1", connectPort)) {
                    mgr.execShell(bootstrapCommand(appCtx.getPackageName()));
                    mgr.disconnect();
                }
                ok = true;
                msg = hasWriteSecure(appCtx)
                        ? "Paired & ready."
                        : "Paired. Tap Apply once to finish setup.";
            } catch (Throwable t) {
                msg = t.getClass().getSimpleName() + ": " + t.getMessage();
            }
            if (cb != null) cb.onDone(ok, msg);
        }).start();
    }

    public static void applyAsync(final Context ctx, final boolean enable, final boolean exitAfter, final Callback cb) {
        applyAsync(ctx, enable, exitAfter, null, cb);
    }

    public static void applyAsync(final Context ctx, final boolean enable, final boolean exitAfter,
                                  final ProgressListener progress, final Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        new Thread(() -> {
            boolean ok = false;
            String msg;
            boolean turnedOnWifiAdb = false;
            boolean autoDev = Prefs.isAutoDevEnabled(appCtx);
            AdbManager mgr = null;
            try {
                if (hasWriteSecure(appCtx)) {
                    if (autoDev && Settings.Global.getInt(appCtx.getContentResolver(), "development_settings_enabled", 0) == 0) {
                        step(progress, "Turning Developer options on…");
                        Settings.Global.putInt(appCtx.getContentResolver(), "development_settings_enabled", 1);
                    }
                    if (Settings.Global.getInt(appCtx.getContentResolver(), "adb_wifi_enabled", 0) == 0) {
                        step(progress, "Turning Wireless debugging on…");
                        Settings.Global.putInt(appCtx.getContentResolver(), "adb_wifi_enabled", 1);
                        turnedOnWifiAdb = true;
                    }
                }

                step(progress, "Finding local ADB port…");
                int port = discoverPort(appCtx, SVC_CONNECT, 9000);
                if (port <= 0) {
                    throw new IllegalStateException("Wireless debugging port not found");
                }

                step(progress, "Connecting to 127.0.0.1:" + port + "…");
                mgr = AdbManager.get(appCtx);
                if (!mgr.connect("127.0.0.1", port)) {
                    throw new IllegalStateException("ADB connect failed (pair first)");
                }
                if (!hasWriteSecure(appCtx)) {
                    step(progress, "Granting permissions…");
                    mgr.execShell(bootstrapCommand(appCtx.getPackageName()));
                }
                step(progress, enable ? "Applying selected tweaks…" : "Resetting selected tweaks…");
                mgr.execShell(Tweak.buildCommand(appCtx, enable));
                Prefs.setBootTargetEnabled(appCtx, enable);
                ok = true;
                msg = enable ? "Enabled • SystemUI restarting" : "Disabled • SystemUI restarting";
            } catch (Throwable t) {
                if (isPairingError(t)) {
                    Prefs.setPaired(appCtx, false);
                    msg = "Pairing lost — pair Wireless debugging again.";
                } else {
                    msg = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
            } finally {
                if (mgr != null) {
                    try { mgr.disconnect(); } catch (Throwable ignored) {}
                }
                if (turnedOnWifiAdb && hasWriteSecure(appCtx)) {
                    step(progress, "Turning Wireless debugging off…");
                    try { Settings.Global.putInt(appCtx.getContentResolver(), "adb_wifi_enabled", 0); } catch (Throwable ignored) {}
                }
                if (autoDev && hasWriteSecure(appCtx)) {
                    step(progress, "Turning Developer options off…");
                    try {
                        Settings.Global.putInt(appCtx.getContentResolver(), "development_settings_enabled", 0);
                    } catch (Throwable ignored) {}
                }
            }
            if (cb != null) cb.onDone(ok, msg);
            if (exitAfter) {
                System.exit(0);
            }
        }).start();
    }

    private static boolean isPairingError(Throwable t) {
        if (t instanceof AdbPairingRequiredException || t instanceof SSLException) return true;
        String m = t.getMessage() == null ? "" : t.getMessage().toLowerCase(Locale.US);
        return m.contains("pair") || m.contains("unauthoris") || m.contains("unauthoriz") || m.contains("connect failed");
    }

    private static void step(ProgressListener listener, String text) {
        if (listener != null) listener.onStep(text);
    }

    private static int discoverPort(Context ctx, String serviceType, long timeoutMs) {
        final NsdManager nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
        if (nsd == null) return -1;
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicInteger port = new AtomicInteger(-1);
        final AtomicReference<NsdManager.DiscoveryListener> ref = new AtomicReference<>();

        NsdManager.DiscoveryListener listener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String regType) {}
            @Override public void onServiceFound(NsdServiceInfo info) {
                if (port.get() > 0) return;
                nsd.resolveService(info, new NsdManager.ResolveListener() {
                    @Override public void onResolveFailed(NsdServiceInfo s, int err) {}
                    @Override public void onServiceResolved(NsdServiceInfo s) {
                        if (s.getPort() > 0) {
                            port.compareAndSet(-1, s.getPort());
                            latch.countDown();
                        }
                    }
                });
            }
            @Override public void onServiceLost(NsdServiceInfo info) {}
            @Override public void onDiscoveryStopped(String type) {}
            @Override public void onStartDiscoveryFailed(String type, int err) { latch.countDown(); }
            @Override public void onStopDiscoveryFailed(String type, int err) {}
        };
        ref.set(listener);
        try {
            nsd.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener);
            latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
        } finally {
            try { nsd.stopServiceDiscovery(ref.get()); } catch (Throwable ignored) {}
        }
        return port.get();
    }
}
