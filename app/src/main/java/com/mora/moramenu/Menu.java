//Please don't replace listeners with lambda!

package com.mora.moramenu;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS;

public class Menu implements MoraPanel.Host, MoraLogin.Host {
    public static final String TAG = "Mod_Menu"; //Tag for logcat

    //********** Appearance of the floating icon and legacy controls **********//
    int TEXT_COLOR_2 = Color.parseColor("#F8F5FF");
    int TEXT_MUTED = Color.parseColor("#A99DBD");
    int PRIMARY_SOFT = Color.parseColor("#D8B4FE");
    int CARD_COLOR = Color.parseColor("#D9231742");
    int CARD_STROKE = Color.parseColor("#665B3B8A");
    int RadioColor = PRIMARY_SOFT;
    String NumberTxtColor = "#D8B4FE";
    int POS_X = 24;
    int POS_Y = 120;
    int ICON_SIZE = 58; // dp
    float ICON_ALPHA = 0.96f;
    // Upper bound for the panel scale on tablets (dp per design unit).
    float MAX_DP_PER_UNIT = 1.05f;
    // Latency probe for the header "Ping" chip (TCP connect time, no data is sent).
    String PING_HOST = "1.1.1.1";
    int PING_PORT = 443;
    //********************************************************************//

    FrameLayout rootFrame, mRootContainer;
    RelativeLayout mCollapsed;
    MoraPanel mExpanded;
    MoraLogin mLogin;
    WindowManager mWindowManager;
    WindowManager.LayoutParams vmParams;
    ImageView startimage;
    boolean stopChecking, overlayRequired, sessionUnlocked;
    Context getContext;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float unitPx;
    private boolean expanded, panelPlaced, statsRunning;
    private float userScale = 1f, panelAlpha = 1f;
    private int iconX, iconY, panelX, panelY;
    private long fpsWindowStart;
    private int frames;
    private Thread pingThread;

    //initialize methods from the native library
    native void Init(Context context, TextView title, TextView subTitle);

    native String Icon();

    native String IconWebViewData();

    native String[] GetFeatureList();

    native String[] SettingsList();

    native boolean IsGameLibLoaded();

    native byte[] Asset(String name);

    // Key system configuration (edit in jni/Menu/Menu.cpp).
    native String KeyApiUrl();   // HTTPS endpoint, or empty to use the offline demo keys

    native String[] DemoKeys();  // accepted keys when KeyApiUrl() is empty

    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    public Menu(Context context) {
        getContext = context;
        Preferences.context = context;
        unitPx = computeUnitPx(context);

        rootFrame = new FrameLayout(context);
        rootFrame.setOnTouchListener(onTouchListener());
        // FrameLayout keeps the panel at its exact size. RelativeLayout clamps children to the
        // 320dp width that WindowManager tries first for WRAP_CONTENT windows.
        mRootContainer = new FrameLayout(context);

        mCollapsed = new RelativeLayout(context);
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(ICON_ALPHA);
        startimage = new ImageView(context);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(dp(ICON_SIZE), dp(ICON_SIZE)));
        startimage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        startimage.setImageBitmap(loadOrb());
        startimage.setOnTouchListener(onTouchListener());
        mCollapsed.addView(startimage);

        mExpanded = new MoraPanel(context, unitPx, this);
        mExpanded.setVisibility(View.GONE);
        mExpanded.setPivotX(0f);
        mExpanded.setPivotY(0f);

        mLogin = new MoraLogin(context, unitPx, this);
        mLogin.setVisibility(View.GONE);
        mLogin.setPivotX(0f);
        mLogin.setPivotY(0f);

        mRootContainer.addView(mCollapsed, new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        mRootContainer.addView(mExpanded, new FrameLayout.LayoutParams(mExpanded.panelWidth(), mExpanded.panelHeight()));
        mRootContainer.addView(mLogin, new FrameLayout.LayoutParams(mLogin.panelWidth(), mLogin.panelHeight()));
        mExpanded.populate(MoraPanel.SECTION_SETTINGS, SettingsList());

        Init(context, mExpanded.title, mExpanded.footer);
    }

