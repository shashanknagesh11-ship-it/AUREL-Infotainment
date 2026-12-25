package com.aurel.dashboard;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.List;

public class MainActivity extends Activity {
    private static final int LOCATION_REQUEST = 41;
    private WebView web;
    private LocationManager locationManager;
    private MediaSessionManager mediaManager;
    private MediaController activeController;
    private MediaController.Callback mediaCallback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable mediaPoll = new Runnable() { @Override public void run() { refreshMedia(); handler.postDelayed(this, 3000L); } };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(0);
        web = new WebView(this);
        web.setBackgroundColor(0xFF090A0B);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Aurel");
        setContentView(web);
        web.loadUrl("file:///android_asset/dashboard.html");
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        mediaManager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        requestLocation();
        refreshMedia();
        handler.postDelayed(mediaPoll, 3000L);
    }

    private void requestLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_REQUEST);
            return;
        }
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 2f, listener);
            Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last != null) sendLocation(last);
        } catch (Exception ignored) { }
    }

    private final LocationListener listener = new LocationListener() {
        @Override public void onLocationChanged(Location location) { sendLocation(location); }
        @Override public void onProviderEnabled(String provider) { runJs("setGpsStatus(true)"); }
        @Override public void onProviderDisabled(String provider) { runJs("setGpsStatus(false)"); }
    };

    private void sendLocation(Location location) {
        double kmh = location.hasSpeed() ? location.getSpeed() * 3.6 : 0;
        runJs("setSpeed(" + String.format(java.util.Locale.US, "%.0f", kmh) + ")");
        runJs("setCoordinates(" + location.getLatitude() + "," + location.getLongitude() + ")");
    }

    private void runJs(String js) {
        if (web != null) web.post(() -> web.evaluateJavascript(js, null));
    }

    private boolean hasNotificationAccess() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private void refreshMedia() {
        if (mediaManager == null || !hasNotificationAccess()) {
            runJs("setMediaPermission(false)");
            return;
        }
        try {
            List<MediaController> sessions = mediaManager.getActiveSessions(new ComponentName(this, AurelNotificationListener.class));
            MediaController chosen = sessions.isEmpty() ? null : sessions.get(0);
            setActiveController(chosen);
        } catch (SecurityException e) { runJs("setMediaPermission(false)"); }
    }

    private void setActiveController(MediaController controller) {
        if (activeController != null && mediaCallback != null) activeController.unregisterCallback(mediaCallback);
        activeController = controller;
        if (activeController == null) {
            runJs("setMediaInfo('', '', '', false)");
            return;
        }
        mediaCallback = new MediaController.Callback() {
            @Override public void onMetadataChanged(MediaMetadata metadata) { publishMetadata(); }
            @Override public void onPlaybackStateChanged(android.media.session.PlaybackState state) { publishMetadata(); }
        };
        activeController.registerCallback(mediaCallback);
        publishMetadata();
    }

    private void publishMetadata() {
        if (activeController == null) return;
        MediaMetadata m = activeController.getMetadata();
        String title = m == null ? "" : m.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = m == null ? "" : m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        String album = m == null ? "" : m.getString(MediaMetadata.METADATA_KEY_ALBUM);
        android.media.session.PlaybackState s = activeController.getPlaybackState();
        boolean playing = s != null && s.getState() == android.media.session.PlaybackState.STATE_PLAYING;
        runJs("setMediaInfo(" + JSONObject.quote(title == null ? "" : title) + "," + JSONObject.quote(artist == null ? "" : artist) + "," + JSONObject.quote(album == null ? "" : album) + "," + playing + ")");
    }

    @Override protected void onResume() { super.onResume(); refreshMedia(); }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == LOCATION_REQUEST && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) requestLocation();
    }
    @Override protected void onDestroy() {
        handler.removeCallbacks(mediaPoll);
        if (locationManager != null) locationManager.removeUpdates(listener);
        if (activeController != null && mediaCallback != null) activeController.unregisterCallback(mediaCallback);
        if (web != null) web.destroy();
        super.onDestroy();
    }

    public class Bridge {
        @JavascriptInterface public void openMaps() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q="));
                    i.setPackage("com.google.android.apps.maps");
                    i.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/"))); }
                    catch (Exception ex) { Toast.makeText(MainActivity.this, "Google Maps is not available", Toast.LENGTH_SHORT).show(); }
                }
            });
        }
        @JavascriptInterface public void openMusic() {
            runOnUiThread(() -> {
                if (activeController != null) { try { activeController.getSessionActivity(); } catch (Exception ignored) { } }
                Intent i = new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_APP_MUSIC);
                try { startActivity(i); } catch (Exception e) { Toast.makeText(MainActivity.this, "Start a music app first", Toast.LENGTH_SHORT).show(); }
            });
        }
        @JavascriptInterface public void mediaAction(String action) {
            runOnUiThread(() -> {
                refreshMedia();
                if (activeController == null) { Toast.makeText(MainActivity.this, "Enable AUREL notification access and start music", Toast.LENGTH_SHORT).show(); return; }
                MediaController.TransportControls c = activeController.getTransportControls();
                if ("play".equals(action)) c.play(); else if ("pause".equals(action)) c.pause(); else if ("next".equals(action)) c.skipToNext(); else if ("previous".equals(action)) c.skipToPrevious();
                publishMetadata();
            });
        }
        @JavascriptInterface public void requestMediaPermission() {
            runOnUiThread(() -> { try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } catch (Exception e) { Toast.makeText(MainActivity.this, "Open Notification Access in Settings", Toast.LENGTH_LONG).show(); } });
        }
        @JavascriptInterface public void showNote(String message) { runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show()); }
    }
}
