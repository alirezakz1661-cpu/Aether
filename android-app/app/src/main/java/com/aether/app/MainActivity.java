package com.aether.app;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;
import java.io.File;
import java.net.InetSocketAddress;
import java.net.Socket;

public class MainActivity extends Activity {
    private static final int VPN_REQUEST = 100;
    private TextView status;
    private Button connect;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        CrashRecorder.install(this);
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(32, 32, 32, 32);

        TextView title = new TextView(this);
        title.setText("AETHER");
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setText("Disconnected");
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);

        connect = new Button(this);
        connect.setText("Connect");
        connect.setOnClickListener(v -> requestVpnPermission());

        layout.addView(title);
        layout.addView(status);
        layout.addView(connect);
        setContentView(layout);
    }

    private void setStatus(String message) {
        runOnUiThread(() -> status.setText(message));
    }

    private void requestVpnPermission() {
        Intent intent = VpnService.prepare(this);
        if (intent != null) {
            startActivityForResult(intent, VPN_REQUEST);
        } else {
            beginConnection();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST) {
            if (resultCode == RESULT_OK) beginConnection();
            else setStatus("VPN permission denied");
        }
    }

    private JSONObject pollJob(long id) throws Exception {
        for (int i = 0; i < 360; i++) {
            JSONObject outer = new JSONObject(AetherNative.jobPoll(id));
            if (!outer.optBoolean("ok"))
                throw new Exception(outer.optString("error"));

            JSONObject state = outer.getJSONObject("result");
            if ("done".equals(state.optString("state"))) {
                JSONObject result = state.getJSONObject("result");
                if (!result.optBoolean("ok"))
                    throw new Exception(result.optString("error"));
                AetherNative.jobFree(id);
                return result;
            }
            Thread.sleep(500);
        }
        throw new Exception("Operation timed out");
    }

    private void beginConnection() {
        connect.setEnabled(false);
        setStatus("Preparing WireGuard identity...");

        new Thread(() -> {
            long tunnelJob = 0;
            try {
                JSONObject open = new JSONObject()
                    .put("path", new File(getFilesDir(), "aether-wg.json").getAbsolutePath())
                    .put("transport", "wg");

                JSONObject opened = new JSONObject(
                    AetherNative.identityOpen(open.toString()));

                if (!opened.optBoolean("ok"))
                    throw new Exception(opened.optString("error"));

                JSONObject identityResult = pollJob(opened.getLong("job"));
                long identityId = identityResult.getLong("identity");

                setStatus("Searching for a WireGuard server...");

                JSONObject scan = new JSONObject()
                    .put("transport", "wg")
                    .put("mode", "balanced");

                JSONObject scanReply = new JSONObject(
                    AetherNative.scanStart(identityId, scan.toString()));

                if (!scanReply.optBoolean("ok"))
                    throw new Exception(scanReply.optString("error"));

                JSONObject scanResult = pollJob(scanReply.getLong("job"));
                JSONObject endpoint = scanResult.getJSONObject("endpoint");

                String peer = endpoint.getString("ip") + ":" + endpoint.getInt("port");

                setStatus("Starting Aether engine...");

                JSONObject tunnel = new JSONObject()
                    .put("peer", peer)
                    .put("transport", "wg")
                    .put("socks", "127.0.0.1:1819");

                JSONObject tunnelReply = new JSONObject(
                    AetherNative.tunnelStart(identityId, tunnel.toString()));

                if (!tunnelReply.optBoolean("ok"))
                    throw new Exception(tunnelReply.optString("error"));

                tunnelJob = tunnelReply.getLong("job");

                setStatus("Waiting for Aether SOCKS service...");

                boolean ready = false;
                for (int i = 0; i < 60; i++) {
                    try (Socket socket = new Socket()) {
                        socket.connect(new InetSocketAddress("127.0.0.1", 1819), 500);
                        ready = true;
                        break;
                    } catch (Exception ignored) {
                        Thread.sleep(500);
                    }
                }

                if (!ready) throw new Exception("Aether SOCKS service did not start");

                setStatus("Starting Android VPN bridge...");

                Intent service = new Intent(this, AetherVpnService.class);
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    startForegroundService(service);
                else
                    startService(service);

                setStatus("VPN bridge started; testing traffic is still required");

            } catch (Exception e) {
                if (tunnelJob != 0) AetherNative.jobCancel(tunnelJob);
                setStatus("Connection failed: " + e.getMessage());
                runOnUiThread(() -> connect.setEnabled(true));
            }
        }).start();
    }
}