    public void ShowMenu() {
        rootFrame.addView(mRootContainer);
        handler.postDelayed(new Runnable() {
            boolean viewLoaded = false;

            @Override
            public void run() {
                //If the save preferences is enabled, it will check if game lib is loaded before starting menu
                if (Preferences.loadPref && !IsGameLibLoaded() && !stopChecking) {
                    if (!viewLoaded) {
                        mExpanded.showWaiting();
                        viewLoaded = true;
                    }
                    handler.postDelayed(this, 600);
                } else {
                    mExpanded.populate(MoraPanel.SECTION_HOME, GetFeatureList());
                }
            }
        }, 500);
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerWindowService() {
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 2038 : 2002;
        vmParams = new WindowManager.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, type,
                8 | FLAG_TRANSLUCENT_STATUS, -3);
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;
        mWindowManager = (WindowManager) getContext.getSystemService(Context.WINDOW_SERVICE);
        mWindowManager.addView(rootFrame, vmParams);
        overlayRequired = true;
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerActivity() {
        vmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                POS_X,
                POS_Y,
                WindowManager.LayoutParams.TYPE_APPLICATION,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                        WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                PixelFormat.TRANSPARENT
        );
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;
        mWindowManager = ((Activity) getContext).getWindowManager();
        mWindowManager.addView(rootFrame, vmParams);
    }

