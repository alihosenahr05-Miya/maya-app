package com.maya.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

public class ListenService extends Service {
    public static boolean running = false;
    static final String CH = "maya_listen";
    SpeechRecognizer sr;
    Handler h = new Handler(Looper.getMainLooper());
    boolean active = false;
    Runnable loop = new Runnable() {
        public void run() { listen(); }
    };

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (active) return START_STICKY;
        active = true;
        running = true;
        Notification n = buildNote("\"মায়া\" বলে ডাকুন");
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(1, n);
        }
        listen();
        return START_STICKY;
    }

    Notification buildNote(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CH, "Maya", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(c);
            b = new Notification.Builder(this, CH);
        } else {
            b = new Notification.Builder(this);
        }
        Intent stop = new Intent(this, ListenService.class);
        stop.setAction("STOP");
        PendingIntent pi = PendingIntent.getService(this, 0, stop,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        b.setContentTitle("Maya শুনছে")
         .setContentText(text)
         .setSmallIcon(android.R.drawable.ic_btn_speak_now)
         .setOngoing(true)
         .addAction(android.R.drawable.ic_delete, "বন্ধ করুন", pi);
        return b.build();
    }

    void restart(long ms) {
        h.removeCallbacks(loop);
        h.postDelayed(loop, ms);
    }

    void resetRecognizer() {
        if (sr != null) {
            try { sr.destroy(); } catch (Exception e) {}
            sr = null;
        }
    }

    void listen() {
        if (!active) return;
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) {}
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
                public void onError(int e) {
                    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        stopSelf();
                        return;
                    }
                    if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                            || e == SpeechRecognizer.ERROR_CLIENT) {
                        resetRecognizer();
                        restart(1500);
                    } else {
                        restart(400);
                    }
                }
                public void onResults(Bundle r) {
                    ArrayList<String> list =
                        r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list != null && !list.isEmpty()) process(list);
                    restart(400);
                }
            });
        }
        Intent in = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        in.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        in.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        try {
            sr.startListening(in);
        } catch (Exception e) {
            resetRecognizer();
            restart(2000);
        }
    }

    void process(ArrayList<String> list) {
        String best = Brain.pickBest(list, true);
        if (best == null) return;
        String body = Brain.afterWake(best);
        if (body == null || body.length() < 2) return;
        MayaService.lastResult = "শুনলাম: " + best;
        Brain.handle(this, body, new Brain.Out() {
            public void say(String s) {
                MayaService.lastResult = s;
                NotificationManager nm =
                    (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                nm.notify(1, buildNote(s));
            }
        });
    }

    @Override
    public void onDestroy() {
        active = false;
        running = false;
        h.removeCallbacksAndMessages(null);
        resetRecognizer();
        super.onDestroy();
    }
}
