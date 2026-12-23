package com.amitxd.glasstoggle.data;

import android.content.Context;

public final class Tweak {
    public final String prefKey;
    public final String title;
    public final String settingLabel;
    public final String description;
    public final boolean defaultEnabled;
    public final String enableCmd;
    public final String disableCmd;

    private Tweak(String prefKey, String title, String settingLabel, String description,
                  boolean defaultEnabled, String enableCmd, String disableCmd) {
        this.prefKey = prefKey;
        this.title = title;
        this.settingLabel = settingLabel;
        this.description = description;
        this.defaultEnabled = defaultEnabled;
        this.enableCmd = enableCmd;
        this.disableCmd = disableCmd;
    }

    public static final Tweak[] ALL = {
            new Tweak("opt_gauss",
                    "Gaussian blur",
                    "debug.systemui.gaussblur_level = 1",
                    "Frosted blur behind Control Center and notifications.",
                    true,
                    "setprop debug.systemui.gaussblur_level 1",
                    "setprop debug.systemui.gaussblur_level -1"),
            new Tweak("opt_live_alerts",
                    "Live Alerts blur",
                    "debug.systemui.anim_level = 1",
                    "Wallpaper shows through music and timer alerts.",
                    true,
                    "setprop debug.systemui.anim_level 1",
                    "setprop debug.systemui.anim_level ''"),
            new Tweak("opt_material",
                    "Material blur",
                    "system_material_blur_enable = 1",
                    "Translucent tile and notification card surfaces.",
                    true,
                    "settings put system system_material_blur_enable 1 && settings put system system_material_blur_changed_by_user 1",
                    "settings put system system_material_blur_enable 0"),
            new Tweak("opt_window",
                    "Window blurs",
                    "disable_window_blurs = 0",
                    "Allows Android to render background window blur.",
                    true,
                    "settings put global disable_window_blurs 0",
                    "settings put global disable_window_blurs 1"),
            new Tweak("opt_wallpaper",
                    "Wallpaper app-open blur",
                    "animationBlurrySwitch = 1",
                    "Blurs wallpaper while apps open and close.",
                    false,
                    "settings put system animationBlurrySwitch 1",
                    "settings put system animationBlurrySwitch 0"),
            new Tweak("opt_reload_ui",
                    "SystemUI reload",
                    "am crash com.android.systemui",
                    "Restarts SystemUI so changes take effect immediately.",
                    true,
                    "am crash com.android.systemui",
                    "am crash com.android.systemui")
    };

    public static String buildCommand(Context ctx, boolean enable) {
        StringBuilder sb = new StringBuilder();
        for (Tweak t : ALL) {
            if (!Prefs.getOpt(ctx, t.prefKey, t.defaultEnabled)) continue;
            if (sb.length() > 0) sb.append(" && ");
            sb.append(enable ? t.enableCmd : t.disableCmd);
        }
        return sb.length() == 0 ? "true" : sb.toString();
    }
}
