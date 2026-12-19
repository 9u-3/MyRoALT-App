package com.myroalt.android;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EditText etPlaceId = findViewById(R.id.etPlaceId);
        EditText etPackages = findViewById(R.id.etPackages);
        EditText etScript = findViewById(R.id.etScript);
        Button btnStart = findViewById(R.id.btnStart);

        String defaultScript = "getgenv().script_mode = \"FARM\"\n" +
                "task.spawn(function()\n" +
                "    loadstring(game:HttpGet(\"https://githubusercontent.com\"))()\n" +
                "end)";
        etScript.setText(defaultScript);

        requestPermissionsIfNeeded();

        btnStart.setOnClickListener(v -> {
            Intent intent = new Intent(this, AccountManagerService.class);
            intent.putExtra("PLACE_ID", etPlaceId.getText().toString().trim());
            intent.putExtra("PACKAGES", etPackages.getText().toString().trim());
            intent.putExtra("USER_SCRIPT", etScript.getText().toString());

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            Toast.makeText(this, "تم تشغيل البوت في الخلفية بنجاح!", Toast.LENGTH_SHORT).show();
        });
    }

    private void requestPermissionsIfNeeded() {
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }
    }
}
