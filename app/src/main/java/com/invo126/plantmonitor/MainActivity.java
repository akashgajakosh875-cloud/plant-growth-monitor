package com.invo126.plantmonitor;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private WebView web;
    private BluetoothSocket socket;
    private Thread reader;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        if (b == null) web.loadUrl("file:///android_asset/index.html");
        else web.restoreState(b);
    }

    private boolean hasBtPermission() {
        if (Build.VERSION.SDK_INT < 31) return true;
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) return true;
        requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
        return false;
    }

    private void js(final String code) {
        runOnUiThread(new Runnable() { public void run() { web.evaluateJavascript(code, null); } });
    }

    private void status(String msg) {
        js("window.onBtStatus&&window.onBtStatus(" + JSONObject.quote(msg) + ")");
    }

    private void closeSocket() {
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        socket = null;
    }

    class Bridge {
        @SuppressWarnings("MissingPermission")
        @JavascriptInterface
        public String devices() {
            if (!hasBtPermission()) return "PERM";
            JSONArray arr = new JSONArray();
            try {
                BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                if (ad != null) {
                    for (BluetoothDevice d : ad.getBondedDevices()) {
                        JSONObject o = new JSONObject();
                        o.put("name", d.getName() == null ? d.getAddress() : d.getName());
                        o.put("addr", d.getAddress());
                        arr.put(o);
                    }
                }
            } catch (Exception ignored) {}
            return arr.toString();
        }

        @SuppressWarnings("MissingPermission")
        @JavascriptInterface
        public void connect(final String addr) {
            if (!hasBtPermission()) { status("Allow Bluetooth permission, then tap Connect again."); return; }
            closeSocket();
            reader = new Thread(new Runnable() {
                public void run() {
                    try {
                        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                        if (ad == null || !ad.isEnabled()) { status("Turn Bluetooth on and try again."); return; }
                        ad.cancelDiscovery();
                        BluetoothSocket sk = ad.getRemoteDevice(addr).createRfcommSocketToServiceRecord(SPP);
                        socket = sk;
                        sk.connect();
                        status("Connected. Waiting for data...");
                        InputStream in = sk.getInputStream();
                        StringBuilder sb = new StringBuilder();
                        int c;
                        while ((c = in.read()) != -1) {
                            if (c == '\n') {
                                String line = sb.toString().trim();
                                sb.setLength(0);
                                if (line.length() > 0) {
                                    js("window.onArduinoLine&&window.onArduinoLine(" + JSONObject.quote(line) + ")");
                                    status("Connected. Receiving live data.");
                                }
                            } else if (c != '\r') {
                                sb.append((char) c);
                                if (sb.length() > 200) sb.setLength(0);
                            }
                        }
                        status("Connection closed.");
                    } catch (Exception e) {
                        status("Could not connect. Check the HC-05 has power and is paired.");
                    }
                }
            });
            reader.start();
        }

        @JavascriptInterface
        public void disconnect() { closeSocket(); }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() { closeSocket(); super.onDestroy(); }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
