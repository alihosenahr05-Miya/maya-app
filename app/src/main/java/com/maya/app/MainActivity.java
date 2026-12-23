package com.maya.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 96, 24, 24);
        sv.addView(box);

        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(i, 0);

        for (ResolveInfo r : apps) {
            final String pkg = r.activityInfo.packageName;
            TextView t = new TextView(this);
            t.setText(r.loadLabel(pm) + "\n" + pkg);
            t.setTextSize(16);
            t.setPadding(0, 20, 0, 20);
            t.setOnClickListener(v -> {
                Intent l = getPackageManager().getLaunchIntentForPackage(pkg);
                if (l != null) startActivity(l);
            });
            box.addView(t);
        }
        setContentView(sv);
    }
}
