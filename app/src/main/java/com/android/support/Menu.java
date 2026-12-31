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
    LinearLayout mExpanded, mods, mSettings, mAbout, mCollapse;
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

        //********** MoraCore glass panel **********
        mExpanded = new LinearLayout(context);
        mExpanded.setVisibility(View.GONE);
        mExpanded.setOrientation(LinearLayout.VERTICAL);
        mExpanded.setPadding(dp(1), dp(1), dp(1), dp(1));
        int maxPanelWidth = context.getResources().getDisplayMetrics().widthPixels - dp(20);
        mExpanded.setLayoutParams(new LinearLayout.LayoutParams(Math.min(dp(MENU_WIDTH), maxPanelWidth), WRAP_CONTENT));
        mExpanded.setBackground(gradientBackground(MENU_BG_COLOR, MENU_BG_END, MENU_CORNER, PRIMARY_DARK, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mExpanded.setElevation(dp(18));
        }

        //********** Floating MoraCore orb **********
        startimage = new ImageView(context);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(dp(ICON_SIZE), dp(ICON_SIZE)));
        startimage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        startimage.setPadding(dp(6), dp(6), dp(6), dp(6));
        startimage.setImageResource(R.drawable.ic_moracore_orb);
        startimage.setBackground(gradientBackground(Color.parseColor("#F51A0E35"), Color.parseColor("#F5371767"), 28, PRIMARY, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            startimage.setElevation(dp(12));
        }
        ((ViewGroup.MarginLayoutParams) startimage.getLayoutParams()).topMargin = dp(10);
        //Initialize event handlers for buttons, etc.
        startimage.setOnTouchListener(onTouchListener());
        startimage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.GONE);
                mExpanded.setVisibility(View.VISIBLE);
            }
        });

        //********** The icon in Webview to open mod menu **********
        WebView wView = new WebView(context); //Icon size width=\"50\" height=\"50\"
        wView.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension2 = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, ICON_SIZE, context.getResources().getDisplayMetrics()); //Icon size
        wView.getLayoutParams().height = applyDimension2;
        wView.getLayoutParams().width = applyDimension2;
        wView.loadData("<html>" +
                "<head></head>" +
                "<body style=\"margin: 0; padding: 0\">" +
                "<img src=\"" + IconWebViewData() + "\" width=\"" + ICON_SIZE + "\" height=\"" + ICON_SIZE + "\" >" +
                "</body>" +
                "</html>", "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setAlpha(ICON_ALPHA);
        wView.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        wView.setOnTouchListener(onTouchListener());

        //********** Header controls **********
        TextView settings = new TextView(context);
        settings.setText("⚙");
        settings.setTextColor(PRIMARY_SOFT);
        settings.setTypeface(Typeface.DEFAULT_BOLD);
        settings.setTextSize(18.0f);
        settings.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams rlsettings = new RelativeLayout.LayoutParams(dp(38), dp(38));
        rlsettings.addRule(ALIGN_PARENT_RIGHT);
        rlsettings.addRule(RelativeLayout.CENTER_VERTICAL);
        settings.setLayoutParams(rlsettings);
        settings.setBackground(roundedBackground(Color.parseColor("#A12B1A50"), 19, CARD_STROKE, 1));
        settings.setOnClickListener(new View.OnClickListener() {
            boolean settingsOpen;

            @Override
            public void onClick(View v) {
                settingsOpen = !settingsOpen;
                showPanel(settingsOpen ? mSettings : mods);
            }
        });

        //********** Settings **********
        mSettings = new LinearLayout(context);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        mSettings.setPadding(dp(8), dp(4), dp(8), dp(8));
        featureList(SettingsList(), mSettings);

        //********** About panel **********
        mAbout = new LinearLayout(context);
        mAbout.setOrientation(LinearLayout.VERTICAL);
        mAbout.setPadding(dp(8), dp(4), dp(8), dp(8));
        Category(mAbout, "MoraCore system");
        addInfoCard(mAbout, "✦", "MoraCore UI", "Vertical edition • v1.1.0");
        addInfoCard(mAbout, "✓", "Interface status", "Ready • UI template mode");
        addInfoCard(mAbout, "◇", "Original base", "LGL Android Mod Menu • GPL-3.0");
        TextView(mAbout, "A compact vertical interface designed for touch screens. Native patches and the automatic hook thread remain disabled.");

        //********** MoraCore brand header **********
        RelativeLayout titleText = new RelativeLayout(context);
        titleText.setPadding(dp(14), dp(12), dp(14), dp(8));
        titleText.setGravity(Gravity.CENTER_VERTICAL);

        TextView brandMark = new TextView(context);
        brandMark.setId(View.generateViewId());
        brandMark.setText("✦");
        brandMark.setTextColor(Color.WHITE);
        brandMark.setTextSize(20.0f);
        brandMark.setGravity(Gravity.CENTER);
        brandMark.setTypeface(Typeface.DEFAULT_BOLD);
        RelativeLayout.LayoutParams brandParams = new RelativeLayout.LayoutParams(dp(38), dp(38));
        brandParams.addRule(ALIGN_PARENT_LEFT);
        brandParams.addRule(RelativeLayout.CENTER_VERTICAL);
        brandMark.setLayoutParams(brandParams);
        brandMark.setBackground(gradientBackground(PRIMARY, PRIMARY_DARK, 12, PRIMARY_SOFT, 1));

        TextView title = new TextView(context);
        title.setTextColor(TEXT_COLOR_2);
        title.setTextSize(18.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) title.setLetterSpacing(0.08f);
        RelativeLayout.LayoutParams rl = new RelativeLayout.LayoutParams(WRAP_CONTENT, dp(38));
        rl.addRule(RelativeLayout.RIGHT_OF, brandMark.getId());
        rl.addRule(RelativeLayout.CENTER_VERTICAL);
        rl.setMargins(dp(10), 0, dp(44), 0);
        title.setLayoutParams(rl);

        //********** Status subtitle **********
        TextView subTitle = new TextView(context);
        subTitle.setEllipsize(TextUtils.TruncateAt.END);
        subTitle.setSingleLine(true);
        subTitle.setTextColor(TEXT_COLOR);
        subTitle.setTextSize(10.0f);
        subTitle.setGravity(Gravity.CENTER_VERTICAL);
        subTitle.setPadding(dp(12), 0, dp(12), 0);
        LinearLayout.LayoutParams subTitleParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(30));
        subTitleParams.setMargins(dp(14), 0, dp(14), dp(10));
        subTitle.setLayoutParams(subTitleParams);
        subTitle.setBackground(roundedBackground(Color.parseColor("#8F20133C"), 10, CARD_STROKE, 1));

        //********** Vertical hero banner **********
        RelativeLayout heroBanner = new RelativeLayout(context);
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(122));
        heroParams.setMargins(dp(14), 0, dp(14), dp(10));
        heroBanner.setLayoutParams(heroParams);
        heroBanner.setPadding(dp(16), dp(14), dp(10), dp(12));
        heroBanner.setBackground(gradientBackground(Color.parseColor("#F02D1558"), Color.parseColor("#F0160D2E"), 18, PRIMARY, 1));

        ImageView heroArt = new ImageView(context);
        heroArt.setId(View.generateViewId());
        heroArt.setImageResource(R.drawable.ic_moracore_hero);
        heroArt.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        RelativeLayout.LayoutParams heroArtParams = new RelativeLayout.LayoutParams(dp(118), dp(118));
        heroArtParams.addRule(ALIGN_PARENT_RIGHT);
        heroArtParams.addRule(RelativeLayout.CENTER_VERTICAL);
        heroArt.setLayoutParams(heroArtParams);

        TextView heroKicker = new TextView(context);
        heroKicker.setId(View.generateViewId());
        heroKicker.setText("✦  VIOLET SYSTEM");
        heroKicker.setTextColor(PRIMARY_SOFT);
        heroKicker.setTextSize(9.0f);
        heroKicker.setTypeface(Typeface.DEFAULT_BOLD);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) heroKicker.setLetterSpacing(0.12f);
        RelativeLayout.LayoutParams kickerParams = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        kickerParams.addRule(ALIGN_PARENT_LEFT);
        kickerParams.setMargins(0, dp(2), 0, 0);
        heroKicker.setLayoutParams(kickerParams);

        TextView heroTitle = new TextView(context);
        heroTitle.setId(View.generateViewId());
        heroTitle.setText("Your control.\nYour style.");
        heroTitle.setTextColor(Color.WHITE);
        heroTitle.setTextSize(20.0f);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        heroTitle.setLineSpacing(0, 0.92f);
        RelativeLayout.LayoutParams heroTitleParams = new RelativeLayout.LayoutParams(dp(190), WRAP_CONTENT);
        heroTitleParams.addRule(RelativeLayout.BELOW, heroKicker.getId());
        heroTitleParams.setMargins(0, dp(5), 0, 0);
        heroTitle.setLayoutParams(heroTitleParams);

        TextView heroStatus = new TextView(context);
        heroStatus.setText("●  READY   •   v1.1");
        heroStatus.setTextColor(Color.parseColor("#DCC8FF"));
        heroStatus.setTextSize(9.0f);
        heroStatus.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams heroStatusParams = new RelativeLayout.LayoutParams(dp(118), dp(25));
        heroStatusParams.addRule(ALIGN_PARENT_LEFT);
        heroStatusParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        heroStatus.setLayoutParams(heroStatusParams);
        heroStatus.setBackground(roundedBackground(Color.parseColor("#99211640"), 9, CARD_STROKE, 1));

        heroBanner.addView(heroKicker);
        heroBanner.addView(heroTitle);
        heroBanner.addView(heroStatus);
        heroBanner.addView(heroArt);

        //********** Touch-first tab navigation **********
        LinearLayout navigation = new LinearLayout(context);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams navigationParams = new LinearLayout.LayoutParams(MATCH_PARENT, dp(48));
        navigationParams.setMargins(dp(14), 0, dp(14), dp(8));
        navigation.setLayoutParams(navigationParams);
        navigation.setBackground(roundedBackground(Color.parseColor("#99160E29"), 15, CARD_STROKE, 1));

        final TextView homeTab = createNavigationTab("⌂  Home", true);
        final TextView styleTab = createNavigationTab("✦  Style", false);
        final TextView aboutTab = createNavigationTab("ⓘ  About", false);
        final TextView[] tabs = new TextView[]{homeTab, styleTab, aboutTab};
        homeTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPanel(mods);
                selectNavigationTab(tabs, 0);
            }
        });
        styleTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPanel(mSettings);
                selectNavigationTab(tabs, 1);
            }
        });
        aboutTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPanel(mAbout);
                selectNavigationTab(tabs, 2);
            }
        });
        navigation.addView(homeTab);
        navigation.addView(styleTab);
        navigation.addView(aboutTab);

        //********** Feature list **********
        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);
        scrlLL = new LinearLayout.LayoutParams(MATCH_PARENT, dp(MENU_HEIGHT));
        scrlLL.setMargins(dp(6), 0, dp(6), 0);
        scrlLLExpanded = new LinearLayout.LayoutParams(mExpanded.getLayoutParams());
        scrlLLExpanded.weight = 1.0f;
        scrollView.setLayoutParams(Preferences.isExpanded ? scrlLLExpanded : scrlLL);
        scrollView.setBackgroundColor(MENU_FEATURE_BG_COLOR);
        mods = new LinearLayout(context);
        mods.setOrientation(LinearLayout.VERTICAL);
        mods.setPadding(dp(8), dp(2), dp(8), dp(10));

        //********** Footer actions **********
        RelativeLayout relativeLayout = new RelativeLayout(context);
        relativeLayout.setPadding(dp(14), dp(9), dp(14), dp(12));
        relativeLayout.setGravity(Gravity.CENTER_VERTICAL);

        RelativeLayout.LayoutParams lParamsHideBtn = new RelativeLayout.LayoutParams(dp(136), dp(38));
        lParamsHideBtn.addRule(ALIGN_PARENT_LEFT);

        Button hideBtn = new Button(context);
        hideBtn.setLayoutParams(lParamsHideBtn);
        hideBtn.setAllCaps(false);
        hideBtn.setText("Hide  •  hold to exit");
        hideBtn.setTextSize(11.0f);
        hideBtn.setTextColor(TEXT_MUTED);
        hideBtn.setPadding(0, 0, 0, 0);
        hideBtn.setBackground(roundedBackground(Color.parseColor("#80201635"), 12, CARD_STROKE, 1));
        hideBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(0);
                mExpanded.setVisibility(View.GONE);
                Toast.makeText(view.getContext(), "Icon hidden. Remember the hidden icon position", Toast.LENGTH_LONG).show();
            }
        });
        hideBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View view) {
                Toast.makeText(view.getContext(), "Menu killed", Toast.LENGTH_LONG).show();
                rootFrame.removeView(mRootContainer);
                mWindowManager.removeView(rootFrame);
                return false;
            }
        });

        RelativeLayout.LayoutParams lParamsCloseBtn = new RelativeLayout.LayoutParams(dp(120), dp(38));
        lParamsCloseBtn.addRule(ALIGN_PARENT_RIGHT);

        Button closeBtn = new Button(context);
        closeBtn.setLayoutParams(lParamsCloseBtn);
        closeBtn.setAllCaps(false);
        closeBtn.setText("Minimize");
        closeBtn.setTextSize(11.0f);
        closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setPadding(0, 0, 0, 0);
        closeBtn.setBackground(gradientBackground(PRIMARY, PRIMARY_DARK, 12, PRIMARY_SOFT, 1));
        closeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(ICON_ALPHA);
                mExpanded.setVisibility(View.GONE);
            }
        });

        //********** Adding view components **********
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        if (IconWebViewData() != null) {
            mCollapsed.addView(wView);
        } else {
            mCollapsed.addView(startimage);
        }
        titleText.addView(brandMark);
        titleText.addView(title);
        titleText.addView(settings);
        mExpanded.addView(titleText);
        mExpanded.addView(subTitle);
        mExpanded.addView(heroBanner);
        mExpanded.addView(navigation);
        scrollView.addView(mods);
        mExpanded.addView(scrollView);
        relativeLayout.addView(hideBtn);
        relativeLayout.addView(closeBtn);
        mExpanded.addView(relativeLayout);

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
        switchR.setTextSize(12.0f);
        switchR.setGravity(Gravity.CENTER_VERTICAL);
        switchR.setMinHeight(dp(62));
        switchR.setPadding(dp(14), dp(7), dp(12), dp(7));
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        switchParams.setMargins(0, dp(4), 0, dp(4));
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