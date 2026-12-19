package com.myroalt.android;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.io.File;
import java.io.FileWriter;
import java.util.List;

public class AccountManagerService extends Service {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String[] accountPackages = {"com.roblox.client"};
    private String placeId = "104715542330896";
    private String userScript = "";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String pid = intent.getStringExtra("PLACE_ID");
            String pkgs = intent.getStringExtra("PACKAGES");
            String scr = intent.getStringExtra("USER_SCRIPT");

            if (pid != null && !pid.isEmpty()) placeId = pid;
            if (pkgs != null && !pkgs.isEmpty()) accountPackages = pkgs.split(",");
            if (scr != null) userScript = scr;
        }

        startForegroundNotification();
        injectAutoExecScripts();
        startMonitoringLoop();

        return START_STICKY;
    }

    // 1. حقن السكربت في مسار Delta/Autoexecute الصحيح في الذاكرة الداخلية
    private void injectAutoExecScripts() {
        String fullLuaCode = "repeat task.wait() until game:IsLoaded()\n" +
                "task.wait(8)\n" +
                userScript + "\n\n" +
                "-- Anti-AFK\n" +
                "local VirtualUser = game:GetService(\"VirtualUser\")\n" +
                "game:GetService(\"Players\").LocalPlayer.Idled:Connect(function()\n" +
                "    VirtualUser:CaptureController()\n" +
                "    VirtualUser:ClickButton2(Vector2.new())\n" +
                "end)\n\n" +
                "-- Auto-Rejoin\n" +
                "task.spawn(function()\n" +
                "    local overlay = game:GetService(\"CoreGui\"):WaitForChild(\"RobloxPromptGui\"):WaitForChild(\"promptOverlay\")\n" +
                "    overlay.ChildAdded:Connect(function(child)\n" +
                "        if child.Name == \"ErrorPrompt\" then\n" +
                "            task.wait(3)\n" +
                "            game:GetService(\"TeleportService\"):Teleport(game.PlaceId, game:GetService(\"Players\").LocalPlayer)\n" +
                "        end\n" +
                "    end)\n" +
                "end)";

        try {
            // المسار المباشر لمجلد دلتا في الذاكرة الداخلية
            File deltaAutoExec = new File(Environment.getExternalStorageDirectory(), "Delta/Autoexecute");
            if (!deltaAutoExec.exists()) deltaAutoExec.mkdirs();

            File scriptFile = new File(deltaAutoExec, "roalt_bot.lua");
            FileWriter writer = new FileWriter(scriptFile);
            writer.write(fullLuaCode);
            writer.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 2. حلقة المراقبة كل 45 ثانية لإعطاء الماب وقتاً كافياً للتحميل
    private void startMonitoringLoop() {
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                for (String rawPkg : accountPackages) {
                    String pkg = rawPkg.trim();
                    if (!pkg.isEmpty() && !isAppRunning(pkg)) {
                        launchInFloatingWindow(pkg);
                    }
                }
                handler.postDelayed(this, 45000);
            }
        };
        handler.post(runnable);
    }

    private boolean isAppRunning(String packageName) {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return false;
        List<ActivityManager.RunningAppProcessInfo> processes = am.getRunningAppProcesses();
        if (processes != null) {
            for (ActivityManager.RunningAppProcessInfo proc : processes) {
                if (proc.processName.equals(packageName)) return true;
            }
        }
        return false;
    }

    private void launchInFloatingWindow(String packageName) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("roblox://placeId=" + placeId));
            intent.setPackage(packageName);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);

            ActivityOptions options = ActivityOptions.makeBasic();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                options.setLaunchBounds(new Rect(50, 50, 450, 350));
            }
            startActivity(intent, options.toBundle());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startForegroundNotification() {
        String channelId = "RoALT_Channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Android RoALT Service", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);

        Notification notification = builder
                .setContentTitle("Android RoALT يعمل في الخلفية")
                .setContentText("يتم مراقبة الحسابات وإعادة إدخالها تلقائياً...")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build();

        startForeground(1, notification);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
