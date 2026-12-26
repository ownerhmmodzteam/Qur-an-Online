package app.qoriah.hmmodz;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.os.Build;
import android.content.pm.PackageManager;
import java.lang.ref.WeakReference;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class MainActivity extends Activity {
    private WebView webView;
    private static WeakReference<WebView> mediaWebView = new WeakReference<>(null);

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        applyImmersiveMode();

        File webRoot;
        try {
            webRoot = prepareEncryptedAssets();
        } catch (Exception e) {
            Toast.makeText(this, "Aset aplikasi gagal dibuka. Instal ulang aplikasi.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        webView.addJavascriptInterface(new PlaybackBridge(), "QoriahNative");
        mediaWebView = new WeakReference<>(webView);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7412);
        }

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setTextZoom(100);
        settings.setDefaultTextEncodingName("UTF-8");

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();

                if ("file".equalsIgnoreCase(scheme) || "about".equalsIgnoreCase(scheme)) {
                    return false;
                }

                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Exception ignored) {
                        Toast.makeText(MainActivity.this, "Tautan tidak dapat dibuka", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }

                return true;
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
                try {
                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                    request.setMimeType(mimeType);
                    request.addRequestHeader("User-Agent", userAgent);
                    request.setTitle(android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType));
                    request.setDescription("Mengunduh audio Al-Qur'an");
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
                    );
                    ((DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(request);
                    Toast.makeText(MainActivity.this, "Unduhan dimulai", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Unduhan gagal dimulai", Toast.LENGTH_SHORT).show();
                }
            }
        });

        setContentView(webView);

        if (savedInstanceState == null) {
            webView.loadUrl(new File(webRoot, "index.html").toURI().toString());
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    private void applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveMode();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveMode();
    }

    public static void dispatchMediaAction(String action) {
        WebView view = mediaWebView.get();
        if (view == null) return;
        view.post(() -> view.evaluateJavascript("window.qoriahMediaAction && window.qoriahMediaAction(\"" + action + "\")", null));
    }

    private class PlaybackBridge {
        @JavascriptInterface
        public void startPlayback(String title, String artist) {
            Intent intent = new Intent(MainActivity.this, MediaPlaybackService.class);
            intent.setAction(MediaPlaybackService.ACTION_PLAYING);
            intent.putExtra("title", title);
            intent.putExtra("artist", artist);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent); else startService(intent);
        }

        @JavascriptInterface
        public void updateMetadata(String title, String artist) {
            Intent intent = new Intent(MainActivity.this, MediaPlaybackService.class);
            intent.setAction(MediaPlaybackService.ACTION_METADATA);
            intent.putExtra("title", title);
            intent.putExtra("artist", artist);
            startService(intent);
        }

        @JavascriptInterface
        public void updatePlayback(boolean playing, double position, double duration) {
            Intent intent = new Intent(MainActivity.this, MediaPlaybackService.class);
            intent.setAction(playing ? MediaPlaybackService.ACTION_POSITION : MediaPlaybackService.ACTION_PAUSED);
            intent.putExtra("position", position);
            intent.putExtra("duration", duration);
            if (Build.VERSION.SDK_INT >= 26 && playing) startForegroundService(intent); else startService(intent);
        }

        @JavascriptInterface
        public void stopPlayback() {
            Intent intent = new Intent(MainActivity.this, MediaPlaybackService.class);
            intent.setAction(MediaPlaybackService.ACTION_STOP);
            startService(intent);
        }
    }

    private File prepareEncryptedAssets() throws Exception {
        String encodedKey = BuildConfig.ASSET_ENCRYPTION_KEY;
        byte[] key = android.util.Base64.decode(encodedKey, android.util.Base64.DEFAULT);
        String fingerprint = sha256(encodedKey.getBytes(StandardCharsets.UTF_8));
        File root = new File(getCacheDir(), "protected_web");
        File marker = new File(root, ".asset_key");

        if (marker.isFile() && new File(root, "index.html").isFile()) {
            String savedFingerprint = readText(marker);
            if (fingerprint.equals(savedFingerprint)) return root;
        }

        deleteRecursively(root);
        if (!root.mkdirs() && !root.isDirectory()) {
            throw new IllegalStateException("Tidak dapat membuat direktori aset");
        }

        for (int i = 0; i < ProtectedAssetData.count(); i++) {
            if (!ProtectedAssetData.id(i).endsWith(".hmmodz-protect")) {
                throw new IllegalStateException("Format aset terlindungi tidak valid");
            }
            StringBuilder encoded = new StringBuilder();
            for (String part : ProtectedAssetData.chunks(i)) encoded.append(part);
            byte[] encrypted = android.util.Base64.decode(encoded.toString(), android.util.Base64.DEFAULT);
            if (encrypted.length < 28) throw new IllegalStateException("Aset terenkripsi tidak valid");

            byte[] iv = Arrays.copyOfRange(encrypted, 0, 12);
            byte[] payload = Arrays.copyOfRange(encrypted, 12, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            byte[] plain = cipher.doFinal(payload);

            File outputFile = new File(root, ProtectedAssetData.path(i));
            File parent = outputFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IllegalStateException("Tidak dapat membuat direktori aset");
            }
            try (FileOutputStream output = new FileOutputStream(outputFile)) {
                output.write(plain);
                output.flush();
                output.getFD().sync();
            }
            Arrays.fill(plain, (byte) 0);
            Arrays.fill(encrypted, (byte) 0);
        }

        try (FileOutputStream output = new FileOutputStream(marker)) {
            output.write(fingerprint.getBytes(StandardCharsets.UTF_8));
            output.flush();
            output.getFD().sync();
        }
        if (!new File(root, "index.html").isFile()) {
            deleteRecursively(root);
            throw new IllegalStateException("index.html tidak ditemukan");
        }
        return root;
    }

    private byte[] readAll(InputStream input) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[32768];
        int count;

        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }

        return output.toByteArray();
    }

    private String readText(File file) throws Exception {
        try (InputStream input = new java.io.FileInputStream(file)) {
            return new String(readAll(input), StandardCharsets.UTF_8);
        }
    }

    private String sha256(byte[] value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(value);
        StringBuilder result = new StringBuilder();

        for (byte b : hash) {
            result.append(String.format("%02x", b & 0xff));
        }

        return result.toString();
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }

        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }

        file.delete();
    }

    @Override
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }

        webView.evaluateJavascript(
            "(window.quranBack && window.quranBack()) ? 'handled' : 'exit'",
            value -> {
                if (!"\"handled\"".equals(value)) {
                    MainActivity.super.onBackPressed();
                }
            }
        );
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) {
            webView.saveState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            if (mediaWebView.get() == webView) mediaWebView.clear();
            webView = null;
        }
        deleteRecursively(new File(getCacheDir(), "protected_web"));
        super.onDestroy();
    }
}
