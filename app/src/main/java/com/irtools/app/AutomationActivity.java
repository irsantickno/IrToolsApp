package com.irtools.app;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class AutomationActivity extends Activity {
    private static final String DEMO_URL = "file:///android_asset/demo_game.html";
    private static final int COLOR_BG = Color.rgb(5, 8, 6);
    private static final int COLOR_PANEL = Color.rgb(10, 17, 12);
    private static final int COLOR_ACCENT = Color.rgb(88, 242, 139);
    private static final int COLOR_MUTED = Color.rgb(130, 145, 135);
    private static final int COLOR_WARN = Color.rgb(255, 190, 72);

    private WebView browser;
    private EditText addressInput;
    private EditText gameInput;
    private TextView pageStatus;
    private TextView detectorStatus;
    private Button scanButton;
    private Button h5Button;
    private Button autoButton;
    private Button bindButton;
    private boolean pageReady;
    private boolean scanRunning = true;
    private boolean flowRunning;
    private String selectedGame = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createLayout());
        configureWebView();

        if (savedInstanceState == null) {
            browser.loadUrl(DEMO_URL);
        } else if (browser.restoreState(savedInstanceState) == null) {
            browser.loadUrl(DEMO_URL);
        }
    }

    private View createLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        LinearLayout header = row(dp(8), Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(COLOR_PANEL);

        Button closeButton = makeButton("←", false);
        closeButton.setOnClickListener(view -> finish());
        header.addView(closeButton, new LinearLayout.LayoutParams(dp(46), dp(42)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(9), 0, 0, 0);
        TextView title = text("IRTOOLS URL AUTOMATION", 14, Color.WHITE, true);
        pageStatus = text("Memuat browser...", 9, COLOR_MUTED, false);
        titleBox.addView(title);
        titleBox.addView(pageStatus);
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

        Button demoButton = makeButton("DEMO", false);
        demoButton.setOnClickListener(view -> {
            gameInput.setText("Sweet Bonanza");
            browser.loadUrl(DEMO_URL);
        });
        header.addView(demoButton, new LinearLayout.LayoutParams(dp(68), dp(42)));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(58)));

        LinearLayout addressBar = row(dp(8), Gravity.CENTER_VERTICAL);
        addressInput = new EditText(this);
        addressInput.setSingleLine(true);
        addressInput.setHint("https://alamat-h5-milikmu.com");
        addressInput.setTextColor(Color.WHITE);
        addressInput.setHintTextColor(Color.rgb(92, 108, 97));
        addressInput.setTextSize(12);
        addressInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        addressInput.setImeOptions(EditorInfo.IME_ACTION_GO);
        addressInput.setPadding(dp(12), 0, dp(12), 0);
        addressInput.setBackgroundColor(Color.rgb(14, 24, 17));
        addressInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                loadAddress();
                return true;
            }
            return false;
        });
        addressBar.addView(addressInput, new LinearLayout.LayoutParams(0, dp(44), 1));

        Button goButton = makeButton("GO", true);
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(dp(55), dp(44));
        goParams.setMargins(dp(7), 0, 0, 0);
        goButton.setOnClickListener(view -> loadAddress());
        addressBar.addView(goButton, goParams);

        Button reloadButton = makeButton("↻", false);
        LinearLayout.LayoutParams reloadParams = new LinearLayout.LayoutParams(dp(48), dp(44));
        reloadParams.setMargins(dp(7), 0, 0, 0);
        reloadButton.setOnClickListener(view -> browser.reload());
        addressBar.addView(reloadButton, reloadParams);
        root.addView(addressBar, new LinearLayout.LayoutParams(-1, dp(60)));

        detectorStatus = text("H5: --   LOBBY: --   GAME: --   ACCOUNT: --", 10, COLOR_MUTED, true);
        detectorStatus.setGravity(Gravity.CENTER_VERTICAL);
        detectorStatus.setPadding(dp(12), 0, dp(12), 0);
        detectorStatus.setBackgroundColor(Color.rgb(7, 13, 9));
        root.addView(detectorStatus, new LinearLayout.LayoutParams(-1, dp(38)));

        LinearLayout gameBar = row(dp(8), Gravity.CENTER_VERTICAL);
        gameBar.setBackgroundColor(Color.rgb(7, 13, 9));
        gameInput = new EditText(this);
        gameInput.setSingleLine(true);
        gameInput.setHint("Nama game yang dipilih...");
        gameInput.setTextColor(Color.WHITE);
        gameInput.setHintTextColor(Color.rgb(92, 108, 97));
        gameInput.setTextSize(11);
        gameInput.setPadding(dp(12), 0, dp(12), 0);
        gameInput.setBackgroundColor(Color.rgb(14, 24, 17));
        gameBar.addView(gameInput, new LinearLayout.LayoutParams(-1, dp(42)));
        root.addView(gameBar, new LinearLayout.LayoutParams(-1, dp(56)));

        browser = new WebView(this);
        browser.setBackgroundColor(COLOR_BG);
        browser.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout controls = row(dp(8), Gravity.CENTER);
        controls.setBackgroundColor(COLOR_PANEL);
        scanButton = makeButton("SCAN: ON", true);
        h5Button = makeButton("OPEN H5", false);
        autoButton = makeButton("RUN FLOW", false);
        bindButton = makeButton("BIND ASSIST", false);
        scanButton.setOnClickListener(view -> toggleScan());
        h5Button.setOnClickListener(view -> openDetectedH5());
        autoButton.setOnClickListener(view -> toggleFlow());
        bindButton.setOnClickListener(view -> assistBind());
        controls.addView(scanButton, weightedButtonParams(false));
        controls.addView(h5Button, weightedButtonParams(true));
        controls.addView(autoButton, weightedButtonParams(true));
        controls.addView(bindButton, weightedButtonParams(true));
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(64)));
        setControlsEnabled(false);
        return root;
    }

    private LinearLayout row(int padding, int gravity) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(gravity);
        layout.setPadding(padding, dp(7), padding, dp(7));
        return layout;
    }

    private LinearLayout.LayoutParams weightedButtonParams(boolean withMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(46), 1);
        if (withMargin) params.setMargins(dp(7), 0, 0, 0);
        return params;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(view.getTypeface(), 1);
        return view;
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(10);
        button.setTypeface(button.getTypeface(), 1);
        button.setAllCaps(false);
        button.setPadding(dp(4), 0, dp(4), 0);
        button.setTextColor(primary ? Color.rgb(5, 16, 9) : Color.WHITE);
        button.setBackgroundColor(primary ? COLOR_ACCENT : Color.rgb(18, 35, 23));
        return button;
    }

    private void configureWebView() {
        WebSettings settings = browser.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSafeBrowsingEnabled(true);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(browser, true);

        ObserverBridge bridge = new ObserverBridge();
        browser.addJavascriptInterface(bridge, "IRToolsObserver");
        browser.addJavascriptInterface(bridge, "AndroidBridge");
        browser.addJavascriptInterface(bridge, "RadarBridge");
        browser.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int progress) {
                if (!pageReady) pageStatus.setText("Memuat " + progress + "%");
            }
        });
        browser.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                pageReady = false;
                setControlsEnabled(false);
                addressInput.setText(url);
                detectorStatus.setText("H5: ...   LOBBY: ...   GAME: ...   ACCOUNT: ...");
                detectorStatus.setTextColor(COLOR_MUTED);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                String scheme = request.getUrl().getScheme();
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                    return false;
                }
                if (url.startsWith("file:///android_asset/")) return false;
                Toast.makeText(AutomationActivity.this, "Skema URL diblokir: " + scheme, Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                addressInput.setText(url);
                pageStatus.setText("Page ready • detector disuntikkan");
                setControlsEnabled(true);
                injectObserver();
                if (flowRunning) browser.postDelayed(() -> startFlowInPage(false), 650);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) {
                    pageStatus.setText("Gagal memuat: " + error.getDescription());
                    detectorStatus.setText("Periksa URL atau koneksi internet");
                    detectorStatus.setTextColor(COLOR_WARN);
                }
            }
        });
    }

    private void loadAddress() {
        String raw = addressInput.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Masukkan URL terlebih dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!raw.matches("(?i)^https?://.*")) raw = "https://" + raw;
        Uri uri = Uri.parse(raw);
        if (uri.getHost() == null || uri.getHost().trim().isEmpty()) {
            Toast.makeText(this, "Format URL belum valid.", Toast.LENGTH_SHORT).show();
            return;
        }
        browser.loadUrl(uri.toString());
    }

    private void injectObserver() {
        try {
            String script = readAsset("page-observer.js");
            browser.evaluateJavascript(script + "\nwindow.IRPageObserver.start();", null);
            scanRunning = true;
            scanButton.setText("SCAN: ON");
        } catch (IOException error) {
            pageStatus.setText("Detector gagal dibaca");
        }
    }

    private void toggleScan() {
        if (!pageReady) return;
        scanRunning = !scanRunning;
        String command = scanRunning
            ? "window.IRPageObserver&&window.IRPageObserver.start();"
            : "window.IRPageObserver&&window.IRPageObserver.stop();";
        browser.evaluateJavascript(command, null);
        scanButton.setText(scanRunning ? "SCAN: ON" : "SCAN: OFF");
        pageStatus.setText(scanRunning ? "Auto detector aktif" : "Auto detector dijeda");
    }

    private void toggleFlow() {
        if (!pageReady) return;
        if (flowRunning) {
            flowRunning = false;
            browser.evaluateJavascript("window.IRPageObserver&&window.IRPageObserver.stopFlow();", null);
            autoButton.setText("RUN FLOW");
            pageStatus.setText("FLOW_STOPPED • dihentikan pengguna");
            return;
        }

        selectedGame = gameInput.getText().toString().trim();
        if (selectedGame.isEmpty()) {
            Toast.makeText(this, "Isi nama game yang ingin dipilih.", Toast.LENGTH_SHORT).show();
            gameInput.requestFocus();
            return;
        }
        flowRunning = true;
        autoButton.setText("STOP FLOW");
        startFlowInPage(true);
    }

    private void startFlowInPage(boolean showToast) {
        if (!pageReady || !flowRunning) return;
        String gameJson = JSONObject.quote(selectedGame);
        browser.evaluateJavascript(
            "window.IRPageObserver?window.IRPageObserver.startFlow(" + gameJson + "):JSON.stringify({ok:false,message:'observer belum siap'})",
            value -> {
                String decoded = decodeJavascriptString(value);
                try {
                    JSONObject result = new JSONObject(decoded);
                    boolean started = result.optBoolean("running", false);
                    if (!started) {
                        flowRunning = false;
                        autoButton.setText("RUN FLOW");
                    }
                    if (showToast) Toast.makeText(this, result.optString("message", "Flow dimulai"), Toast.LENGTH_SHORT).show();
                } catch (JSONException error) {
                    flowRunning = false;
                    autoButton.setText("RUN FLOW");
                    Toast.makeText(this, "Respons flow belum valid.", Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    private void openDetectedH5() {
        Object tag = h5Button.getTag();
        if (!(tag instanceof String)) return;
        String url = (String) tag;
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            Toast.makeText(this, "Kandidat H5 memakai skema yang tidak didukung.", Toast.LENGTH_SHORT).show();
            return;
        }
        browser.loadUrl(url);
    }

    private void assistBind() {
        if (!pageReady) return;
        browser.evaluateJavascript(
            "window.IRPageObserver?window.IRPageObserver.assistBind():JSON.stringify({ok:false,message:'observer belum siap'})",
            value -> {
                String decoded = decodeJavascriptString(value);
                try {
                    JSONObject result = new JSONObject(decoded);
                    Toast.makeText(this, result.optString("message", "Bind Assist selesai"), Toast.LENGTH_LONG).show();
                } catch (JSONException error) {
                    Toast.makeText(this, "Bind Assist belum menemukan form.", Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    private String decodeJavascriptString(String value) {
        if (value == null || "null".equals(value)) return "{}";
        try {
            if (value.startsWith("\"") && value.endsWith("\"")) {
                return new org.json.JSONTokener(value).nextValue().toString();
            }
        } catch (JSONException ignored) {
        }
        return value;
    }

    private void setControlsEnabled(boolean enabled) {
        scanButton.setEnabled(enabled);
        gameInput.setEnabled(enabled);
        h5Button.setEnabled(false);
        autoButton.setEnabled(enabled);
        bindButton.setEnabled(enabled);
    }

    private String readAsset(String name) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            getAssets().open(name), StandardCharsets.UTF_8
        ))) {
            String line;
            while ((line = reader.readLine()) != null) output.append(line).append('\n');
        }
        return output.toString();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (browser != null && browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        browser.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (browser != null) {
            browser.evaluateJavascript("window.IRPageObserver&&window.IRPageObserver.destroy();", null);
            browser.stopLoading();
            browser.removeJavascriptInterface("IRToolsObserver");
            browser.removeJavascriptInterface("AndroidBridge");
            browser.removeJavascriptInterface("RadarBridge");
            browser.destroy();
            browser = null;
        }
        super.onDestroy();
    }

    private final class ObserverBridge {
        @JavascriptInterface
        public void onSnapshot(String payload) {
            runOnUiThread(() -> applySnapshot(payload));
        }

        @JavascriptInterface
        public void onEvent(String state, String detail) {
            runOnUiThread(() -> {
                pageStatus.setText(state + " • " + detail);
                if ("FLOW_DONE".equals(state) || "FLOW_ERROR".equals(state)) {
                    flowRunning = false;
                    autoButton.setText("RUN FLOW");
                }
                if ("FLOW_BIND_REQUIRED".equals(state)) {
                    Toast.makeText(AutomationActivity.this, "Lengkapi bind lalu flow akan lanjut otomatis.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void reportTask(String state, String detail) {
            onEvent(state, detail);
        }

        @JavascriptInterface
        public void updateRadar(String target, String score, String state) {
            onEvent(state, "target " + target + " • score " + score);
        }

        @JavascriptInterface
        public void triggerNativeSwipe(float startX, float startY, float endX) {
            runOnUiThread(() -> browser.scrollBy(endX >= startX ? dp(120) : -dp(120), 0));
        }
    }

    private void applySnapshot(String payload) {
        try {
            JSONObject data = new JSONObject(payload);
            boolean h5 = data.optBoolean("h5");
            boolean lobby = data.optBoolean("lobby");
            boolean game = data.optBoolean("game");
            boolean authorized = data.optBoolean("authorized");
            String account = data.optString("account", "UNKNOWN");
            String h5Url = data.optString("h5Url", "");
            int score = data.optInt("h5Score", 0);
            detectorStatus.setText(
                "H5: " + (h5 ? "YES(" + score + ")" : "NO") +
                "   LOBBY: " + (lobby ? "YES" : "NO") +
                "   GAME: " + (game ? "YES" : "NO") +
                "   ACCOUNT: " + account
            );
            detectorStatus.setTextColor(h5 || lobby || game ? COLOR_ACCENT : COLOR_MUTED);
            h5Button.setTag(h5Url);
            h5Button.setEnabled(!h5Url.isEmpty());
            bindButton.setEnabled(data.optInt("bindFields", 0) > 0 || "BIND".equals(account));
            autoButton.setEnabled(pageReady);
            if (!flowRunning) pageStatus.setText(
                data.optString("title", "Page") +
                (authorized ? " • authorized actions" : " • detector ready")
            );
        } catch (JSONException error) {
            pageStatus.setText("Snapshot detector rusak");
        }
    }
}
