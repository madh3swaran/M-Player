package com.mady.mplayer;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Solid Open-Source Multi-Tier Stream & Video Downloader:
 * Direct -> YouTube InnerTube (ANDROID_VR / IOS) -> Vimeo Config -> Dailymotion Metadata ->
 * TikTok (TikWM) -> Twitter/X Syndication -> Reddit JSON -> Cobalt v10 -> Invidious -> Piped -> HTML Scraper.
 */
public final class StreamDownloadHelper {

    public static final class ResolvedMedia {
        public final String streamUrl;
        public final String title;
        public final String sourceTag;
        public final boolean isHls;

        public ResolvedMedia(String streamUrl, String title, String sourceTag, boolean isHls) {
            this.streamUrl = streamUrl;
            this.title = title;
            this.sourceTag = sourceTag;
            this.isHls = isHls;
        }
    }

    public interface ResolveCallback {
        void onResolved(ResolvedMedia media);
        void onFailed(String reason);
    }

    private static final String[] COBALT_ENDPOINTS = {
            "https://api.cobalt.tools/",
            "https://cobalt-api.kwiatekmiki.com/",
            "https://cobalt.api.timelessnesses.me/"
    };

    private static final String[] PIPED_ENDPOINTS = {
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de"
    };

    private static final String[] INVIDIOUS_FALLBACKS = {
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be"
    };

    private static volatile List<String> cachedInvidiousInstances = null;

    private StreamDownloadHelper() {}

    public static final class PlaylistChannel {
        public final String title;
        public final String url;

        public PlaylistChannel(String title, String url) {
            this.title = title;
            this.url = url;
        }
    }

    public interface PlaylistCallback {
        void onParsed(List<PlaylistChannel> channels);
        void onFailed(String reason);
    }

    public static boolean isM3uPlaylistUrl(String url) {
        if (url == null) return false;
        String clean = url.toLowerCase(Locale.US).split("\\?")[0];
        return clean.endsWith(".m3u");
    }

    public static boolean isDirectMediaUrl(String url) {
        if (url == null) return false;
        String low = url.toLowerCase(Locale.US);
        if (low.startsWith("rtsp://") || low.startsWith("rtmp://")
                || low.startsWith("udp://") || low.startsWith("mms://")) {
            return true;
        }
        String clean = low.split("\\?")[0];
        return clean.endsWith(".mp4") || clean.endsWith(".mkv") || clean.endsWith(".webm")
                || clean.endsWith(".m3u8") || clean.endsWith(".mpd") || clean.endsWith(".ts")
                || clean.endsWith(".ism") || clean.endsWith(".isml")
                || clean.endsWith(".avi") || clean.endsWith(".mov") || clean.endsWith(".flv");
    }

