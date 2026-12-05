package com.aether.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(32, 32, 32, 32);

        TextView title = new TextView(this);
        title.setText("AETHER");
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);

        TextView status = new TextView(this);
        status.setText("Disconnected");
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);

        Button connect = new Button(this);
        connect.setText("Connect");
        connect.setOnClickListener(v ->
            status.setText("VPN service is not configured yet")
        );

        layout.addView(title);
        layout.addView(status);
        layout.addView(connect);

        setContentView(layout);
    }
}
