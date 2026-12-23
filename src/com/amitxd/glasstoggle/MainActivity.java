package com.amitxd.glasstoggle;

import android.annotation.SuppressLint;
import android.animation.LayoutTransition;
import com.amitxd.glasstoggle.adb.GlassRunner;
import com.amitxd.glasstoggle.data.Prefs;
import com.amitxd.glasstoggle.data.Tweak;
import com.amitxd.glasstoggle.service.PairingReplyReceiver;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private boolean dark;
    private int bgColor;
    private int cardColor;
    private int subtleFill;
    private int dividerColor;
    private int textPrimary;
    private int textSecondary;
    private int textTertiary;
    private int accent;
    private int accentSoft;
    private int okColor;
    private int warnColor;
    private int errColor;

    private Switch blurSwitch;
    private TextView blurSub;
    private TextView feedback;
    private TextView pairSectionLabel;
    private LinearLayout pairCard;
    private EditText codeInput;
    private boolean busy = false;
    private boolean ignoreSwitch = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initColors();

        Window w = getWindow();
        w.setDecorFitsSystemWindows(false);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(bgColor);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(24), dp(16), dp(32));
        col.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LayoutTransition lt = new LayoutTransition();
        lt.setDuration(220);
        lt.enableTransitionType(LayoutTransition.CHANGING);
        col.setLayoutTransition(lt);

        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getInsets(WindowInsets.Type.systemBars()).top;
            int bot = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            col.setPadding(dp(16), top + dp(28), dp(16), bot + dp(32));
            WindowInsetsController ctrl = w.getInsetsController();
            if (ctrl != null) {
                int flag = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(dark ? 0 : flag, flag);
            }
            return insets;
        });

        col.addView(buildHeader());

        TextView bigTitle = text("Glass Blur", 32, textPrimary, Typeface.create("sans-serif", Typeface.NORMAL));
        bigTitle.setPadding(dp(8), dp(18), dp(8), dp(4));
        bigTitle.setLetterSpacing(-0.025f);
        col.addView(bigTitle);

        TextView bigSub = text("Control Center, notifications & Live Alerts", 14, textSecondary, Typeface.DEFAULT);
        bigSub.setPadding(dp(8), 0, dp(8), dp(22));
        col.addView(bigSub);

        col.addView(buildControlCard());
        col.addView(buildActionRow());

        pairSectionLabel = sectionLabel("Setup required");
        col.addView(pairSectionLabel);
        pairCard = buildPairingCard();
        col.addView(pairCard);

        col.addView(sectionLabel("Choose what to apply"));
        col.addView(buildTweaksCard());

        TextView foot = text(
                "Add the \"Glass UI\" tile to Control Center to toggle anytime. "
                        + "Wireless debugging is turned off automatically after each run.",
                12, textTertiary, Typeface.DEFAULT);
        foot.setPadding(dp(12), dp(14), dp(12), 0);
        foot.setLineSpacing(dp(3), 1f);
        col.addView(foot);

        LinearLayout repoRow = new LinearLayout(this);
        repoRow.setOrientation(LinearLayout.HORIZONTAL);
        repoRow.setGravity(Gravity.CENTER);
        repoRow.setPadding(0, dp(22), 0, dp(6));

        ImageView ghIcon = new ImageView(this);
        ghIcon.setImageResource(R.drawable.ic_github);
        ghIcon.setImageTintList(ColorStateList.valueOf(textSecondary));
        LinearLayout.LayoutParams ghLp = new LinearLayout.LayoutParams(dp(15), dp(15));
        ghLp.setMarginEnd(dp(7));
        repoRow.addView(ghIcon, ghLp);

        repoRow.addView(text("Source on GitHub", 12.5f, textSecondary, medium()));
        repoRow.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://github.com/amitxd75/glass-toggle")));
            } catch (Throwable ignored) {}
        });
        col.addView(repoRow);

        scroll.addView(col);
        root.addView(scroll);
        setContentView(root);
        refreshStatus();
        playEntrance(col);
    }

    private void playEntrance(LinearLayout col) {
        DecelerateInterpolator interp = new DecelerateInterpolator(1.6f);
        int delay = 0;
        for (int i = 0; i < col.getChildCount(); i++) {
            View child = col.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            child.setAlpha(0f);
            child.setTranslationY(dp(12));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(240)
                    .setInterpolator(interp)
                    .start();
            delay += 35;
        }
    }

    private void initColors() {
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        dark = (night == Configuration.UI_MODE_NIGHT_YES);
        bgColor = dark ? Color.parseColor("#000000") : Color.parseColor("#F4F5F7");
        cardColor = dark ? Color.parseColor("#1D1E20") : Color.parseColor("#FFFFFF");
        subtleFill = dark ? Color.parseColor("#2A2B2F") : Color.parseColor("#EFF1F5");
        dividerColor = dark ? Color.parseColor("#2D2E32") : Color.parseColor("#EBECEF");
        textPrimary = dark ? Color.parseColor("#FFFFFF") : Color.parseColor("#121316");
        textSecondary = dark ? Color.parseColor("#8F9299") : Color.parseColor("#6E727C");
        textTertiary = dark ? Color.parseColor("#666970") : Color.parseColor("#9095A0");
        accent = dark ? Color.parseColor("#3B82F6") : Color.parseColor("#2A6EF6");
        accentSoft = dark ? Color.parseColor("#243B82F6") : Color.parseColor("#182A6EF6");
        okColor = Color.parseColor("#16A34A");
        warnColor = Color.parseColor("#EAB308");
        errColor = Color.parseColor("#EF4444");
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), 0, dp(8), 0);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        icon.setBackground(roundRect(subtleFill, dp(12)));
        icon.setClipToOutline(true);
        header.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
        return header;
    }

    private LinearLayout buildControlCard() {
        LinearLayout card = cosCard();

        Switch[] outBlur = new Switch[1];
        TextView[] outSub = new TextView[1];
        card.addView(toggleRow("Gaussian blur", null, "Checking status…", false, 16.5f, 18,
                (btn, isChecked) -> {
                    if (!ignoreSwitch) runToggle(isChecked);
                }, outBlur, outSub));
        blurSwitch = outBlur[0];
        blurSub = outSub[0];

        card.addView(cosDivider());
        card.addView(toggleRow("Auto-apply on reboot", null, "Re-runs selected tweaks after restart",
                Prefs.isAutoBootEnabled(this), 15, 14,
                (btn, isChecked) -> {
                    Prefs.setAutoBootEnabled(this, isChecked);
                    refreshStatus();
                }, null, null));

        card.addView(cosDivider());
        card.addView(toggleRow("Auto-hide Developer options", null, "Turns off after each run",
                Prefs.isAutoDevEnabled(this), 15, 14,
                (btn, isChecked) -> Prefs.setAutoDevEnabled(this, isChecked), null, null));

        feedback = text("", 12.5f, textSecondary, Typeface.DEFAULT);
        feedback.setPadding(dp(20), 0, dp(20), dp(16));
        feedback.setVisibility(View.GONE);
        card.addView(feedback);
        return card;
    }

    private View buildActionRow() {
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        actions.setLayoutParams(lp);

        TextView applyBtn = pillButton("Apply blur", accent, Color.WHITE);
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        abLp.setMarginEnd(dp(10));
        applyBtn.setOnClickListener(v -> runToggle(true));
        actions.addView(applyBtn, abLp);

        TextView offBtn = pillButton("Reset", cardColor, textPrimary);
        offBtn.setOnClickListener(v -> runToggle(false));
        actions.addView(offBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));
        return actions;
    }

    private LinearLayout buildPairingCard() {
        LinearLayout card = cosCard();

        LinearLayout step1 = new LinearLayout(this);
        step1.setOrientation(LinearLayout.VERTICAL);
        step1.setPadding(dp(20), dp(18), dp(20), dp(14));
        step1.addView(text("Step 1 · Open Wireless debugging", 15, textPrimary, medium()));
        TextView s1Desc = text("Turn it on, then tap \"Pair device with pairing code\".", 12.5f, textSecondary, Typeface.DEFAULT);
        s1Desc.setPadding(0, dp(3), 0, dp(12));
        step1.addView(s1Desc);
        TextView openDevBtn = pillButton("Open settings", subtleFill, textPrimary);
        openDevBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
        openDevBtn.setOnClickListener(v -> openDevOptions());
        step1.addView(openDevBtn);
        card.addView(step1);
        card.addView(cosDivider());

        LinearLayout step2 = new LinearLayout(this);
        step2.setOrientation(LinearLayout.VERTICAL);
        step2.setPadding(dp(20), dp(16), dp(20), dp(18));
        step2.addView(text("Step 2 · Enter the 6-digit code", 15, textPrimary, medium()));
        TextView s2Desc = text("Enter it right inside the notification without closing Settings.", 12.5f, textSecondary, Typeface.DEFAULT);
        s2Desc.setPadding(0, dp(3), 0, dp(12));
        step2.addView(s2Desc);

        TextView notifBtn = pillButton("Start pairing notification", accent, Color.WHITE);
        notifBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
        notifBtn.setOnClickListener(v -> startNotificationPairing());
        step2.addView(notifBtn);

        LinearLayout manualRow = new LinearLayout(this);
        manualRow.setOrientation(LinearLayout.HORIZONTAL);
        manualRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrLp.topMargin = dp(12);

        codeInput = new EditText(this);
        codeInput.setHint("Or type 6-digit code");
        codeInput.setHintTextColor(textSecondary);
        codeInput.setTextColor(textPrimary);
        codeInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        codeInput.setGravity(Gravity.CENTER);
        codeInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        codeInput.setSingleLine(true);
        codeInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        codeInput.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        codeInput.setLetterSpacing(0.10f);
        codeInput.setBackground(roundRect(subtleFill, dp(14)));
        LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams(0, dp(44), 1.4f);
        ciLp.setMarginEnd(dp(8));
        manualRow.addView(codeInput, ciLp);

        TextView pairBtn = pillButton("Pair", accentSoft, accent);
        pairBtn.setOnClickListener(v -> doPair());
        manualRow.addView(pairBtn, new LinearLayout.LayoutParams(0, dp(44), 0.7f));
        step2.addView(manualRow, mrLp);
        card.addView(step2);
        return card;
    }

    private LinearLayout buildTweaksCard() {
        LinearLayout card = cosCard();
        for (int i = 0; i < Tweak.ALL.length; i++) {
            final Tweak t = Tweak.ALL[i];
            if (i > 0) card.addView(cosDivider());
            card.addView(toggleRow(t.title, t.settingLabel, t.description,
                    Prefs.getOpt(this, t.prefKey, t.defaultEnabled), 15, 14,
                    (btn, isChecked) -> Prefs.setOpt(this, t.prefKey, isChecked), null, null));
        }
        return card;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        boolean paired = Prefs.isPaired(this);
        boolean perm = GlassRunner.hasWriteSecure(this);
        boolean on = GlassRunner.isEnabled(this);

        ignoreSwitch = true;
        blurSwitch.setChecked(on);
        ignoreSwitch = false;

        boolean setupNeeded = !(paired && perm);
        pairSectionLabel.setVisibility(setupNeeded ? View.VISIBLE : View.GONE);
        pairCard.setVisibility(setupNeeded ? View.VISIBLE : View.GONE);

        if (!setupNeeded) {
            boolean autoBoot = Prefs.isAutoBootEnabled(this);
            blurSub.setText(on ? (autoBoot ? "Enabled • re-applies on reboot" : "Enabled") : "Disabled • tap to enable");
        } else if (paired) {
            blurSub.setText("Tap Apply once to finish setup");
        } else {
            blurSub.setText("Complete pairing below to use");
        }
    }

    private void showFeedback(String msg, int color) {
        boolean wasHidden = feedback.getVisibility() != View.VISIBLE;
        feedback.setText(msg);
        feedback.setTextColor(color);
        if (wasHidden) {
            feedback.setAlpha(0f);
            feedback.setTranslationY(dp(4));
            feedback.setVisibility(View.VISIBLE);
            feedback.animate().alpha(1f).translationY(0f).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void setBusy(boolean b, String msg) {
        busy = b;
        blurSwitch.setEnabled(!b);
        showFeedback(msg, textSecondary);
    }

    private void openDevOptions() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        } catch (Throwable ignored) {}
    }

    private void startNotificationPairing() {
        if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 101);
            return;
        }
        PairingReplyReceiver.postPairingNotification(this);
        showFeedback("Notification posted. Open Wireless debugging and enter the code there.", accent);
        openDevOptions();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == 101 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startNotificationPairing();
        } else {
            showFeedback("Allow notifications to enter the code from the shade.", warnColor);
        }
    }

    private void doPair() {
        if (busy) return;
        String code = codeInput.getText().toString().trim();
        if (code.length() != 6) {
            showFeedback("Enter the 6-digit pairing code.", warnColor);
            return;
        }
        setBusy(true, "Pairing locally…");
        GlassRunner.pairAsync(this, 0, code, (ok, msg) -> runOnUiThread(() -> {
            setBusy(false, msg);
            showFeedback(msg, ok ? okColor : errColor);
            refreshStatus();
        }));
    }

    private void runToggle(boolean enable) {
        if (busy) {
            refreshStatus();
            return;
        }
        setBusy(true, "Starting…");
        GlassRunner.applyAsync(this, enable, false,
                stepText -> runOnUiThread(() -> showFeedback(stepText, textSecondary)),
                (ok, msg) -> runOnUiThread(() -> {
            setBusy(false, msg);
            showFeedback(msg, ok ? okColor : errColor);
            refreshStatus();
            if (ok) {
                finishAndRemoveTask();
                System.exit(0);
            }
        }));
    }

    private LinearLayout toggleRow(String title, String monoKey, String desc, boolean checked,
                                   float titleSp, int vPadDp, CompoundButton.OnCheckedChangeListener listener,
                                   Switch[] outSwitch, TextView[] outSub) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(vPadDp), dp(18), dp(vPadDp));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, dp(12), 0);
        box.addView(text(title, titleSp, textPrimary, medium()));

        if (monoKey != null) {
            TextView k = text(monoKey, 11.5f, dark ? Color.parseColor("#7D8590") : Color.parseColor("#57606A"), Typeface.MONOSPACE);
            k.setPadding(0, dp(2), 0, dp(3));
            box.addView(k);
        }

        TextView sub = text(desc, monoKey != null ? 12.5f : 13, textSecondary, Typeface.DEFAULT);
        if (monoKey == null) sub.setPadding(0, dp(2), 0, 0);
        sub.setLineSpacing(dp(2), 1f);
        box.addView(sub);
        if (outSub != null) outSub[0] = sub;

        row.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = makeSwitch(checked, listener);
        if (outSwitch != null) outSwitch[0] = sw;
        row.addView(sw);
        return row;
    }

    private Switch makeSwitch(boolean checked, CompoundButton.OnCheckedChangeListener listener) {
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{accent, dark ? Color.parseColor("#3E4046") : Color.parseColor("#D4D7DD")}));
        sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sw.setOnCheckedChangeListener(listener);
        return sw;
    }

    private TextView sectionLabel(String label) {
        TextView tv = text(label, 13, textSecondary, medium());
        tv.setPadding(dp(12), dp(26), dp(12), dp(10));
        return tv;
    }

    private LinearLayout cosCard() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(roundRect(cardColor, dp(22)));
        ll.setClipToOutline(true);
        return ll;
    }

    private View cosDivider() {
        View v = new View(this);
        v.setBackgroundColor(dividerColor);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        lp.setMarginStart(dp(20));
        lp.setMarginEnd(dp(20));
        v.setLayoutParams(lp);
        return v;
    }

    private TextView pillButton(String label, int bg, int fg) {
        TextView tv = text(label, 14.5f, fg, medium());
        tv.setGravity(Gravity.CENTER);
        Drawable shape = roundRect(bg, dp(99));
        int rip = (bg == accent)
                ? Color.parseColor("#33FFFFFF")
                : (bg == accentSoft ? Color.parseColor("#2A3B82F6")
                : (dark ? Color.parseColor("#20FFFFFF") : Color.parseColor("#12000000")));
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(rip), shape, null));
        attachPress(tv);
        return tv;
    }

    private TextView text(String s, float sp, int color, Typeface tf) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(tf);
        return tv;
    }

    private Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    private Drawable roundRect(int fill, int radius) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radius);
        return gd;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void attachPress(View v) {
        v.setOnTouchListener((view, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
            } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
            return false;
        });
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