    /** Re-fits the open panel after rotation or a display size change. */
    public void onConfigurationChanged() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (expanded) {
                    applyPanelGeometry(false);
                }
            }
        });
    }

    private View.OnTouchListener onTouchListener() {
        return new View.OnTouchListener() {
            private final int slop = ViewConfiguration.get(getContext).getScaledTouchSlop();
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;
            private boolean moved;

            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (vmParams == null || mWindowManager == null) {
                    return false;
                }
                switch (motionEvent.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = vmParams.x;
                        initialY = vmParams.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = motionEvent.getRawX() - initialTouchX;
                        float dy = motionEvent.getRawY() - initialTouchY;
                        if (!moved && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                            moved = true;
                        }
                        if (moved) {
                            mExpanded.setAlpha(panelAlpha * 0.6f);
                            mLogin.setAlpha(panelAlpha * 0.6f);
                            mCollapsed.setAlpha(0.6f);
                            vmParams.x = initialX + (int) dx;
                            vmParams.y = initialY + (int) dy;
                            mWindowManager.updateViewLayout(rootFrame, vmParams);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        mExpanded.setAlpha(panelAlpha);
                        mLogin.setAlpha(panelAlpha);
                        mCollapsed.setAlpha(ICON_ALPHA);
                        if (expanded) {
                            panelX = vmParams.x;
                            panelY = vmParams.y;
                        } else if (!moved && motionEvent.getActionMasked() == MotionEvent.ACTION_UP) {
                            expand();
                        }
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    // ------------------------------------------------------------------ window geometry
    private float computeUnitPx(Context context) {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null) {
            wm.getDefaultDisplay().getRealMetrics(metrics);
        } else {
            metrics = context.getResources().getDisplayMetrics();
        }
        float longSide = Math.max(metrics.widthPixels, metrics.heightPixels);
        float shortSide = Math.min(metrics.widthPixels, metrics.heightPixels);
        float margin = dp(8);
        float availableW = longSide - margin * 2f;
        float availableH = shortSide - statusBarHeight() - margin * 2f;
        float unit = Math.min(availableW / MoraSpec.CANVAS_W, availableH / MoraSpec.CANVAS_H);
        float density = context.getResources().getDisplayMetrics().density;
        return Math.max(density * 0.45f, Math.min(unit, density * MAX_DP_PER_UNIT));
    }

    private int statusBarHeight() {
        int id = getContext.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getContext.getResources().getDimensionPixelSize(id) : dp(24);
    }

    private void expand() {
        if (mWindowManager == null || vmParams == null) {
            return;
        }
        expanded = true;
        iconX = vmParams.x;
        iconY = vmParams.y;
        mCollapsed.setVisibility(View.GONE);
        if (sessionUnlocked) {
            showPanelState();
            applyPanelGeometry(false);
        } else {
            showLoginState();
            applyPanelGeometry(false);
            // Re-check a remembered key so revoked or expired keys are caught on each launch.
            Preferences prefs = Preferences.with(getContext);
            String savedKey = prefs.readString("mora_key");
            if (prefs.readBoolean("mora_remember", false) && savedKey != null && !savedKey.isEmpty()) {
                mLogin.autoSubmit(savedKey);
            }
        }
    }

    /** Login visible, panel hidden, window focusable so the text fields get a keyboard. */
    private void showLoginState() {
        stopStats();
        mExpanded.setVisibility(View.GONE);
        mLogin.setVisibility(View.VISIBLE);
        mLogin.setAlpha(panelAlpha);
        setWindowFocusable(true);
        mLogin.focusKey();
    }

    /** Panel visible, login hidden, window back to not-focusable so the game keeps input. */
    private void showPanelState() {
        mLogin.setVisibility(View.GONE);
        mExpanded.setVisibility(View.VISIBLE);
        mExpanded.setAlpha(panelAlpha);
        setWindowFocusable(false);
        startStats();
    }

    private void collapse(float iconAlpha) {
        if (mWindowManager == null || vmParams == null) {
            return;
        }
        expanded = false;
        stopStats();
        setWindowFocusable(false);
        panelX = vmParams.x;
        panelY = vmParams.y;
        mExpanded.setVisibility(View.GONE);
        mLogin.setVisibility(View.GONE);
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(iconAlpha);
        vmParams.width = WRAP_CONTENT;
        vmParams.height = WRAP_CONTENT;
        vmParams.x = iconX;
        vmParams.y = iconY;
        mWindowManager.updateViewLayout(rootFrame, vmParams);
    }

    private void logout() {
        sessionUnlocked = false;
        Preferences prefs = Preferences.with(getContext);
        prefs.writeBoolean("mora_remember", false);
        prefs.writeString("mora_key", "");
        if (expanded) {
            showLoginState();
            applyPanelGeometry(false);
        }
    }

    @SuppressLint("WrongConstant")
    private void setWindowFocusable(boolean focusable) {
        if (mWindowManager == null || vmParams == null || rootFrame.getParent() == null) {
            return;
        }
        int notFocusable = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        int updated = focusable ? (vmParams.flags & ~notFocusable) : (vmParams.flags | notFocusable);
        if (updated != vmParams.flags) {
            vmParams.flags = updated;
            try {
                mWindowManager.updateViewLayout(rootFrame, vmParams);
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** Sizes the window to the scaled panel and keeps the whole panel on screen. */
    private void applyPanelGeometry(boolean recenter) {
        DisplayMetrics metrics = new DisplayMetrics();
        mWindowManager.getDefaultDisplay().getMetrics(metrics);
        int margin = dp(6);
        int top = statusBarHeight();
        int availableW = metrics.widthPixels - margin * 2;
        int availableH = metrics.heightPixels - top - margin * 2;
        int panelW = mExpanded.panelWidth();
        int panelH = mExpanded.panelHeight();
        float fit = Math.min(1f, Math.min(availableW / (float) panelW, availableH / (float) panelH)) * userScale;
        mExpanded.setScaleX(fit);
        mExpanded.setScaleY(fit);
        mLogin.setScaleX(fit);
        mLogin.setScaleY(fit);
        int width = Math.round(panelW * fit);
        int height = Math.round(panelH * fit);
        vmParams.width = width;
        vmParams.height = height;
        if (!panelPlaced || recenter) {
            panelX = (metrics.widthPixels - width) / 2;
            panelY = top + (metrics.heightPixels - top - height) / 2;
            panelPlaced = true;
        }
        vmParams.x = clamp(panelX, margin, metrics.widthPixels - width - margin);
        vmParams.y = clamp(panelY, top, metrics.heightPixels - height - margin);
        panelX = vmParams.x;
        panelY = vmParams.y;
        mWindowManager.updateViewLayout(rootFrame, vmParams);
    }

    private static int clamp(int value, int min, int max) {
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    // ------------------------------------------------------------------ header stats
    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!statsRunning) {
                return;
            }
            if (fpsWindowStart == 0L) {
                fpsWindowStart = frameTimeNanos;
            }
            frames++;
            long elapsed = frameTimeNanos - fpsWindowStart;
            if (elapsed >= 1000000000L) {
                mExpanded.setFps(Math.round(frames * 1000000000f / elapsed));
                frames = 0;
                fpsWindowStart = frameTimeNanos;
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private void startStats() {
        if (statsRunning) {
            return;
        }
        statsRunning = true;
        frames = 0;
        fpsWindowStart = 0L;
        Choreographer.getInstance().postFrameCallback(frameCallback);
        pingThread = new Thread(new Runnable() {
            @Override
            public void run() {
                while (statsRunning) {
                    final int latency = measurePing();
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            mExpanded.setPing(latency);
                        }
                    });
                    try {
                        Thread.sleep(4000);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "MoraCorePing");
        pingThread.setDaemon(true);
        pingThread.start();
    }

    private void stopStats() {
        statsRunning = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        if (pingThread != null) {
            pingThread.interrupt();
            pingThread = null;
        }
    }

    private int measurePing() {
        Socket socket = new Socket();
        try {
            long start = System.nanoTime();
            socket.connect(new InetSocketAddress(PING_HOST, PING_PORT), 1500);
            return (int) ((System.nanoTime() - start) / 1000000L);
        } catch (IOException | RuntimeException e) {
            return -1;
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    // ------------------------------------------------------------------ MoraPanel.Host
    @Override
    public byte[] asset(String name) {
        try {
            return Asset(name);
        } catch (Throwable e) {
            Log.e(TAG, "Missing asset " + name, e);
            return null;
        }
    }

    @Override
    public boolean loadBool(String name, int num, boolean def) {
        return Preferences.loadPrefBool(name, num, def);
    }

    @Override
    public int loadInt(String name, int num) {
        return Preferences.loadPrefInt(name, num);
    }

    @Override
    public void changeBool(String name, int num, boolean value) {
        Preferences.changeFeatureBool(name, num, value);
        if (num == -1) { //Save preferences
            Preferences.with(getContext).writeBoolean(-1, value);
            if (!value) Preferences.with(getContext).clear(); //Clear preferences if switched off
        }
    }

    @Override
    public void changeInt(String name, int num, int value) {
        if (num == -7) { //Logout
            logout();
            return;
        }
        if (num == -100) {
            stopChecking = true;
        }
        Preferences.changeFeatureInt(name, num, value);
    }

    // ------------------------------------------------------------------ MoraLogin.Host (key system)
    @Override
    public boolean remembered() {
        return Preferences.with(getContext).readBoolean("mora_remember", false);
    }

    @Override
    public String rememberedKey() {
        return Preferences.with(getContext).readString("mora_key");
    }

    @Override
    public void verifyKey(final String key, final boolean remember, final MoraLogin.Result callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final KeyResult result = checkKeyBlocking(key);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (result.valid) {
                            sessionUnlocked = true;
                            Preferences prefs = Preferences.with(getContext);
                            prefs.writeBoolean("mora_remember", remember);
                            prefs.writeString("mora_key", remember ? key : "");
                            callback.onResult(true, result.message);
                            showPanelState();
                            applyPanelGeometry(false);
                            Toast.makeText(getContext, result.message, Toast.LENGTH_SHORT).show();
                        } else {
                            callback.onResult(false, result.message);
                        }
                    }
                });
            }
        }, "MoraCoreKey").start();
    }

    /** Result of a key check. */
    private static final class KeyResult {
        final boolean valid;
        final String message;

        KeyResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }
    }

    /**
     * Verifies a key. With an HTTPS {@code KeyApiUrl()} it POSTs the key to that server and reads the
     * reply; otherwise it checks the offline {@code DemoKeys()} list. Runs off the main thread.
     */
    private KeyResult checkKeyBlocking(String key) {
        String url = safe(KeyApiUrl()).trim();
        if (url.isEmpty()) {
            return checkDemoKey(key);
        }
        if (!url.toLowerCase().startsWith("https://")) {
            return new KeyResult(false, "URL máy chủ phải dùng HTTPS");
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            JSONObject body = new JSONObject();
            body.put("key", key);
            body.put("device", deviceId());
            body.put("app", "moracore");
            OutputStream out = conn.getOutputStream();
            out.write(body.toString().getBytes(Charset.forName("UTF-8")));
            out.close();
            int code = conn.getResponseCode();
            InputStream in = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
            String text = readAll(in);
            JSONObject json = new JSONObject(text);
            boolean valid = json.optBoolean("valid", false);
            String message = json.optString("message", valid ? "Kích hoạt thành công" : "Key không hợp lệ");
            String expires = json.optString("expires", "");
            if (valid && !expires.isEmpty()) {
                message = message + " (HSD: " + expires + ")";
            }
            return new KeyResult(valid, message);
        } catch (Exception e) {
            Log.w(TAG, "Key check failed", e);
            return new KeyResult(false, "Không kết nối được máy chủ");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private KeyResult checkDemoKey(String key) {
        String[] keys;
        try {
            keys = DemoKeys();
        } catch (Throwable t) {
            keys = null;
        }
        String trimmed = key.trim();
        if (keys != null) {
            for (String candidate : keys) {
                if (candidate != null && candidate.trim().equalsIgnoreCase(trimmed)) {
                    return new KeyResult(true, "Kích hoạt thành công (key demo)");
                }
            }
        }
        return new KeyResult(false, "Key không đúng");
    }

    @SuppressLint("HardwareIds")
    @Override
    public String deviceId() {
        try {
            String id = Settings.Secure.getString(getContext.getContentResolver(), Settings.Secure.ANDROID_ID);
            return id == null ? "" : id;
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void copyText(String label, String text) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getContext.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
                Toast.makeText(getContext, "Đã sao chép " + label, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, Charset.forName("UTF-8")));
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        return sb.toString();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    @Override
    public void legacyControl(LinearLayout parent, String type, int num, String[] parts, boolean on) {
        switch (type) {
            case "Spinner":
                TextView(parent, parts[1]);
                Spinner(parent, num, parts[1], parts[2]);
                break;
            case "InputText":
                InputText(parent, num, parts[1]);
                break;
            case "InputValue":
                if (parts.length == 3) InputNum(parent, num, parts[2], Integer.parseInt(parts[1]));
                if (parts.length == 2) InputNum(parent, num, parts[1], 0);
                break;
            case "InputLValue":
                if (parts.length == 3) InputLNum(parent, num, parts[2], Long.parseLong(parts[1]));
                if (parts.length == 2) InputLNum(parent, num, parts[1], 0);
                break;
            case "RadioButton":
                RadioButton(parent, num, parts[1], parts[2]);
                break;
            case "RichWebView":
                WebTextView(parent, parts[1]);
                break;
            default:
                Log.w(TAG, "Unsupported feature type " + type);
                break;
        }
    }

    @Override
    public void minimize() {
        collapse(ICON_ALPHA);
    }

    @Override
    public void kill() {
        Toast.makeText(getContext, "Menu killed", Toast.LENGTH_LONG).show();
        stopStats();
        rootFrame.removeView(mRootContainer);
        mWindowManager.removeView(rootFrame);
    }

    @Override
    public void opacityChanged(float alpha) {
        panelAlpha = alpha;
        mExpanded.setAlpha(alpha);
    }

    @Override
    public void sizeChanged(float scale) {
        userScale = scale;
        if (expanded) {
            applyPanelGeometry(false);
        }
    }

    private Bitmap loadOrb() {
        byte[] data = asset("orb");
        if (data == null) {
            data = Base64.decode(Icon(), 0);
        }
        return BitmapFactory.decodeByteArray(data, 0, data.length);
    }

    // ------------------------------------------------------------------ legacy LGL controls
    private void Spinner(LinearLayout linLayout, final int featNum, final String featName, final String list) {
        Log.d(TAG, "spinner " + featNum + " " + featName + " " + list);
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        // Create another LinearLayout as a workaround to use it as a background
        // to keep the down arrow symbol. No arrow symbol if setBackgroundColor set
        LinearLayout linearLayout2 = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams2.setMargins(0, 0, 0, dp(4));
        linearLayout2.setOrientation(LinearLayout.VERTICAL);
        linearLayout2.setPadding(dp(8), 0, dp(8), 0);
        linearLayout2.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        linearLayout2.setLayoutParams(layoutParams2);

        final Spinner spinner = new Spinner(getContext, Spinner.MODE_DROPDOWN);
        spinner.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        spinner.getBackground().setColorFilter(PRIMARY_SOFT, PorterDuff.Mode.SRC_ATOP);
        //Creating the ArrayAdapter instance having the list
        ArrayAdapter aa = new ArrayAdapter(getContext, android.R.layout.simple_spinner_dropdown_item, lists);
        aa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        //Setting the ArrayAdapter data on the Spinner'
        spinner.setAdapter(aa);
        spinner.setSelection(Preferences.loadPrefInt(featName, featNum));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                Preferences.changeFeatureInt(spinner.getSelectedItem().toString(), featNum, position);
                ((TextView) parentView.getChildAt(0)).setTextColor(TEXT_COLOR_2);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        linearLayout2.addView(spinner);
        linLayout.addView(linearLayout2);
    }

    private void InputNum(LinearLayout linLayout, final int featNum, final String featName, final int maxValue) {
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));

        final Button button = new Button(getContext);
        int num = Preferences.loadPrefInt(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        button.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        button.setTextColor(TEXT_COLOR_2);
        button.setTextSize(12.0f);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);
                final EditText editText = new EditText(getContext);
                if (maxValue != 0)
                    editText.setHint("Max value: " + maxValue);
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
                InputFilter[] FilterArray = new InputFilter[1];
                FilterArray[0] = new InputFilter.LengthFilter(10);
                editText.setFilters(FilterArray);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input number");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText); // displays the user input bar
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        int num;
                        try {
                            String inp = editText.getText().toString();
                            num = Integer.parseInt(inp.isEmpty() ? "0" : inp);
                            if (maxValue != 0 && num >= maxValue)
                                num = maxValue;
                        } catch (NumberFormatException ex) {
                            if (maxValue != 0)
                                num = maxValue;
                            else
                                num = Integer.MAX_VALUE;
                        }

                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
                        Preferences.changeFeatureInt(featName, featNum, num);
                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        // dialog.cancel(); // closes dialog
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                    }
                });

                if (overlayRequired) {
                    AlertDialog dialog = alertName.create(); // display the dialog
                    Objects.requireNonNull(dialog.getWindow()).setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        linearLayout.addView(button);
        linLayout.addView(linearLayout);
    }

    private void InputLNum(LinearLayout linLayout, final int featNum, final String featName, final long maxValue) {
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));

        final Button button = new Button(getContext);
        long num = Preferences.loadPrefLong(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        button.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        button.setTextColor(TEXT_COLOR_2);
        button.setTextSize(12.0f);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);
                final EditText editText = new EditText(getContext);
                if (maxValue != 0)
                    editText.setHint("Max value: " + maxValue);
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
                InputFilter[] FilterArray = new InputFilter[1];
                FilterArray[0] = new InputFilter.LengthFilter(20);
                editText.setFilters(FilterArray);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input number");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText); // displays the user input bar
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        long num;
                        try {
                            String inp = editText.getText().toString();
                            num = Long.parseLong(inp.isEmpty() ? "0" : inp);
                            if (maxValue != 0 && num >= maxValue)
                                num = maxValue;
                        } catch (NumberFormatException ex) {
                            if (maxValue != 0)
                                num = maxValue;
                            else
                                num = Long.MAX_VALUE;
                        }

                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
                        Preferences.changeFeatureLong(featName, featNum, num);

                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        // dialog.cancel(); // closes dialog
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                    }
                });

                if (overlayRequired) {
                    AlertDialog dialog = alertName.create(); // display the dialog
                    Objects.requireNonNull(dialog.getWindow()).setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        linearLayout.addView(button);
        linLayout.addView(linearLayout);
    }

    private void InputText(LinearLayout linLayout, final int featNum, final String featName) {
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));

        final Button button = new Button(getContext);

        String string = Preferences.loadPrefString(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + string + "</font>"));

        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        button.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        button.setTextColor(TEXT_COLOR_2);
        button.setTextSize(12.0f);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);

                final EditText editText = new EditText(getContext);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input text");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText); // displays the user input bar
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        String str = editText.getText().toString();
                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + str + "</font>"));
                        Preferences.changeFeatureString(featName, featNum, str);
                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        //dialog.cancel(); // closes dialog
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.SHOW_IMPLICIT, 0);
                    }
                });


                if (overlayRequired) {
                    AlertDialog dialog = alertName.create(); // display the dialog
                    dialog.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        linearLayout.addView(button);
        linLayout.addView(linearLayout);
    }


    @SuppressLint("SetTextI18n")
    private void RadioButton(LinearLayout linLayout, final int featNum, String featName, final String list) {
        //Credit: LoraZalora
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        final TextView textView = new TextView(getContext);
        textView.setText(featName + ":");
        textView.setTextColor(TEXT_COLOR_2);

        final RadioGroup radioGroup = new RadioGroup(getContext);
        LinearLayout.LayoutParams radioParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        radioParams.setMargins(0, dp(4), 0, dp(4));
        radioGroup.setLayoutParams(radioParams);
        radioGroup.setPadding(dp(12), dp(10), dp(12), dp(10));
        radioGroup.setOrientation(LinearLayout.VERTICAL);
        radioGroup.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        radioGroup.addView(textView);

        for (int i = 0; i < lists.size(); i++) {
            final RadioButton Radioo = new RadioButton(getContext);
            final String finalfeatName = featName, radioName = lists.get(i);
            View.OnClickListener first_radio_listener = new View.OnClickListener() {
                public void onClick(View v) {
                    textView.setText(Html.fromHtml(finalfeatName + ": <font color='" + NumberTxtColor + "'>" + radioName));
                    Preferences.changeFeatureInt(finalfeatName, featNum, radioGroup.indexOfChild(Radioo));
                }
            };
            System.out.println(lists.get(i));
            Radioo.setText(lists.get(i));
            Radioo.setTextColor(TEXT_MUTED);
            Radioo.setTextSize(12.0f);
            Radioo.setButtonTintList(ColorStateList.valueOf(RadioColor));
            Radioo.setOnClickListener(first_radio_listener);
            radioGroup.addView(Radioo);
        }

        int index = Preferences.loadPrefInt(featName, featNum);
        if (index > 0) { //Preventing it to get an index less than 1. below 1 = null = crash
            textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + lists.get(index - 1)));
            ((RadioButton) radioGroup.getChildAt(index)).setChecked(true);
        }
        linLayout.addView(radioGroup);
    }


    private void TextView(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(text));
        textView.setTextColor(TEXT_MUTED);
        textView.setTextSize(11.0f);
        textView.setPadding(dp(5), dp(7), dp(5), dp(4));
        linLayout.addView(textView);
    }

    private void WebTextView(LinearLayout linLayout, String text) {
        WebView wView = new WebView(getContext);
        wView.loadData(text, "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setPadding(0, 5, 0, 5);
        wView.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        linLayout.addView(wView);
    }


    private GradientDrawable roundedBackground(int color, float radiusDp, int strokeColor, int strokeWidthDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);
        drawable.setCornerRadius(dp((int) radiusDp));
        if (strokeWidthDp > 0) drawable.setStroke(dp(strokeWidthDp), strokeColor);
        return drawable;
    }


    private int dp(int i) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, (float) i, getContext.getResources().getDisplayMetrics());
    }

    public void setVisibility(int view) {
        if (rootFrame != null) {
            rootFrame.setVisibility(view);
        }
    }

    public void onDestroy() {
        stopStats();
        if (rootFrame != null && rootFrame.getParent() != null) {
            mWindowManager.removeView(rootFrame);
        }
    }
}
