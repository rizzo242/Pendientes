package com.pedro.pendientes;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class Repository {
    private static final String PREFS = "pendientes_data";
    private static final String TOKEN = "tmdb_token";

    private Repository() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String type) {
        return MediaItem.SERIES.equals(type) ? "items_series" : "items_movies";
    }

    static synchronized List<MediaItem> getItems(Context context, String type) {
        List<MediaItem> items = new ArrayList<>();
        String raw = prefs(context).getString(key(type), "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                items.add(MediaItem.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
            // Una copia dañada no debe impedir abrir la aplicación.
        }
        return items;
    }

    static synchronized void saveItems(Context context, String type, List<MediaItem> items) {
        JSONArray array = new JSONArray();
        for (MediaItem item : items) {
            try {
                array.put(item.toJson());
            } catch (JSONException ignored) {}
        }
        prefs(context).edit().putString(key(type), array.toString()).apply();
    }

    static synchronized void add(Context context, MediaItem item) {
        List<MediaItem> items = getItems(context, item.type);
        items.add(item);
        saveItems(context, item.type, items);
    }

    static synchronized boolean containsTmdb(Context context, String type, int tmdbId) {
        if (tmdbId <= 0) return false;
        for (MediaItem item : getItems(context, type)) {
            if (item.tmdbId == tmdbId) return true;
        }
        return false;
    }

    static synchronized MediaItem find(Context context, String type, String id) {
        for (MediaItem item : getItems(context, type)) {
            if (item.id.equals(id)) return item;
        }
        return null;
    }

    static synchronized void update(Context context, MediaItem changed) {
        List<MediaItem> items = getItems(context, changed.type);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id.equals(changed.id)) {
                items.set(i, changed);
                saveItems(context, changed.type, items);
                return;
            }
        }
    }

    static synchronized void delete(Context context, String type, String id) {
        List<MediaItem> items = getItems(context, type);
        items.removeIf(item -> item.id.equals(id));
        saveItems(context, type, items);
    }

    static synchronized int move(Context context, String type, String id, int delta) {
        List<MediaItem> items = getItems(context, type);
        int from = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id.equals(id)) {
                from = i;
                break;
            }
        }
        if (from < 0) return 0;
        int to = Math.max(0, Math.min(items.size() - 1, from + delta));
        if (from != to) {
            MediaItem item = items.remove(from);
            items.add(to, item);
            saveItems(context, type, items);
        }
        return to;
    }

    static String getToken(Context context) {
        return prefs(context).getString(TOKEN, "").trim();
    }

    static void setToken(Context context, String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.regionMatches(true, 0, "Bearer ", 0, 7)) clean = clean.substring(7).trim();
        prefs(context).edit().putString(TOKEN, clean).apply();
    }

    static synchronized String exportJson(Context context) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("format", "Pendientes");
        root.put("version", 1);
        root.put("movies", new JSONArray(prefs(context).getString(key(MediaItem.MOVIE), "[]")));
        root.put("series", new JSONArray(prefs(context).getString(key(MediaItem.SERIES), "[]")));
        return root.toString(2);
    }

    static synchronized void importJson(Context context, String raw) throws JSONException {
        JSONObject root = new JSONObject(raw);
        if (!"Pendientes".equals(root.optString("format"))) {
            throw new JSONException("El archivo no es una copia de Pendientes");
        }
        JSONArray movies = root.getJSONArray("movies");
        JSONArray series = root.getJSONArray("series");
        for (int i = 0; i < movies.length(); i++) MediaItem.fromJson(movies.getJSONObject(i));
        for (int i = 0; i < series.length(); i++) MediaItem.fromJson(series.getJSONObject(i));
        prefs(context).edit()
                .putString(key(MediaItem.MOVIE), movies.toString())
                .putString(key(MediaItem.SERIES), series.toString())
                .apply();
    }
}
