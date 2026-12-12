package com.kurotv.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherHelper {

    public static class WeatherData {
        public final String city;
        public final double tempC;
        public final String condition;
        public final String symbol;
        public final long fetchedAtMs;

        public WeatherData(String city, double tempC, String condition, String symbol, long fetchedAtMs) {
            this.city = city;
            this.tempC = tempC;
            this.condition = condition;
            this.symbol = symbol;
            this.fetchedAtMs = fetchedAtMs;
        }

        public String formatDisplay() {
            return String.format(Locale.GERMANY, "%s %.0f°C · %s (%s)", symbol, tempC, condition, city);
        }
    }

    public interface Callback {
        void onWeather(WeatherData data);
    }

    private static final String PREFS = "kuro_weather_cache";
    private static final long CACHE_TTL_MS = 30L * 60L * 1000L;
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void fetchAsync(final Context ctx, final String customCity, final boolean force, final Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long last = sp.getLong("ts", 0L);
        String cachedCity = sp.getString("city", "");
        String wantedCity = customCity != null ? customCity.trim() : "";

        if (!force && (System.currentTimeMillis() - last) < CACHE_TTL_MS && sp.contains("temp")) {
            if (wantedCity.isEmpty() || wantedCity.equalsIgnoreCase(cachedCity)) {
                final WeatherData cached = new WeatherData(
                        cachedCity,
                        Double.longBitsToDouble(sp.getLong("temp", 0L)),
                        sp.getString("cond", ""),
                        sp.getString("sym", "•"),
                        last
                );
                MAIN.post(new Runnable() {
                    @Override public void run() { cb.onWeather(cached); }
                });
                return;
            }
        }

        EXEC.execute(new Runnable() {
            @Override
            public void run() {
                final WeatherData fresh = fetchSync(appCtx, wantedCity);
                if (fresh != null) {
                    MAIN.post(new Runnable() {
                        @Override public void run() { cb.onWeather(fresh); }
                    });
                }
            }
        });
    }

    private static WeatherData fetchSync(Context ctx, String customCity) {
        try {
            double lat = 52.52;
            double lon = 13.41;
            String city = "Berlin";

            if (customCity != null && !customCity.isEmpty()) {
                String q = URLEncoder.encode(customCity, "UTF-8");
                String geoRaw = httpGetWithFallback(
                        "https://geocoding-api.open-meteo.com/v1/search?name=" + q + "&count=1&language=de",
                        "http://geocoding-api.open-meteo.com/v1/search?name=" + q + "&count=1&language=de"
                );
                if (geoRaw != null) {
                    JSONObject gj = new JSONObject(geoRaw);
                    JSONArray res = gj.optJSONArray("results");
                    if (res != null && res.length() > 0) {
                        JSONObject first = res.getJSONObject(0);
                        lat = first.optDouble("latitude", lat);
                        lon = first.optDouble("longitude", lon);
                        city = first.optString("name", customCity);
                    }
                }
            } else {
                String ipRaw = httpGet("http://ip-api.com/json/?fields=status,lat,lon,city");
                if (ipRaw != null) {
                    JSONObject ij = new JSONObject(ipRaw);
                    if ("success".equals(ij.optString("status"))) {
                        lat = ij.optDouble("lat", lat);
                        lon = ij.optDouble("lon", lon);
                        city = ij.optString("city", city);
                    }
                }
            }

            String path = String.format(Locale.US,
                    "/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&timezone=auto",
                    lat, lon);
            String weatherRaw = httpGetWithFallback(
                    "https://api.open-meteo.com" + path,
                    "http://api.open-meteo.com" + path
            );
            if (weatherRaw == null) return null;

            JSONObject wj = new JSONObject(weatherRaw);
            JSONObject cur = wj.optJSONObject("current");
            if (cur == null) return null;
            double temp = cur.optDouble("temperature_2m", 0.0);
            int code = cur.optInt("weather_code", 0);
            String[] mapped = mapWmo(code);

            long now = System.currentTimeMillis();
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("ts", now)
                    .putString("city", city)
                    .putLong("temp", Double.doubleToRawLongBits(temp))
                    .putString("cond", mapped[0])
                    .putString("sym", mapped[1])
                    .apply();

            return new WeatherData(city, temp, mapped[0], mapped[1], now);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String httpGetWithFallback(String primaryHttps, String fallbackHttp) {
        String s = httpGet(primaryHttps);
        if (s != null) return s;
        return httpGet(fallbackHttp);
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(4500);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "KuroTVLauncher/1.2");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            }
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String[] mapWmo(int code) {
        if (code == 0) return new String[]{"Klar", "☀"};
        if (code == 1 || code == 2) return new String[]{"Leicht bewölkt", "⛅"};
        if (code == 3) return new String[]{"Bewölkt", "☁"};
        if (code == 45 || code == 48) return new String[]{"Nebel", "🌫"};
        if (code >= 51 && code <= 67) return new String[]{"Regen", "🌧"};
        if (code >= 71 && code <= 77) return new String[]{"Schnee", "❄"};
        if (code >= 80 && code <= 82) return new String[]{"Schauer", "🌦"};
        if (code >= 85 && code <= 86) return new String[]{"Schneeschauer", "🌨"};
        if (code >= 95) return new String[]{"Gewitter", "⛈"};
        return new String[]{"Wetter", "•"};
    }
}
