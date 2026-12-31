//Please don't replace listeners with lambda!

package com.android.support;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS;
import static android.widget.RelativeLayout.ALIGN_PARENT_LEFT;
import static android.widget.RelativeLayout.ALIGN_PARENT_RIGHT;

public class Menu {
    //********** Here you can easly change the menu appearance **********//
    public static final String TAG = "Mod_Menu"; //Tag for logcat

    // MoraCore palette, sampled from the supplied violet artwork.
    int TEXT_COLOR = Color.parseColor("#C4A7FF");
    int TEXT_COLOR_2 = Color.parseColor("#F8F5FF");
    int TEXT_MUTED = Color.parseColor("#A99DBD");
    int PRIMARY = Color.parseColor("#A855F7");
    int PRIMARY_DARK = Color.parseColor("#6D28D9");
    int PRIMARY_SOFT = Color.parseColor("#D8B4FE");
    int BTN_COLOR = Color.parseColor("#D926194B");
    int MENU_BG_COLOR = Color.parseColor("#FA0D081C");
    int MENU_BG_END = Color.parseColor("#FA170D2D");
    int MENU_FEATURE_BG_COLOR = Color.TRANSPARENT;
    int CARD_COLOR = Color.parseColor("#D9231742");
    int CARD_STROKE = Color.parseColor("#665B3B8A");
    int MENU_WIDTH = 360;
    int MENU_HEIGHT = 330;
    int POS_X = 12;
    int POS_Y = 36;

    float MENU_CORNER = 24f;
    int ICON_SIZE = 56;
    float ICON_ALPHA = 0.96f;
    int ToggleON = PRIMARY;
    int ToggleOFF = Color.parseColor("#665E536F");
    int BtnON = Color.parseColor("#CC6D28D9");
    int BtnOFF = Color.parseColor("#CC2A1C46");
    int CategoryBG = Color.TRANSPARENT;
    int SeekBarColor = PRIMARY_SOFT;
    int SeekBarProgressColor = PRIMARY;
    int CheckBoxColor = PRIMARY;
    int RadioColor = PRIMARY_SOFT;
    int CollapseColor = Color.parseColor("#E52B1A52");
    String NumberTxtColor = "#D8B4FE";
    //********************************************************************//

    RelativeLayout mCollapsed, mRootContainer;
    LinearLayout mExpanded, mods, mSettings, mTheme, mAbout, mCollapse;
    LinearLayout.LayoutParams scrlLLExpanded, scrlLL;
    WindowManager mWindowManager;
    WindowManager.LayoutParams vmParams;
    ImageView startimage;
    FrameLayout rootFrame;
    ScrollView scrollView;
    boolean stopChecking, overlayRequired;
    Context getContext;

    //initialize methods from the native library
    native void Init(Context context, TextView title, TextView subTitle);

    native String Icon();

    native String IconWebViewData();

    native String[] GetFeatureList();

    native String[] SettingsList();

    native boolean IsGameLibLoaded();

