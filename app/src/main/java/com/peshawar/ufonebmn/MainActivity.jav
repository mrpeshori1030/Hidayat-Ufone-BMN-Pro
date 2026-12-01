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
    private LinearLayout webHolder;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            requestWindowFeature(Window.FEATURE_NO_TITLE);
        } catch (Throwable ignored) {}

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
            sevenCard.setBackground(box("#172554", "#3B82F6", 9));
            sevenCard.setPadding(dp(6), dp(5), dp(6), dp(5));

            etSevenDigits = new EditText(this);
            etSevenDigits.setHint("7-Digit Manual Number (e.g. 5551234)");
            etSevenDigits.setInputType(InputType.TYPE_CLASS_NUMBER);
            etSevenDigits.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
            etSevenDigits.setHintTextColor(Color.parseColor("#93C5FD"));
            etSevenDigits.setTextColor(Color.WHITE);
            etSevenDigits.setTextSize(12);
            etSevenDigits.setBackground(box("#0F172A", "#60A5FA", 7));
            etSevenDigits.setPadding(dp(8), dp(6), dp(8), dp(6));
            etSevenDigits.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1.4f));

            btnSearch7 = makeBtn("🔍 7-DIGIT FINDER", "#2563EB", "#93C5FD", 10);
            LinearLayout.LayoutParams s7Lp = new LinearLayout.LayoutParams(0, dp(36), 0.9f); s7Lp.setMargins(dp(5), 0, 0, 0);
            btnSearch7.setLayoutParams(s7Lp);
            btnSearch7.setOnClickListener(v -> {
                if (isAppLocked) return;
                String d7 = etSevenDigits.getText().toString().trim();
                if (d7.length() != 7) {
                    Toast.makeText(this, "Meharbani karke pooray 7 digits likhein!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (isHunting) toggleHunt();
                activeMode = "EXACT7";
                btnSearch7.setText("⏳ CHECKING...");
                tvLiveSeries.setText("Checking 0330-0337 + " + d7 + " (Intezar karein...)");
                runUfoneScraperJS(d7);
            });
            sevenCard.addView(etSevenDigits);
            sevenCard.addView(btnSearch7);
            root.addView(sevenCard);

            LinearLayout ctrlCard = new LinearLayout(this);
            ctrlCard.setOrientation(LinearLayout.VERTICAL);
            ctrlCard.setBackground(box("#0F1D33", "#334155", 9));
            ctrlCard.setPadding(dp(7), dp(6), dp(7), dp(6));

            etCustomDigits = new EditText(this);
            etCustomDigits.setHint("Ya Custom Series likhein (11 digits mein kahin bhi pakrega)");
            etCustomDigits.setInputType(InputType.TYPE_CLASS_NUMBER);
            etCustomDigits.setHintTextColor(Color.parseColor("#94A3B8"));
            etCustomDigits.setTextColor(Color.WHITE);
            etCustomDigits.setTextSize(11);
            etCustomDigits.setBackground(box("#162844", "#475569", 7));
            etCustomDigits.setPadding(dp(8), dp(5), dp(8), dp(5));
            ctrlCard.addView(etCustomDigits);

            LinearLayout actRow = rowLayout(dp(5), 0);
            btnHunt = makeBtn("▶ START AUTO HUNT", "#16A34A", "#4ADE80", 12);
            btnHunt.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1.5f));
            btnHunt.setOnClickListener(v -> {
                if (!isHunting) {
                    String txt = etCustomDigits.getText().toString().trim();
                    if (!txt.isEmpty()) activateCustom(txt);
                }
                toggleHunt();
            });

            btnToggleWeb = makeBtn("LIVE SITE", "#1E3A5F", "#38BDF8", 10);
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(36), 0.7f); wLp.setMargins(dp(5), 0, 0, 0);
            btnToggleWeb.setLayoutParams(wLp);
            btnToggleWeb.setOnClickListener(v -> {
                isWebVisible = !isWebVisible;
                webHolder.setVisibility(isWebVisible ? View.VISIBLE : View.GONE);
                btnToggleWeb.setText(isWebVisible ? "HIDE" : "LIVE SITE");
            });
            actRow.addView(btnHunt);
            actRow.addView(btnToggleWeb);
            ctrlCard.addView(actRow);
            root.addView(ctrlCard);

            webHolder = new LinearLayout(this);
            webHolder.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(-1, dp(160)); webLp.setMargins(0, dp(5), 0, 0);
            webHolder.setLayoutParams(webLp);
            webHolder.setVisibility(View.GONE);
            root.addView(webHolder);

            LinearLayout dateRow = rowLayout(dp(5), dp(4));
            btnDateFilter = makeBtn("📅 DATE HISTORY: ALL DATES (TAP TO FILTER)", "#1E293B", "#38BDF8", 10);
            btnDateFilter.setOnClickListener(v -> cycleDateFilter());
            dateRow.addView(btnDateFilter);
            root.addView(dateRow);

            ScrollView scroll = new ScrollView(this);
            LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, 0, 1f); scLp.setMargins(0, 0, 0, dp(5));
            scroll.setLayoutParams(scLp);
            listContainer = new LinearLayout(this);
            listContainer.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(listContainer);
            root.addView(scroll);

            LinearLayout botRow = rowLayout(0, 0);
            Button btnCopyAll = makeBtn("COPY ALL FOR WHATSAPP", "#FF7A1A", "#FDBA74", 11);
            btnCopyAll.setTextColor(Color.BLACK);
            btnCopyAll.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1.6f));
            btnCopyAll.setOnClickListener(v -> copyAll());

            Button btnClear = makeBtn("CLEAR", "#7F1D1D", "#EF4444", 11);
            LinearLayout.LayoutParams clLp = new LinearLayout.LayoutParams(0, dp(38), 0.5f); clLp.setMargins(dp(5), 0, 0, 0);
            btnClear.setLayoutParams(clLp);
            btnClear.setOnClickListener(v -> {
                savedNumbers.clear(); savedDates.clear(); savedTags.clear(); seenNumbers.clear(); totalScanned = 0;
                savePermanentBackup(); refreshUI();
            });
            botRow.addView(btnCopyAll);
            botRow.addView(btnClear);
            root.addView(botRow);

            frameRoot.addView(root);

            registerOverlay = new LinearLayout(this);
            registerOverlay.setOrientation(LinearLayout.VERTICAL);
            registerOverlay.setGravity(Gravity.CENTER);
            registerOverlay.setBackgroundColor(Color.parseColor("#FA060D1A"));
            registerOverlay.setPadding(dp(22), dp(22), dp(22), dp(22));
            registerOverlay.setClickable(true);

            TextView regTitle = new TextView(this);
            regTitle.setText("SIM • HIDAYAT UFONE BMN PRO");
            regTitle.setTextColor(Color.parseColor("#FF7A1A"));
            regTitle.setTextSize(19);
            regTitle.setTypeface(null, Typeface.BOLD);
            regTitle.setGravity(Gravity.CENTER);

            TextView regSub = new TextView(this);
            regSub.setText("7 Din Ka Free Trial Shuru Karne Ke Liye Apna Naam aur WhatsApp Number Likhein\n(Aapki Device ID: " + deviceId + ")");
            regSub.setTextColor(Color.parseColor("#F5D06F"));
            regSub.setTextSize(12);
            regSub.setGravity(Gravity.CENTER);
            regSub.setPadding(0, dp(10), 0, dp(16));

            etUserName = new EditText(this);
            etUserName.setHint("Apna Poora Naam Likhein");
            etUserName.setHintTextColor(Color.parseColor("#94A3B8"));
            etUserName.setTextColor(Color.WHITE);
            etUserName.setBackground(box("#12233E", "#FF6B00", 8));
            etUserName.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rnLp = new LinearLayout.LayoutParams(-1, -2); rnLp.setMargins(0, 0, 0, dp(10));
            etUserName.setLayoutParams(rnLp);

            etUserPhone = new EditText(this);
            etUserPhone.setHint("Apna WhatsApp Number Likhein (03...)");
            etUserPhone.setInputType(InputType.TYPE_CLASS_PHONE);
            etUserPhone.setHintTextColor(Color.parseColor("#94A3B8"));
            etUserPhone.setTextColor(Color.WHITE);
            etUserPhone.setBackground(box("#12233E", "#FF6B00", 8));
            etUserPhone.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(-1, -2); rpLp.setMargins(0, 0, 0, dp(16));
            etUserPhone.setLayoutParams(rpLp);

            Button btnStartTrial = makeBtn("▶ START 7-DAY FREE TRIAL", "#16A34A", "#4ADE80", 13);
            btnStartTrial.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(44)));
            btnStartTrial.setOnClickListener(v -> {
                String n = etUserName.getText().toString().trim();
                String p = etUserPhone.getText().toString().trim();
                if (n.isEmpty() || p.length() < 10) {
                    Toast.makeText(this, "Apna sahi Naam aur WhatsApp number likhein!", Toast.LENGTH_SHORT).show();
                    return;
                }
                userName = n;
                userPhone = p;
                saveIdentityBackup();
                registerOverlay.setVisibility(View.GONE);
                evaluateAccessLock();
                openWhatsAppAdmin("Assalam-o-Alaikum Hidayat Bhai! Maine Ufone BMN Pro install ki hai (7-Day Free Trial).");
            });

            registerOverlay.addView(regTitle);
            registerOverlay.addView(regSub);
            registerOverlay.addView(etUserName);
            registerOverlay.addView(etUserPhone);
            registerOverlay.addView(btnStartTrial);
            registerOverlay.setVisibility(userName.isEmpty() ? View.VISIBLE : View.GONE);
            frameRoot.addView(registerOverlay);

            lockOverlay = new LinearLayout(this);
            lockOverlay.setOrientation(LinearLayout.VERTICAL);
            lockOverlay.setGravity(Gravity.CENTER);
            lockOverlay.setBackgroundColor(Color.parseColor("#FA050A14"));
            lockOverlay.setPadding(dp(24), dp(24), dp(24), dp(24));
            lockOverlay.setClickable(true);
            lockOverlay.setVisibility(View.GONE);

            tvLockTitle = new TextView(this);
            tvLockTitle.setText("⛔ AAPKA 7-DAY FREE TRIAL KHATAM HO GAYA HAI");
            tvLockTitle.setTextColor(Color.parseColor("#EF4444"));
            tvLockTitle.setTextSize(18);
            tvLockTitle.setTypeface(null, Typeface.BOLD);
            tvLockTitle.setGravity(Gravity.CENTER);

            tvLockReason = new TextView(this);
            tvLockReason.setText("Mahana (30 Din) Activation ke liye neeche WhatsApp button dabayein aur apni ID bhejein:\n\nDevice ID: " + deviceId);
            tvLockReason.setTextColor(Color.WHITE);
            tvLockReason.setTextSize(13);
            tvLockReason.setGravity(Gravity.CENTER);
            tvLockReason.setPadding(0, dp(14), 0, dp(20));

            btnWhatsAppAdmin = makeBtn("💬 WHATSAPP HIDAYAT ADMIN (+923359005000)", "#16A34A", "#4ADE80", 12);
            btnWhatsAppAdmin.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
            btnWhatsAppAdmin.setOnClickListener(v -> openWhatsAppAdmin("Assalam-o-Alaikum Hidayat Bhai! Mera Free Trial khatam ho gaya hai, meharbani karke meri ID ko 30 din ke liye chalu kar dein."));

            Button btnCopyId = makeBtn("📋 COPY MY ID (" + deviceId + ")", "#1E3A5F", "#38BDF8", 11);
            LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams(-1, dp(40)); ciLp.setMargins(0, dp(10), 0, 0);
            btnCopyId.setLayoutParams(ciLp);
            btnCopyId.setOnClickListener(v -> copyText(deviceId, "Device ID Copied: " + deviceId));

            lockOverlay.addView(tvLockTitle);
            lockOverlay.addView(tvLockReason);
            lockOverlay.addView(btnWhatsAppAdmin);
            lockOverlay.addView(btnCopyId);
            frameRoot.addView(lockOverlay);

            setContentView(frameRoot);
            loadPermanentBackup();
            refreshUI();
            evaluateAccessLock();

            // Initialize WebView safely after UI renders so no Android model ever blinks/crashes on startup
            handler.postDelayed(this::initSafeWebView, 500);
            handler.postDelayed(remoteSyncRunnable, 1500);
        } catch (Throwable t) {
            TextView errView = new TextView(this);
            errView.setText("Startup Error:\n" + t.toString());
            errView.setTextColor(Color.WHITE);
            errView.setBackgroundColor(Color.parseColor("#7F1D1D"));
            errView.setPadding(40, 80, 40, 40);
            setContentView(errView);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void initSafeWebView() {
        try {
            webView = new WebView(getApplicationContext());
            WebSettings ws = webView.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setUserAgentString("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36");
            webView.addJavascriptInterface(new Bridge(), "HidayatHunter");
            webView.setWebChromeClient(new WebChromeClient());
            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView v, String u) {
                    try {
                        webView.evaluateJavascript("document.querySelectorAll('div,button,span,a,label').forEach(e=>{var t=(e.innerText||'').trim();if(t.indexOf('" + targetOffer + "')===0||t==='Anywhere')e.click();});", null);
                    } catch (Throwable ignored) {}
                }
            });
            webView.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            webHolder.addView(webView);
            webView.loadUrl("https://www.ufone.com/BMN/");
        } catch (Throwable e) {
            tvLiveSeries.setText("WebView Engine Notice: " + e.getMessage());
        }
    }

    @SuppressLint("HardwareIds")
    private void initUserAndDevice() {
        String androidId = "";
        try {
            androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Throwable ignored) {}
        if (androidId == null || androidId.isEmpty()) androidId = "PESHAWAR99";
        int hash = Math.abs(androidId.hashCode()) % 9000 + 1000;
        deviceId = "HDY-" + hash;

        SharedPreferences sp = getSharedPreferences("HidayatBMNPro", MODE_PRIVATE);
        userName = sp.getString("user_name", "");
        userPhone = sp.getString("user_phone", "");
        long firstInstall = sp.getLong("first_install_ms", 0L);

        try {
            File extDir = getExternalFilesDir(null);
            if (extDir != null) {
                File f = new File(extDir, "Hidayat_BMN_Identity.json");
                if (f.exists()) {
                    FileInputStream fis = new FileInputStream(f);
                    byte[] b = new byte[(int) f.length()];
                    fis.read(b);
                    fis.close();
                    JSONObject o = new JSONObject(new String(b, "UTF-8"));
                    if (userName.isEmpty()) userName = o.optString("name", "");
                    if (userPhone.isEmpty()) userPhone = o.optString("phone", "");
                    long savedTime = o.optLong("install_ms", 0L);
                    if (savedTime > 0 && (firstInstall == 0L || savedTime < firstInstall)) firstInstall = savedTime;
                }
            }
        } catch (Throwable ignored) {}

        if (firstInstall == 0L) firstInstall = System.currentTimeMillis();
        sp.edit().putLong("first_install_ms", firstInstall).apply();
        saveIdentityBackup();
    }

    private void saveIdentityBackup() {
        try {
            SharedPreferences sp = getSharedPreferences("HidayatBMNPro", MODE_PRIVATE);
            long firstInstall = sp.getLong("first_install_ms", System.currentTimeMillis());
            sp.edit().putString("user_name", userName).putString("user_phone", userPhone).apply();

            JSONObject o = new JSONObject();
            o.put("id", deviceId);
            o.put("name", userName);
            o.put("phone", userPhone);
            o.put("install_ms", firstInstall);
            File extDir = getExternalFilesDir(null);
            if (extDir != null) {
                FileOutputStream fos = new FileOutputStream(new File(extDir, "Hidayat_BMN_Identity.json"));
                fos.write(o.toString().getBytes("UTF-8"));
                fos.close();
            }
        } catch (Throwable ignored) {}
    }

    private String getRemainingLabel() {
        if (paidDaysGranted > 0) return "VIP ACTIVE (" + paidDaysGranted + " Days)";
        long firstInstall = getSharedPreferences("HidayatBMNPro", MODE_PRIVATE).getLong("first_install_ms", System.currentTimeMillis());
        long elapsedDays = (System.currentTimeMillis() - firstInstall) / (1000L * 60 * 60 * 24);
        long left = Math.max(0, trialDays - elapsedDays);
        return left > 0 ? ("FREE TRIAL: " + left + " Days Left") : "TRIAL EXPIRED";
    }

    private void evaluateAccessLock() {
        tvDeviceBadge.setText("ID: " + deviceId + "  |  " + getRemainingLabel());
        if (paidDaysGranted > 0) {
            isAppLocked = false;
            lockOverlay.setVisibility(View.GONE);
            tvStatusBadge.setText(isHunting ? "● HUNTING" : "● VIP ACTIVE");
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"));
            return;
        }
        long firstInstall = getSharedPreferences("HidayatBMNPro", MODE_PRIVATE).getLong("first_install_ms", System.currentTimeMillis());
        long elapsedDays = (System.currentTimeMillis() - firstInstall) / (1000L * 60 * 60 * 24);
        if (elapsedDays >= trialDays) {
            isAppLocked = true;
            if (isHunting) toggleHunt();
            tvLockTitle.setText("⛔ AAPKA " + trialDays + "-DAY FREE TRIAL KHATAM HO GAYA HAI");
            tvLockReason.setText("Naam: " + userName + "\nDevice ID: " + deviceId + "\n\nMahana (30 Din) package chalu karwane ke liye neeche WhatsApp button dabayein:");
            btnWhatsAppAdmin.setText("💬 WHATSAPP HIDAYAT ADMIN (+" + adminWhatsApp + ")");
            lockOverlay.setVisibility(View.VISIBLE);
            tvStatusBadge.setText("● EXPIRED");
            tvStatusBadge.setTextColor(Color.parseColor("#EF4444"));
        } else {
            isAppLocked = false;
            lockOverlay.setVisibility(View.GONE);
            tvStatusBadge.setText(isHunting ? "● HUNTING" : "● TRIAL");
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"));
        }
    }

    private void openWhatsAppAdmin(String customMsg) {
        try {
            String fullMsg = customMsg + "\n\n*Naam:* " + (userName.isEmpty() ? "New User" : userName)
                    + "\n*Mobile:* " + (userPhone.isEmpty() ? "N/A" : userPhone)
                    + "\n*Device ID:* " + deviceId;
            String url = "https://api.whatsapp.com/send?phone=" + adminWhatsApp + "&text=" + URLEncoder.encode(fullMsg, "UTF-8");
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable e) {
            copyText(deviceId, "WhatsApp nahi khula — ID copy ho gayi hai: " + deviceId);
        }
    }

    private void loadDefaultPresets() {
        try {
            String defJson = "["
                    + "{\"label\":\"0330-0337 + 9\",\"mode\":\"CODE9\",\"start\":90,\"end\":99,\"step\":1,\"len\":2},"
                    + "{\"label\":\"010101 -> 989898\",\"mode\":\"SEQ\",\"start\":10101,\"end\":989898,\"step\":10101,\"len\":6},"
                    + "{\"label\":\"0001212 -> 9998989\",\"mode\":\"SEQ\",\"start\":1212,\"end\":9998989,\"step\":101,\"len\":7},"
                    + "{\"label\":\"0101001 -> 9898998\",\"mode\":\"SEQ\",\"start\":101001,\"end\":9898998,\"step\":100,\"len\":7},"
                    + "{\"label\":\"0100101 -> 9899898\",\"mode\":\"SEQ\",\"start\":100101,\"end\":9899898,\"step\":10000,\"len\":7},"
                    + "{\"label\":\"0101222 -> 9898999\",\"mode\":\"SEQ\",\"start\":101222,\"end\":9898999,\"step\":111,\"len\":7}"
                    + "]";
            renderPresetButtons(new JSONArray(defJson));
        } catch (Throwable ignored) {}
    }

    private void renderPresetButtons(JSONArray arr) {
        presetContainer.removeAllViews();
        LinearLayout currentRow = null;
        for (int i = 0; i != arr.length(); i++) {
            try {
                final JSONObject p = arr.getJSONObject(i);
                if (i % 2 == 0) {
                    currentRow = rowLayout(0, dp(3));
                    presetContainer.addView(currentRow);
                }
                Button b = makeBtn("⚡ " + p.getString("label") + " ↻", "#1A2942", "#D4AF37", 10);
                b.setOnClickListener(v -> {
                    try {
                        activeMode = p.getString("mode");
                        seqStart = p.getLong("start");
                        seqCurrent = seqStart;
                        seqEnd = p.getLong("end");
                        seqStep = p.getLong("step");
                        seqLen = p.getInt("len");
                        stepCounter = 0;
                        etCustomDigits.setText("CODE9".equals(activeMode) ? "9" : padZeros(seqStart, seqLen));
                        if (!isHunting) toggleHunt();
                    } catch (Throwable ignored) {}
                });
                if (currentRow != null) currentRow.addView(b);
            } catch (Throwable ignored) {}
        }
    }

    private void fetchRemoteConfig() {
        new Thread(() -> {
            try {
                URL url = new URL(CONFIG_URL + "?t=" + System.currentTimeMillis());
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                final JSONObject cfg = new JSONObject(sb.toString());
                final String status = cfg.optString("status", "ON").trim().toUpperCase();
                final String wa = cfg.optString("whatsapp", "923359005000").trim();
                final int trDays = cfg.optInt("trial_days", 7);
                final String notice = cfg.optString("notice", "");
                targetOffer = cfg.optString("offer", "Classic Offer");
                delayMin = cfg.optInt("delay_min_ms", 3800);
                delayMax = cfg.optInt("delay_max_ms", 5500);
                final JSONObject usersObj = cfg.optJSONObject("users");
                final JSONArray presets = cfg.optJSONArray("presets");

                handler.post(() -> {
                    if (!wa.isEmpty()) adminWhatsApp = wa;
                    trialDays = trDays;
                    if (!notice.isEmpty()) tvNoticeBanner.setText(notice);
                    if (presets != null && presets.length() > 0) renderPresetButtons(presets);

                    paidDaysGranted = (usersObj != null) ? usersObj.optInt(deviceId, 0) : 0;

                    if ("OFF".equals(status)) {
                        isAppLocked = true;
                        if (isHunting) toggleHunt();
                        tvLockTitle.setText("⛔ APP LOCKED BY HIDAYAT ADMIN");
                        tvLockReason.setText("Yeh application filhal admin ki taraf se band ki gayi hai.\nDubara chalu hone par khud khul jayegi.\n\nDevice ID: " + deviceId);
                        btnWhatsAppAdmin.setText("💬 WHATSAPP HIDAYAT ADMIN (+" + adminWhatsApp + ")");
                        lockOverlay.setVisibility(View.VISIBLE);
                        tvStatusBadge.setText("● LOCKED");
                        tvStatusBadge.setTextColor(Color.parseColor("#EF4444"));
                    } else {
                        evaluateAccessLock();
                    }
                });
            } catch (Throwable ignored) {}
        }).start();
    }

    private void activateCustom(String raw) {
        activeMode = "CUSTOM";
        stepCounter = 0;
        seqStart = Long.parseLong(raw);
        seqCurrent = seqStart;
        seqEnd = seqStart + 100000;
        seqStep = 1;
        seqLen = raw.length();
    }

    private String getNextQuery() {
        if (seqCurrent > seqEnd) seqCurrent = seqStart;
        String q = padZeros(seqCurrent, seqLen);
        seqCurrent += seqStep;
        return q;
    }

    private String padZeros(long val, int len) {
        String s = String.valueOf(val);
        while (s.length() < len) s = "0" + s;
        return s;
    }

    private void toggleHunt() {
        if (isAppLocked) return;
        isHunting = !isHunting;
        if (isHunting) {
            btnHunt.setText("⏹ STOP HUNTING");
            btnHunt.setBackground(box("#DC2626", "#FCA5A5", 10));
            tvStatusBadge.setText("● HUNTING");
            handler.removeCallbacks(huntRunnable);
            handler.post(huntRunnable);
        } else {
            btnHunt.setText("▶ START AUTO HUNT");
            btnHunt.setBackground(box("#16A34A", "#4ADE80", 10));
            evaluateAccessLock();
            handler.removeCallbacks(huntRunnable);
        }
    }

    private void runUfoneScraperJS(String query) {
        if (webView == null) return;
        try {
            String js = "(function(){"
                    + "document.querySelectorAll('div,button,span,a,label').forEach(e=>{"
                    + "  var t=(e.innerText||'').trim();"
                    + "  if(t.indexOf('" + targetOffer + "')===0 || t==='Anywhere'){ e.click(); }"
                    + "});"
                    + "document.querySelectorAll('input').forEach(i=>{"
                    + "  var p=(i.placeholder||'').toLowerCase();"
                    + "  if(p.indexOf('digit')!==-1 || p.indexOf('enter')!==-1){"
                    + "    i.value='" + query + "';"
                    + "    i.dispatchEvent(new Event('input',{bubbles:true}));"
                    + "    i.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "  }"
                    + "});"
                    + "var clicked=false;"
                    + "document.querySelectorAll('button,a,span,div').forEach(b=>{"
                    + "  if((b.innerText||'').trim()==='Search'){ b.click(); clicked=true; }"
                    + "});"
                    + "if(!clicked){"
                    + "  document.querySelectorAll('button,a,span,div').forEach(b=>{"
                    + "    if((b.innerText||'').indexOf('Refresh')!==-1){ b.click(); }"
                    + "  });"
                    + "}"
                    + "setTimeout(function(){"
                    + "  var text = document.body.innerText || '';"
                    + "  var matches = text.match(/033\\d{8}/g) || [];"
                    + "  HidayatHunter.onNumbersFound(JSON.stringify(matches), '" + query + "');"
                    + "}, 2500);"
                    + "})();";
            webView.evaluateJavascript(js, null);
        } catch (Throwable ignored) {}
    }

    private boolean isValidUfonePrefix(String full11) {
        if (full11 == null || full11.length() != 11) return false;
        String c = full11.substring(0, 4);
        return c.equals("0330") || c.equals("0331") || c.equals("0332") || c.equals("0333")
                || c.equals("0334") || c.equals("0335") || c.equals("0336") || c.equals("0337");
    }

    private class Bridge {
        @JavascriptInterface
        public void onNumbersFound(String jsonArr, String searchedSeries) {
            handler.post(() -> {
                try {
                    JSONArray arr = new JSONArray(jsonArr);
                    String today = new SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(new Date());
                    boolean isNewSaved = false;
                    boolean manualExactMatched = false;

                    for (int i = 0; i != arr.length(); i++) {
                        String full11 = arr.getString(i);
                        totalScanned++;

                        if ("EXACT7".equals(activeMode) && isValidUfonePrefix(full11) && full11.endsWith(searchedSeries)) {
                            manualExactMatched = true;
                        }

                        if (seenNumbers.contains(full11)) continue;

                        boolean matched = false;
                        String tag = searchedSeries;

                        if ("CODE9".equals(activeMode)) {
                            if (isValidUfonePrefix(full11) && full11.charAt(4) == '9') {
                                matched = true;
                                tag = full11.substring(0, 4) + "-9";
                            }
                        } else if ("EXACT7".equals(activeMode)) {
                            if (isValidUfonePrefix(full11) && full11.endsWith(searchedSeries)) {
                                matched = true;
                                tag = "7-Digit Match (" + full11.substring(0, 4) + "): " + searchedSeries;
                            }
                        } else {
                            if (searchedSeries.isEmpty() || full11.contains(searchedSeries)) {
                                matched = true;
                                tag = "Series: " + searchedSeries;
                            }
                        }

                        if (matched) {
                            seenNumbers.add(full11);
                            savedNumbers.add(full11);
                            savedDates.add(today);
                            savedTags.add(tag);
                            isNewSaved = true;
                        }
                    }

                    if ("EXACT7".equals(activeMode)) {
                        btnSearch7.setText("🔍 7-DIGIT FINDER");
                        if (manualExactMatched) {
                            tvLiveSeries.setText("✅ MIL GAYA: \"" + searchedSeries + "\" Available Hai! (Ruk Gaya)");
                            Toast.makeText(MainActivity.this, "✅ Number Mil Gaya Aur Save Ho Gaya!", Toast.LENGTH_LONG).show();
                        } else {
                            tvLiveSeries.setText("❌ \"" + searchedSeries + "\" (0330-0337) Mein Available Nahi — Naya Number Likhein");
                            Toast.makeText(MainActivity.this, "❌ Available Nahi Hai — Doosra Number Likhein", Toast.LENGTH_SHORT).show();
                        }
                    }

                    if (isNewSaved) savePermanentBackup();
                    refreshUI();
                } catch (Throwable ignored) {
                    if ("EXACT7".equals(activeMode)) btnSearch7.setText("🔍 7-DIGIT FINDER");
                }
            });
        }
    }

    private void cycleDateFilter() {
        ArrayList uniqueDates = new ArrayList();
        uniqueDates.add("ALL");
        for (int i = 0; i != savedDates.size(); i++) {
            String d = String.valueOf(savedDates.get(i));
            if (!uniqueDates.contains(d)) uniqueDates.add(d);
        }
        int idx = uniqueDates.indexOf(selectedDateFilter);
        selectedDateFilter = String.valueOf(uniqueDates.get((idx + 1) % uniqueDates.size()));
        btnDateFilter.setText("📅 DATE HISTORY: " + selectedDateFilter + " (TAP TO CHANGE)");
        refreshUI();
    }

    private void refreshUI() {
        tvStats.setText("Scanned: " + totalScanned + "  |  Saved: " + savedNumbers.size());
        listContainer.removeAllViews();

        int countShown = 0;
        for (int i = savedNumbers.size() - 1; i >= 0; i--) {
            final String num = String.valueOf(savedNumbers.get(i));
            final String dt = String.valueOf(savedDates.get(i));
            final String tg = String.valueOf(savedTags.get(i));

            if (!"ALL".equals(selectedDateFilter) && !selectedDateFilter.equals(dt)) continue;
            countShown++;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(box("#13233D", "#334155", 8));
            row.setPadding(dp(10), dp(7), dp(10), dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, dp(4));
            row.setLayoutParams(lp);

            LinearLayout infoCol = new LinearLayout(this);
            infoCol.setOrientation(LinearLayout.VERTICAL);
            infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            TextView tvNum = new TextView(this);
            tvNum.setText(countShown + ".  " + num);
            tvNum.setTextColor(Color.WHITE);
            tvNum.setTextSize(15);
            tvNum.setTypeface(null, Typeface.BOLD);

            TextView tvMeta = new TextView(this);
            tvMeta.setText(dt + "  •  " + tg);
            tvMeta.setTextColor(Color.parseColor("#94A3B8"));
            tvMeta.setTextSize(10);

            infoCol.addView(tvNum);
            infoCol.addView(tvMeta);

            TextView btnCopyOne = new TextView(this);
            btnCopyOne.setText("COPY");
            btnCopyOne.setTextColor(Color.parseColor("#4ADE80"));
            btnCopyOne.setTextSize(11);
            btnCopyOne.setTypeface(null, Typeface.BOLD);
            btnCopyOne.setBackground(box("#064E3B", "#10B981", 10));
            btnCopyOne.setPadding(dp(10), dp(5), dp(10), dp(5));

            row.addView(infoCol);
            row.addView(btnCopyOne);
            row.setOnClickListener(v -> copyText(num, "Copied: " + num));
            listContainer.addView(row);
        }
    }

    private void savePermanentBackup() {
        try {
            JSONArray a = new JSONArray();
            for (int i = 0; i != savedNumbers.size(); i++) {
                JSONObject o = new JSONObject();
                o.put("n", savedNumbers.get(i));
                o.put("d", savedDates.get(i));
                o.put("t", savedTags.get(i));
                a.put(o);
            }
            String json = a.toString();
            getSharedPreferences("HidayatBMNPro", MODE_PRIVATE).edit().putString("bmn_data", json).apply();

            File extDir = getExternalFilesDir(null);
            if (extDir != null) {
                File f = new File(extDir, "Hidayat_Ufone_BMN_Pro_Backup.json");
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(json.getBytes("UTF-8"));
                fos.close();
            }
        } catch (Throwable ignored) {}
    }

    private void loadPermanentBackup() {
        try {
            String raw = getSharedPreferences("HidayatBMNPro", MODE_PRIVATE).getString("bmn_data", "");
            if (raw.isEmpty() || raw.equals("[]")) {
                File extDir = getExternalFilesDir(null);
                if (extDir != null) {
                    File f = new File(extDir, "Hidayat_Ufone_BMN_Pro_Backup.json");
                    if (f.exists()) {
                        FileInputStream fis = new FileInputStream(f);
                        byte[] data = new byte[(int) f.length()];
                        fis.read(data);
                        fis.close();
                        raw = new String(data, "UTF-8");
                    }
                }
            }
            if (!raw.isEmpty()) {
                JSONArray a = new JSONArray(raw);
                for (int i = 0; i != a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    String n = o.getString("n");
                    if (!seenNumbers.contains(n)) {
                        seenNumbers.add(n);
                        savedNumbers.add(n);
                        savedDates.add(o.optString("d", "Saved"));
                        savedTags.add(o.optString("t", "BMN"));
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private void copyAll() {
        if (savedNumbers.isEmpty()) { Toast.makeText(this, "Abhi koi number jama nahi hua", Toast.LENGTH_SHORT).show(); return; }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i != savedNumbers.size(); i++) {
            String dt = String.valueOf(savedDates.get(i));
            if (!"ALL".equals(selectedDateFilter) && !selectedDateFilter.equals(dt)) continue;
            sb.append(savedNumbers.get(i)).append(" (").append(dt).append(")\n");
        }
        copyText(sb.toString(), "Numbers Copied! WhatsApp par paste karein");
    }

    private void copyText(String txt, String msg) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText("Hidayat BMN", txt)); Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }
    }

    private LinearLayout rowLayout(int top, int bot) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, top, 0, bot);
        l.setLayoutParams(lp);
        return l;
    }

    private Button makeBtn(String txt, String fill, String stroke, int sz) {
        Button b = new Button(this);
        b.setText(txt); b.setTextColor(Color.WHITE); b.setTextSize(sz); b.setTypeface(null, Typeface.BOLD);
        b.setBackground(box(fill, stroke, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f); lp.setMargins(dp(2), 0, dp(2), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private GradientDrawable box(String fill, String stroke, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(fill)); g.setStroke(dp(1), Color.parseColor(stroke)); g.setCornerRadius(dp(r));
        return g;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(huntRunnable);
        handler.removeCallbacks(remoteSyncRunnable);
        super.onDestroy();
    }
}
