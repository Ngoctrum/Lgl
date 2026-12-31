//Please don't replace listeners with lambda!

package com.android.support;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.text.Html;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/**
 * MoraCore expanded menu. Every position comes from {@link MoraSpec} (design units on a
 * 1000 x 480 canvas); {@code unit} converts units to pixels. Static art is a single baked
 * background, interactive parts are regular views drawn on top of it.
 */
final class MoraPanel extends FrameLayout {

    interface Host {
        byte[] asset(String name);

        boolean loadBool(String name, int num, boolean def);

        int loadInt(String name, int num);

        void changeBool(String name, int num, boolean value);

        void changeInt(String name, int num, int value);

        /** Builds controls the redesign does not style (spinners, inputs, radio, web view). */
        void legacyControl(LinearLayout parent, String type, int num, String[] parts, boolean on);

        void minimize();

        void kill();

        void opacityChanged(float alpha);

        void sizeChanged(float scale);
    }

    static final String VERSION = "v1.4.0";
    static final int SECTION_HOME = 0;
    static final int SECTION_SETTINGS = 1;
    static final int SECTION_THEME = 2;
    static final int SECTION_INFO = 3;

    static final int[] ACCENTS = {0xFF8B3DF7, 0xFFEC4899, 0xFF3B82F6, 0xFF14B8A6};

    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_SOFT = 0xFFCDB4FF;
    private static final int TEXT_MUTED = 0xFFA092BA;
    private static final int GOLD = 0xFFF8D477;
    private static final int GREEN = 0xFF42E89A;
    private static final int ICON_PURPLE = 0xFFC078FF;
    private static final int DIVIDER = 0xFF2B1E45;
    private static final String[] NAV_ICONS = {"home", "settings", "palette", "info", "exit"};
    private static final String[] TAB_TITLES = {"Tính Năng Chính", "Cài Đặt", "Giao Diện", "Thông Tin"};
    private static final String[] TAB_ICONS = {"rocket", "settings", "palette", "info"};

    private final Host host;
    private final float unit;
    private final Map<String, Bitmap> bitmaps = new HashMap<>();
    private final List<MoraToggle> toggles = new ArrayList<>();
    private final List<MoraSlider> sliders = new ArrayList<>();
    private final List<TextView> accentTexts = new ArrayList<>();
    private final LinearLayout[] sections = new LinearLayout[4];
    private final ScrollView[] scrolls = new ScrollView[4];
    private final ImageView[] navIcons = new ImageView[5];
    private final TextView[] navLabels = new TextView[5];
    private final ImageView[] navChevrons = new ImageView[5];
    private final ImageView navGlow;
    private final ImageView tabIcon;
    private final TextView tabText;
    private final TextView fpsText;
    private final TextView pingText;
    private final View fpsDot;
    private LinearLayout collapseTarget;
    private int accent = ACCENTS[0];
    private boolean haptics = true;

    final TextView title;
    final TextView footer;

