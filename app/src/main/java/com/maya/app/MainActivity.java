package com.maya.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    TextView status;
    SpeechRecognizer sr;
    PackageManager pm;
    List<ResolveInfo> apps;

    String[][] bn = {
        {"ইউটিউব", "youtube"}, {"ইউ টিউব", "youtube"},
        {"ফেসবুক", "facebook"}, {"ক্যাপকাট", "capcut"},
        {"ক্যাপ কাট", "capcut"}, {"ক্রোম", "chrome"},
        {"হোয়াটসঅ্যাপ", "whatsapp"}, {"সেটিংস", "settings"},
        {"ইনস্টাগ্রাম", "instagram"}, {"মেসেঞ্জার", "messenger"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        apps = pm.queryIntentActivities(i, 0);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);

        status = new TextView(this);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        status.setText("বাটন চাপুন, তারপর বলুন");

        Button btn = new Button(this);
        btn.setText("🎤 বলুন");
        btn.setTextSize(24);
        btn.setOnClickListener(v -> startListen());

        Button acc = new Button(this);
        acc.setText("অ্যাক্সেসিবিলিটি চালু করুন");
        acc.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button test = new Button(this);
        test.setText("পরীক্ষা: ক্যাপকাটে New video চাপ");
        test.setOnClickListener(v -> testCapcut());

        box.addView(status);
        box.addView(btn);
        box.addView(acc);
        box.addView(test);
        setContentView(box);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (MayaService.lastResult != null && MayaService.lastResult.length() > 0) {
            status.setText(MayaService.lastResult);
        }
    }

    void testCapcut() {
        if (MayaService.instance == null) {
            status.setText("আগে অ্যাক্সেসিবিলিটি চালু করুন");
            return;
        }
        Intent l = pm.getLaunchIntentForPackage("com.lemon.lvoverseas");
        if (l == null) {
            status.setText("ক্যাপকাট পাইনি");
            return;
        }
        MayaService.lastResult = "";
        status.setText("ক্যাপকাট খুলছি...");
        startActivity(l);
        final Handler h = new Handler(Looper.getMainLooper());
        final int[] tries = {0};
        h.postDelayed(new Runnable() {
            public void run() {
                tries[0]++;
                if (MayaService.instance != null
                        && (MayaService.instance.clickText("New video")
                        || MayaService.instance.clickText("New project"))) {
                    MayaService.lastResult = "New video-তে চাপ দিয়েছি ✓";
                    return;
                }
                if (tries[0] < 8) h.postDelayed(this, 1500);
            }
        }, 3000);
    }

    void startListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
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
                    if (list != null && !list.isEmpty()) handle(list.get(0));
                }
            });
        }
        Intent in = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        sr.startListening(in);
    }

    void handle(String heard) {
        String t = heard.toLowerCase();
        for (String[] p : bn) t = t.replace(p[0], p[1]);
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (t.contains(label)) {
                Intent l = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if (l != null) {
                    status.setText("খুলছি: " + label);
                    startActivity(l);
                    return;
                }
            }
        }
        status.setText("শুনলাম: " + heard + "\nঅ্যাপ খুঁজে পাইনি");
    }

    @Override
    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) startListen();
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
}
