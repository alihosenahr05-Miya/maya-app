package com.maya.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

public class Routine {
    static Handler h = new Handler(Looper.getMainLooper());
    static int token = 0;
    public static boolean running = false;

    public static boolean matches(String s) {
        boolean vid = s.contains("ভিডিও") || s.contains("ভিডিয়ো") || s.contains("video");
        boolean act = s.contains("তোল") || s.contains("আপলোড") || s.contains("পোস্ট")
            || s.contains("এক্সপোর্ট") || s.contains("বানাও") || s.contains("বানা")
            || s.contains("export") || s.contains("upload") || s.contains("post");
        return vid && act;
    }

    public static boolean isStop(String s) {
        return s.contains("থামো") || s.contains("থামাও") || s.contains("থাম ")
            || s.equals("stop") || s.contains("stop ") || s.endsWith(" stop");
    }

    public static void cancel() {
        token++;
        running = false;
    }

    public static void start(Context ctx, String cmd, Brain.Out out) {
        if (running) {
            out.say("Already running. Say stop to cancel.");
            return;
        }
        String target = null;
        if (cmd.contains("youtube")) target = "YouTube";
        else if (cmd.contains("facebook")) target = "Facebook";
        else if (cmd.contains("instagram")) target = "Instagram";
        else if (cmd.contains("whatsapp")) target = "WhatsApp";
        running = true;
        token++;
        h.post(new Job(ctx, out, target, token));
    }

    static String bnName(String t) {
        if ("YouTube".equals(t)) return "ইউটিউব";
        if ("Facebook".equals(t)) return "ফেসবুক";
        if ("Instagram".equals(t)) return "ইনস্টাগ্রাম";
        if ("WhatsApp".equals(t)) return "হোয়াটসঅ্যাপ";
        return t;
    }

    static class Job implements Runnable {
        final Context ctx;
        final Brain.Out out;
        final String target;
        final int my;
        int stage = 0;
        int tries = 0;

        Job(Context c, Brain.Out o, String t, int m) {
            ctx = c;
            out = o;
            target = t;
            my = m;
        }

        void say(String en, String bn) {
            out.say(en);
            if (bn != null) Speaker.say(ctx, bn);
        }

        void next(int st, long ms) {
            stage = st;
            tries = 0;
            h.postDelayed(this, ms);
        }

        void again(long ms) {
            h.postDelayed(this, ms);
        }

        void fail(String en, String bn) {
            MayaService s = MayaService.instance;
            String seen = (s != null) ? s.readScreen() : "";
            if (seen.length() > 160) seen = seen.substring(0, 160);
            say(en + "\nScreen: " + seen, bn);
            running = false;
        }

        void done(String en, String bn) {
            say(en, bn);
            running = false;
        }

        @Override
        public void run() {
            if (my != token) return;
            MayaService s = MayaService.instance;
            if (s == null) {
                done("Turn on Accessibility first", "আগে অ্যাক্সেসিবিলিটি চালু করুন");
                return;
            }
            PackageManager pm = ctx.getPackageManager();
            switch (stage) {
                case 0: {
                    Intent l = pm.getLaunchIntentForPackage("com.lemon.lvoverseas");
                    if (l == null) {
                        done("CapCut not found", "ক্যাপকাট পাইনি");
                        return;
                    }
                    say("Opening CapCut...", "ক্যাপকাট খুলছি");
                    Brain.launch(ctx, l);
                    next(1, 3500);
                    return;
                }
                case 1: {
                    tries++;
                    if (s.clickText("New video")) {
                        say("Tapped New video", null);
                        next(2, 2500);
                        return;
                    }
                    if (tries == 6 || tries == 11) s.goBack();
                    if (tries > 16) {
                        fail("Could not find New video", "নিউ ভিডিও পাইনি");
                        return;
                    }
                    again(1500);
                    return;
                }
                case 2: {
                    tries++;
                    if (s.hasText("Videos") && s.hasText("Photos")) {
                        say("Choosing the newest video...", "সর্বশেষ ভিডিও বাছছি");
                        s.tapFraction(0.21f, 0.169f);
                        next(3, 1800);
                        return;
                    }
                    if (tries > 12) {
                        fail("Video list did not open", "ভিডিওর তালিকা খোলেনি");
                        return;
                    }
                    again(1500);
                    return;
                }
                case 3: {
                    tries++;
                    if (s.hasText("Add (")) {
                        s.clickText("Add (");
                        say("Adding it to the editor...", "এডিটরে নিচ্ছি");
                        next(4, 3000);
                        return;
                    }
                    if (tries == 3) s.tapFraction(0.21f, 0.169f);
                    if (tries > 8) {
                        fail("Could not select the video", "ভিডিও বাছতে পারিনি");
                        return;
                    }
                    again(1500);
                    return;
                }
                case 4: {
                    tries++;
                    if (s.hasText("Add audio") && s.hasText("Export")) {
                        if (s.clickText("Export")) {
                            say("Exporting...", "এক্সপোর্ট করছি");
                            next(5, 4000);
                            return;
                        }
                    }
                    if (tries > 40) {
                        fail("The editor did not open", "এডিটর খোলেনি");
                        return;
                    }
                    again(1500);
                    return;
                }
                case 5: {
                    tries++;
                    if (s.hasText("Saved to device")) {
                        if (target == null) {
                            done("Saved to device ✓", "ভিডিও সেভ হয়েছে");
                        } else {
                            say("Saved to device ✓", "ভিডিও সেভ হয়েছে");
                            next(6, 1500);
                        }
                        return;
                    }
                    if (tries % 20 == 0) say("Still exporting...", null);
                    if (tries > 200) {
                        fail("Export is taking too long or is blocked", "এক্সপোর্ট আটকে গেছে");
                        return;
                    }
                    again(3000);
                    return;
                }
                case 6: {
                    tries++;
                    if (s.clickText(target)) {
                        done("Opened " + target + ". Please check and upload it yourself.",
                            bnName(target) + " খুলেছি। দেখে নিয়ে আপনি আপলোড করুন");
                        return;
                    }
                    if (tries == 2 || tries == 4 || tries == 6) s.swipeLeftAt(0.506f);
                    if (tries > 9) {
                        fail("Could not find " + target + " on the share screen",
                            bnName(target) + " পাইনি");
                        return;
                    }
                    again(1500);
                    return;
                }
                default:
                    running = false;
            }
        }
    }
}
