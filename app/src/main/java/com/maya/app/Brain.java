package com.maya.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;

public class Brain {
    public interface Out { void say(String s); }

    static Handler handler = new Handler(Looper.getMainLooper());

    static String[][] bn = {
        {"ইউটিউব", "youtube"}, {"ইউ টিউব", "youtube"}, {"ইউটিউভ", "youtube"},
        {"ফেসবুক", "facebook"}, {"ফেস বুক", "facebook"},
        {"ক্রোম", "chrome"}, {"হোয়াটসঅ্যাপ", "whatsapp"},
        {"সেটিংস", "settings"}, {"ইনস্টাগ্রাম", "instagram"},
        {"মেসেঞ্জার", "messenger"}
    };

    static String[][] btnNames = {
        {"নিউ ভিডিও", "new video"}, {"এক্সপোর্ট", "export"},
        {"নেক্সট", "next"}, {"আপলোড", "upload"},
        {"শেয়ার", "share"}, {"সেভ", "save"},
        {"পোস্ট", "post"}, {"ক্রিয়েট", "create"},
        {"পাবলিশ", "publish"}
    };

    static String[] capHints = {"ক্যাপ", "কেপ", "কাপ", "ক্যাব", "কার্ড", "কাট", "কেএফ", "capcut", "cap cut"};
    static String[] appWords = {"youtube", "facebook", "chrome", "whatsapp", "settings", "instagram", "messenger"};
    static String[] wakeWords = {"মায়া", "মাইয়া", "মায়", "মাইআ", "maya", "maia"};

    public static boolean hasCapcutHint(String s) {
        for (String h : capHints) if (s.contains(h)) return true;
        return false;
    }

    public static boolean wantsOpen(String s) {
        return s.contains("খোল") || s.contains("যাও") || s.contains("ওপেন")
            || s.contains("চালু") || s.contains("open");
    }

    public static String afterWake(String s) {
        String low = s.toLowerCase();
        int best = -1;
        int len = 0;
        for (String w : wakeWords) {
            int idx = low.indexOf(w);
            if (idx >= 0 && (best < 0 || idx < best)) {
                best = idx;
                len = w.length();
            }
        }
        if (best < 0) return null;
        return low.substring(best + len).trim();
    }

    public static String pickBest(ArrayList<String> list, boolean needWake) {
        String firstWake = null;
        for (String c : list) {
            String body = c;
            if (needWake) {
                body = afterWake(c);
                if (body == null) continue;
            }
            String n = body.toLowerCase();
            for (String[] p : bn) n = n.replace(p[0], p[1]);
            if (Routine.matches(n)) return c;
            if (Routine.isStop(n)) return c;
            if (hasCapcutHint(n) && wantsOpen(n)) return c;
            for (String w : appWords) if (n.contains(w)) return c;
            if (n.contains("বদল") || n.contains("change")) return c;
            if (firstWake == null) firstWake = c;
        }
        if (needWake) return firstWake;
        return list.get(0);
    }

    public static void handle(Context ctx, String heard, Out out) {
        String t = heard.toLowerCase();
        for (String[] p : bn) t = t.replace(p[0], p[1]);
        if (Routine.running && Routine.isStop(t)) {
            Routine.cancel();
            out.say("Stopped");
            Speaker.say(ctx, "থেমে গেলাম");
            return;
        }
        if (Routine.matches(t)) {
            Routine.start(ctx, t, out);
            return;
        }
        String[] steps = t.split("তারপর| then ");
        runSteps(ctx, steps, 0, new StringBuilder(), out);
    }

    static void runSteps(final Context ctx, final String[] steps, final int i,
                         final StringBuilder log, final Out out) {
        if (i >= steps.length) return;
        String s = steps[i].trim();
        if (s.length() > 0) {
            String r = doStep(ctx, s);
            log.append(r).append("\n");
            out.say(log.toString());
            Speaker.say(ctx, r);
        }
        handler.postDelayed(new Runnable() {
            public void run() {
                runSteps(ctx, steps, i + 1, log, out);
            }
        }, 4000);
    }

    static void launch(Context ctx, Intent l) {
        Context c = (MayaService.instance != null) ? MayaService.instance : ctx;
        c.startActivity(l);
    }

    static String doStep(Context ctx, String s) {
        MayaService svc = MayaService.instance;
        PackageManager pm = ctx.getPackageManager();

        if ((s.contains("কণ্ঠ") || s.contains("কন্ঠ") || s.contains("গলা")
                || s.contains("ভয়েস") || s.contains("voice"))
                && (s.contains("বদল") || s.contains("change"))) {
            return Speaker.next(ctx);
        }

        if (hasCapcutHint(s) && wantsOpen(s)) {
            Intent l = pm.getLaunchIntentForPackage("com.lemon.lvoverseas");
            if (l != null) {
                launch(ctx, l);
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
        if (s.contains("পড়ো") || (s.contains("পড়") && s.contains("স্ক্রিন"))) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            return "স্ক্রিনে: " + svc.readScreen();
        }
        if (s.startsWith("লেখো ") || s.startsWith("type ")) {
            if (svc == null) return "আগে অ্যাক্সেসিবিলিটি চালু করুন";
            String text = s.substring(s.indexOf(' ') + 1);
            return svc.typeText(text) ? "লিখলাম: " + text : "লেখার ঘর খুঁজে পাইনি";
        }

        Intent q = new Intent(Intent.ACTION_MAIN);
        q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(q, 0);
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (label.length() >= 3 && s.contains(label)) {
                Intent l = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if (l != null) {
                    launch(ctx, l);
                    return "খুলছি: " + label;
                }
            }
        }
        return "বুঝিনি: " + s;
    }
}
