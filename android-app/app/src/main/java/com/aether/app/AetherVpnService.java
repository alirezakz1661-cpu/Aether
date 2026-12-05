package com.aether.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import hev.htproxy.TProxyService;

public class AetherVpnService extends VpnService {
    private static final String CHANNEL_ID = "aether_vpn";
    private static final int NOTIFICATION_ID = 1001;
    private ParcelFileDescriptor tun;

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Aether VPN", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Aether")
            .setContentText("Starting VPN tunnel")
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .build();
        startForeground(NOTIFICATION_ID, notification);

        try {
            Builder builder = new Builder()
                .addDisallowedApplication(getPackageName())
                .setSession("Aether")
                .setMtu(1500)
                .addAddress("10.111.0.1", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1");

            tun = builder.establish();
            if (tun == null) throw new IllegalStateException("TUN creation failed");

            File config = new File(getFilesDir(), "hev.yml");
            try (InputStream in = getAssets().open("hev.yml");
                 FileOutputStream out = new FileOutputStream(config)) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }

            if (!TProxyService.TProxyStartService(config.getAbsolutePath(), tun.getFd())) {
                throw new IllegalStateException("Hev tunnel start failed");
            }

            updateNotification("TUN bridge started; Aether engine not connected");
        } catch (Exception e) {
            updateNotification("VPN error: " + e.getMessage());
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void updateNotification(String message) {
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Aether")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .build();
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification);
    }

    @Override
    public void onDestroy() {
        TProxyService.TProxyStopService();
        if (tun != null) {
            try { tun.close(); } catch (Exception ignored) {}
            tun = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return super.onBind(intent);
    }
}
