package com.muzi.vanity;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQUEST_GALLERY = 10;
    private static final int REQUEST_CAMERA = 12;

    private WebView web;
    private ValueCallback<Uri[]> chooser;
    private String backup;
    private Uri cameraOutputUri;
    private File cameraOutputFile;

    private final String home = "https://appassets.androidplatform.net/assets/index.html";

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        web = new WebView(this);
        setContentView(web);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setSupportMultipleWindows(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && "appassets.androidplatform.net".equals(uri.getHost())) {
                    return false;
                }
                if ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Exception ignored) { }
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = callback;

                // The HTML "拍照" input has capture="environment"; open the camera directly.
                if (params.isCaptureEnabled()) {
                    return launchCamera();
                }

                // The HTML "选择照片" input has no capture attribute; open the system photo picker.
                return launchGallery();
            }
        });

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void exportBackup(String json) {
                runOnUiThread(() -> {
                    backup = json;
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                            .setType("application/json")
                            .addCategory(Intent.CATEGORY_OPENABLE)
                            .putExtra(Intent.EXTRA_TITLE, "木子的梳妆台3.8.json");
                    try {
                        startActivityForResult(intent, 11);
                    } catch (Exception e) {
                        backup = null;
                        Toast.makeText(MainActivity.this, "无法打开文件选择器", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "MuziAndroid");

        web.loadUrl(home);
    }

    private boolean launchCamera() {
        try {
            File directory = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "camera");
            if (!directory.exists() && !directory.mkdirs()) throw new IOException("Cannot create camera directory");

            cameraOutputFile = File.createTempFile("muzi_camera_", ".jpg", directory);
            cameraOutputUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    cameraOutputFile
            );

            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraOutputUri);
            intent.setClipData(ClipData.newUri(getContentResolver(), "camera photo", cameraOutputUri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            if (intent.resolveActivity(getPackageManager()) == null) {
                throw new IOException("No camera app available");
            }
            startActivityForResult(intent, REQUEST_CAMERA);
            return true;
        } catch (Exception e) {
            clearCameraTemp();
            if (chooser != null) {
                chooser.onReceiveValue(null);
                chooser = null;
            }
            Toast.makeText(this, "无法打开摄像头，请检查手机相机应用", Toast.LENGTH_LONG).show();
            return true;
        }
    }

    private boolean launchGallery() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQUEST_GALLERY);
            return true;
        } catch (Exception e) {
            if (chooser != null) {
                chooser.onReceiveValue(null);
                chooser = null;
            }
            Toast.makeText(this, "无法打开照片选择器", Toast.LENGTH_LONG).show();
            return true;
        }
    }

    private void clearCameraTemp() {
        if (cameraOutputFile != null && cameraOutputFile.exists()) {
            // Keep successful photos; only remove empty or failed camera output.
            if (cameraOutputFile.length() == 0) cameraOutputFile.delete();
        }
        cameraOutputFile = null;
        cameraOutputUri = null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_GALLERY && chooser != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            chooser.onReceiveValue(results);
            chooser = null;
        } else if (requestCode == REQUEST_CAMERA && chooser != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && cameraOutputUri != null &&
                    cameraOutputFile != null && cameraOutputFile.exists() &&
                    cameraOutputFile.length() > 0) {
                results = new Uri[]{cameraOutputUri};
            } else if (cameraOutputFile != null && cameraOutputFile.exists()) {
                cameraOutputFile.delete();
            }
            chooser.onReceiveValue(results);
            chooser = null;
            cameraOutputFile = null;
            cameraOutputUri = null;
        } else if (requestCode == 11) {
            if (resultCode == RESULT_OK && data != null && backup != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out == null) throw new IOException("Cannot open output");
                    out.write(backup.getBytes(StandardCharsets.UTF_8));
                    Toast.makeText(this, "备份已保存", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "备份保存失败", Toast.LENGTH_LONG).show();
                }
            }
            backup = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
