package com.maya.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT;
    static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;
    static final int SUB = Color.parseColor("#C5CBFF");
    static final int GOOD = Color.parseColor("#7CF2A5");
    static final int BAD = Color.parseColor("#FF9A9A");

    TextView greeting, status, wTemp, wSub, dDay, dSub, lState, lSub, aState;
    EditText input;
    SpeechRecognizer sr;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean startAfterPermission = false;
    long lastWeather = 0;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable glass(int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(70, 150, 170, 255));
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), Color.argb(90, 255, 255, 255));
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

    LinearLayout.LayoutParams lp(int w, int h, float wt, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, wt);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout infoCard(String label, TextView big, TextView small) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(glass(22));
        c.setPadding(dp(12), dp(12), dp(12), dp(12));
        c.addView(tv(label, 12, SUB, false));
        c.addView(big);
        c.addView(small);
        return c;
    }

    String bn(int n) {
        return String.format(new Locale("bn", "BD"), "%d", n);
    }

    String greetNow() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return "শুভ রাত্রি";
        if (h < 12) return "শুভ সকাল";
        if (h < 15) return "শুভ দুপুর";
        if (h < 18) return "শুভ বিকেল";
        if (h < 20) return "শুভ সন্ধ্যা";
        return "শুভ রাত্রি";
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#1B1F6B"));
        getWindow().setNavigationBarColor(Color.parseColor("#1B1F6B"));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#1B1F6B"), Color.parseColor("#2C36A8"),
                Color.parseColor("#1B1F6B")}));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView menu = tv("☰", 20, Color.WHITE, true);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(glass(24));
        menu.setOnClickListener(v -> showMenu());
        head.addView(menu, new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(tv("মায়া", 26, Color.WHITE, true), lp(WRAP, WRAP, 0f, 14, 0, 0, 0));
        col.addView(head);

        greeting = tv("", 22, Color.WHITE, true);
        col.addView(greeting, lp(MATCH, WRAP, 0f, 2, 22, 0, 0));

        status = tv(ListenService.running
            ? "সারাক্ষণ শুনছি। বলুন: \"মায়া, ইউটিউব খোলো\""
            : "প্রস্তুত। মাইক চেপে বলুন বা নিচে লিখুন", 14, SUB, false);
        col.addView(status, lp(MATCH, WRAP, 0f, 2, 4, 0, 0));

        ImageView avatar = new ImageView(this);
        int res = getResources().getIdentifier("avatar", "drawable", getPackageName());
        boolean hasAvatar = res != 0;
        avatar.setImageResource(hasAvatar ? res : R.drawable.ic_maya);
        avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
        avatar.setAdjustViewBounds(true);
        col.addView(avatar, lp(MATCH, dp(hasAvatar ? 340 : 130), 0f, 0, 12, 0, 12));

        LinearLayout chips = new LinearLayout(this);
        String[][] cs = {
            {"▶  ইউটিউব", "youtube খোলো"},
            {"ফেসবুক", "facebook খোলো"},
            {"ক্যাপকাট", "capcut খোলো"}
        };
        for (String[] c : cs) {
            TextView t = tv(c[0], 14, Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(glass(22));
            t.setPadding(dp(6), dp(14), dp(6), dp(14));
            final String cmd = c[1];
            t.setOnClickListener(v -> runBrain(cmd));
            chips.addView(t, lp(0, WRAP, 1f, 4, 0, 4, 0));
        }
        col.addView(chips, lp(MATCH, WRAP, 0f, 0, 4, 0, 14));

        wTemp = tv("--°", 24, Color.WHITE, true);
        wSub = tv("লোড হচ্ছে...", 11, SUB, false);
        LinearLayout wCard = infoCard("আবহাওয়া", wTemp, wSub);
        wCard.setOnClickListener(v -> askCity());

        dDay = tv("", 24, Color.WHITE, true);
        dSub = tv("", 11, SUB, false);
        LinearLayout dCard = infoCard("আজ", dDay, dSub);

        lState = tv("বন্ধ", 24, BAD, true);
        lSub = tv("চেপে বদলান", 11, SUB, false);
        LinearLayout lCard = infoCard("সারাক্ষণ শোনা", lState, lSub);
        lCard.setOnClickListener(v -> {
            if (ListenService.running) stopBackground();
            else startBackground();
        });

        LinearLayout cards = new LinearLayout(this);
        cards.addView(wCard, lp(0, MATCH, 1f, 4, 0, 4, 0));
        cards.addView(dCard, lp(0, MATCH, 1f, 4, 0, 4, 0));
        cards.addView(lCard, lp(0, MATCH, 1f, 4, 0, 4, 0));
        col.addView(cards, lp(MATCH, WRAP, 0f, 0, 0, 0, 16));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(glass(28));
        bar.setPadding(dp(16), dp(4), dp(8), dp(4));
        input = new EditText(this);
        input.setHint("মায়াকে কিছু বলুন বা লিখুন...");
        input.setHintTextColor(SUB);
        input.setTextColor(Color.WHITE);
        input.setTextSize(15);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, actionId, ev) -> {
            sendText();
            return true;
        });
        bar.addView(input, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView send = tv("➤", 22, Color.WHITE, true);
        send.setPadding(dp(14), dp(10), dp(14), dp(10));
        send.setOnClickListener(v -> sendText());
        bar.addView(send);
        col.addView(bar, lp(MATCH, WRAP, 0f, 0, 0, 0, 0));

        FrameLayout mic = new FrameLayout(this);
        GradientDrawable mg = new GradientDrawable();
        mg.setShape(GradientDrawable.OVAL);
        mg.setColor(Color.parseColor("#3D7BFF"));
        mg.setStroke(dp(4), Color.argb(200, 255, 255, 255));
        mic.setBackground(mg);
        TextView mi = tv("🎤", 40, Color.WHITE, false);
        mi.setGravity(Gravity.CENTER);
        mic.addView(mi, new FrameLayout.LayoutParams(MATCH, MATCH));
        mic.setOnClickListener(v -> startListen());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(96), dp(96));
        mlp.gravity = Gravity.CENTER_HORIZONTAL;
        mlp.topMargin = dp(18);
        col.addView(mic, mlp);

        aState = tv("", 12, BAD, false);
        aState.setGravity(Gravity.CENTER);
        aState.setPadding(0, dp(16), 0, 0);
        aState.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        col.addView(aState, lp(MATCH, WRAP, 0f, 0, 0, 0, 0));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        greeting.setText(greetNow());
        Date now = new Date();
        Locale bnl = new Locale("bn", "BD");
        dDay.setText(new SimpleDateFormat("d", bnl).format(now));
        dSub.setText(new SimpleDateFormat("EEEE", bnl).format(now) + "\n"
            + new SimpleDateFormat("MMMM", bnl).format(now));
        updateStates();
        if (System.currentTimeMillis() - lastWeather > 600000) {
            lastWeather = System.currentTimeMillis();
            loadWeather();
        }
    }

    void updateStates() {
        boolean on = ListenService.running;
        lState.setText(on ? "চালু" : "বন্ধ");
        lState.setTextColor(on ? GOOD : BAD);
        boolean acc = MayaService.instance != null;
        aState.setText(acc ? "অ্যাক্সেসিবিলিটি: চালু ✓"
            : "অ্যাক্সেসিবিলিটি বন্ধ। এখানে চেপে চালু করুন");
        aState.setTextColor(acc ? GOOD : BAD);
    }

    void runBrain(String text) {
        Brain.handle(this, text, s -> status.setText(s));
    }

    void sendText() {
        String t = input.getText().toString().trim();
        if (t.length() == 0) return;
        input.setText("");
        runBrain(t);
    }

    String get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        BufferedReader br = new BufferedReader(
            new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    String codeText(int c) {
        if (c == 0) return "পরিষ্কার আকাশ";
        if (c == 1 || c == 2) return "আংশিক মেঘলা";
        if (c == 3) return "মেঘলা";
        if (c == 45 || c == 48) return "কুয়াশা";
        if (c >= 51 && c <= 57) return "গুঁড়ি বৃষ্টি";
        if (c >= 61 && c <= 67) return "বৃষ্টি";
        if (c >= 71 && c <= 77) return "তুষার";
        if (c >= 80 && c <= 82) return "ভারী বৃষ্টি";
        if (c >= 95) return "বজ্রসহ ঝড়";
        return "মেঘলা";
    }

    void showWeather(final String temp, final String desc) {
        runOnUiThread(() -> {
            wTemp.setText(temp);
            wSub.setText(desc);
        });
    }

    void loadWeather() {
        final String city = getSharedPreferences("maya", MODE_PRIVATE)
            .getString("city", "Dhaka");
        new Thread(() -> {
            try {
                String g = get("https://geocoding-api.open-meteo.com/v1/search?count=1&name="
                    + URLEncoder.encode(city, "UTF-8"));
                JSONObject gj = new JSONObject(g);
                if (!gj.has("results")) {
                    lastWeather = 0;
                    showWeather("--°", "শহর পাইনি, চেপে বদলান");
                    return;
                }
                JSONObject r = gj.getJSONArray("results").getJSONObject(0);
                double lat = r.getDouble("latitude");
                double lon = r.getDouble("longitude");
                String w = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon
                    + "&current=temperature_2m,relative_humidity_2m,weather_code");
                JSONObject cur = new JSONObject(w).getJSONObject("current");
                int t = (int) Math.round(cur.getDouble("temperature_2m"));
                int h = cur.getInt("relative_humidity_2m");
                int code = cur.getInt("weather_code");
                showWeather(bn(t) + "°",
                    codeText(code) + "\nআর্দ্রতা " + bn(h) + "%");
            } catch (Exception e) {
                lastWeather = 0;
                showWeather("--°", "ইন্টারনেট নেই");
            }
        }).start();
    }

    void askCity() {
        final EditText e = new EditText(this);
        e.setHint("শহরের নাম ইংরেজিতে, যেমন Dhaka");
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
            .setTitle("শহর বদলান")
            .setView(e)
            .setPositiveButton("ঠিক আছে", (d, w) -> {
                String c = e.getText().toString().trim();
                if (c.length() > 0) {
                    getSharedPreferences("maya", MODE_PRIVATE)
                        .edit().putString("city", c).apply();
                    wTemp.setText("--°");
                    wSub.setText("লোড হচ্ছে...");
                    loadWeather();
                }
            })
            .setNegativeButton("বাতিল", null)
            .show();
    }

    void showMenu() {
        final String[] items = {
            "অ্যাক্সেসিবিলিটি সেটিংস",
            "শহর বদলান (আবহাওয়া)",
            "কণ্ঠ বদলান",
            "পরীক্ষা: ক্যাপকাট খুলে New video চাপ",
            "৫ সেকেন্ড পর স্ক্রিন পড়ুন"
        };
        new AlertDialog.Builder(this).setItems(items, (d, which) -> {
            if (which == 0) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } else if (which == 1) {
                askCity();
            } else if (which == 2) {
                String s = Speaker.next(this);
                status.setText(s);
                Speaker.say(this, s);
            } else if (which == 3) {
                runBrain("capcut খোলো তারপর click new video");
            } else if (which == 4) {
                status.setText("৫ সেকেন্ডে যে অ্যাপ দেখতে চান সেখানে যান...");
                handler.postDelayed(() -> {
                    if (MayaService.instance == null) {
                        status.setText("আগে অ্যাক্সেসিবিলিটি চালু করুন");
                    } else {
                        status.setText(MayaService.instance.readScreen());
                    }
                }, 5000);
            }
        }).show();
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
        lState.setText("চালু");
        lState.setTextColor(GOOD);
        status.setText("সারাক্ষণ শোনা চালু। বলুন: \"মায়া, ইউটিউব খোলো\"");
    }

    void stopBackground() {
        Intent i = new Intent(this, ListenService.class);
        i.setAction("STOP");
        startService(i);
        lState.setText("বন্ধ");
        lState.setTextColor(BAD);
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
                public void onError(int e) {
                    status.setText("শুনতে পারিনি, আবার চেষ্টা করুন (" + e + ")");
                }
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
                public void onResults(Bundle r) {
                    ArrayList<String> list =
                        r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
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
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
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
