package com.maya.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextClock;
import android.widget.TextView;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static final int BG = Color.parseColor("#0F1020");
    static final int CARD = Color.parseColor("#1B1D36");
    static final int ACCENT = Color.parseColor("#7C6CFF");
    static final int WHITE = Color.WHITE;
    static final int SUB = Color.parseColor("#A9ABC8");
    static final int GOOD = Color.parseColor("#4ADE80");
    static final int BAD = Color.parseColor("#F87171");

    TextView status;
    TextView accState;
    Switch sw;
    SpeechRecognizer sr;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean startAfterPermission = false;
    boolean suppress = false;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable box(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(box(CARD, 20));
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        c.setLayoutParams(lp);
        return c;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), dp(40), dp(20), dp(30));
        scroll.addView(col);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.ic_maya);
        col.addView(avatar, new LinearLayout.LayoutParams(dp(96), dp(96)));

        TextView name = tv("মায়া", 28, WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(10), 0, 0);
        col.addView(name);

        TextView sub = tv("আপনার ফোনের সহকারী", 14, SUB, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, dp(22));
        col.addView(sub);

        LinearLayout timeCard = card();
        timeCard.setGravity(Gravity.CENTER);
        TextClock time = new TextClock(this);
        time.setFormat12Hour("hh:mm a");
        time.setFormat24Hour("hh:mm a");
        time.setTextSize(40);
        time.setTextColor(WHITE);
        time.setTypeface(Typeface.DEFAULT_BOLD);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTextSize(16);
        date.setTextColor(SUB);
        timeCard.addView(time);
        timeCard.addView(date);
        col.addView(timeCard);

        LinearLayout stCard = card();
        stCard.addView(tv("মায়ার অবস্থা", 13, SUB, false));
        status = tv("প্রস্তুত। মাইক চেপে বলুন", 18, WHITE, false);
        status.setPadding(0, dp(6), 0, 0);
        stCard.addView(status);
        col.addView(stCard);

        FrameLayout mic = new FrameLayout(this);
        GradientDrawable mg = new GradientDrawable();
        mg.setShape(GradientDrawable.OVAL);
        mg.setColor(ACCENT);
        mic.setBackground(mg);
        TextView mi = tv("🎤", 44, WHITE, false);
        mi.setGravity(Gravity.CENTER);
        mic.addView(mi, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        mic.setOnClickListener(v -> startListen());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(120), dp(120));
        mlp.topMargin = dp(10);
        mlp.bottomMargin = dp(24);
        col.addView(mic, mlp);

        LinearLayout swCard = card();
        swCard.setOrientation(LinearLayout.HORIZONTAL);
        swCard.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(tv("সারাক্ষণ শোনা", 16, WHITE, true));
        txt.addView(tv("\"মায়া\" বলে ডাকুন", 13, SUB, false));
        swCard.addView(txt, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        sw = new Switch(this);
        swCard.addView(sw);
        col.addView(swCard);
        sw.setOnCheckedChangeListener((btn, checked) -> {
            if (suppress) return;
            if (checked) startBackground();
            else stopBackground();
        });

        LinearLayout accCard = card();
        accCard.addView(tv("অ্যাক্সেসিবিলিটি (মায়ার হাত)", 16, WHITE, true));
        accState = tv("", 13, SUB, false);
        accState.setPadding(0, dp(4), 0, 0);
        accCard.addView(accState);
        accCard.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        col.addView(accCard);

        TextView t1 = tv("পরীক্ষা: ক্যাপকাট খুলে New video চাপ", 13, SUB, false);
        t1.setGravity(Gravity.CENTER);
        t1.setPadding(0, dp(14), 0, dp(10));
        t1.setOnClickListener(v -> runBrain("capcut খোলো তারপর click new video"));
        col.addView(t1);

        TextView t2 = tv("৫ সেকেন্ড পর স্ক্রিন পড়ুন", 13, SUB, false);
        t2.setGravity(Gravity.CENTER);
        t2.setPadding(0, dp(10), 0, dp(10));
        t2.setOnClickListener(v -> {
            status.setText("৫ সেকেন্ডে যে অ্যাপ দেখতে চান সেখানে যান...");
            handler.postDelayed(() -> {
                if (MayaService.instance == null) {
                    status.setText("আগে অ্যাক্সেসিবিলিটি চালু করুন");
                } else {
                    status.setText(MayaService.instance.readScreen());
                }
            }, 5000);
        });
        col.addView(t2);

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = MayaService.instance != null;
        accState.setText(on ? "চালু আছে ✓" : "বন্ধ। এখানে চেপে চালু করুন");
        accState.setTextColor(on ? GOOD : BAD);
        suppress = true;
        sw.setChecked(ListenService.running);
        suppress = false;
        if (ListenService.running) {
            status.setText("সারাক্ষণ শুনছি। বলুন: \"মায়া, ইউটিউব খোলো\"");
        }
    }

    void runBrain(String text) {
        Brain.handle(this, text, new Brain.Out() {
            public void say(String s) { status.setText(s); }
        });
    }

    void startBackground() {
        ArrayList<String> need = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO);
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!need.isEmpty()) {
            startAfterPermission = true;
            requestPermissions(need.toArray(new String[0]), 2);
            return;
        }
        launchService();
    }

    void launchService() {
        Intent i = new Intent(this, ListenService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        status.setText("সারাক্ষণ শোনা চালু। বলুন: \"মায়া, ইউটিউব খোলো\"");
    }

    void stopBackground() {
        Intent i = new Intent(this, ListenService.class);
        i.setAction("STOP");
        startService(i);
        status.setText("সারাক্ষণ শোনা বন্ধ করেছি");
    }

    void startListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            startAfterPermission = false;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.setText("এই ফোনে স্পিচ সার্ভিস পাওয়া যায়নি");
            return;
        }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) { status.setText("শুনছি..."); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] buf) {}
                public void onEndOfSpeech() {}
                public void onError(int e) { status.setText("শুনতে পারিনি, আবার চেষ্টা করুন (" + e + ")"); }
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
                public void onResults(Bundle r) {
                    ArrayList<String> list = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list != null && !list.isEmpty()) {
                        StringBuilder all = new StringBuilder("শুনলাম: ");
                        for (int k = 0; k < list.size() && k < 3; k++) {
                            if (k > 0) all.append(" / ");
                            all.append(list.get(k));
                        }
                        status.setText(all.toString());
                        runBrain(Brain.pickBest(list, false));
                    }
                }
            });
        }
        Intent in = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        in.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        sr.startListening(in);
    }

    @Override
    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        boolean audioOk = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED;
        if (c == 2) {
            if (startAfterPermission && audioOk) {
                launchService();
            } else {
                suppress = true;
                sw.setChecked(false);
                suppress = false;
                status.setText("মাইকের অনুমতি ছাড়া সারাক্ষণ শোনা যাবে না");
            }
        } else if (audioOk) {
            startListen();
        }
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
}
