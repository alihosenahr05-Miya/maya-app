package com.maya.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

public class Speaker {
    static TextToSpeech tts;
    static boolean ready = false;
    static String pending = null;
    public static String lastError = "";

    static String[][] names = {
        {"youtube", "ইউটিউব"}, {"facebook", "ফেসবুক"},
        {"chrome", "ক্রোম"}, {"whatsapp", "হোয়াটসঅ্যাপ"},
        {"settings", "সেটিংস"}, {"instagram", "ইনস্টাগ্রাম"},
        {"messenger", "মেসেঞ্জার"}, {"capcut", "ক্যাপকাট"},
        {"new video", "নিউ ভিডিও"}
    };

    public static void say(Context ctx, String raw) {
        if (raw == null) return;
        String s = raw.trim();
        if (s.length() == 0 || s.startsWith("স্ক্রিনে")) return;
        s = s.replace(":", "");
        for (String[] n : names) s = s.replace(n[0], n[1]);
        if (s.length() > 80) s = s.substring(0, 80);
        if (tts == null) {
            pending = s;
            tts = new TextToSpeech(ctx.getApplicationContext(), st -> {
                if (st != TextToSpeech.SUCCESS) {
                    lastError = "কথা বলার সার্ভিস চালু হয়নি";
                    return;
                }
                int r = tts.setLanguage(new Locale("bn", "BD"));
                if (r == TextToSpeech.LANG_MISSING_DATA
                        || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    r = tts.setLanguage(new Locale("bn", "IN"));
                }
                if (r == TextToSpeech.LANG_MISSING_DATA
                        || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    lastError = "ফোনে বাংলা কণ্ঠ নেই";
                    return;
                }
                ready = true;
                speakNow(pending);
            });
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
