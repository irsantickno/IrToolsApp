package com.irtools.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class AutomationActivity extends Activity {
    private static final String DEMO_URL = "file:///android_asset/demo_game.html";
    private static final int COLOR_BG = Color.rgb(5, 8, 6);
    private static final int COLOR_PANEL = Color.rgb(10, 17, 12);
    private static final int COLOR_ACCENT = Color.rgb(88, 242, 139);

    private WebView gameView;
    private TextView statusView;
    private Button startButton;
    private Button stopButton;
    private boolean pageReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createLayout());
        configureWebView();

        if (savedInstanceState == null) {
            gameView.loadUrl(DEMO_URL);
        } else {
            gameView.restoreState(savedInstanceState);
        }
    }

    private View createLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(12), dp(8));
        header.setBackgroundColor(COLOR_PANEL);

        Button backButton = makeButton("←", false);
        backButton.setOnClickListener(view -> finish());
        header.addView(backButton, new LinearLayout.LayoutParams(dp(48), dp(44)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(10), 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("IRTOOLS AUTOMATION LAB");
        title.setTextColor(Color.WHITE);
        title.setTextSize(14);
        title.setTypeface(title.getTypeface(), 1);

        statusView = new TextView(this);
        statusView.setText("Demo siap dimuat");
        statusView.setTextColor(Color.rgb(130, 145, 135));
        statusView.setTextSize(10);
        titleBox.addView(title);
        titleBox.addView(statusView);
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(header, new LinearLayout.LayoutParams(-1, dp(62)));

        gameView = new WebView(this);
        gameView.setBackgroundColor(COLOR_BG);
        root.addView(gameView, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(dp(12), dp(9), dp(12), dp(12));
        controls.setBackgroundColor(COLOR_PANEL);

        startButton = makeButton("START AUTO", true);
        stopButton = makeButton("STOP", false);
        stopButton.setEnabled(false);
        startButton.setOnClickListener(view -> startAutomation());
        stopButton.setOnClickListener(view -> stopAutomation());

        controls.addView(startButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        stopParams.setMargins(dp(9), 0, 0, 0);
        controls.addView(stopButton, stopParams);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(69)));
        return root;
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(11);
        button.setTypeface(button.getTypeface(), 1);
        button.setAllCaps(false);
        button.setTextColor(primary ? Color.rgb(5, 16, 9) : Color.WHITE);
        button.setBackgroundColor(primary ? COLOR_ACCENT : Color.rgb(18, 35, 23));
        return button;
    }

    private void configureWebView() {
        WebSettings settings = gameView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSafeBrowsingEnabled(true);

        AutomationBridge bridge = new AutomationBridge();
        gameView.addJavascriptInterface(bridge, "AndroidBridge");
        gameView.addJavascriptInterface(bridge, "RadarBridge");
        gameView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                return !url.startsWith("file:///android_asset/");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = DEMO_URL.equals(url);
                statusView.setText(pageReady ? "Demo siap • tekan START AUTO" : "Halaman diblokir");
                startButton.setEnabled(pageReady);
            }
        });
    }

    private void startAutomation() {
        if (!pageReady) {
            Toast.makeText(this, "Halaman demo belum siap.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String script = readAsset("autogame-demo.js");
            gameView.evaluateJavascript(script + "\nwindow.IRAutoGame.start();", null);
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            statusView.setText("Auto Game berjalan");
        } catch (IOException error) {
            statusView.setText("Modul gagal dibaca");
        }
    }

    private void stopAutomation() {
        gameView.evaluateJavascript(
            "if(window.IRAutoGame){window.IRAutoGame.stop();}",
            null
        );
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        statusView.setText("Auto Game dihentikan");
    }

    private String readAsset(String name) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            getAssets().open(name), StandardCharsets.UTF_8
        ))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }
        return output.toString();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        gameView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (gameView != null) {
            gameView.stopLoading();
            gameView.removeJavascriptInterface("AndroidBridge");
            gameView.removeJavascriptInterface("RadarBridge");
            gameView.destroy();
            gameView = null;
        }
        super.onDestroy();
    }

    private final class AutomationBridge {
        @JavascriptInterface
        public void reportTask(String state, String detail) {
            runOnUiThread(() -> statusView.setText(state + " • " + detail));
        }

        @JavascriptInterface
        public void triggerNativeSwipe(float startX, float startY, float endX) {
            runOnUiThread(() -> {
                int direction = endX >= startX ? 1 : -1;
                gameView.scrollBy(direction * dp(120), 0);
            });
        }

        @JavascriptInterface
        public void updateRadar(String target, String score, String state) {
            runOnUiThread(() -> statusView.setText(
                state + " • target " + target + " • score " + score
            ));
        }
    }
}
