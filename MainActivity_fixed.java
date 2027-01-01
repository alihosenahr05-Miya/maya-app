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

    static final int BG_TOP = Color.parseColor("#1B1F6B");
    static final int BG_MID = Color.parseColor("#2C36A8");
    static final int BG_BOTTOM = Color.parseColor("#1B1F6B");

    static final int SUB = Color.parseColor("#C5CBFF");
    static final int GOOD = Color.parseColor("#7CF2A5");
    static final int BAD = Color.parseColor("#FF9A9A");

    static final String[][] EN = {
        {"আগে অ্যাক্সেসিবিলিটি চালু করুন", "Turn on Accessibility first"},
        {"খুলছি: ক্যাপকাট", "Opening: CapCut"},
        {"ক্যাপকাট পাইনি", "CapCut not found"},
        {"খুলছি:", "Opening:"},
        {"চাপলাম:", "Tapped:"},
        {"পাইনি:", "Not found:"},
        {"পেছনে গেলাম", "Went back"},
        {"হোমে গেলাম", "Went home"},
        {"নিচে স্ক্রল করলাম", "Scrolled down"},
        {"ওপরে স্ক্রল করলাম", "Scrolled up"},
        {"স্ক্রিনে:", "On screen:"},
        {"লিখলাম:", "Typed:"},
        {"লেখার ঘর খুঁজে পাইনি", "No text box found"},
        {"কণ্ঠ বদলালাম, নম্বর", "Voice changed, number"},
        {"কণ্ঠ প্রস্তুত হচ্ছে, আবার বলুন", "Voice is getting ready, say it again"},
        {"বুঝিনি:", "Did not understand:"},
        {"স্ক্রিন পড়তে পারিনি", "Could not read the screen"},
        {"কিছুই দেখতে পাইনি", "Saw nothing"}
    };

    TextView greeting, status, wTemp, wSub, dDay, dSub, lState, aState;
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
        c.setBackground(glass(16));
        c.setPadding(dp(10), dp(8), dp(10), dp(8));
        c.addView(tv(label, 10, SUB, false));
        c.addView(big);
        c.addView(small);
        return c;
    }

    String en(String s) {
        if (s == null) return "";
        for (String[] p : EN) s = s.replace(p[0], p[1]);
        return s;
    }

    String greetNow() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return "Good night";
        if (h < 12) return "Good morning";
        if (h < 17) return "Good afternoon";
        if (h < 20) return "Good evening";
        return "Good night";
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG_TOP);
        getWindow().setNavigationBarColor(BG_BOTTOM);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{BG_TOP, BG_MID, BG_BOTTOM}));
        root.setPadding(dp(14), dp(8), dp(14), dp(10));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView menu = tv("☰", 16, Color.WHITE, true);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(glass(18));
        menu.setOnClickListener(v -> showMenu());
        head.addView(menu, new LinearLayout.LayoutParams(dp(36), dp(36)));
        head.addView(tv("Maya", 18, Color.WHITE, true), lp(WRAP, WRAP, 0f, 10, 0, 0, 0));
        greeting = tv("", 13, SUB, false);
        greeting.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        head.addView(greeting, lp(0, WRAP, 1f, 0, 0, 2, 0));
        root.addView(head, lp(MATCH, WRAP, 0f, 0, 0, 0, 0));

        status = tv(ListenService.running
            ? "Always listening. Say: \"Maya, open YouTube\""
            : "Ready. Tap the mic or type below", 12, SUB, false);
        root.addView(status, lp(MATCH, WRAP, 0f, 2, 6, 2, 0));

        ImageView avatar = new ImageView(this);
        int res = getResources().getIdentifier("avatar", "drawable", getPackageName());
        boolean hasAvatar = res != 0;
        avatar.setImageResource(hasAvatar ? res : R.drawable.ic_maya);
        avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(avatar, lp(MATCH, 0, 1f, 0, 6, 0, 6));

        FrameLayout mic = new FrameLayout(this);
        GradientDrawable mg = new GradientDrawable();
        mg.setShape(GradientDrawable.OVAL);
        mg.setColor(Color.parseColor("#3D7BFF"));
        mg.setStroke(dp(3), Color.argb(200, 255, 255, 255));
        mic.setBackground(mg);
        TextView mi = tv("🎤", 28, Color.WHITE, false);
        mi.setGravity(Gravity.CENTER);
        mic.addView(mi, new FrameLayout.LayoutParams(MATCH, MATCH));
        mic.setOnClickListener(v -> startListen());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(64), dp(64));
        mlp.gravity = Gravity.CENTER_HORIZONTAL;
        mlp.topMargin = dp(0);
        mlp.bottomMargin = dp(8);
        root.addView(mic, mlp);

        LinearLayout chips = new LinearLayout(this);
        String[][] cs = {
            {"▶ YouTube", "youtube খোলো"},
            {"Facebook", "facebook খোলো"},
            {"CapCut", "capcut খোলো"}
        };
        for (String[] c : cs) {
            TextView t = tv(c[0], 12, Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(glass(18));
            t.setPadding(dp(4), dp(10), dp(4), dp(10));
            final String cmd = c[1];
            t.setOnClickListener(v -> runBrain(cmd));
            chips.addView(t, lp(0, WRAP, 1f, 3, 0, 3, 0));
        }
        root.addView(chips, lp(MATCH, WRAP, 0f, 0, 2, 0, 8));

        wTemp = tv("--°", 18, Color.WHITE, true);
        wSub = tv("Loading...", 10, SUB, false);
        LinearLayout wCard = infoCard("Weather", wTemp, wSub);
        wCard.setOnClickListener(v -> askCity());

        dDay = tv("", 18, Color.WHITE, true);
        dSub = tv("", 10, SUB, false);
        LinearLayout dCard = infoCard("Today", dDay, dSub);

        lState = tv("Off", 18, BAD, true);
        TextView lSub = tv("Tap to switch", 10, SUB, false);
        LinearLayout lCard = infoCard("Always listening", lState, lSub);
        lCard.setOnClickListener(v -> {
            if (ListenService.running) stopBackground();
            else startBackground();
        });

        LinearLayout cards = new LinearLayout(this);
        cards.addView(wCard, lp(0, MATCH, 1f, 3, 0, 3, 0));
        cards.addView(dCard, lp(0, MATCH, 1f, 3, 0, 3, 0));
        cards.addView(lCard, lp(0, MATCH, 1f, 3, 0, 3, 0));
        root.addView(cards, lp(MATCH, WRAP, 0f, 0, 0, 0, 6));

        aState = tv("", 11, BAD, false);
        aState.setGravity(Gravity.CENTER);
        aState.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(aState, lp(MATCH, WRAP, 0f, 0, 2, 0, 0));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(glass(26));
        bar.setPadding(dp(16), dp(2), dp(6), dp(2));
        input = new EditText(this);
        input.setHint("Say or type something to Maya...");
        input.setHintTextColor(SUB);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, actionId, ev) -> {
            sendText();
            return true;
        });
        bar.addView(input, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView send = tv("➤", 20, Color.WHITE, true);
        send.setPadding(dp(12), dp(10), dp(12), dp(10));
        send.setOnClickListener(v -> sendText());
        bar.addView(send);
        root.addView(bar, lp(MATCH, WRAP, 0f, 0, 0, 0, 0));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        greeting.setText(greetNow());
        Date now = new Date();
        dDay.setText(new SimpleDateFormat("d", Locale.ENGLISH).format(now));
        dSub.setText(new SimpleDateFormat("EEEE", Locale.ENGLISH).format(now) + "\n"
            + new SimpleDateFormat("MMMM", Locale.ENGLISH).format(now));
        updateStates();
        if (System.currentTimeMillis() - lastWeather > 600000) {
            lastWeather = System.currentTimeMillis();
            loadWeather();
        }
    }

    void updateStates() {
        boolean on = ListenService.running;
        lState.setText(on ? "On" : "Off");
        lState.setTextColor(on ? GOOD : BAD);
        boolean acc = MayaService.instance != null;
        aState.setText(acc ? "Accessibility: On ✓"
            : "Accessibility is off. Tap here to turn on");
        aState.setTextColor(acc ? GOOD : BAD);
    }

    void runBrain(String text) {
        Brain.handle(this, text, s -> status.setText(en(s)));
    }

    void sendText() {
        String t = input.getText().toString().trim();
        if (t.length() == 0) return;
        input.setText("");
        runBrain(t);
    }

    String get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setUseCaches(false);
        try {
            int responseCode = c.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new java.io.IOException("HTTP " + responseCode);
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    String codeText(int c) {
        if (c == 0) return "Clear sky";
        if (c == 1 || c == 2) return "Partly cloudy";
        if (c == 3) return "Cloudy";
        if (c == 45 || c == 48) return "Fog";
        if (c >= 51 && c <= 57) return "Drizzle";
        if (c >= 61 && c <= 67) return "Rain";
        if (c >= 71 && c <= 77) return "Snow";
        if (c >= 80 && c <= 82) return "Heavy rain";
        if (c >= 95) return "Thunderstorm";
        return "Cloudy";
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
                if (!gj.has("results") || gj.getJSONArray("results").length() == 0) {
                    lastWeather = 0;
                    showWeather("--°", "City not found, tap to change");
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
                showWeather(t + "°", codeText(code) + "\nHumidity " + h + "%");
            } catch (Exception e) {
                lastWeather = 0;
                showWeather("--°", "No internet");
            }
        }).start();
    }

    void askCity() {
        final EditText e = new EditText(this);
        e.setHint("City name, e.g. Dhaka");
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
            .setTitle("Change city")
            .setView(e)
            .setPositiveButton("OK", (d, w) -> {
                String c = e.getText().toString().trim();
                if (c.length() > 0) {
                    getSharedPreferences("maya", MODE_PRIVATE)
                        .edit().putString("city", c).apply();
                    wTemp.setText("--°");
                    wSub.setText("Loading...");
                    loadWeather();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    void showMenu() {
        final String[] items = {
            "Accessibility settings",
            "Change city (weather)",
            "Change voice",
            "Test: open CapCut and tap New video",
            "Read the screen after 5 seconds"
        };
        new AlertDialog.Builder(this).setItems(items, (d, which) -> {
            if (which == 0) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } else if (which == 1) {
                askCity();
            } else if (which == 2) {
                String s = Speaker.next(this);
                status.setText(en(s));
                Speaker.say(this, s);
            } else if (which == 3) {
                runBrain("capcut খোলো তারপর click new video");
            } else if (which == 4) {
                status.setText("Go to the app you want to read. Reading in 5 seconds...");
                handler.postDelayed(() -> {
                    if (MayaService.instance == null) {
                        status.setText("Turn on Accessibility first");
                    } else {
                        status.setText(en(MayaService.instance.readScreen()));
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
        lState.setText("On");
        lState.setTextColor(GOOD);
        status.setText("Always listening. Say: \"Maya, open YouTube\"");
    }

    void stopBackground() {
        Intent i = new Intent(this, ListenService.class);
        i.setAction("STOP");
        startService(i);
        lState.setText("Off");
        lState.setTextColor(BAD);
        status.setText("Always listening is off");
    }

    void startListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            startAfterPermission = false;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.setText("Speech service is not available on this phone");
            return;
        }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) { status.setText("Listening..."); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] buf) {}
                public void onEndOfSpeech() {}
                public void onError(int e) {
                    status.setText("Could not hear, try again (" + e + ")");
                }
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
                public void onResults(Bundle r) {
                    ArrayList<String> list =
                        r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list != null && !list.isEmpty()) {
                        StringBuilder all = new StringBuilder("Heard: ");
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
        super.onRequestPermissionsResult(c, p, g);
        startAfterPermission = false;
        boolean audioOk = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED;
        if (c == 2) {
            if (startAfterPermission && audioOk) {
                launchService();
            } else {
                status.setText("Microphone permission is needed for always listening");
            }
        } else if (audioOk) {
            startListen();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (sr != null) {
            try {
                sr.cancel();
                sr.destroy();
            } catch (Exception ignored) {
                // The speech service may already be disconnected.
            }
            sr = null;
        }
        super.onDestroy();
    }
}
