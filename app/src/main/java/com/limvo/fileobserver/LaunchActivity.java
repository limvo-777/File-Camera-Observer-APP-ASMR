package com.limvo.fileobserver;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.support.v4.content.ContextCompat;
import android.support.v7.app.AppCompatActivity;
import android.view.View;
import android.widget.TextView;

/** Show the brand briefly and only enter the monitor selector with storage access. */
public final class LaunchActivity extends AppCompatActivity {
    private static final int STORAGE = 41;
    private static final String[] ACCESS = {
        Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE
    };
    private static final String READY_AT = "readyAt";
    private static final String ASKED = "asked";
    private long readyAt;
    private boolean asked;
    private boolean leaving;
    private boolean resumed;
    private View retry;

    private final Runnable advance = new Runnable() {
        @Override public void run() {
            if (!resumed || leaving || isFinishing()) return;
            for (String permission : ACCESS) {
                if (ContextCompat.checkSelfPermission(LaunchActivity.this, permission)
                        != PackageManager.PERMISSION_GRANTED) {
                    if (asked) showExplanation();
                    else askForStorage();
                    return;
                }
            }
            leaving = true;
            startActivity(new Intent(LaunchActivity.this, SelectActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.launch);
        readyAt = state == null ? SystemClock.uptimeMillis() + 2000 : state.getLong(READY_AT);
        asked = state != null && state.getBoolean(ASKED);
        retry = findViewById(R.id.grant_storage);
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                askForStorage();
            }
        });
    }

    private void askForStorage() {
        asked = true;
        retry.setVisibility(View.GONE);
        android.support.v4.app.ActivityCompat.requestPermissions(this, ACCESS.clone(), STORAGE);
    }

    private void showExplanation() {
        TextView caption = findViewById(R.id.launch_message);
        caption.setText(R.string.storage_explanation);
        retry.setVisibility(View.VISIBLE);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        retry.postDelayed(advance, Math.max(0L, readyAt - SystemClock.uptimeMillis()));
    }

    @Override protected void onPause() {
        resumed = false;
        retry.removeCallbacks(advance);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean(ASKED, asked);
        state.putLong(READY_AT, readyAt);
        super.onSaveInstanceState(state);
    }

    @Override public void onRequestPermissionsResult(int request, String[] names, int[] results) {
        super.onRequestPermissionsResult(request, names, results);
        // A cancelled request can have an empty result. Read actual grants on resume.
        if (request == STORAGE && resumed) {
            retry.removeCallbacks(advance);
            retry.post(advance);
        }
    }
}
