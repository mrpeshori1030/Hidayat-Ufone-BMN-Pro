package com.peshawar.ufonebmn;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {

    private static final String CONFIG_URL = "https://raw.githubusercontent.com/mrpeshori1030/Hidayat-Ufone-BMN-Pro/main/config.json";

    private WebView webView;
    private EditText etCustomDigits, etSevenDigits, etUserName, etUserPhone;
    private Button btnHunt, btnToggleWeb, btnDateFilter, btnWhatsAppAdmin, btnRenewTop, btnSearch7;
    private TextView tvStats, tvStatusBadge, tvLiveSeries, tvNoticeBanner, tvLockTitle, tvLockReason, tvDeviceBadge;
    private LinearLayout listContainer, presetContainer, lockOverlay, registerOverlay;

    private String activeMode = "CODE9";
    private String selectedDateFilter = "ALL";
    private String targetOffer = "Classic Offer";
    private String adminWhatsApp = "923359005000";
    private String deviceId = "HDY-0000";
    private String userName = "", userPhone = "";

    private int trialDays = 7;
    private int paidDaysGranted = 0;
    private int delayMin = 3800, delayMax = 5500;
    private boolean isHunting = false, isWebVisible = false, isAppLocked = false;
    private int totalScanned = 0;

    private long seqStart = 90, seqCurrent = 90, seqEnd = 99, seqStep = 1, stepCounter = 0;
    private int seqLen = 2;

    private final ArrayList savedNumbers = new ArrayList();
    private final ArrayList savedDates = new ArrayList();
    private final ArrayList savedTags = new ArrayList();
    private final HashSet seenNumbers = new HashSet();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private final Runnable huntRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isHunting || isAppLocked) return;
            String query = getNextQuery();
            stepCounter++;
            tvLiveSeries.setText("AUTO SCAN: \"" + (query.isEmpty() ? "ALL" : query) + "\"  •  Loop #" + stepCounter);
            runUfoneScraperJS(query);
            int span = Math.max(500, delayMax - delayMin);
            handler.postDelayed(this, delayMin + random.nextInt(span));
        }
    };

    private final Runnable remoteSyncRunnable = new Runnable() {
        @Override
        public void run() {
            fetchRemoteConfig();
            handler.postDelayed(this, 10000);
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        try {
            initUserAndDevice();

            FrameLayout frameRoot = new FrameLayout(this);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(Color.parseColor("#060D1A"));
            root.setPadding(dp(10), dp(8), dp(10), dp(8));

            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.VERTICAL);
            header.setBackground(box("#12233E", "#FF6B00", 12));
            header.setPadding(dp(10), dp(7), dp(10), dp(7));

            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView simBadge = new TextView(this);
            simBadge.setText(" SIM ");
            simBadge.setTextColor(Color.parseColor("#060D1A"));
            simBadge.setTextSize(10);
            simBadge.setTypeface(null, Typeface.BOLD);
            simBadge.setBackground(box("#F5D06F", "#FF6B00", 6));
            simBadge.setPadding(dp(5), dp(2), dp(5), dp(2));

            TextView tvTitle = new TextView(this);
            tvTitle.setText("  HIDAYAT UFONE BMN PRO");
            tvTitle.setTextColor(Color.parseColor("#FF7A1A"));
            tvTitle.setTextSize(15);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            tvStatusBadge = new TextView(this);
            tvStatusBadge.setText("● TRIAL");
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"));
            tvStatusBadge.setTextSize(10);
            tvStatusBadge.setTypeface(null, Typeface.BOLD);

            titleRow.addView(simBadge);
            titleRow.addView(tvTitle);
            titleRow.addView(tvStatusBadge);
            header.addView(titleRow);

            LinearLayout idRow = rowLayout(dp(4), 0);
            idRow.setGravity(Gravity.CENTER_VERTICAL);
            tvDeviceBadge = new TextView(this);
            tvDeviceBadge.setText("ID: " + deviceId + "  |  " + getRemainingLabel());
            tvDeviceBadge.setTextColor(Color.parseColor("#38BDF8"));
            tvDeviceBadge.setTextSize(10);
            tvDeviceBadge.setTypeface(null, Typeface.BOLD);
            tvDeviceBadge.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            btnRenewTop = makeBtn("💬 WHATSAPP ADMIN", "#15803D", "#4ADE80", 9);
            btnRenewTop.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(26)));
            btnRenewTop.setPadding(dp(8), 0, dp(8), 0);
            btnRenewTop.setOnClickListener(v -> openWhatsAppAdmin("Assalam-o-Alaikum Hidayat Bhai! Mujhe Ufone BMN Pro ka 30-din ka package chahiye."));

            idRow.addView(tvDeviceBadge);
            idRow.addView(btnRenewTop);
            header.addView(idRow);

            tvNoticeBanner = new TextView(this);
            tvNoticeBanner.setText("Classic Offer Locked • Safe Speed • 0330-0337 Exact Match");
            tvNoticeBanner.setTextColor(Color.parseColor("#F5D06F"));
            tvNoticeBanner.setTextSize(10);
            tvNoticeBanner.setTypeface(null, Typeface.BOLD);
            tvNoticeBanner.setPadding(0, dp(3), 0, 0);
            header.addView(tvNoticeBanner);

            tvStats = new TextView(this);
            tvStats.setText("Scanned: 0  |  Saved: 0");
            tvStats.setTextColor(Color.WHITE);
            tvStats.setTextSize(11);
            tvStats.setTypeface(null, Typeface.BOLD);
            header.addView(tvStats);

            tvLiveSeries = new TextView(this);
            tvLiveSeries.setText("Tap any Series button below or Search 7 Digits");
            tvLiveSeries.setTextColor(Color.parseColor("#38BDF8"));
            tvLiveSeries.setTextSize(10);
            header.addView(tvLiveSeries);
            root.addView(header);

            presetContainer = new LinearLayout(this);
            presetContainer.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(-1, -2); pcLp.setMargins(0, dp(5), 0, dp(3));
            presetContainer.setLayoutParams(pcLp);
            root.addView(presetContainer);
            loadDefaultPresets();

            // Manual 7-Digit Single Search Box (0330-0337 + Exact Last 7 Digits)
            LinearLayout sevenCard = rowLayout(dp(2), dp(4));
            sevenCard.setBackground(
