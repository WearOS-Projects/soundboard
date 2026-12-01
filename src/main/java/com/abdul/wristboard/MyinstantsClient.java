package com.abdul.wristboard;

import android.text.Html;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MyinstantsClient {
    static final class Sound {
        final String name, path;
        Sound(String name, String path) { this.name = name; this.path = path; }
    }
    private static final String BASE = "https://www.myinstants.com";
    private static final Pattern ITEM = Pattern.compile("(?s)<button[^>]+onclick=\"play\\('([^']+)'[^>]*>.*?<a[^>]+class=\"instant-link[^\"]*\"[^>]*>(.*?)</a>");
    static List<Sound> list(String query) throws Exception {
        String url = query.isBlank() ? BASE + "/" : BASE + "/en/search/?name=" + URLEncoder.encode(query, "UTF-8");
        HttpURLConnection conn = open(url);
        try (InputStream in = conn.getInputStream()) {
            byte[] bytes = readLimited(in, 1_500_000);
            String html = new String(bytes, StandardCharsets.UTF_8);
            Matcher m = ITEM.matcher(html); List<Sound> sounds = new ArrayList<>();
            while (m.find() && sounds.size() < 30) {
                String path = m.group(1); if (!path.startsWith("/media/sounds/")) continue;
                String name = Html.fromHtml(m.group(2).replaceAll("<[^>]*>", ""), Html.FROM_HTML_MODE_LEGACY).toString().trim();
                if (!name.isEmpty()) sounds.add(new Sound(name, path));
            }
            return sounds;
        } finally { conn.disconnect(); }
    }
    static File download(Sound sound, File folder) throws Exception {
        if (!sound.path.startsWith("/media/sounds/") || sound.path.contains("..")) throw new Exception("Invalid sound URL");
        String name = sound.name.replaceAll("[^a-zA-Z0-9 _-]", "").trim().replace(' ', '_');
        if (name.isEmpty()) name = "Sound";
        String ext = sound.path.toLowerCase().endsWith(".ogg") ? ".ogg" : ".mp3";
        File target = new File(folder, name + "_" + System.currentTimeMillis() + ext);
        File temp = new File(folder, ".download-" + System.nanoTime());
        HttpURLConnection conn = open(BASE + sound.path);
        try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buf = new byte[8192]; int n, total = 0;
            while ((n = in.read(buf)) != -1) {
                total += n; if (total > 20_000_000) throw new Exception("Sound is too large");
                out.write(buf, 0, n);
            }
            if (total < 128) throw new Exception("Empty audio file");
        } catch (Exception ex) { temp.delete(); throw ex; }
        finally { conn.disconnect(); }
        if (!temp.renameTo(target)) { temp.delete(); throw new Exception("Could not save sound"); }
        return target;
    }
    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Wear OS) Soundboard/0.3");
        c.setRequestProperty("Accept", "text/html,audio/mpeg,*/*");
        c.connect(); if (c.getResponseCode() != 200) throw new Exception("Myinstants returned " + c.getResponseCode());
        return c;
    }
    private static byte[] readLimited(InputStream in, int max) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) != -1) { if (out.size() + n > max) throw new Exception("Page too large"); out.write(buf, 0, n); }
        return out.toByteArray();
    }
}
