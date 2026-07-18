package com.pedro.pendientes;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class TmdbClient {
    private static final String API = "https://api.themoviedb.org/3";
    private static final String IMAGE = "https://image.tmdb.org/t/p/w780";
    private final String token;

    TmdbClient(String token) {
        this.token = token == null ? "" : token.trim();
    }

    static final class SearchResult {
        final int id;
        final String type;
        final String title;
        final String originalTitle;
        final String year;
        final String posterUrl;

        SearchResult(int id, String type, String title, String originalTitle, String year, String posterUrl) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.originalTitle = originalTitle;
            this.year = year;
            this.posterUrl = posterUrl;
        }
    }

    List<SearchResult> search(String type, String query) throws Exception {
        ensureToken();
        String endpoint = MediaItem.SERIES.equals(type) ? "/search/tv" : "/search/movie";
        JSONObject response = request(endpoint + "?language=es-ES&region=ES&include_adult=false&query=" + encode(query));
        JSONArray results = response.optJSONArray("results");
        List<SearchResult> output = new ArrayList<>();
        if (results == null) return output;
        for (int i = 0; i < results.length(); i++) {
            JSONObject row = results.optJSONObject(i);
            if (row == null) continue;
            String title = MediaItem.SERIES.equals(type) ? row.optString("name") : row.optString("title");
            String original = MediaItem.SERIES.equals(type) ? row.optString("original_name") : row.optString("original_title");
            String date = MediaItem.SERIES.equals(type) ? row.optString("first_air_date") : row.optString("release_date");
            output.add(new SearchResult(row.optInt("id"), type, title, original, year(date),
                    imageUrl(row.optString("poster_path"))));
        }
        return output;
    }

    MediaItem fetchDetails(String type, int id) throws Exception {
        ensureToken();
        String append = MediaItem.SERIES.equals(type)
                ? "credits,videos,images"
                : "credits,videos,release_dates,images";
        JSONObject details = request("/" + type + "/" + id
                + "?language=es-ES&append_to_response=" + encode(append)
                + "&include_image_language=es,null");

        MediaItem item = new MediaItem();
        item.tmdbId = id;
        item.type = type;
        if (MediaItem.SERIES.equals(type)) {
            item.title = details.optString("name");
            item.originalTitle = details.optString("original_name");
            item.year = year(details.optString("first_air_date"));
            item.person = creators(details.optJSONArray("created_by"));
        } else {
            item.title = details.optString("title");
            item.originalTitle = details.optString("original_title");
            item.year = spanishReleaseYear(details.optJSONObject("release_dates"));
            if (item.year.trim().isEmpty()) item.year = year(details.optString("release_date"));
            item.person = directors(details.optJSONObject("credits"));
        }
        item.genre = genres(details.optJSONArray("genres"));
        item.synopsis = details.optString("overview");
        item.posterOptions.addAll(posterOptions(details));
        if (!item.posterOptions.isEmpty()) item.posterUrl = item.posterOptions.get(0);
        if (item.posterUrl.trim().isEmpty()) item.posterUrl = imageUrl(details.optString("poster_path"));
        item.trailerUrl = trailer(details.optJSONObject("videos"), item.title);
        item.filmAffinityUrl = "https://www.filmaffinity.com/es/search.php?stext=" + encode(item.title);

        try {
            JSONObject providers = request("/" + type + "/" + id + "/watch/providers");
            item.platform = providersInSpain(providers);
        } catch (Exception ignored) {
            // La disponibilidad no debe impedir añadir el título.
        }
        if (item.platform.trim().isEmpty() && MediaItem.SERIES.equals(type)) {
            item.platform = networks(details.optJSONArray("networks"));
        }
        return item;
    }

    private JSONObject request(String path) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(API + path).openConnection();
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(18_000);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "Pendientes/1.0 Android");
        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        } finally {
            connection.disconnect();
        }
        if (status < 200 || status >= 300) {
            String message = "Error de conexión (" + status + ")";
            try {
                message = new JSONObject(body.toString()).optString("status_message", message);
            } catch (Exception ignored) {}
            throw new IllegalStateException(message);
        }
        return new JSONObject(body.toString());
    }

    private void ensureToken() {
        if (token.trim().isEmpty()) throw new IllegalStateException("Falta configurar el token de TMDB");
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        } catch (Exception ignored) {
            return value == null ? "" : value;
        }
    }

    private static String year(String date) {
        return date != null && date.length() >= 4 ? date.substring(0, 4) : "";
    }

    private static String imageUrl(String path) {
        return path == null || path.trim().isEmpty() ? "" : IMAGE + path;
    }

    private static String genres(JSONArray values) {
        List<String> names = new ArrayList<>();
        if (values != null) {
            for (int i = 0; i < values.length(); i++) {
                String name = values.optJSONObject(i) == null ? "" : values.optJSONObject(i).optString("name");
                if (!name.trim().isEmpty()) names.add(name);
            }
        }
        return String.join(" · ", names);
    }

    private static String creators(JSONArray values) {
        List<String> names = new ArrayList<>();
        if (values != null) {
            for (int i = 0; i < values.length() && names.size() < 3; i++) {
                String name = values.optJSONObject(i) == null ? "" : values.optJSONObject(i).optString("name");
                if (!name.trim().isEmpty()) names.add(name);
            }
        }
        return String.join(", ", names);
    }

    private static String directors(JSONObject credits) {
        if (credits == null) return "";
        JSONArray crew = credits.optJSONArray("crew");
        Set<String> names = new LinkedHashSet<>();
        if (crew != null) {
            for (int i = 0; i < crew.length() && names.size() < 3; i++) {
                JSONObject person = crew.optJSONObject(i);
                if (person != null && "Director".equals(person.optString("job"))) {
                    names.add(person.optString("name"));
                }
            }
        }
        return String.join(", ", names);
    }

    private static String spanishReleaseYear(JSONObject releaseDates) {
        if (releaseDates == null) return "";
        JSONArray countries = releaseDates.optJSONArray("results");
        if (countries == null) return "";
        String limited = "";
        String any = "";
        for (int i = 0; i < countries.length(); i++) {
            JSONObject country = countries.optJSONObject(i);
            if (country == null || !"ES".equals(country.optString("iso_3166_1"))) continue;
            JSONArray dates = country.optJSONArray("release_dates");
            if (dates == null) continue;
            for (int j = 0; j < dates.length(); j++) {
                JSONObject date = dates.optJSONObject(j);
                if (date == null) continue;
                String value = year(date.optString("release_date"));
                if (value.trim().isEmpty()) continue;
                int releaseType = date.optInt("type");
                if (releaseType == 3) return value;
                if (releaseType == 2 && limited.trim().isEmpty()) limited = value;
                if (any.trim().isEmpty()) any = value;
            }
        }
        return !limited.trim().isEmpty() ? limited : any;
    }

    private static List<String> posterOptions(JSONObject details) {
        Set<String> spanish = new LinkedHashSet<>();
        Set<String> fallback = new LinkedHashSet<>();
        JSONObject images = details.optJSONObject("images");
        JSONArray posters = images == null ? null : images.optJSONArray("posters");
        if (posters != null) {
            for (int i = 0; i < posters.length(); i++) {
                JSONObject poster = posters.optJSONObject(i);
                if (poster == null) continue;
                String url = imageUrl(poster.optString("file_path"));
                if (url.trim().isEmpty()) continue;
                if ("es".equals(poster.optString("iso_639_1"))) spanish.add(url);
                else fallback.add(url);
            }
        }
        String defaultPoster = imageUrl(details.optString("poster_path"));
        if (!defaultPoster.trim().isEmpty()) fallback.add(defaultPoster);
        List<String> output = new ArrayList<>(spanish);
        output.addAll(fallback);
        return output;
    }

    private static String trailer(JSONObject videos, String title) {
        String firstTrailer = "";
        JSONArray values = videos == null ? null : videos.optJSONArray("results");
        if (values != null) {
            for (int i = 0; i < values.length(); i++) {
                JSONObject video = values.optJSONObject(i);
                if (video == null || !"YouTube".equals(video.optString("site"))) continue;
                if (!"Trailer".equals(video.optString("type"))) continue;
                String url = "https://www.youtube.com/watch?v=" + video.optString("key");
                if ("es".equals(video.optString("iso_639_1"))) return url;
                if (firstTrailer.trim().isEmpty()) firstTrailer = url;
            }
        }
        if (!firstTrailer.trim().isEmpty()) return firstTrailer;
        return "https://www.youtube.com/results?search_query=" + encode(title + " tráiler español");
    }

    private static String providersInSpain(JSONObject root) {
        JSONObject results = root.optJSONObject("results");
        JSONObject spain = results == null ? null : results.optJSONObject("ES");
        if (spain == null) return "";
        Set<String> names = new LinkedHashSet<>();
        addProviderNames(names, spain.optJSONArray("flatrate"));
        addProviderNames(names, spain.optJSONArray("free"));
        addProviderNames(names, spain.optJSONArray("ads"));
        return String.join(", ", names);
    }

    private static void addProviderNames(Set<String> names, JSONArray providers) {
        if (providers == null) return;
        for (int i = 0; i < providers.length() && names.size() < 5; i++) {
            JSONObject provider = providers.optJSONObject(i);
            if (provider != null) names.add(provider.optString("provider_name"));
        }
    }

    private static String networks(JSONArray networks) {
        List<String> names = new ArrayList<>();
        if (networks != null) {
            for (int i = 0; i < networks.length() && names.size() < 4; i++) {
                JSONObject network = networks.optJSONObject(i);
                if (network != null && !network.optString("name").trim().isEmpty()) names.add(network.optString("name"));
            }
        }
        return String.join(", ", names);
    }
}
