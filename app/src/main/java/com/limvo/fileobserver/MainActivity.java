package com.limvo.fileobserver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Environment;
import android.support.v4.content.ContextCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.support.v7.app.AppCompatActivity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class MainActivity extends AppCompatActivity implements View.OnClickListener {
    private static final int PICK_PATH = 10;
    private static final List<String> history = new ArrayList<>();
    private static final LinkedHashSet<String> pending = new LinkedHashSet<>();
    private final File storage = Environment.getExternalStorageDirectory();
    private EditText field;
    private ArrayAdapter<String> rows;

    private final BroadcastReceiver updates = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent update) {
            String entry = update.getStringExtra(FileObserverService.ENTRY);
            if (entry != null) pending.add(entry);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        field = findViewById(R.id.editTextPath);
        field.setText(MonitorPaths.relative(storage, getIntent().getStringExtra("path")));
        ListView log = findViewById(R.id.listviewA);
        rows = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, history);
        log.setAdapter(rows);
        log.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View row, int index, long id) {
                refresh();
            }
        });
        for (int id : new int[]{R.id.button, R.id.button2, R.id.button3, R.id.button4, R.id.btn_select}) {
            findViewById(id).setOnClickListener(this);
        }
        LocalBroadcastManager.getInstance(this).registerReceiver(updates,
                new IntentFilter(FileObserverService.UPDATE));
    }

    @Override protected void onDestroy() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(updates);
        super.onDestroy();
    }

    private void refresh() {
        history.addAll(pending);
        pending.clear();
        rows.notifyDataSetChanged();
    }

    @Override public void onClick(View view) {
        switch (view.getId()) {
            case R.id.btn_select:
                startActivityForResult(new Intent(this, explorer.class), PICK_PATH);
                break;
            case R.id.button:
                try {
                    File target = MonitorPaths.resolve(storage, field.getText().toString());
                    if (!target.exists()) throw new IOException();
                    ContextCompat.startForegroundService(this, new Intent(this, FileObserverService.class)
                            .putExtra("path", target.getPath()));
                    field.setEnabled(false);
                    rows.add("==== LOG START ====");
                } catch (IOException invalid) {
                    Toast.makeText(this, R.string.invalid_path, Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.button2:
                stopService(new Intent(this, FileObserverService.class));
                field.setEnabled(true);
                refresh();
                rows.add("==== LOG STOP ====");
                break;
            case R.id.button3:
                pending.clear();
                rows.clear();
                rows.add("==== LOG CLEAR ====");
                break;
            case R.id.button4:
                refresh();
                break;
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_PATH && result == RESULT_OK && data != null) {
            field.setText(MonitorPaths.relative(storage, data.getStringExtra("path")));
        }
    }

    @Override public void onBackPressed() {
        startActivity(new Intent(this, SelectActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("path", field.getText().toString()));
        finish();
    }
}
