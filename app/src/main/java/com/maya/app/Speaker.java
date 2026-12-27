package com.maya.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;

public class Speaker {
    static TextToSpeech tts;
    static boolean ready = false;
    static String pending = null;
    static Context app;
    static ArrayList<Voice> voices = new ArrayList<>();
    static float[] pitches = {1.3f, 1.0f, 1.6f};
    static int idx = 0;

    static String[][] names = {
        {"youtube", "ইউটিউব"}, {"facebook", "ফেসবুক"},
        {"chrome", "ক্রোম"}, {"whatsapp", "হোয়াটসঅ্যাপ"},
        {"settings", "সেটিংস"}, {"instagram", "ইনস্টাগ্রাম"},
        {"messenger", "মেসেঞ্জার"}, {"capcut", "ক্যাপকাট"},
        {"new video", "নিউ ভিডিও"}
    };

    static int total() {
        return Math.max(1, voices.size()) * pitches.length;
    }

    static void applyVoice() {
        if (tts == null) return;
        try {
            if (!voices.isEmpty()) {
                int vi = idx % voices.size();
                tts.setVoice(voices.get(vi));
                int pi = (idx / voices.size()) % pitches.length;
                tts.setPitch(pitches[pi]);
            } else {
                tts.setPitch(pitches[idx % pitches.length]);
            }
        } catch (Exception e) {
        }
    }

    static void loadVoices() {
        voices.clear();
        try {
            Set<Voice> all = tts.getVoices();
            if (all != null) {
                for (Voice v : all) {
                    if ("bn".equals(v.getLocale().getLanguage())) voices.add(v);
                }
            }
        } catch (Exception e) {
        }
        Collections.sort(voices, (a, b) -> a.getName().compareTo(b.getName()));
    }

    public static void init(Context ctx) {
        if (tts != null) return;
        app = ctx.getApplicationContext();
        idx = app.getSharedPreferences("maya", Context.MODE_PRIVATE).getInt("voice", 0);
        tts = new TextToSpeech(app, st -> {
            if (st != TextToSpeech.SUCCESS) return;
            int r = tts.setLanguage(new Locale("bn", "BD"));
            if (r == TextToSpeech.LANG_MISSING_DATA
                    || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                r = tts.setLanguage(new Locale("bn", "IN"));
            }
            if (r == TextToSpeech.LANG_MISSING_DATA
                    || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                return;
            }
            loadVoices();
            if (idx >= total()) idx = 0;
            applyVoice();
            ready = true;
            if (pending != null) speakNow(pending);
        });
    }

    public static String next(Context ctx) {
        init(ctx);
        if (!ready) return "কণ্ঠ প্রস্তুত হচ্ছে, আবার বলুন";
        idx = (idx + 1) % total();
        app.getSharedPreferences("maya", Context.MODE_PRIVATE)
            .edit().putInt("voice", idx).apply();
        applyVoice();
        return "কণ্ঠ বদলালাম, নম্বর " + (idx + 1);
    }

    public static void say(Context ctx, String raw) {
        if (raw == null) return;
        String s = raw.trim();
        if (s.length() == 0 || s.startsWith("স্ক্রিনে")) return;
        s = s.replace(":", "");
        for (String[] n : names) s = s.replace(n[0], n[1]);
        if (s.length() > 80) s = s.substring(0, 80);
        pending = s;
        if (tts == null) {
            init(ctx);
            return;
        }
        if (ready) speakNow(s);
    }

    static void speakNow(String t) {
        if (t == null || tts == null) return;
        tts.setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build());
        tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "maya");
    }
}
