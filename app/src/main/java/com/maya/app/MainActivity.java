package com.maya.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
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

public class MainActivity extends Activity {
    TextView status;
    SpeechRecognizer sr;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean startAfterPermission = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);

        status = new TextView(this);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setText("বাটন চাপুন, তারপর বলুন");

        Button speak = new Button(this);
        speak.setText("🎤 বলুন");
        speak.setTextSize(24);
        speak.setOnClickListener(v -> startListen());

        Button on = new Button(this);
        on.setText("সারাক্ষণ শোনা চালু (\"মায়া\" বলে ডাকুন)");
        on.setOnClickListener(v -> startBackground());

        Button off = new Button(this);
        off.setText("সারাক্ষণ শোনা বন্ধ");
        off.setOnClickListener(v -> {
            Intent i = new Intent(this, ListenService.class);
            i.setAction("STOP");
            startService(i);
            status.setText("সারাক্ষণ শোনা বন্ধ করেছি");
        });

        Button acc = new Button(this);
        acc.setText("অ্যাক্সেসিবিলিটি চালু করুন");
        acc.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button test = new Button(this);
        test.setText("পরীক্ষা: ক্যাপকাট খুলে New video চাপ");
        test.setOnClickListener(v -> runBrain("capcut খোলো তারপর click new video"));

        Button read = new Button(this);
        read.setText("৫ সেকেন্ড পর স্ক্রিন পড়ুন");
        read.setOnClickListener(v -> {
            status.setText("৫ সেকেন্ডে যে অ্যাপ দেখতে চান সেখানে যান...");
            handler.postDelayed(() -> {
                if (MayaService.instance == null) {
                    status.setText("আগে অ্যাক্সেসিবিলিটি চালু করুন");
                } else {
                    status.setText(MayaService.instance.readScreen());
                }
            }, 5000);
        });

        box.addView(status);
        box.addView(speak);
        box.addView(on);
        box.addView(off);
        box.addView(acc);
        box.addView(test);
        box.addView(read);
        setContentView(box);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ListenService.running) {
            status.setText("সারাক্ষণ শোনা চালু আছে। \"মায়া, ইউটিউব খোলো\" বলে দেখুন।");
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
        Intent i = new Intent(this, ListenService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        status.setText("সারাক্ষণ শোনা চালু। এবার বলুন: \"মায়া, ইউটিউব খোলো\"");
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
        boolean ok = g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
        if (c == 2) {
            if (startAfterPermission) startBackground();
        } else if (ok) {
            startListen();
        }
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
}