    //Here we write the code for our Menu
    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    public Menu(Context context) {

        getContext = context;
        Preferences.context = context;
        rootFrame = new FrameLayout(context); // Global markup
        rootFrame.setOnTouchListener(onTouchListener());
        mRootContainer = new RelativeLayout(context); // Markup on which two markups of the icon and the menu itself will be placed
        mCollapsed = new RelativeLayout(context); // Markup of the icon (when the menu is minimized)
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(ICON_ALPHA);

        //********** Landscape dashboard, based on the supplied composition **********
        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
        int panelWidth = Math.min(dp(780), screenWidth - dp(12));
        int panelHeight = Math.min(dp(445), screenHeight - dp(12));

        mExpanded = new LinearLayout(context);
        mExpanded.setVisibility(View.GONE);
        mExpanded.setOrientation(LinearLayout.HORIZONTAL);
        mExpanded.setPadding(dp(1), dp(1), dp(1), dp(1));
        mExpanded.setLayoutParams(new LinearLayout.LayoutParams(panelWidth, panelHeight));
        mExpanded.setBackground(gradientBackground(MENU_BG_COLOR, MENU_BG_END, 22, PRIMARY_DARK, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) mExpanded.setElevation(dp(18));

        //********** Floating MoraCore orb **********
        startimage = new ImageView(context);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(dp(ICON_SIZE), dp(ICON_SIZE)));
        startimage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        startimage.setPadding(dp(6), dp(6), dp(6), dp(6));
        startimage.setImageResource(R.drawable.ic_moracore_orb);
        startimage.setBackground(gradientBackground(Color.parseColor("#F51A0E35"), Color.parseColor("#F5371767"), 28, PRIMARY, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) startimage.setElevation(dp(12));
        ((ViewGroup.MarginLayoutParams) startimage.getLayoutParams()).topMargin = dp(10);
        startimage.setOnTouchListener(onTouchListener());
        startimage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.GONE);
                mExpanded.setVisibility(View.VISIBLE);
            }
        });

        //********** Feature panels **********
        mods = new LinearLayout(context);
        mods.setOrientation(LinearLayout.VERTICAL);
        mods.setPadding(dp(8), dp(2), dp(8), dp(8));

        mSettings = new LinearLayout(context);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        mSettings.setPadding(dp(8), dp(2), dp(8), dp(8));
        featureList(SettingsList(), mSettings);

        mTheme = new LinearLayout(context);
        mTheme.setOrientation(LinearLayout.VERTICAL);
        mTheme.setPadding(dp(8), dp(2), dp(8), dp(8));
        Category(mTheme, "Giao diện");
        Spinner(mTheme, -201, "Chủ đề màu", "Tím Mora,Tím Sáng,Tím Đêm");
        SeekBar(mTheme, -202, "Độ trong suốt", 20, 100);
        SeekBar(mTheme, -203, "Độ sáng viền", 1, 100);

        mAbout = new LinearLayout(context);
        mAbout.setOrientation(LinearLayout.VERTICAL);
        mAbout.setPadding(dp(8), dp(2), dp(8), dp(8));
        Category(mAbout, "Thông tin");
        addInfoCard(mAbout, "◆", "Phiên bản", "MoraCore v1.2.0");
        addInfoCard(mAbout, "♛", "Tác giả", "MoraCore Team");
        addInfoCard(mAbout, "●", "Trạng thái", "Đã sẵn sàng • UI demo");

        //********** Left identity and navigation rail **********
        LinearLayout sideBar = new LinearLayout(context);
        sideBar.setOrientation(LinearLayout.VERTICAL);
        sideBar.setPadding(dp(8), dp(8), dp(8), dp(8));
        sideBar.setLayoutParams(new LinearLayout.LayoutParams(dp(178), MATCH_PARENT));
        sideBar.setBackground(gradientBackground(Color.parseColor("#F5190D30"), Color.parseColor("#F00D071A"), 20, Color.parseColor("#7C3AED"), 1));

        TextView sideLogo = new TextView(context);
        sideLogo.setText(Html.fromHtml("<b><font color='#F8F5FF'>MORA</font><font color='#A855F7'>CORE</font></b><br/><small><font color='#C4A7FF'>MOD MENU</font></small>"));
        sideLogo.setGravity(Gravity.CENTER);
        sideLogo.setTextSize(18.0f);
        sideLogo.setTypeface(Typeface.DEFAULT_BOLD);
        sideLogo.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, dp(62)));

        ImageView sideAvatar = new ImageView(context);
        sideAvatar.setImageResource(R.drawable.ic_moracore_character);
        sideAvatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams sideAvatarParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(112));
        sideAvatarParams.setMargins(0, 0, 0, dp(4));
        sideAvatar.setLayoutParams(sideAvatarParams);
        sideAvatar.setBackground(gradientBackground(Color.parseColor("#D8281551"), Color.parseColor("#D8100920"), 16, PRIMARY, 1));

        final TextView homeButton = createSideNavigationButton("⌂    Trang Chủ", true);
        final TextView settingsButton = createSideNavigationButton("⚙    Cài Đặt", false);
        final TextView themeButton = createSideNavigationButton("●    Giao Diện", false);
        final TextView infoButton = createSideNavigationButton("ⓘ    Thông Tin", false);
        final TextView exitButton = createSideNavigationButton("↪    Thu Nhỏ", false);
        final TextView[] sideButtons = new TextView[]{homeButton, settingsButton, themeButton, infoButton, exitButton};

        LinearLayout sideProfile = new LinearLayout(context);
        sideProfile.setOrientation(LinearLayout.HORIZONTAL);
        sideProfile.setGravity(Gravity.CENTER_VERTICAL);
        sideProfile.setPadding(dp(9), 0, dp(9), 0);
        sideProfile.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, dp(38)));
        sideProfile.setBackground(roundedBackground(Color.parseColor("#A8231643"), 12, CARD_STROKE, 1));
        TextView profileIcon = new TextView(context);
        profileIcon.setText("♛");
        profileIcon.setTextColor(Color.parseColor("#F8D477"));
        profileIcon.setTextSize(17.0f);
        profileIcon.setGravity(Gravity.CENTER);
        profileIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(30), MATCH_PARENT));
        TextView profileText = new TextView(context);
        profileText.setText("MoraCore Menu\nEnjoy your game! ♡");
        profileText.setTextColor(TEXT_COLOR_2);
        profileText.setTextSize(8.5f);
        profileText.setGravity(Gravity.CENTER_VERTICAL);
        profileText.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f));
        sideProfile.addView(profileIcon);
        sideProfile.addView(profileText);

        sideBar.addView(sideLogo);
        sideBar.addView(sideAvatar);
        sideBar.addView(homeButton);
        sideBar.addView(settingsButton);
        sideBar.addView(themeButton);
        sideBar.addView(infoButton);
        sideBar.addView(exitButton);
        View sideSpacer = new View(context);
        sideSpacer.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f));
        sideBar.addView(sideSpacer);
        sideBar.addView(sideProfile);

        //********** Right dashboard **********
        LinearLayout dashboard = new LinearLayout(context);
        dashboard.setOrientation(LinearLayout.VERTICAL);
        dashboard.setPadding(dp(8), dp(7), dp(8), dp(7));
        dashboard.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f));

        RelativeLayout topBar = new RelativeLayout(context);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(10), 0, dp(6), 0);
        topBar.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, dp(48)));
        topBar.setBackground(roundedBackground(Color.parseColor("#A8140C27"), 13, CARD_STROKE, 1));

        TextView title = new TextView(context);
        title.setTextColor(TEXT_COLOR_2);
        title.setTextSize(15.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        RelativeLayout.LayoutParams titleParams = new RelativeLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT);
        titleParams.addRule(ALIGN_PARENT_LEFT);
        title.setLayoutParams(titleParams);

        LinearLayout statusArea = new LinearLayout(context);
        statusArea.setOrientation(LinearLayout.HORIZONTAL);
        statusArea.setGravity(Gravity.CENTER_VERTICAL);
        RelativeLayout.LayoutParams statusAreaParams = new RelativeLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT);
        statusAreaParams.addRule(ALIGN_PARENT_RIGHT);
        statusArea.setLayoutParams(statusAreaParams);

        TextView subTitle = createStatusChip("●  Sẵn sàng", Color.parseColor("#42E89A"));
        TextView versionChip = createStatusChip("✦  v1.2.0", PRIMARY_SOFT);
        TextView settings = new TextView(context);
        settings.setText("⚙");
        settings.setTextColor(PRIMARY_SOFT);
        settings.setTextSize(19.0f);
        settings.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(dp(38), dp(36));
        settingsParams.setMargins(dp(5), 0, 0, 0);
        settings.setLayoutParams(settingsParams);
        settings.setBackground(roundedBackground(Color.parseColor("#A12B1A50"), 12, CARD_STROKE, 1));
        statusArea.addView(subTitle);
        statusArea.addView(versionChip);
        statusArea.addView(settings);
        topBar.addView(title);
        topBar.addView(statusArea);

        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams topRowParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(268));
        topRowParams.setMargins(0, dp(7), 0, dp(7));
        topRow.setLayoutParams(topRowParams);

        LinearLayout featureCard = new LinearLayout(context);
        featureCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams featureCardParams = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.08f);
        featureCardParams.setMargins(0, 0, dp(5), 0);
        featureCard.setLayoutParams(featureCardParams);
        featureCard.setBackground(roundedBackground(Color.parseColor("#E3130B25"), 17, Color.parseColor("#7C3AED"), 1));

        final TextView mainTitle = createSectionHeader("🚀   TÍNH NĂNG CHÍNH");
        featureCard.addView(mainTitle);

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        scrlLL = new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f);
        scrlLLExpanded = new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f);
        scrollView.setLayoutParams(scrlLL);
        scrollView.addView(mods);
        featureCard.addView(scrollView);

        RelativeLayout mascotCard = new RelativeLayout(context);
        LinearLayout.LayoutParams mascotParams = new LinearLayout.LayoutParams(0, MATCH_PARENT, 0.92f);
        mascotParams.setMargins(dp(5), 0, 0, 0);
        mascotCard.setLayoutParams(mascotParams);
        mascotCard.setBackground(gradientBackground(Color.parseColor("#E52E1559"), Color.parseColor("#E5110923"), 17, PRIMARY, 1));

        ImageView mainAvatar = new ImageView(context);
        mainAvatar.setImageResource(R.drawable.ic_moracore_character);
        mainAvatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        RelativeLayout.LayoutParams mainAvatarParams = new RelativeLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        mainAvatarParams.setMargins(dp(5), dp(2), dp(5), dp(2));
        mainAvatar.setLayoutParams(mainAvatarParams);

        TextView crownMark = new TextView(context);
        crownMark.setText("♛");
        crownMark.setTextColor(Color.parseColor("#E8B5FF"));
        crownMark.setTextSize(29.0f);
        crownMark.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams crownParams = new RelativeLayout.LayoutParams(dp(48), dp(48));
        crownParams.addRule(ALIGN_PARENT_LEFT);
        crownParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        crownParams.setMargins(dp(10), dp(8), 0, 0);
        crownMark.setLayoutParams(crownParams);

        TextView mascotBrand = new TextView(context);
        mascotBrand.setText("MORA\nCORE");
        mascotBrand.setTextColor(PRIMARY);
        mascotBrand.setTextSize(24.0f);
        mascotBrand.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
        mascotBrand.setGravity(Gravity.RIGHT);
        RelativeLayout.LayoutParams mascotBrandParams = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        mascotBrandParams.addRule(ALIGN_PARENT_RIGHT);
        mascotBrandParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        mascotBrandParams.setMargins(0, 0, dp(12), dp(10));
        mascotBrand.setLayoutParams(mascotBrandParams);
        mascotCard.addView(mainAvatar);
        mascotCard.addView(crownMark);
        mascotCard.addView(mascotBrand);

        topRow.addView(featureCard);
        topRow.addView(mascotCard);

        LinearLayout bottomRow = new LinearLayout(context);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f));

        LinearLayout advancedCard = new LinearLayout(context);
        advancedCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams advancedParams = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.08f);
        advancedParams.setMargins(0, 0, dp(5), 0);
        advancedCard.setLayoutParams(advancedParams);
        advancedCard.setBackground(roundedBackground(Color.parseColor("#E3130B25"), 16, Color.parseColor("#7C3AED"), 1));
        advancedCard.addView(createSectionHeader("☷   TÙY CHỈNH NÂNG CAO"));

        LinearLayout opacityRow = new LinearLayout(context);
        opacityRow.setOrientation(LinearLayout.HORIZONTAL);
        opacityRow.setGravity(Gravity.CENTER_VERTICAL);
        opacityRow.setPadding(dp(12), 0, dp(10), 0);
        opacityRow.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f));
        TextView opacityLabel = new TextView(context);
        opacityLabel.setText("☀   Độ trong suốt");
        opacityLabel.setTextColor(TEXT_COLOR_2);
        opacityLabel.setTextSize(10.0f);
        opacityLabel.setLayoutParams(new LinearLayout.LayoutParams(dp(116), MATCH_PARENT));
        opacityLabel.setGravity(Gravity.CENTER_VERTICAL);
        final SeekBar panelOpacity = new SeekBar(context);
        panelOpacity.setMax(100);
        panelOpacity.setProgress(92);
        panelOpacity.setPadding(0, 0, 0, 0);
        panelOpacity.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f));
        panelOpacity.getThumb().setColorFilter(PRIMARY_SOFT, PorterDuff.Mode.SRC_ATOP);
        panelOpacity.getProgressDrawable().setColorFilter(PRIMARY, PorterDuff.Mode.SRC_ATOP);
        final TextView opacityValue = new TextView(context);
        opacityValue.setText("92%");
        opacityValue.setTextColor(PRIMARY_SOFT);
        opacityValue.setTextSize(10.0f);
        opacityValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        opacityValue.setLayoutParams(new LinearLayout.LayoutParams(dp(36), MATCH_PARENT));
        panelOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int safeProgress = Math.max(55, progress);
                if (progress < 55) seekBar.setProgress(55);
                opacityValue.setText(safeProgress + "%");
                if (fromUser) mExpanded.setAlpha(safeProgress / 100.0f);
            }
        });
        opacityRow.addView(opacityLabel);
        opacityRow.addView(panelOpacity);
        opacityRow.addView(opacityValue);
        advancedCard.addView(opacityRow);

        LinearLayout infoCard = new LinearLayout(context);
        infoCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, MATCH_PARENT, 0.92f);
        infoParams.setMargins(dp(5), 0, 0, 0);
        infoCard.setLayoutParams(infoParams);
        infoCard.setBackground(roundedBackground(Color.parseColor("#E3130B25"), 16, Color.parseColor("#7C3AED"), 1));
        infoCard.addView(createSectionHeader("◆   THÔNG TIN"));
        addCompactInfoLine(infoCard, "▣", "Phiên bản:", "v1.2.0");
        addCompactInfoLine(infoCard, "♙", "Tác giả:", "MoraCore");
        addCompactInfoLine(infoCard, "●", "Trạng thái:", "Sẵn sàng");

        bottomRow.addView(advancedCard);
        bottomRow.addView(infoCard);

        dashboard.addView(topBar);
        dashboard.addView(topRow);
        dashboard.addView(bottomRow);

        mExpanded.addView(sideBar);
        mExpanded.addView(dashboard);
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        mCollapsed.addView(startimage);

        homeButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPanel(mods);
                mainTitle.setText("🚀   TÍNH NĂNG CHÍNH");
                selectSideNavigation(sideButtons, 0);
            }
        });
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPanel(mSettings);
                mainTitle.setText("⚙   CÀI ĐẶT");
                selectSideNavigation(sideButtons, 1);
            }
        });
        themeButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPanel(mTheme);
                mainTitle.setText("●   GIAO DIỆN");
                selectSideNavigation(sideButtons, 2);
            }
        });
        infoButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPanel(mAbout);
                mainTitle.setText("◆   THÔNG TIN");
                selectSideNavigation(sideButtons, 3);
            }
        });
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(ICON_ALPHA);
                mExpanded.setVisibility(View.GONE);
            }
        });
        exitButton.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                rootFrame.removeView(mRootContainer);
                mWindowManager.removeView(rootFrame);
                return true;
            }
        });
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPanel(mSettings);
                mainTitle.setText("⚙   CÀI ĐẶT");
                selectSideNavigation(sideButtons, 1);
            }
        });

        Init(context, title, subTitle);
    }

    public void ShowMenu() {
        rootFrame.addView(mRootContainer);

        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            boolean viewLoaded = false;

            @Override
            public void run() {
                //If the save preferences is enabled, it will check if game lib is loaded before starting menu
                //Comment the if-else code out except startService if you want to run the app and test preferences
                if (Preferences.loadPref && !IsGameLibLoaded() && !stopChecking) {
                    if (!viewLoaded) {
                        Category(mods, "Save preferences was been enabled. Waiting for game lib to be loaded...\n\nForce load menu may not apply mods instantly. You would need to reactivate them again");
                        Button(mods, -100, "Force load menu");
                        viewLoaded = true;
                    }
                    handler.postDelayed(this, 600);
                } else {
                    mods.removeAllViews();
                    featureList(GetFeatureList(), mods);
                }
            }
        }, 500);
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerWindowService() {
        //Variable to check later if the phone supports Draw over other apps permission
        int iparams = Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? 2038 : 2002;
        vmParams = new WindowManager.LayoutParams(
                WRAP_CONTENT,
                WRAP_CONTENT,
                iparams,
                8 | FLAG_TRANSLUCENT_STATUS,
                -3);
        //params = new WindowManager.LayoutParams(WindowManager.LayoutParams.LAST_APPLICATION_WINDOW, 8, -3);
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
                POS_X,//initialX
                POS_Y,//initialy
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

    private View.OnTouchListener onTouchListener() {
        return new View.OnTouchListener() {
            final View collapsedView = mCollapsed;
            final View expandedView = mExpanded;
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;

            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = vmParams.x;
                        initialY = vmParams.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        int rawX = (int) (motionEvent.getRawX() - initialTouchX);
                        int rawY = (int) (motionEvent.getRawY() - initialTouchY);
                        mExpanded.setAlpha(1f);
                        mCollapsed.setAlpha(1f);
                        //The check for Xdiff <10 && YDiff< 10 because sometime elements moves a little while clicking.
                        //So that is click event.
                        if (rawX < 10 && rawY < 10 && isViewCollapsed()) {
                            //When user clicks on the image view of the collapsed layout,
                            //visibility of the collapsed layout will be changed to "View.GONE"
                            //and expanded view will become visible.
                            try {
                                collapsedView.setVisibility(View.GONE);
                                expandedView.setVisibility(View.VISIBLE);
                            } catch (NullPointerException ignored) {
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        mExpanded.setAlpha(0.5f);
                        mCollapsed.setAlpha(0.5f);
                        //Calculate the X and Y coordinates of the view.
                        vmParams.x = initialX + ((int) (motionEvent.getRawX() - initialTouchX));
                        vmParams.y = initialY + ((int) (motionEvent.getRawY() - initialTouchY));
                        //Update the layout with new X & Y coordinate
                        mWindowManager.updateViewLayout(rootFrame, vmParams);
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    private void featureList(String[] listFT, LinearLayout linearLayout) {
        //Currently looks messy right now. Let me know if you have improvements
        int featNum, subFeat = 0;
        LinearLayout llBak = linearLayout;

        for (int i = 0; i < listFT.length; i++) {
            boolean switchedOn = false;
            //Log.i("featureList", listFT[i]);
            String feature = listFT[i];
            if (feature.contains("_True")) {
                switchedOn = true;
                feature = feature.replaceFirst("_True", "");
            }

            linearLayout = llBak;
            if (feature.contains("CollapseAdd_")) {
                //if (collapse != null)
                linearLayout = mCollapse;
                feature = feature.replaceFirst("CollapseAdd_", "");
            }
            String[] str = feature.split("_");

            //Assign feature number
            if (TextUtils.isDigitsOnly(str[0]) || str[0].matches("-[0-9]*")) {
                featNum = Integer.parseInt(str[0]);
                feature = feature.replaceFirst(str[0] + "_", "");
                subFeat++;
            } else {
                //Subtract feature number. We don't want to count ButtonLink, Category, RichTextView and RichWebView
                featNum = i - subFeat;
            }
            String[] strSplit = feature.split("_");
            switch (strSplit[0]) {
                case "Toggle":
                    Switch(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "SeekBar":
                    SeekBar(linearLayout, featNum, strSplit[1], Integer.parseInt(strSplit[2]), Integer.parseInt(strSplit[3]));
                    break;
                case "Button":
                    Button(linearLayout, featNum, strSplit[1]);
                    break;
                case "ButtonOnOff":
                    ButtonOnOff(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "Spinner":
                    TextView(linearLayout, strSplit[1]);
                    Spinner(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "InputText":
                    InputText(linearLayout, featNum, strSplit[1]);
                    break;
                case "InputValue":
                    if (strSplit.length == 3)
                        InputNum(linearLayout, featNum, strSplit[2], Integer.parseInt(strSplit[1]));
                    if (strSplit.length == 2)
                        InputNum(linearLayout, featNum, strSplit[1], 0);
                    break;
                case "InputLValue":
                    if (strSplit.length == 3)
                        InputLNum(linearLayout, featNum, strSplit[2], Long.parseLong(strSplit[1]));
                    if (strSplit.length == 2)
                        InputLNum(linearLayout, featNum, strSplit[1], 0);
                    break;
                case "CheckBox":
                    CheckBox(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "RadioButton":
                    RadioButton(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "Collapse":
                    Collapse(linearLayout, strSplit[1], switchedOn);
                    subFeat++;
                    break;
                case "ButtonLink":
                    subFeat++;
                    ButtonLink(linearLayout, strSplit[1], strSplit[2]);
                    break;
                case "Category":
                    subFeat++;
                    Category(linearLayout, strSplit[1]);
                    break;
                case "RichTextView":
                    subFeat++;
                    TextView(linearLayout, strSplit[1]);
                    break;
                case "RichWebView":
                    subFeat++;
                    WebTextView(linearLayout, strSplit[1]);
                    break;
            }
        }
    }

    private void Switch(LinearLayout linLayout, final int featNum, final String featName, boolean swiOn) {
        final Switch switchR = new Switch(getContext);
        ColorStateList buttonStates = new ColorStateList(
                new int[][]{
                        new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.BLUE,
                        ToggleON, // ON
                        ToggleOFF // OFF
                }
        );
        //Set colors of the switch. Comment out if you don't like it
        try {
            switchR.getThumbDrawable().setTintList(buttonStates);
            switchR.getTrackDrawable().setTintList(buttonStates);
        } catch (NullPointerException ex) {
            Log.d(TAG, String.valueOf(ex));
        }
        switchR.setText(Html.fromHtml(featName));
        switchR.setTextColor(TEXT_COLOR_2);
        switchR.setTextSize(9.5f);
        switchR.setGravity(Gravity.CENTER_VERTICAL);
        switchR.setMinHeight(dp(43));
        switchR.setPadding(dp(12), dp(3), dp(9), dp(3));
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        switchParams.setMargins(0, dp(1), 0, dp(1));
        switchR.setLayoutParams(switchParams);
        switchR.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        switchR.setChecked(Preferences.loadPrefBool(featName, featNum, swiOn));
        switchR.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton compoundButton, boolean bool) {
                Preferences.changeFeatureBool(featName, featNum, bool);
                switch (featNum) {
                    case -1: //Save perferences
                        Preferences.with(switchR.getContext()).writeBoolean(-1, bool);
                        if (!bool) Preferences.with(switchR.getContext()).clear(); //Clear perferences if switched off
                        break;
                    case -3:
                        Preferences.isExpanded = bool;
                        scrollView.setLayoutParams(bool ? scrlLLExpanded : scrlLL);
                        break;
                }
            }
        });

        linLayout.addView(switchR);
    }

    private void SeekBar(LinearLayout linLayout, final int featNum, final String featName, final int min, int max) {
        int loadedProg = Preferences.loadPrefInt(featName, featNum);
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        seekParams.setMargins(0, dp(4), 0, dp(4));
        linearLayout.setLayoutParams(seekParams);
        linearLayout.setPadding(dp(14), dp(10), dp(14), dp(7));
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setGravity(Gravity.CENTER);
        linearLayout.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));

        final TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'><b>" + ((loadedProg == 0) ? min : loadedProg) + "</b></font>"));
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTextSize(12.0f);

        SeekBar seekBar = new SeekBar(getContext);
        seekBar.setPadding(dp(2), dp(8), dp(2), 0);
        seekBar.setMax(max);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            seekBar.setMin(min); //setMin for Oreo and above
        seekBar.setProgress((loadedProg == 0) ? min : loadedProg);
        seekBar.getThumb().setColorFilter(SeekBarColor, PorterDuff.Mode.SRC_ATOP);
        seekBar.getProgressDrawable().setColorFilter(SeekBarProgressColor, PorterDuff.Mode.SRC_ATOP);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                //if progress is greater than minimum, don't go below. Else, set progress
                seekBar.setProgress(i < min ? min : i);
                Preferences.changeFeatureInt(featName, featNum, i < min ? min : i);
                textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'><b>" + (i < min ? min : i) + "</b></font>"));
            }
        });
        linearLayout.addView(textView);
        linearLayout.addView(seekBar);

        linLayout.addView(linearLayout);
    }

    private void Button(LinearLayout linLayout, final int featNum, final String featName) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setTextSize(12.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setText(Html.fromHtml(featName));
        button.setBackground(gradientBackground(Color.parseColor("#E3361C68"), Color.parseColor("#E5241648"), 14, CARD_STROKE, 1));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                switch (featNum) {

                    case -6:
                        showPanel(mods);
                        break;
                    case -100:
                        stopChecking = true;
                        break;
                }
                Preferences.changeFeatureInt(featName, featNum, 0);
            }
        });

        linLayout.addView(button);
    }

    private void ButtonLink(LinearLayout linLayout, final String featName, final String url) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));
        button.setLayoutParams(layoutParams);
        button.setAllCaps(false);
        button.setTextColor(PRIMARY_SOFT);
        button.setTextSize(12.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setText(Html.fromHtml("✦  " + featName));
        button.setBackground(roundedBackground(Color.parseColor("#B120153B"), 14, PRIMARY_DARK, 1));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.setData(Uri.parse(url));
                getContext.startActivity(intent);
            }
        });
        linLayout.addView(button);
    }

    private void ButtonOnOff(LinearLayout linLayout, final int featNum, String featName, boolean switchedOn) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(50));
        layoutParams.setMargins(0, dp(4), 0, dp(4));
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setTextSize(12.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setAllCaps(false);

        final String finalfeatName = featName.replace("OnOff_", "");
        boolean isOn = Preferences.loadPrefBool(featName, featNum, switchedOn);
        if (isOn) {
            button.setText(Html.fromHtml(finalfeatName + ": ON"));
            button.setBackground(roundedBackground(BtnON, 14, PRIMARY_SOFT, 1));
            isOn = false;
        } else {
            button.setText(Html.fromHtml(finalfeatName + ": OFF"));
            button.setBackground(roundedBackground(BtnOFF, 14, CARD_STROKE, 1));
            isOn = true;
        }
        final boolean finalIsOn = isOn;
        button.setOnClickListener(new View.OnClickListener() {
            boolean isOn = finalIsOn;

            public void onClick(View v) {
                Preferences.changeFeatureBool(finalfeatName, featNum, isOn);
                //Log.d(TAG, finalfeatName + " " + featNum + " " + isActive2);
                if (isOn) {
                    button.setText(Html.fromHtml(finalfeatName + ": ON"));
                    button.setBackground(roundedBackground(BtnON, 14, PRIMARY_SOFT, 1));
                    isOn = false;
                } else {
                    button.setText(Html.fromHtml(finalfeatName + ": OFF"));
                    button.setBackground(roundedBackground(BtnOFF, 14, CARD_STROKE, 1));
                    isOn = true;
                }
            }
        });
        linLayout.addView(button);
    }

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

    private void CheckBox(LinearLayout linLayout, final int featNum, final String featName, boolean switchedOn) {
        final CheckBox checkBox = new CheckBox(getContext);
        checkBox.setText(featName);
        checkBox.setTextColor(TEXT_COLOR_2);
        checkBox.setTextSize(13.0f);
        checkBox.setGravity(Gravity.CENTER_VERTICAL);
        checkBox.setMinHeight(dp(52));
        checkBox.setPadding(dp(12), 0, dp(12), 0);
        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        checkParams.setMargins(0, dp(4), 0, dp(4));
        checkBox.setLayoutParams(checkParams);
        checkBox.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));
        checkBox.setButtonTintList(ColorStateList.valueOf(CheckBoxColor));
        checkBox.setChecked(Preferences.loadPrefBool(featName, featNum, switchedOn));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (checkBox.isChecked()) {
                    Preferences.changeFeatureBool(featName, featNum, isChecked);
                } else {
                    Preferences.changeFeatureBool(featName, featNum, isChecked);
                }
            }
        });
        linLayout.addView(checkBox);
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

    @SuppressLint("SetTextI18n")
    private void Collapse(LinearLayout linLayout, final String text, final boolean expanded) {
        LinearLayout.LayoutParams layoutParamsLL = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParamsLL.setMargins(0, dp(4), 0, dp(4));

        LinearLayout collapse = new LinearLayout(getContext);
        collapse.setLayoutParams(layoutParamsLL);
        collapse.setGravity(Gravity.CENTER_VERTICAL);
        collapse.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout collapseSub = new LinearLayout(getContext);
        collapseSub.setGravity(Gravity.CENTER_VERTICAL);
        collapseSub.setPadding(dp(6), dp(4), dp(6), dp(6));
        collapseSub.setOrientation(LinearLayout.VERTICAL);
        collapseSub.setBackgroundColor(Color.TRANSPARENT);
        collapseSub.setVisibility(View.GONE);
        mCollapse = collapseSub;

        final TextView textView = new TextView(getContext);
        textView.setBackground(roundedBackground(CollapseColor, 14, CARD_STROKE, 1));
        textView.setText(text + "    ⌄");
        textView.setGravity(Gravity.CENTER_VERTICAL);
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTextSize(12.0f);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(dp(14), 0, dp(14), 0);
        textView.setMinHeight(dp(50));

        if (expanded) {
            collapseSub.setVisibility(View.VISIBLE);
            textView.setText(text + "    ⌃");
        }

        textView.setOnClickListener(new View.OnClickListener() {
            boolean isChecked = expanded;

            @Override
            public void onClick(View v) {

                boolean z = !isChecked;
                isChecked = z;
                if (z) {
                    collapseSub.setVisibility(View.VISIBLE);
                    textView.setText(text + "    ⌃");
                    return;
                }
                collapseSub.setVisibility(View.GONE);
                textView.setText(text + "    ⌄");
            }
        });
        collapse.addView(textView);
        collapse.addView(collapseSub);
        linLayout.addView(collapse);
    }

    private void Category(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setBackgroundColor(CategoryBG);
        textView.setText(Html.fromHtml("✦&nbsp;&nbsp;" + text.toUpperCase()));
        textView.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        textView.setTextColor(PRIMARY_SOFT);
        textView.setTextSize(10.0f);
        textView.setTypeface(null, Typeface.BOLD);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) textView.setLetterSpacing(0.12f);
        textView.setPadding(dp(4), dp(8), 0, dp(2));
        textView.setMinHeight(dp(34));
        linLayout.addView(textView);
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

    private TextView createSideNavigationButton(String label, boolean active) {
        TextView button = new TextView(getContext);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, dp(39));
        params.setMargins(0, dp(1), 0, dp(1));
        button.setLayoutParams(params);
        button.setText(label);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(14), 0, dp(8), 0);
        button.setTextSize(10.5f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(active ? Color.WHITE : TEXT_COLOR);
        button.setBackground(active
                ? gradientBackground(PRIMARY, PRIMARY_DARK, 13, PRIMARY_SOFT, 1)
                : roundedBackground(Color.TRANSPARENT, 13, Color.TRANSPARENT, 0));
        return button;
    }

    private void selectSideNavigation(TextView[] buttons, int selected) {
        for (int i = 0; i < buttons.length; i++) {
            boolean active = i == selected;
            buttons[i].setTextColor(active ? Color.WHITE : TEXT_COLOR);
            buttons[i].setBackground(active
                    ? gradientBackground(PRIMARY, PRIMARY_DARK, 13, PRIMARY_SOFT, 1)
                    : roundedBackground(Color.TRANSPARENT, 13, Color.TRANSPARENT, 0));
        }
    }

    private TextView createStatusChip(String label, int accentColor) {
        TextView chip = new TextView(getContext);
        chip.setText(label);
        chip.setTextColor(accentColor);
        chip.setTextSize(9.0f);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(9), 0, dp(9), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(WRAP_CONTENT, dp(30));
        params.setMargins(dp(3), 0, dp(3), 0);
        chip.setLayoutParams(params);
        chip.setBackground(roundedBackground(Color.parseColor("#A1160E2A"), 11, CARD_STROKE, 1));
        return chip;
    }

    private TextView createSectionHeader(String label) {
        TextView header = new TextView(getContext);
        header.setText(label);
        header.setTextColor(Color.WHITE);
        header.setTextSize(10.5f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(13), 0, dp(10), 0);
        header.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, dp(38)));
        header.setBackground(gradientBackground(Color.parseColor("#D47C3AED"), Color.parseColor("#A7351A68"), 14, PRIMARY_DARK, 1));
        return header;
    }

    private void addCompactInfoLine(LinearLayout parent, String icon, String label, String value) {
        LinearLayout row = new LinearLayout(getContext);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(11), 0, dp(11), 0);
        row.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1.0f));

        TextView iconView = new TextView(getContext);
        iconView.setText(icon);
        iconView.setTextColor(PRIMARY);
        iconView.setTextSize(10.0f);
        iconView.setGravity(Gravity.CENTER);
        iconView.setLayoutParams(new LinearLayout.LayoutParams(dp(22), MATCH_PARENT));

        TextView labelView = new TextView(getContext);
        labelView.setText(label);
        labelView.setTextColor(TEXT_MUTED);
        labelView.setTextSize(9.0f);
        labelView.setGravity(Gravity.CENTER_VERTICAL);
        labelView.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f));

        TextView valueView = new TextView(getContext);
        valueView.setText(value);
        valueView.setTextColor(TEXT_COLOR_2);
        valueView.setTextSize(9.0f);
        valueView.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        valueView.setLayoutParams(new LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT));

        row.addView(iconView);
        row.addView(labelView);
        row.addView(valueView);
        parent.addView(row);
    }

    private TextView createNavigationTab(String label, boolean active) {
        TextView tab = new TextView(getContext);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f);
        params.setMargins(dp(2), 0, dp(2), 0);
        tab.setLayoutParams(params);
        tab.setText(label);
        tab.setGravity(Gravity.CENTER);
        tab.setTextSize(10.0f);
        tab.setTypeface(Typeface.DEFAULT_BOLD);
        tab.setTextColor(active ? Color.WHITE : TEXT_MUTED);
        tab.setBackground(active
                ? gradientBackground(PRIMARY, PRIMARY_DARK, 11, PRIMARY_SOFT, 1)
                : roundedBackground(Color.TRANSPARENT, 11, Color.TRANSPARENT, 0));
        return tab;
    }

    private void selectNavigationTab(TextView[] tabs, int selected) {
        for (int i = 0; i < tabs.length; i++) {
            boolean active = i == selected;
            tabs[i].setTextColor(active ? Color.WHITE : TEXT_MUTED);
            tabs[i].setBackground(active
                    ? gradientBackground(PRIMARY, PRIMARY_DARK, 11, PRIMARY_SOFT, 1)
                    : roundedBackground(Color.TRANSPARENT, 11, Color.TRANSPARENT, 0));
        }
    }

    private void showPanel(LinearLayout panel) {
        if (scrollView == null || panel == null) return;
        try {
            scrollView.removeAllViews();
            if (panel.getParent() != null) ((ViewGroup) panel.getParent()).removeView(panel);
            scrollView.addView(panel);
            scrollView.scrollTo(0, 0);
        } catch (IllegalStateException ignored) {
        }
    }

    private void addInfoCard(LinearLayout parent, String icon, String title, String detail) {
        LinearLayout card = new LinearLayout(getContext);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(62));
        cardParams.setMargins(0, dp(4), 0, dp(4));
        card.setLayoutParams(cardParams);
        card.setBackground(roundedBackground(CARD_COLOR, 14, CARD_STROKE, 1));

        TextView iconView = new TextView(getContext);
        iconView.setText(icon);
        iconView.setTextColor(PRIMARY_SOFT);
        iconView.setTextSize(19.0f);
        iconView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        iconView.setLayoutParams(iconParams);
        iconView.setBackground(gradientBackground(Color.parseColor("#B83A1D70"), Color.parseColor("#B820123D"), 12, PRIMARY_DARK, 1));

        LinearLayout copy = new LinearLayout(getContext);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        copy.setPadding(dp(11), 0, 0, 0);
        copy.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.0f));

        TextView titleView = new TextView(getContext);
        titleView.setText(title);
        titleView.setTextColor(TEXT_COLOR_2);
        titleView.setTextSize(12.0f);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);

        TextView detailView = new TextView(getContext);
        detailView.setText(detail);
        detailView.setTextColor(TEXT_MUTED);
        detailView.setTextSize(9.5f);
        detailView.setPadding(0, dp(3), 0, 0);

        copy.addView(titleView);
        copy.addView(detailView);
        card.addView(iconView);
        card.addView(copy);
        parent.addView(card);
    }

    private GradientDrawable roundedBackground(int color, float radiusDp, int strokeColor, int strokeWidthDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);
        drawable.setCornerRadius(dp((int) radiusDp));
        if (strokeWidthDp > 0) drawable.setStroke(dp(strokeWidthDp), strokeColor);
        return drawable;
    }

    private GradientDrawable gradientBackground(int startColor, int endColor, float radiusDp, int strokeColor, int strokeWidthDp) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{startColor, endColor}
        );
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dp((int) radiusDp));
        if (strokeWidthDp > 0) drawable.setStroke(dp(strokeWidthDp), strokeColor);
        return drawable;
    }

    private boolean isViewCollapsed() {
        return rootFrame == null || mCollapsed.getVisibility() == View.VISIBLE;
    }

    //For our image a little converter
    private int convertDipToPixels(int i) {
        return (int) ((((float) i) * getContext.getResources().getDisplayMetrics().density) + 0.5f);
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
        if (rootFrame != null) {
            mWindowManager.removeView(rootFrame);
        }
    }
}