    MoraPanel(Context context, float unitPx, Host host) {
        super(context);
        this.unit = unitPx;
        this.host = host;
        setClipChildren(true);

        ImageView background = new ImageView(context);
        background.setScaleType(ImageView.ScaleType.FIT_XY);
        Bitmap art = decodeScaled("background", panelWidth(), panelHeight());
        if (art != null) {
            background.setImageBitmap(art);
        } else {
            background.setBackgroundColor(0xF0120A21);
        }
        addView(background, lp(0, 0, MoraSpec.CANVAS_W, MoraSpec.CANVAS_H));

        navGlow = new ImageView(context);
        navGlow.setScaleType(ImageView.ScaleType.FIT_XY);
        navGlow.setImageBitmap(bitmap("nav_glow"));
        addView(navGlow, navGlowParams(0));
        buildNavigation(context);

        place(label("MoraCore Menu", MoraSpec.TEXT_SIDE_TITLE, TEXT, Typeface.DEFAULT_BOLD), MoraSpec.SIDE_FOOTER_TITLE);
        place(label("Enjoy your game! ♡", MoraSpec.TEXT_SIDE_SUB, TEXT_MUTED, Typeface.DEFAULT), MoraSpec.SIDE_FOOTER_SUB);

        place(icon("star", 0xFFA855F7), MoraSpec.HEADER_STAR);
        title = label("MoraCore Mod Menu " + VERSION, MoraSpec.TEXT_HEADER, TEXT, Typeface.DEFAULT_BOLD);
        place(title, MoraSpec.HEADER_TITLE);
        fpsDot = new View(context);
        fpsDot.setBackground(oval(GREEN));
        place(fpsDot, MoraSpec.FPS_DOT);
        fpsText = label("FPS: --", MoraSpec.TEXT_CHIP, 0xFFE8DEFA, medium());
        place(fpsText, MoraSpec.FPS_TEXT);
        place(icon("bolt", 0xFFA855F7), MoraSpec.PING_ICON);
        pingText = label("Ping: --", MoraSpec.TEXT_CHIP, 0xFFE8DEFA, medium());
        place(pingText, MoraSpec.PING_TEXT);
        ImageView gear = icon("settings", TEXT_SOFT);
        gear.setPadding(u(4), u(4), u(4), u(4));
        gear.setBackground(pressed(16));
        gear.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                showSection(SECTION_SETTINGS);
            }
        });
        place(gear, MoraSpec.GEAR);

        tabIcon = icon(TAB_ICONS[0], TEXT);
        place(tabIcon, MoraSpec.FEATURES_TAB_ICON);
        tabText = label(TAB_TITLES[0], MoraSpec.TEXT_TAB, TEXT, Typeface.DEFAULT_BOLD);
        place(tabText, MoraSpec.FEATURES_TAB_TEXT);
        FrameLayout list = new FrameLayout(context);
        place(list, MoraSpec.FEATURES_LIST);
        for (int i = 0; i < sections.length; i++) {
            ScrollView scroll = new ScrollView(context);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setOverScrollMode(OVER_SCROLL_NEVER);
            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(column, new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
            list.addView(scroll, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
            sections[i] = column;
            scrolls[i] = scroll;
        }
        buildAdvancedCard(context);
        footer = buildInfoCard(context);
        buildThemeSection();
        buildInfoSection();
        showSection(SECTION_HOME);
    }

    int panelWidth() {
        return u(MoraSpec.CANVAS_W);
    }

    int panelHeight() {
        return u(MoraSpec.CANVAS_H);
    }

    // ------------------------------------------------------------------ public updates
    void setFps(int fps) {
        fpsText.setText("FPS: " + fps);
        fpsDot.setBackground(oval(fps >= 45 ? GREEN : (fps >= 25 ? GOLD : 0xFFF87171)));
    }

    void setPing(int ms) {
        pingText.setText(ms < 0 ? "Ping: --" : "Ping: " + ms + "ms");
    }

    void showWaiting() {
        populate(SECTION_HOME, new String[]{
                "Category_Đang chờ game",
                "RichTextView_Đã bật lưu tùy chọn. Menu sẽ mở khi thư viện game được nạp.",
                "-100_Button_Mở menu ngay|Tính năng có thể cần bật lại|rocket"
        });
    }

    void showSection(int section) {
        for (int i = 0; i < scrolls.length; i++) {
            scrolls[i].setVisibility(i == section ? VISIBLE : GONE);
        }
        scrolls[section].scrollTo(0, 0);
        tabText.setText(TAB_TITLES[section]);
        tabIcon.setImageBitmap(bitmap("icon_" + TAB_ICONS[section]));
        navGlow.setLayoutParams(navGlowParams(section));
        for (int i = 0; i < navLabels.length; i++) {
            boolean selected = i == section;
            navLabels[i].setTextColor(selected ? TEXT : TEXT_SOFT);
            navIcons[i].setColorFilter(selected ? TEXT : 0xFFC8A8FF, PorterDuff.Mode.SRC_IN);
            navChevrons[i].setVisibility(selected ? VISIBLE : GONE);
        }
    }

    /** Parses LGL feature strings. Numbering matches the original LGL featureList(). */
    void populate(int section, String[] list) {
        LinearLayout root = sections[section];
        root.removeAllViews();
        collapseTarget = null;
        if (list == null) {
            return;
        }
        int featNum;
        int subFeat = 0;
        for (int i = 0; i < list.length; i++) {
            boolean on = false;
            String feature = list[i];
            if (feature.contains("_True")) {
                on = true;
                feature = feature.replaceFirst("_True", "");
            }
            LinearLayout target = root;
            if (feature.contains("CollapseAdd_")) {
                if (collapseTarget != null) {
                    target = collapseTarget;
                }
                feature = feature.replaceFirst("CollapseAdd_", "");
            }
            String[] str = feature.split("_");
            if (TextUtils.isDigitsOnly(str[0]) || str[0].matches("-[0-9]*")) {
                featNum = Integer.parseInt(str[0]);
                feature = feature.replaceFirst(str[0] + "_", "");
                subFeat++;
            } else {
                featNum = i - subFeat;
            }
            String[] parts = feature.split("_");
            switch (parts[0]) {
                case "Toggle":
                case "ButtonOnOff":
                case "CheckBox":
                    featureToggle(target, featNum, parts[1], on);
                    break;
                case "SeekBar":
                    featureSlider(target, featNum, parts[1], Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                    break;
                case "Button":
                    actionRow(target, featNum, parts[1], null);
                    break;
                case "ButtonLink":
                    subFeat++;
                    actionRow(target, featNum, parts[1], parts[2]);
                    break;
                case "Category":
                    subFeat++;
                    categoryRow(target, parts[1]);
                    break;
                case "RichTextView":
                    subFeat++;
                    textRow(target, parts[1]);
                    break;
                case "Collapse":
                    subFeat++;
                    collapseTarget = collapseRow(target, parts[1], on);
                    break;
                case "RichWebView":
                    subFeat++;
                    host.legacyControl(target, parts[0], featNum, parts, on);
                    break;
                default:
                    host.legacyControl(target, parts[0], featNum, parts, on);
                    break;
            }
        }
    }

    // ------------------------------------------------------------------ static chrome
    private void buildNavigation(Context context) {
        for (int i = 0; i < MoraSpec.NAV_ITEMS.length; i++) {
            final int index = i;
            float y0 = navY(i);
            FrameLayout item = new FrameLayout(context);
            item.setBackground(pressed(MoraSpec.NAV_H / 2f));
            addView(item, lp(MoraSpec.NAV_X0, y0, MoraSpec.NAV_X1, y0 + MoraSpec.NAV_H));
            float iconY = (MoraSpec.NAV_H - MoraSpec.NAV_ICON_SIZE) / 2f;
            float iconX = MoraSpec.NAV_ICON_X0 - MoraSpec.NAV_X0;
            navIcons[i] = icon(NAV_ICONS[i], 0xFFC8A8FF);
            item.addView(navIcons[i], lp(iconX, iconY, iconX + MoraSpec.NAV_ICON_SIZE, iconY + MoraSpec.NAV_ICON_SIZE));
            navLabels[i] = label(MoraSpec.NAV_ITEMS[i], MoraSpec.TEXT_NAV, TEXT_SOFT, medium());
            item.addView(navLabels[i], lp(MoraSpec.NAV_LABEL_X0 - MoraSpec.NAV_X0, 0,
                    MoraSpec.NAV_CHEVRON_X0 - MoraSpec.NAV_X0, MoraSpec.NAV_H));
            float cx = MoraSpec.NAV_CHEVRON_X0 - MoraSpec.NAV_X0;
            navChevrons[i] = icon("chevron", TEXT);
            item.addView(navChevrons[i], lp(cx, 9, cx + 18, 27));
            if (i == 4) {
                item.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.minimize();
                    }
                });
                item.setOnLongClickListener(new OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        host.kill();
                        return true;
                    }
                });
            } else {
                item.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSection(index);
                    }
                });
            }
        }
    }

    private void buildAdvancedCard(Context context) {
        place(icon("tune", TEXT), MoraSpec.ADV_TAB_ICON);
        place(label("Tùy Chỉnh Nâng Cao", MoraSpec.TEXT_TAB, TEXT, Typeface.DEFAULT_BOLD), MoraSpec.ADV_TAB_TEXT);

        View colorRow = new View(context);
        colorRow.setBackground(pressed(12));
        colorRow.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                showSection(SECTION_THEME);
            }
        });
        place(colorRow, MoraSpec.ADV_ROW1);
        place(icon("palette", 0xFFD8B4FE), MoraSpec.ADV_ROW1_ICON);
        place(label("Chỉnh Màu UI", MoraSpec.TEXT_ADV_TITLE, TEXT, medium()), MoraSpec.ADV_ROW1_TITLE);
        place(label("Thay đổi màu sắc giao diện", MoraSpec.TEXT_ADV_DESC, TEXT_MUTED, Typeface.DEFAULT),
                MoraSpec.ADV_ROW1_DESC);
        place(icon("chevron", 0xFFD8B4FE), MoraSpec.ADV_CHEVRON);

        place(icon("sun", 0xFFD8B4FE), MoraSpec.ADV_ROW2_ICON);
        place(label("Độ Trong Suốt", MoraSpec.TEXT_ADV_TITLE, TEXT, medium()), MoraSpec.ADV_ROW2_TITLE);
        place(label("Điều chỉnh độ trong suốt", MoraSpec.TEXT_ADV_DESC, TEXT_MUTED, Typeface.DEFAULT),
                MoraSpec.ADV_ROW2_DESC);
        final TextView percent = label("100%", MoraSpec.TEXT_INFO, lighten(accent), medium());
        percent.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        accentTexts.add(percent);
        MoraSlider opacity = slider(40, 100, 100, new MoraSlider.Listener() {
            @Override
            public void onValue(int value, boolean finished) {
                percent.setText(value + "%");
                host.opacityChanged(value / 100f);
            }
        });
        place(opacity, MoraSpec.ADV_SLIDER);
        place(percent, MoraSpec.ADV_PERCENT);
    }

    private TextView buildInfoCard(Context context) {
        place(icon("shield", TEXT), MoraSpec.INFO_TAB_ICON);
        place(label("Thông Tin", MoraSpec.TEXT_TAB, TEXT, Typeface.DEFAULT_BOLD), MoraSpec.INFO_TAB_TEXT);
        String[][] rows = {
                {"version", "Phiên bản:", VERSION},
                {"author", "Tác giả:", "MoraCore Team"},
                {"status", "Trạng thái:", "<font color='#42E89A'>●</font>&nbsp;Đã sẵn sàng"},
        };
        for (int i = 0; i < rows.length; i++) {
            float y0 = MoraSpec.INFO_ROW_Y0 + i * MoraSpec.INFO_ROW_H;
            float iy = y0 + (MoraSpec.INFO_ROW_H - MoraSpec.INFO_ICON_SIZE) / 2f;
            addView(icon(rows[i][0], 0xFFA855F7), lp(MoraSpec.INFO_ICON_X0, iy,
                    MoraSpec.INFO_ICON_X0 + MoraSpec.INFO_ICON_SIZE, iy + MoraSpec.INFO_ICON_SIZE));
            addView(label(rows[i][1], MoraSpec.TEXT_INFO, TEXT_MUTED, Typeface.DEFAULT),
                    lp(MoraSpec.INFO_LABEL_X0, y0, 800, y0 + MoraSpec.INFO_ROW_H));
            TextView value = label("", MoraSpec.TEXT_INFO, TEXT, medium());
            value.setText(Html.fromHtml(rows[i][2]));
            value.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            addView(value, lp(780, y0, MoraSpec.INFO_VALUE_X1, y0 + MoraSpec.INFO_ROW_H));
        }
        TextView tagline = label("MoraCore - Stronger Together ♡", MoraSpec.TEXT_FOOTER, 0xFFB57CFF,
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
        tagline.setGravity(Gravity.CENTER);
        place(tagline, MoraSpec.INFO_FOOTER);
        return tagline;
    }

    private void buildThemeSection() {
        LinearLayout section = sections[SECTION_THEME];
        categoryRow(section, "Màu sắc");
        swatchRow(section);
        categoryRow(section, "Hiển thị");
        sliderRow(section, "Kích thước menu|Thu nhỏ menu|tune", 70, 100, 100, "%",
                new MoraSlider.Listener() {
                    @Override
                    public void onValue(int value, boolean finished) {
                        if (finished) {
                            host.sizeChanged(value / 100f);
                        }
                    }
                });
        toggleRow(section, "Phản hồi rung|Rung nhẹ khi bật hoặc tắt|status", true, new MoraToggle.Listener() {
            @Override
            public void onToggle(boolean checked) {
                haptics = checked;
            }
        });
    }

    private void buildInfoSection() {
        LinearLayout section = sections[SECTION_INFO];
        categoryRow(section, "MoraCore UI");
        infoRow(section, "version", "Phiên bản", VERSION);
        infoRow(section, "author", "Tác giả", "MoraCore Team");
        infoRow(section, "status", "Trạng thái", "<font color='#42E89A'>●</font>&nbsp;Đã sẵn sàng");
        infoRow(section, "shield", "Nền tảng", "LGL Android Mod Menu");
        infoRow(section, "info", "Giấy phép", "GPL-3.0");
        textRow(section, "Bản giao diện mẫu: các công tắc chỉ minh họa và không can thiệp vào game.");
    }

    // ------------------------------------------------------------------ rows
    private void featureToggle(LinearLayout parent, final int num, final String rawName, boolean def) {
        boolean on = host.loadBool(rawName, num, def);
        toggleRow(parent, rawName, on, new MoraToggle.Listener() {
            @Override
            public void onToggle(boolean checked) {
                host.changeBool(rawName, num, checked);
            }
        });
    }

    private void featureSlider(LinearLayout parent, final int num, final String rawName, int min, int max) {
        int saved = host.loadInt(rawName, num);
        int start = saved == 0 ? min : Math.max(min, Math.min(max, saved));
        sliderRow(parent, rawName, min, max, start, "", new MoraSlider.Listener() {
            @Override
            public void onValue(int value, boolean finished) {
                host.changeInt(rawName, num, value);
            }
        });
    }

    private FrameLayout baseRow(LinearLayout parent, float heightUnits) {
        if (parent.getChildCount() > 0 && "row".equals(parent.getChildAt(parent.getChildCount() - 1).getTag())) {
            View divider = new View(getContext());
            divider.setBackgroundColor(DIVIDER);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    u(MoraSpec.ROW_DIVIDER_X1) - u(MoraSpec.ROW_DIVIDER_X0), Math.max(1, u(1)));
            params.leftMargin = u(MoraSpec.ROW_DIVIDER_X0);
            parent.addView(divider, params);
        }
        FrameLayout row = new FrameLayout(getContext());
        row.setTag("row");
        parent.addView(row, new LinearLayout.LayoutParams(MATCH_PARENT, u(heightUnits)));
        return row;
    }

    private void rowText(FrameLayout row, String rawName, float textX1) {
        String[] pieces = rawName.split("\\|");
        String iconName = pieces.length > 2 ? pieces[2].trim() : "star";
        float size = MoraSpec.ROW_ICON_SIZE;
        float iy = (MoraSpec.ROW_H - size) / 2f;
        row.addView(icon(iconName, iconColor(iconName)),
                lp(MoraSpec.ROW_ICON_X0, iy, MoraSpec.ROW_ICON_X0 + size, iy + size));
        LinearLayout copy = new LinearLayout(getContext());
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = label("", MoraSpec.TEXT_ROW_TITLE, TEXT, medium());
        name.setText(Html.fromHtml(pieces[0]));
        copy.addView(name, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        if (pieces.length > 1 && pieces[1].length() > 0) {
            TextView desc = label(pieces[1], MoraSpec.TEXT_ROW_DESC, TEXT_MUTED, Typeface.DEFAULT);
            copy.addView(desc, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        }
        row.addView(copy, lp(MoraSpec.ROW_TEXT_X0, 0, textX1, MoraSpec.ROW_H));
    }

    private void toggleRow(LinearLayout parent, String rawName, boolean on, final MoraToggle.Listener listener) {
        FrameLayout row = baseRow(parent, MoraSpec.ROW_H);
        rowText(row, rawName, MoraSpec.ROW_TEXT_X1);
        final MoraToggle toggle = new MoraToggle(getContext(), on, accent, new MoraToggle.Listener() {
            @Override
            public void onToggle(boolean checked) {
                if (haptics) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                }
                listener.onToggle(checked);
            }
        });
        toggles.add(toggle);
        float ty = (MoraSpec.ROW_H - MoraSpec.ROW_TOGGLE_H) / 2f;
        row.addView(toggle, lp(MoraSpec.ROW_TOGGLE_X0, ty, MoraSpec.ROW_TOGGLE_X0 + MoraSpec.ROW_TOGGLE_W,
                ty + MoraSpec.ROW_TOGGLE_H));
        row.setBackground(pressed(10));
        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle.toggle();
            }
        });
    }

    private void sliderRow(LinearLayout parent, String rawName, int min, int max, int start, final String suffix,
                           final MoraSlider.Listener listener) {
        FrameLayout row = baseRow(parent, MoraSpec.ROW_H);
        rowText(row, rawName, 168);
        final TextView value = label(start + suffix, MoraSpec.TEXT_INFO, lighten(accent), medium());
        value.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        accentTexts.add(value);
        MoraSlider slider = slider(min, max, start, new MoraSlider.Listener() {
            @Override
            public void onValue(int v, boolean finished) {
                value.setText(v + suffix);
                listener.onValue(v, finished);
            }
        });
        row.addView(slider, lp(172, 9, 274, 34));
        row.addView(value, lp(274, 0, 310, MoraSpec.ROW_H));
    }

    private void actionRow(LinearLayout parent, final int num, final String rawName, final String url) {
        FrameLayout row = baseRow(parent, MoraSpec.ROW_H);
        rowText(row, rawName, 282);
        row.addView(icon("chevron", 0xFFD8B4FE), lp(284, 12, 304, 32));
        row.setBackground(pressed(10));
        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (url != null) {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    getContext().startActivity(intent);
                    return;
                }
                host.changeInt(rawName, num, 0);
                if (num == -6) {
                    showSection(SECTION_HOME);
                }
            }
        });
    }

    private void categoryRow(LinearLayout parent, String text) {
        TextView label = label("", 10.5f, TEXT_SOFT, Typeface.DEFAULT_BOLD);
        label.setText(Html.fromHtml("✦&nbsp;&nbsp;" + text.toUpperCase()));
        label.setLetterSpacing(0.1f);
        label.setPadding(u(8), u(6), 0, 0);
        parent.addView(label, new LinearLayout.LayoutParams(MATCH_PARENT, u(26)));
    }

    private void textRow(LinearLayout parent, String html) {
        TextView text = new TextView(getContext());
        text.setText(Html.fromHtml(html));
        text.setTextColor(TEXT_MUTED);
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(11));
        text.setLineSpacing(u(2), 1f);
        text.setPadding(u(8), u(6), u(8), u(6));
        parent.addView(text, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
    }

    private LinearLayout collapseRow(LinearLayout parent, String text, boolean expanded) {
        FrameLayout row = baseRow(parent, MoraSpec.ROW_H);
        rowText(row, text + "||tune", 282);
        final ImageView chevron = icon("chevron", 0xFFD8B4FE);
        chevron.setRotation(expanded ? 270 : 90);
        row.addView(chevron, lp(284, 12, 304, 32));
        final LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(u(8), 0, 0, 0);
        content.setVisibility(expanded ? VISIBLE : GONE);
        parent.addView(content, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        row.setBackground(pressed(10));
        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean open = content.getVisibility() != VISIBLE;
                content.setVisibility(open ? VISIBLE : GONE);
                chevron.setRotation(open ? 270 : 90);
            }
        });
        return content;
    }

    private void swatchRow(LinearLayout parent) {
        FrameLayout row = baseRow(parent, MoraSpec.ROW_H);
        rowText(row, "Màu nhấn|Đổi màu công tắc|palette", 196);
        final List<View> swatches = new ArrayList<>();
        for (int i = 0; i < ACCENTS.length; i++) {
            final int color = ACCENTS[i];
            final View swatch = new View(getContext());
            swatch.setBackground(swatchDrawable(color, i == 0));
            swatch.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    setAccent(color);
                    for (int j = 0; j < swatches.size(); j++) {
                        swatches.get(j).setBackground(swatchDrawable(ACCENTS[j], ACCENTS[j] == color));
                    }
                }
            });
            swatches.add(swatch);
            float x0 = 204 + i * 27;
            row.addView(swatch, lp(x0, 10.5f, x0 + 22, 32.5f));
        }
    }

    private void infoRow(LinearLayout parent, String iconName, String name, String valueHtml) {
        FrameLayout row = baseRow(parent, 32);
        row.addView(icon(iconName, 0xFFA855F7), lp(10, 8, 26, 24));
        row.addView(label(name, MoraSpec.TEXT_INFO, TEXT_MUTED, Typeface.DEFAULT), lp(36, 0, 150, 32));
        TextView value = label("", MoraSpec.TEXT_INFO, TEXT, medium());
        value.setText(Html.fromHtml(valueHtml));
        value.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        row.addView(value, lp(120, 0, 306, 32));
    }

    private MoraSlider slider(int min, int max, int start, MoraSlider.Listener listener) {
        MoraSlider slider = new MoraSlider(getContext(), min, max, start, accent, listener);
        sliders.add(slider);
        return slider;
    }

    private void setAccent(int color) {
        accent = color;
        for (MoraToggle toggle : toggles) {
            toggle.setAccent(color);
        }
        for (MoraSlider slider : sliders) {
            slider.setAccent(color);
        }
        for (TextView text : accentTexts) {
            text.setTextColor(lighten(color));
        }
    }

    // ------------------------------------------------------------------ helpers
    private int u(float units) {
        return Math.round(units * unit);
    }

    private float navY(int index) {
        return MoraSpec.NAV_Y0 + index * (MoraSpec.NAV_H + MoraSpec.NAV_GAP);
    }

    private LayoutParams navGlowParams(int index) {
        float pad = MoraSpec.NAV_GLOW_PAD;
        float y0 = navY(index);
        return lp(MoraSpec.NAV_X0 - pad, y0 - pad, MoraSpec.NAV_X1 + pad, y0 + MoraSpec.NAV_H + pad);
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

    private TextView label(String text, float sizeUnits, int color, Typeface typeface) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizeUnits * unit);
        view.setTypeface(typeface);
        // maxLines instead of singleLine: singleLine scrolls horizontally, which hides text that
        // uses right or center gravity.
        view.setMaxLines(1);
        view.setHorizontallyScrolling(false);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        view.setPadding(0, 0, 0, 0);
        return view;
    }

    private static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    private ImageView icon(String name, int color) {
        ImageView view = new ImageView(getContext());
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap bitmap = bitmap("icon_" + name);
        if (bitmap == null) {
            bitmap = bitmap("icon_star");
        }
        view.setImageBitmap(bitmap);
        view.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        return view;
    }

    private static int iconColor(String name) {
        return "crown".equals(name) || "bolt".equals(name) ? GOLD : ICON_PURPLE;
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

    private static GradientDrawable oval(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
    }

    private GradientDrawable swatchDrawable(int color, boolean selected) {
        GradientDrawable drawable = oval(color);
        drawable.setStroke(u(selected ? 2.5f : 1f), selected ? Color.WHITE : 0x66FFFFFF);
        return drawable;
    }

    private StateListDrawable pressed(float radiusUnits) {
        GradientDrawable down = new GradientDrawable();
        down.setColor(0x33A855F7);
        down.setCornerRadius(u(radiusUnits));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, down);
        states.addState(new int[]{}, new GradientDrawable());
        return states;
    }

    static int lighten(int color) {
        int r = (Color.red(color) + 255 * 2) / 3;
        int g = (Color.green(color) + 255 * 2) / 3;
        int b = (Color.blue(color) + 255 * 2) / 3;
        return Color.rgb(r, g, b);
    }

    // ------------------------------------------------------------------ custom controls
    /** Pill switch matching the reference: purple track, white thumb, short slide animation. */
    static final class MoraToggle extends View {
        interface Listener {
            void onToggle(boolean checked);
        }

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Listener listener;
        private boolean checked;
        private float progress;
        private int accent;
        private ValueAnimator animator;

        MoraToggle(Context context, boolean checked, int accent, Listener listener) {
            super(context);
            this.checked = checked;
            this.progress = checked ? 1f : 0f;
            this.accent = accent;
            this.listener = listener;
            setClickable(true);
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggle();
                }
            });
        }

        void toggle() {
            checked = !checked;
            if (animator != null) {
                animator.cancel();
            }
            animator = ValueAnimator.ofFloat(progress, checked ? 1f : 0f);
            animator.setDuration(170);
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    progress = (Float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            animator.start();
            listener.onToggle(checked);
        }

        void setAccent(int color) {
            accent = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float inset = h * 0.06f;
            rect.set(inset, inset, w - inset, h - inset);
            float radius = rect.height() / 2f;
            if (progress > 0f) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(inset * 1.6f);
                paint.setColor(accent);
                paint.setAlpha((int) (90 * progress));
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(blend(0xFF3A2D52, accent, progress));
            canvas.drawRoundRect(rect, radius, radius, paint);
            float thumb = radius - h * 0.12f;
            float cx = rect.left + radius + (rect.width() - radius * 2f) * progress;
            float cy = rect.centerY();
            paint.setColor(0x40000000);
            canvas.drawCircle(cx, cy + h * 0.04f, thumb, paint);
            paint.setColor(blend(0xFFCBC3D8, Color.WHITE, progress));
            canvas.drawCircle(cx, cy, thumb, paint);
        }
    }

    /** Thin slider with a glowing thumb. Reports values between min and max. */
    static final class MoraSlider extends View {
        interface Listener {
            void onValue(int value, boolean finished);
        }

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final int min;
        private final int max;
        private final Listener listener;
        private int value;
        private int sliderAccent;

        MoraSlider(Context context, int min, int max, int value, int accent, Listener listener) {
            super(context);
            this.min = min;
            this.max = Math.max(min + 1, max);
            this.value = Math.max(min, Math.min(this.max, value));
            this.sliderAccent = accent;
            this.listener = listener;
        }

        void setAccent(int color) {
            sliderAccent = color;
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    update(event.getX(), false);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    update(event.getX(), false);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    update(event.getX(), true);
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
        }

        private void update(float x, boolean finished) {
            float knob = getHeight() * 0.32f;
            float start = knob;
            float end = getWidth() - knob;
            float t = Math.max(0f, Math.min(1f, (x - start) / Math.max(1f, end - start)));
            int next = Math.round(min + t * (max - min));
            if (next != value || finished) {
                value = next;
                invalidate();
                listener.onValue(value, finished);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float h = getHeight();
            float knob = h * 0.32f;
            float cy = h / 2f;
            float start = knob;
            float end = getWidth() - knob;
            float x = start + (end - start) * (value - min) / (float) (max - min);
            float track = Math.max(2f, h * 0.17f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF4A3A63);
            rect.set(start, cy - track / 2f, end, cy + track / 2f);
            canvas.drawRoundRect(rect, track, track, paint);
            paint.setColor(sliderAccent);
            rect.set(start, cy - track / 2f, x, cy + track / 2f);
            canvas.drawRoundRect(rect, track, track, paint);
            paint.setColor(sliderAccent);
            paint.setAlpha(70);
            canvas.drawCircle(x, cy, knob * 1.45f, paint);
            paint.setAlpha(255);
            paint.setColor(lighten(sliderAccent));
            canvas.drawCircle(x, cy, knob, paint);
            paint.setColor(sliderAccent);
            canvas.drawCircle(x, cy, knob * 0.55f, paint);
        }
    }

    static int blend(int from, int to, float t) {
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }
}