    public static void parseM3uPlaylist(String playlistUrl, String userAgent, PlaylistCallback cb) {
        new Thread(() -> {
            try {
                String url = playlistUrl.contains("://") ? playlistUrl : ("https://" + playlistUrl);
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(6500);
                conn.setReadTimeout(9000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent",
                        (userAgent != null && !userAgent.isEmpty()) ? userAgent : "MPlayer/4.0");
                if (conn.getResponseCode() == 200) {
                    String body = readStream(conn);
                    List<PlaylistChannel> channels = new ArrayList<>();
                    String pendingTitle = null;
                    for (String rawLine : body.split("\\r?\\n")) {
                        String line = rawLine.trim();
                        if (line.isEmpty()) continue;
                        if (line.startsWith("#EXTINF:")) {
                            int comma = line.lastIndexOf(',');
                            pendingTitle = (comma >= 0 && comma + 1 < line.length())
                                    ? line.substring(comma + 1).trim()
                                    : "Channel " + (channels.size() + 1);
                        } else if (!line.startsWith("#")) {
                            String title = (pendingTitle != null && !pendingTitle.isEmpty())
                                    ? pendingTitle
                                    : "Channel " + (channels.size() + 1);
                            channels.add(new PlaylistChannel(title, line));
                            pendingTitle = null;
                        }
                    }
                    conn.disconnect();
                    if (!channels.isEmpty()) {
                        cb.onParsed(channels);
                        return;
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {}
            cb.onFailed("No playable channels found in M3U playlist.");
        }).start();
    }

    public static void resolve(String rawUrl, String quality, ResolveCallback cb) {
        new Thread(() -> {
            String url = rawUrl != null ? rawUrl.trim() : "";
            if (url.isEmpty()) {
                cb.onFailed("Enter a valid URL");
                return;
            }
            if (!url.contains("://")) {
                url = "https://" + url;
            }

            if (isDirectMediaUrl(url)) {
                boolean hls = url.toLowerCase(Locale.US).contains(".m3u8");
                String name = Uri.parse(url).getLastPathSegment();
                cb.onResolved(new ResolvedMedia(
                        url,
                        (name != null && !name.isEmpty()) ? name : "Direct Stream",
                        hls ? "Direct HLS" : "Direct Stream",
                        hls));
                return;
            }

            // Tier 1: YouTube InnerTube (ANDROID_VR & IOS) + Invidious + Piped
            String ytId = extractYouTubeId(url);
            if (ytId != null) {
                ResolvedMedia innerRes = tryYouTubeInnerTube(ytId, quality);
                if (innerRes != null) {
                    cb.onResolved(innerRes);
                    return;
                }
                ResolvedMedia invRes = tryInvidious(ytId, quality);
                if (invRes != null) {
                    cb.onResolved(invRes);
                    return;
                }
                ResolvedMedia pipedRes = tryPiped(ytId, quality);
                if (pipedRes != null) {
                    cb.onResolved(pipedRes);
                    return;
                }
            }

            // Tier 2: Vimeo Player Config API
            String vimeoId = extractVimeoId(url);
            if (vimeoId != null) {
                ResolvedMedia vimeoRes = tryVimeo(vimeoId, quality);
                if (vimeoRes != null) {
                    cb.onResolved(vimeoRes);
                    return;
                }
            }

            // Tier 3: Dailymotion Player Metadata API
            String dmId = extractDailymotionId(url);
            if (dmId != null) {
                ResolvedMedia dmRes = tryDailymotion(dmId);
                if (dmRes != null) {
                    cb.onResolved(dmRes);
                    return;
                }
            }

            // Tier 4: TikTok (TikWM open API)
            if (url.toLowerCase(Locale.US).contains("tiktok.com")) {
                ResolvedMedia ttRes = tryTikWm(url);
                if (ttRes != null) {
                    cb.onResolved(ttRes);
                    return;
                }
            }

            // Tier 5: Twitter / X Syndication API
            String tweetId = extractTweetId(url);
            if (tweetId != null) {
                ResolvedMedia xRes = tryTwitterSyndication(tweetId);
                if (xRes != null) {
                    cb.onResolved(xRes);
                    return;
                }
            }

            // Tier 6: Reddit JSON API
            if (url.toLowerCase(Locale.US).contains("reddit.com")) {
                ResolvedMedia rdRes = tryRedditJson(url);
                if (rdRes != null) {
                    cb.onResolved(rdRes);
                    return;
                }
            }

            // Tier 7: Cobalt v10/v11 API (Instagram, Facebook, YouTube, TikTok, X, etc.)
            ResolvedMedia cobaltRes = tryCobalt(url, quality);
            if (cobaltRes != null) {
                cb.onResolved(cobaltRes);
                return;
            }

            // Tier 8: On-device HTML OpenGraph / <video> / .mp4 / .m3u8 scraper
            ResolvedMedia htmlRes = tryHtmlScrape(url);
            if (htmlRes != null) {
                cb.onResolved(htmlRes);
                return;
            }

            cb.onFailed("Could not extract a playable stream from this URL.");
        }).start();
    }

    private static ResolvedMedia tryYouTubeInnerTube(String ytId, String quality) {
        int wantH = parseHeight(quality, 1080);
        String[][] clients = {
                {"ANDROID_VR", "1.65.10", "Oculus", "Quest 3"},
                {"IOS", "17.33.2", "Apple", "iPhone10,4"}
        };
        for (String[] c : clients) {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://www.youtube.com/youtubei/v1/player").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(8000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");

                JSONObject client = new JSONObject();
                client.put("clientName", c[0]);
                client.put("clientVersion", c[1]);
                client.put("deviceMake", c[2]);
                client.put("deviceModel", c[3]);
                client.put("hl", "en");
                if ("ANDROID_VR".equals(c[0])) {
                    client.put("androidSdkVersion", 32);
                } else {
                    client.put("osName", "iOS");
                    client.put("osVersion", "16.7.7");
                }

                JSONObject context = new JSONObject();
                context.put("client", client);

                JSONObject body = new JSONObject();
                body.put("context", context);
                body.put("videoId", ytId);
                body.put("contentCheckOk", true);
                body.put("racyCheckOk", true);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                if (conn.getResponseCode() == 200) {
                    JSONObject json = new JSONObject(readStream(conn));
                    JSONObject details = json.optJSONObject("videoDetails");
                    String title = details != null ? details.optString("title", "YouTube Video") : "YouTube Video";
                    JSONObject sd = json.optJSONObject("streamingData");
                    if (sd != null) {
                        String hls = sd.optString("hlsManifestUrl", "");
                        if (!hls.isEmpty()) {
                            return new ResolvedMedia(hls, title, "YouTube HLS", true);
                        }
                        JSONArray formats = sd.optJSONArray("formats");
                        String bestUrl = "";
                        int bestDiff = Integer.MAX_VALUE;
                        if (formats != null) {
                            for (int i = 0; i < formats.length(); i++) {
                                JSONObject f = formats.getJSONObject(i);
                                String u = f.optString("url", "");
                                int h = f.optInt("height", 360);
                                int diff = Math.abs(h - wantH);
                                if (!u.isEmpty() && diff < bestDiff) {
                                    bestDiff = diff;
                                    bestUrl = u;
                                }
                            }
                        }
                        if (!bestUrl.isEmpty()) {
                            return new ResolvedMedia(bestUrl, title, "YouTube MP4", false);
                        }
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static ResolvedMedia tryTikWm(String targetUrl) {
        try {
            String api = "https://www.tikwm.com/api/?url=" + URLEncoder.encode(targetUrl, "UTF-8");
            HttpURLConnection conn = (HttpURLConnection) new URL(api).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "MPlayer/3.0");
            if (conn.getResponseCode() == 200) {
                JSONObject json = new JSONObject(readStream(conn));
                JSONObject data = json.optJSONObject("data");
                if (data != null) {
                    String play = data.optString("hdplay", data.optString("play", ""));
                    String title = data.optString("title", "TikTok Video");
                    if (title.isEmpty()) title = "TikTok Video";
                    if (!play.isEmpty()) {
                        return new ResolvedMedia(play, title, "TikTok HD", false);
                    }
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    private static ResolvedMedia tryTwitterSyndication(String tweetId) {
        try {
            String api = "https://cdn.syndication.twimg.com/tweet-result?id=" + tweetId + "&token=x";
            HttpURLConnection conn = (HttpURLConnection) new URL(api).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            if (conn.getResponseCode() == 200) {
                JSONObject json = new JSONObject(readStream(conn));
                JSONArray details = json.optJSONArray("mediaDetails");
                if (details != null) {
                    for (int i = 0; i < details.length(); i++) {
                        JSONObject md = details.optJSONObject(i);
                        JSONObject videoInfo = md != null ? md.optJSONObject("video_info") : null;
                        JSONArray variants = videoInfo != null ? videoInfo.optJSONArray("variants") : null;
                        if (variants != null) {
                            String bestUrl = "";
                            int bestBitrate = -1;
                            for (int j = 0; j < variants.length(); j++) {
                                JSONObject v = variants.optJSONObject(j);
                                if (v == null) continue;
                                if (!"video/mp4".equalsIgnoreCase(v.optString("content_type", ""))) continue;
                                int br = v.optInt("bitrate", 0);
                                String u = v.optString("url", "");
                                if (!u.isEmpty() && br > bestBitrate) {
                                    bestBitrate = br;
                                    bestUrl = u;
                                }
                            }
                            if (!bestUrl.isEmpty()) {
                                return new ResolvedMedia(bestUrl, "X Video " + tweetId, "X/Twitter MP4", false);
                            }
                        }
                    }
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    private static ResolvedMedia tryRedditJson(String pageUrl) {
        try {
            String clean = pageUrl.split("\\?")[0];
            if (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);
            HttpURLConnection conn = (HttpURLConnection) new URL(clean + ".json").openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "MPlayer/3.0");
            if (conn.getResponseCode() == 200) {
                JSONArray arr = new JSONArray(readStream(conn));
                JSONObject post = arr.getJSONObject(0).getJSONObject("data")
                        .getJSONArray("children").getJSONObject(0).getJSONObject("data");
                String title = post.optString("title", "Reddit Video");
                JSONObject media = post.optJSONObject("secure_media");
                if (media == null) media = post.optJSONObject("media");
                JSONObject rv = media != null ? media.optJSONObject("reddit_video") : null;
                if (rv != null) {
                    String hls = rv.optString("hls_url", "");
                    String fb = rv.optString("fallback_url", "");
                    if (!hls.isEmpty()) return new ResolvedMedia(hls, title, "Reddit HLS", true);
                    if (!fb.isEmpty()) return new ResolvedMedia(fb, title, "Reddit MP4", false);
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    private static ResolvedMedia tryCobalt(String targetUrl, String quality) {
        String qNum = quality != null ? quality.replaceAll("[^0-9]", "") : "1080";
        if (qNum.isEmpty()) qNum = "1080";
        for (String endpoint : COBALT_ENDPOINTS) {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(8500);
                conn.setDoOutput(true);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "MPlayer/3.0");

                JSONObject body = new JSONObject();
                body.put("url", targetUrl);
                body.put("videoQuality", qNum);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    JSONObject json = new JSONObject(readStream(conn));
                    String status = json.optString("status", "");
                    String outUrl = json.optString("url", "");
                    if (!outUrl.isEmpty() && ("tunnel".equals(status) || "redirect".equals(status) || "stream".equals(status))) {
                        String fname = json.optString("filename", "Stream Video");
                        return new ResolvedMedia(outUrl, fname, "Cobalt v10", outUrl.contains(".m3u8"));
                    }
                    if ("picker".equals(status)) {
                        JSONArray arr = json.optJSONArray("picker");
                        if (arr != null && arr.length() > 0) {
                            String pickUrl = arr.getJSONObject(0).optString("url", "");
                            if (!pickUrl.isEmpty()) {
                                return new ResolvedMedia(pickUrl, "Stream Video", "Cobalt Picker", pickUrl.contains(".m3u8"));
                            }
                        }
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static List<String> getInvidiousInstances() {
        if (cachedInvidiousInstances != null && !cachedInvidiousInstances.isEmpty()) {
            return cachedInvidiousInstances;
        }
        List<String> list = new ArrayList<>();
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://api.invidious.io/instances.json").openConnection();
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("User-Agent", "MPlayer/3.0");
            if (conn.getResponseCode() == 200) {
                JSONArray arr = new JSONArray(readStream(conn));
                for (int i = 0; i < arr.length() && list.size() < 4; i++) {
                    JSONArray entry = arr.optJSONArray(i);
                    if (entry != null && entry.length() >= 2) {
                        JSONObject meta = entry.optJSONObject(1);
                        if (meta != null && meta.optBoolean("api", false)
                                && "https".equalsIgnoreCase(meta.optString("type", ""))) {
                            String uri = meta.optString("uri", "");
                            if (!uri.isEmpty()) list.add(uri);
                        }
                    }
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        list.addAll(Arrays.asList(INVIDIOUS_FALLBACKS));
        cachedInvidiousInstances = list;
        return list;
    }

    private static ResolvedMedia tryInvidious(String ytId, String quality) {
        int wantH = parseHeight(quality, 1080);
        for (String base : getInvidiousInstances()) {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(base + "/api/v1/videos/" + ytId).openConnection();
                conn.setConnectTimeout(5500);
                conn.setReadTimeout(7500);
                conn.setRequestProperty("User-Agent", "MPlayer/3.0");
                if (conn.getResponseCode() == 200) {
                    JSONObject json = new JSONObject(readStream(conn));
                    String title = json.optString("title", "YouTube Stream");
                    String hlsUrl = json.optString("hlsUrl", "");
                    if (!hlsUrl.isEmpty()) {
                        return new ResolvedMedia(hlsUrl, title, "Invidious HLS", true);
                    }
                    JSONArray formats = json.optJSONArray("formatStreams");
                    String bestUrl = "";
                    int bestDiff = Integer.MAX_VALUE;
                    if (formats != null) {
                        for (int i = 0; i < formats.length(); i++) {
                            JSONObject f = formats.getJSONObject(i);
                            String u = f.optString("url", "");
                            int h = parseHeight(f.optString("qualityLabel", f.optString("quality", "720")), 720);
                            int diff = Math.abs(h - wantH);
                            if (!u.isEmpty() && diff < bestDiff) {
                                bestDiff = diff;
                                bestUrl = u;
                            }
                        }
                    }
                    if (!bestUrl.isEmpty()) {
                        return new ResolvedMedia(bestUrl, title, "Invidious MP4", false);
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static ResolvedMedia tryPiped(String ytId, String quality) {
        int wantH = parseHeight(quality, 1080);
        for (String base : PIPED_ENDPOINTS) {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(base + "/streams/" + ytId).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "MPlayer/3.0");
                if (conn.getResponseCode() == 200) {
                    JSONObject json = new JSONObject(readStream(conn));
                    String title = json.optString("title", "YouTube Stream");
                    String hls = json.optString("hls", "");
                    JSONArray streams = json.optJSONArray("videoStreams");
                    String bestMp4 = "";
                    int bestDiff = Integer.MAX_VALUE;
                    if (streams != null) {
                        for (int i = 0; i < streams.length(); i++) {
                            JSONObject s = streams.getJSONObject(i);
                            if (s.optBoolean("videoOnly", true)) continue;
                            String u = s.optString("url", "");
                            int h = s.optInt("height", 720);
                            int diff = Math.abs(h - wantH);
                            if (!u.isEmpty() && diff < bestDiff) {
                                bestDiff = diff;
                                bestMp4 = u;
                            }
                        }
                    }
                    if (!bestMp4.isEmpty()) return new ResolvedMedia(bestMp4, title, "Piped MP4", false);
                    if (!hls.isEmpty()) return new ResolvedMedia(hls, title, "Piped HLS", true);
                }
                conn.disconnect();
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static ResolvedMedia tryVimeo(String vimeoId, String quality) {
        int wantH = parseHeight(quality, 1080);
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://player.vimeo.com/video/" + vimeoId + "/config").openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "MPlayer/3.0");
            if (conn.getResponseCode() == 200) {
                JSONObject json = new JSONObject(readStream(conn));
                String title = "Vimeo Stream";
                JSONObject video = json.optJSONObject("video");
                if (video != null) title = video.optString("title", title);

                JSONObject req = json.optJSONObject("request");
                JSONObject files = req != null ? req.optJSONObject("files") : null;
                if (files != null) {
                    JSONArray prog = files.optJSONArray("progressive");
                    String bestUrl = "";
                    int bestDiff = Integer.MAX_VALUE;
                    if (prog != null) {
                        for (int i = 0; i < prog.length(); i++) {
                            JSONObject p = prog.getJSONObject(i);
                            String u = p.optString("url", "");
                            int h = p.optInt("height", 720);
                            int diff = Math.abs(h - wantH);
                            if (!u.isEmpty() && diff < bestDiff) {
                                bestDiff = diff;
                                bestUrl = u;
                            }
                        }
                    }
                    if (!bestUrl.isEmpty()) return new ResolvedMedia(bestUrl, title, "Vimeo MP4", false);
                    JSONObject hls = files.optJSONObject("hls");
                    JSONObject cdns = hls != null ? hls.optJSONObject("cdns") : null;
                    if (cdns != null) {
                        Iterator<String> keys = cdns.keys();
                        while (keys.hasNext()) {
                            JSONObject cdn = cdns.optJSONObject(keys.next());
                            String u = cdn != null ? cdn.optString("url", "") : "";
                            if (!u.isEmpty()) return new ResolvedMedia(u, title, "Vimeo HLS", true);
                        }
                    }
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    private static ResolvedMedia tryDailymotion(String dmId) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(
                    "https://www.dailymotion.com/player/metadata/video/" + dmId).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "MPlayer/3.0");
            if (conn.getResponseCode() == 200) {
                JSONObject json = new JSONObject(readStream(conn));
                String title = json.optString("title", "Dailymotion Stream");
                JSONObject qualities = json.optJSONObject("qualities");
                JSONArray auto = qualities != null ? qualities.optJSONArray("auto") : null;
                if (auto != null && auto.length() > 0) {
                    String u = auto.getJSONObject(0).optString("url", "");
                    if (!u.isEmpty()) return new ResolvedMedia(u, title, "Dailymotion HLS", true);
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    private static ResolvedMedia tryHtmlScrape(String pageUrl) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(pageUrl).openConnection();
            conn.setConnectTimeout(6500);
            conn.setReadTimeout(8000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
            if (conn.getResponseCode() == 200) {
                String html = readStream(conn);
                String title = extractTitle(html);

                Pattern[] patterns = {
                        Pattern.compile("<meta[^>]+property=[\"']og:video:secure_url[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("<meta[^>]+property=[\"']og:video:url[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("<meta[^>]+property=[\"']og:video[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("<meta[^>]+name=[\"']twitter:player:stream[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("(https?://[^\"'\\s<>]+\\.(?:mp4|m3u8)(?:\\?[^\"'\\s<>]*)?)", Pattern.CASE_INSENSITIVE)
                };
                for (Pattern p : patterns) {
                    Matcher m = p.matcher(html);
                    if (m.find()) {
                        String found = m.group(1).replace("&amp;", "&").replace("\\u0026", "&").replace("\\/", "/");
                        if (found.startsWith("http")) {
                            return new ResolvedMedia(found, title, "Page Extractor", found.toLowerCase(Locale.US).contains(".m3u8"));
                        }
                    }
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {}
        return null;
    }

    public static long startDownload(Context ctx, String mediaUrl, String title) {
        return startDownload(ctx, mediaUrl, title, null, null);
    }

    public static long startDownload(Context ctx, String mediaUrl, String title, String userAgent, String referer) {
        String safeName = (title != null ? title : "MPlayer_Video")
                .replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!safeName.toLowerCase(Locale.US).endsWith(".mp4")
                && !safeName.toLowerCase(Locale.US).endsWith(".mkv")
                && !safeName.toLowerCase(Locale.US).endsWith(".webm")) {
            safeName += ".mp4";
        }

        DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) return -1;

        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(mediaUrl));
        req.setTitle(safeName);
        req.setDescription("Downloading via M Player");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MPlayer/" + safeName);
        req.addRequestHeader("User-Agent", (userAgent != null && !userAgent.trim().isEmpty())
                ? userAgent.trim()
                : "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
        if (referer != null && !referer.trim().isEmpty()) {
            req.addRequestHeader("Referer", referer.trim());
        }
        return dm.enqueue(req);
    }

    private static int parseHeight(String label, int fallback) {
        if (label == null) return fallback;
        Matcher m = Pattern.compile("(\\d{3,4})").matcher(label);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Throwable ignored) {}
        }
        return fallback;
    }

    private static String extractTitle(String html) {
        Matcher m = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(html);
        if (m.find()) {
            String t = m.group(1).replaceAll("\\s+", " ").trim();
            if (!t.isEmpty()) return t;
        }
        return "Web Stream";
    }

    private static String extractYouTubeId(String url) {
        Matcher m = Pattern.compile("(?:v=|youtu\\.be/|shorts/|embed/)([A-Za-z0-9_-]{11})").matcher(url);
        return m.find() ? m.group(1) : null;
    }

    private static String extractVimeoId(String url) {
        Matcher m = Pattern.compile("vimeo\\.com/(?:video/)?(\\d+)").matcher(url);
        return m.find() ? m.group(1) : null;
    }

    private static String extractDailymotionId(String url) {
        Matcher m = Pattern.compile("(?:dailymotion\\.com/video/|dai\\.ly/)([A-Za-z0-9]+)").matcher(url);
        return m.find() ? m.group(1) : null;
    }

    private static String extractTweetId(String url) {
        Matcher m = Pattern.compile("(?:twitter\\.com|x\\.com)/[^/]+/status/(\\d+)").matcher(url);
        return m.find() ? m.group(1) : null;
    }

    private static String readStream(HttpURLConnection conn) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }
}
