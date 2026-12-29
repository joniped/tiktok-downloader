package com.vyke.digital.tiktok.downloader;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

public class DownloadHelper {

    public static void startDownload(Context context, String url, String fileName, boolean isAudio) {
        if (context == null) return;

        try {
            if (url == null || url.trim().isEmpty()) {
                Toast.makeText(context, "Invalid download URL", Toast.LENGTH_SHORT).show();
                return;
            }

            // Ensure absolute HTTP/HTTPS URI scheme
            String validUrl = url.trim();
            if (validUrl.startsWith("//")) {
                validUrl = "https:" + validUrl;
            } else if (validUrl.startsWith("/")) {
                validUrl = "https://www.tikwm.com" + validUrl;
            }

            // Clean file naming
            String sanitizedName = fileName.replaceAll("[^a-zA-Z0-9_-]", "_");
            String extension = isAudio ? ".mp3" : ".mp4";
            String mimeType = isAudio ? "audio/mpeg" : "video/mp4";
            String fullFileName = sanitizedName + "_" + System.currentTimeMillis() + extension;

            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(validUrl));
            request.setTitle(fullFileName);
            request.setDescription(isAudio ? "Downloading TikTok audio..." : "Downloading TikTok video...");
            request.setMimeType(mimeType);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);

            // Set browser user-agent & referer to prevent CDN blocks
            request.addRequestHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");
            request.addRequestHeader("Referer", "https://www.tiktok.com/");

            // Notification flags
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "TikTok/" + fullFileName);

            DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager != null) {
                manager.enqueue(request);
                Toast.makeText(context, "Download started...", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "Download Manager unavailable", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(context, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
