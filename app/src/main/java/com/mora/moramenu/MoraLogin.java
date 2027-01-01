//Please don't replace listeners with lambda!

package com.mora.moramenu;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/**
 * MoraCore login screen, shown inside the same floating window before the panel. It is sized to
 * the full panel canvas ({@link MoraSpec}) so {@code Menu}'s window sizing and scaling apply
 * unchanged. The backdrop is the baked {@code login_bg}; the inputs are real views on top.
 *
 * This is a local UI gate: it checks only that both fields are filled. There is no auth server.
 */
@SuppressLint("ViewConstructor")
final class MoraLogin extends FrameLayout {

    interface Host {
        byte[] asset(String name);

        boolean remembered();

        String rememberedUser();

        void onLogin(String user, String key, boolean remember);
    }

    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_SOFT = 0xFFCDB4FF;
    private static final int TEXT_MUTED = 0xFFA092BA;
    private static final int ERROR = 0xFFFF6B8A;
    private static final int ACCENT = 0xFF8B3DF7;

    private final Host host;
    private final float unit;
    private final Map<String, Bitmap> bitmaps = new HashMap<>();
    private final EditText userField;
    private final EditText keyField;
    private final TextView errorText;
    private boolean remember;

    MoraLogin(Context context, float unitPx, Host host) {
        super(context);
        this.unit = unitPx;
        this.host = host;
        this.remember = host.remembered();

        ImageView background = new ImageView(context);
        background.setScaleType(ImageView.ScaleType.FIT_XY);
        Bitmap art = decodeScaled("login_bg", u(MoraSpec.CANVAS_W), u(MoraSpec.CANVAS_H));
        if (art != null) {
            background.setImageBitmap(art);
        } else {
            background.setBackgroundColor(0xF0120A21);
        }
        addView(background, lp(0, 0, MoraSpec.CANVAS_W, MoraSpec.CANVAS_H));

        place(icon("shield", TEXT), MoraSpec.LOGIN_BADGE);
        place(label("Đăng Nhập", 21, TEXT, Typeface.DEFAULT_BOLD, Gravity.CENTER_VERTICAL | Gravity.LEFT),
                MoraSpec.LOGIN_TITLE);
        place(label("Nhập tài khoản để mở khóa MoraCore", 12, TEXT_MUTED, Typeface.DEFAULT,
                Gravity.CENTER_VERTICAL | Gravity.LEFT), MoraSpec.LOGIN_SUB);

        place(icon("author", TEXT_SOFT), MoraSpec.LOGIN_USER_ICON);
        userField = field(context, "Tài khoản", false);
        userField.setText(host.rememberedUser());
        userField.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        place(userField, MoraSpec.LOGIN_USER);

        place(icon("version", TEXT_SOFT), MoraSpec.LOGIN_KEY_ICON);
        keyField = field(context, "Mã đăng nhập", true);
        keyField.setImeOptions(EditorInfo.IME_ACTION_DONE);
        keyField.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submit();
                    return true;
                }
                return false;
            }
        });
        place(keyField, MoraSpec.LOGIN_KEY);

        place(label("Ghi nhớ đăng nhập", 12.5f, TEXT, medium(), Gravity.CENTER_VERTICAL | Gravity.LEFT),
                MoraSpec.LOGIN_REMEMBER);
        final MoraPanel.MoraToggle toggle = new MoraPanel.MoraToggle(context, remember, ACCENT,
                new MoraPanel.MoraToggle.Listener() {
                    @Override
                    public void onToggle(boolean checked) {
                        remember = checked;
                    }
                });
        place(toggle, MoraSpec.LOGIN_REMEMBER_TOGGLE);

        errorText = label("", 11, ERROR, medium(), Gravity.CENTER_VERTICAL | Gravity.LEFT);
        errorText.setVisibility(INVISIBLE);
        place(errorText, MoraSpec.LOGIN_ERROR);

        TextView button = label("ĐĂNG NHẬP", 14, TEXT, Typeface.DEFAULT_BOLD, Gravity.CENTER);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            button.setLetterSpacing(0.08f);
        }
        float bh = MoraSpec.LOGIN_BUTTON[3] - MoraSpec.LOGIN_BUTTON[1];
        button.setForeground(pressedOverlay(bh / 2f));
        button.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        place(button, MoraSpec.LOGIN_BUTTON);

        TextView footer = label("MoraCore - Stronger Together ♡", MoraSpec.TEXT_FOOTER, 0xFFB57CFF,
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC), Gravity.CENTER);
        place(footer, MoraSpec.LOGIN_FOOTER);
    }

    int panelWidth() {
        return u(MoraSpec.CANVAS_W);
    }

    int panelHeight() {
        return u(MoraSpec.CANVAS_H);
    }

    void focusUser() {
        EditText target = TextUtils.isEmpty(userField.getText()) ? userField : keyField;
        target.requestFocus();
    }

    private void submit() {
        String user = userField.getText().toString().trim();
        String key = keyField.getText().toString();
        if (user.isEmpty() || key.isEmpty()) {
            errorText.setText("Vui lòng nhập tài khoản và mã đăng nhập");
            errorText.setVisibility(VISIBLE);
            return;
        }
        errorText.setVisibility(INVISIBLE);
        host.onLogin(user, key, remember);
    }

    // ------------------------------------------------------------------ helpers
    private EditText field(Context context, String hint, boolean password) {
        EditText edit = new EditText(context);
        edit.setBackgroundColor(Color.TRANSPARENT);
        edit.setHint(hint);
        edit.setHintTextColor(TEXT_MUTED);
        edit.setTextColor(TEXT);
        edit.setTextSize(TypedValue.COMPLEX_UNIT_PX, 13 * unit);
        edit.setSingleLine(true);
        edit.setPadding(u(50), 0, u(16), 0);
        edit.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        if (password) {
            edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            edit.setTypeface(Typeface.DEFAULT);
        } else {
            edit.setInputType(InputType.TYPE_CLASS_TEXT);
        }
        return edit;
    }

    private int u(float units) {
        return Math.round(units * unit);
    }

    private LayoutParams lp(float x0, float y0, float x1, float y1) {
        LayoutParams params = new LayoutParams(u(x1) - u(x0), u(y1) - u(y0));
        params.leftMargin = u(x0);
        params.topMargin = u(y0);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        return params;
    }

    private void place(View view, float[] rect) {
        addView(view, lp(rect[0], rect[1], rect[2], rect[3]));
    }

    private TextView label(String text, float sizeUnits, int color, Typeface typeface, int gravity) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizeUnits * unit);
        view.setTypeface(typeface);
        view.setGravity(gravity);
        view.setMaxLines(1);
        view.setHorizontallyScrolling(false);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    private static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    private ImageView icon(String name, int color) {
        ImageView view = new ImageView(getContext());
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageBitmap(bitmap("icon_" + name));
        view.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        return view;
    }

    private Bitmap bitmap(String name) {
        if (bitmaps.containsKey(name)) {
            return bitmaps.get(name);
        }
        Bitmap bitmap = null;
        byte[] data = host.asset(name);
        if (data != null) {
            bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
        }
        bitmaps.put(name, bitmap);
        return bitmap;
    }

    private Bitmap decodeScaled(String name, int width, int height) {
        byte[] data = host.asset(name);
        if (data == null) {
            return null;
        }
        Bitmap source = BitmapFactory.decodeByteArray(data, 0, data.length);
        if (source == null || (source.getWidth() == width && source.getHeight() == height)) {
            return source;
        }
        Bitmap scaled = Bitmap.createScaledBitmap(source, width, height, true);
        if (scaled != source) {
            source.recycle();
        }
        return scaled;
    }

    private StateListDrawable pressedOverlay(float radiusUnits) {
        GradientDrawable down = new GradientDrawable();
        down.setColor(0x33FFFFFF);
        down.setCornerRadius(u(radiusUnits));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, down);
        states.addState(new int[]{}, new GradientDrawable());
        return states;
    }
}
