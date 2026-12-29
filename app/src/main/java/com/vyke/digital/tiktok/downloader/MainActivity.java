package com.vyke.digital.tiktok.downloader;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;
import com.unity3d.services.banners.BannerView;
import com.unity3d.services.banners.UnityBannerSize;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private EditText edtUrl;
    private ProgressBar progressBar;
    private FrameLayout bannerContainer;

    // Unity Ads configuration - Replace with your actual Game ID from Unity Dashboard
    private static final String UNITY_GAME_ID = "5270635";
    private static final String INTERSTITIAL_ID = "Interstitial_Android";
    private static final String BANNER_ID = "Banner_Android";
    private static final boolean TEST_MODE = false;

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtUrl = findViewById(R.id.edtUrl);
        progressBar = findViewById(R.id.progressBar);
        bannerContainer = findViewById(R.id.bannerContainer);
        Button btnPaste = findViewById(R.id.btnPaste);
        Button btnDownload = findViewById(R.id.btnDownload);

        initUnityAds();

        // Paste from clipboard
        btnPaste.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null && clipboard.hasPrimaryClip()) {
                ClipData clipData = clipboard.getPrimaryClip();
                if (clipData != null && clipData.getItemCount() > 0) {
                    CharSequence text = clipData.getItemAt(0).getText();
                    if (text != null) {
                        edtUrl.setText(cleanInputUrl(text.toString()));
                    }
                }
            }
        });

        // Download trigger
        btnDownload.setOnClickListener(v -> {
            String rawInput = edtUrl.getText().toString().trim();
            if (rawInput.isEmpty()) {
                Toast.makeText(this, "Please paste a TikTok link", Toast.LENGTH_SHORT).show();
                return;
            }

            String targetUrl = cleanInputUrl(rawInput);
            if (!targetUrl.contains("tiktok.com") && !targetUrl.contains("douyin.com")) {
                Toast.makeText(this, "Please enter a valid TikTok URL", Toast.LENGTH_SHORT).show();
                return;
            }

            progressBar.setVisibility(View.VISIBLE);

            // Resolve short links (vt.tiktok.com / vm.tiktok.com) to target canonical URL
            ApiClient.resolveShortUrl(targetUrl, resolvedUrl -> {
                String finalUrl = sanitizeCanonicalUrl(resolvedUrl);
                fetchVideoMetadata(finalUrl);
            });
        });
    }

    /**
     * Extracts pure URL from mixed clipboard text and strips tracking metadata
     */
    private String cleanInputUrl(String input) {
        if (input == null) return "";
        Pattern pattern = Pattern.compile("https?://[^\\s]+", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(input.trim());
        String url = matcher.find() ? matcher.group() : input.trim();

        return sanitizeCanonicalUrl(url);
    }

    /**
     * Strips share query parameters (?_r=1&...) from video links
     */
    private String sanitizeCanonicalUrl(String url) {
        if (url != null && url.contains("/video/") && url.contains("?")) {
            return url.substring(0, url.indexOf("?"));
        }
        return url;
    }

    // ==========================================
    // UNITY ADS LOGIC
    // ==========================================

    private void initUnityAds() {
        UnityAds.initialize(this, UNITY_GAME_ID, TEST_MODE, new IUnityAdsInitializationListener() {
            @Override
            public void onInitializationComplete() {
                loadInterstitial();
                loadBanner();
            }

            @Override
            public void onInitializationFailed(UnityAds.UnityAdsInitializationError error, String message) {}
        });
    }

    private void loadInterstitial() {
        UnityAds.load(INTERSTITIAL_ID, new IUnityAdsLoadListener() {
            @Override
            public void onUnityAdsAdLoaded(String placementId) {}

            @Override
            public void onUnityAdsFailedToLoad(String placementId, UnityAds.UnityAdsLoadError error, String message) {}
        });
    }

    private void loadBanner() {
        BannerView bannerView = new BannerView(this, BANNER_ID, new UnityBannerSize(320, 50));
        bannerContainer.removeAllViews();
        bannerContainer.addView(bannerView);
        bannerView.load();
    }

    private void showInterstitialAndRun(Runnable onComplete) {
        UnityAds.show(this, INTERSTITIAL_ID, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
            @Override
            public void onUnityAdsShowFailure(String placementId, UnityAds.UnityAdsShowError error, String message) {
                // If ad fails or fills slowly, continue to download uninterrupted
                onComplete.run();
                loadInterstitial();
            }

            @Override
            public void onUnityAdsShowStart(String placementId) {}

            @Override
            public void onUnityAdsShowClick(String placementId) {}

            @Override
            public void onUnityAdsShowComplete(String placementId, UnityAds.UnityAdsShowCompletionState state) {
                onComplete.run();
                loadInterstitial();
            }
        });
    }

    // ==========================================
    // BACKEND API EXTRACTION
    // ==========================================

    private void fetchVideoMetadata(String url) {
        ApiClient.getService().downloadMedia(url).enqueue(new Callback<TikTokResponse>() {
            @Override
            public void onResponse(Call<TikTokResponse> call, Response<TikTokResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    TikTokResponse body = response.body();
                    if ("success".equalsIgnoreCase(body.status) && body.data != null) {
                        showDownloadSheet(body.data);
                    } else {
                        String msg = body.message != null ? body.message : "Failed to extract video.";
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Server error: Unable to extract video", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<TikTokResponse> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, "Connection failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ==========================================
    // BOTTOM SHEET MODAL
    // ==========================================

    private void showDownloadSheet(TikTokResponse.VideoData data) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheetView = getLayoutInflater().inflate(R.layout.layout_download_sheet, null);
        dialog.setContentView(sheetView);

        ImageView imgAvatar = sheetView.findViewById(R.id.imgAvatar);
        TextView txtAuthor = sheetView.findViewById(R.id.txtAuthor);
        TextView txtTitle = sheetView.findViewById(R.id.txtTitle);
        Button btnHd = sheetView.findViewById(R.id.btnHdNoWatermark);
        Button btnNoWm = sheetView.findViewById(R.id.btnNoWatermark);
        Button btnWm = sheetView.findViewById(R.id.btnWatermark);
        Button btnAudio = sheetView.findViewById(R.id.btnAudio);

        // Populate author and description
        if (data.author != null) {
            String authorDisplay = data.author.name != null && !data.author.name.isEmpty() 
                    ? data.author.name 
                    : data.author.username;
            txtAuthor.setText(authorDisplay != null ? authorDisplay : "TikTok Creator");
            
            // Load Avatar Thumbnail in background
            String avatarUrl = data.author.avatar;
            if (avatarUrl != null && !avatarUrl.isEmpty()) {
                loadImageIntoView(avatarUrl, imgAvatar);
            }
        }
        
        txtTitle.setText(data.desc != null ? data.desc : "");

        // Prepare download options
        String hdUrl = (data.video != null) ? data.video.hd : null;
        String noWmUrl = null;
        if (data.video != null && data.video.noWatermark != null && !data.video.noWatermark.isEmpty()) {
            noWmUrl = data.video.noWatermark.get(0).url;
        }

        String wmUrl = null;
        if (data.video != null && data.video.withWatermark != null && !data.video.withWatermark.isEmpty()) {
            wmUrl = data.video.withWatermark.get(0).url;
        }

        String audioUrl = (data.music != null) ? data.music.url : null;
        String videoId = (data.id != null && !data.id.isEmpty()) ? data.id : "tiktok_" + System.currentTimeMillis();

        // 1. HD No Watermark Button
        final String finalHdUrl = (hdUrl != null) ? hdUrl : noWmUrl;
        if (finalHdUrl != null) {
            btnHd.setOnClickListener(v -> {
                dialog.dismiss();
                showInterstitialAndRun(() -> DownloadHelper.startDownload(MainActivity.this, finalHdUrl, videoId + "_HD", false));
            });
        } else {
            btnHd.setVisibility(View.GONE);
        }

        // 2. Normal No Watermark Button
        final String finalNoWmUrl = (noWmUrl != null) ? noWmUrl : finalHdUrl;
        if (finalNoWmUrl != null) {
            btnNoWm.setOnClickListener(v -> {
                dialog.dismiss();
                showInterstitialAndRun(() -> DownloadHelper.startDownload(MainActivity.this, finalNoWmUrl, videoId + "_NoWatermark", false));
            });
        } else {
            btnNoWm.setVisibility(View.GONE);
        }

        // 3. Watermarked Video Button
        final String finalWmUrl = wmUrl;
        if (finalWmUrl != null) {
            btnWm.setOnClickListener(v -> {
                dialog.dismiss();
                showInterstitialAndRun(() -> DownloadHelper.startDownload(MainActivity.this, finalWmUrl, videoId + "_Watermarked", false));
            });
        } else {
            btnWm.setVisibility(View.GONE);
        }

        // 4. Audio Only Button
        final String finalAudioUrl = audioUrl;
        if (finalAudioUrl != null) {
            btnAudio.setOnClickListener(v -> {
                dialog.dismiss();
                showInterstitialAndRun(() -> DownloadHelper.startDownload(MainActivity.this, finalAudioUrl, videoId + "_Audio", true));
            });
        } else {
            btnAudio.setVisibility(View.GONE);
        }

        dialog.show();
    }

    /**
     * Lightweight background image loader without external third-party image libraries
     */
    private void loadImageIntoView(String imageUrl, ImageView imageView) {
        imageExecutor.execute(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(imageUrl).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.connect();
                InputStream input = conn.getInputStream();
                Bitmap bitmap = BitmapFactory.decodeStream(input);
                mainHandler.post(() -> imageView.setImageBitmap(bitmap));
            } catch (Exception ignored) {}
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        imageExecutor.shutdown();
    }
}
