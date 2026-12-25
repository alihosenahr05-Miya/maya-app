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
    Handler handler = new Handler(Looper.getMainLooper());
    StringBuilder log = new StringBuilder();

    String[][] bn = {
        {"ইউটিউব", "youtube"}, {"ইউ টিউব", "youtube"}, {"ইউটিউভ", "youtube"},
        {"ফেসবুক", "facebook"}, {"ফেস বুক", "facebook"},
        {"ক্রোম", "chrome"}, {"হোয়াটসঅ্যাপ", "whatsapp"},
        {"সেটিংস", "settings"}, {"ইনস্টাগ্রাম", "instagram"},
        {"মেসেঞ্জার", "messenger"}
    };

    String[][] btnNames = {
        {"নিউ ভিডিও", "new video"}, {"এক্সপোর্ট", "export"},
        {"নেক্সট", "next"}, {"আপলোড", "upload"},
        {"শেয়ার", "share"}, {"সেভ", "save"},
        {"পোস্ট", "post"}, {"ক্রিয়েট", "create"},
        {"পাবলিশ", "publish"}
    };

    String[] capHints = {"ক্যাপ", "কেপ", "কাপ", "ক্যাব", "কার্ড", "কাট", "কেএফ", "capcut", "cap cut"};
    String[] appWords = {"youtube", "facebook", "chrome", "whatsapp", "settings", "instagram", "messenger"};

    boolean hasCapcutHint(String s) {
        for (String h : capHints) if (s.contains(h)) return true;
        return false;
    }

    boolean wantsOpen(String s) {
        return s.contains("খোল") || s.contains("যাও") || s.contains("ওপেন")
            || s.contains("চালু") || s.contains("open");
    }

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
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setText("বাটন চাপুন, তারপর বলুন");

        Button speak = new Button(this);
        speak.setText("🎤 বলুন");
        speak.setTextSize(24);
        speak.setOnClickListener(v -> startListen());

        Button acc = new Button(this);
        acc.setText("অ্যাক্সেসিবিলিটি চালু করুন");
        acc.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button test = new Button(this);
        test.setText("পরীক্ষা: ক্যাপকাট খুলে New video চাপ");
        test.setOnClickListener(v -> handle("capcut খোলো তারপর click new video"));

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
        box.addView(acc);
        box.addView(test);
        box.addView(read);
        setContentView(box);
    }

    void handle(String heard) {
        String t = heard.toLowerCase();
        for (String[] p : bn) t = t.replace(p[0], p[1]);
        String[] steps = t.split("তারপর| then ");
        log.setLength(0);
        runSteps(steps, 0);
    }

    void runSteps(final String[] steps, final int i) {
        if (i >= steps.length) return;
        String s = steps[i].trim();
        if (s.length() > 0) {
            log.append(doStep(s)).append("\n");
            status.setText(log.toString());
        }
        handler.postDelayed(() -> runSteps(steps, i + 1), 4000);
    }

    String doStep(String s) {
        MayaService svc = MayaService.instance;

        if (hasCapcutHint(s) && wantsOpen(s)) {
            Intent l = pm.getLaunchIntentForPackage("com.lemon.lvoverseas");
            if (l != null) {
                startActivity(l);
                return "খুলছি: ক্যাপকাট";
            }
            return "ক্যাপকাট পাইনি";
        }

        String prefix = null;
        if (s.startsWith("চাপ ")) prefix = "চাপ ";
        else if (s.startsWith("click ")) prefix = "click ";
        else if (s.startsWith("tap ")) prefix = "tap ";
        if (prefix != null) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            String target = s.substring(prefix.length()).trim();
            for (String[] p : btnNames) target = target.replace(p[0], p[1]);
            return svc.clickText(target) ? "চাপলাম: " + target : "পাইনি: " + target;
        }

        if (s.contains("পেছনে") || s.contains("পিছনে") || s.equals("back")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            svc.goBack();
            return "পেছনে গেলাম";
        }
        if (s.contains("হোম") || s.equals("home")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            svc.goHome();
            return "হোমে গেলাম";
        }
        if (s.contains("নিচে") || s.contains("scroll down")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            svc.swipe(true);
            return "নিচে স্ক্রল করলাম";
        }
        if (s.contains("ওপরে") || s.contains("উপরে") || s.contains("scroll up")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            svc.swipe(false);
            return "ওপরে স্ক্রল করলাম";
        }
        if (s.contains("পড়ো") || s.contains("পড়") && s.contains("স্ক্রিন")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            return "স্ক্রিনে: " + svc.readScreen();
        }
        if (s.startsWith("লেখো ") || s.startsWith("type ")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            String text = s.substring(s.indexOf(' ') + 1);
            return svc.typeText(text) ? "লিখলাম: " + text : "লেখার ঘর খুঁজে পাইনি";
        }

        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (label.length() >= 3 && s.contains(label)) {
                Intent l = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if (l != null) {
                    startActivity(l);
                    return "খুলছি: " + label;
                }
            }
        }
        return "বুঝিনি: " + s;
    }

    String pickBest(ArrayList<String> list) {
        for (String c : list) {
            String n = c.toLowerCase();
            for (String[] p : bn) n = n.replace(p[0], p[1]);
            if (hasCapcutHint(n) && wantsOpen(n)) return c;
            for (String w : appWords) if (n.contains(w)) return c;
        }
        return list.get(0);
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
                    if (list != null && !list.isEmpty()) {
                        StringBuilder all = new StringBuilder("শুনলাম: ");
                        for (int k = 0; k < list.size() && k < 3; k++) {
                            if (k > 0) all.append(" / ");
                            all.append(list.get(k));
                        }
                        status.setText(all.toString());
                        handle(pickBest(list));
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
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) startListen();
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
}
