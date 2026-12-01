package com.abdul.wristboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.window.OnBackInvokedDispatcher;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.TextUtils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int BLUE = 0xffff4b4b, TEAL = 0xffff6b5f, PALE = 0xfffff5f3;
    private LinearLayout page;
    private ScrollView scroll;
    private TextView info;
    private MediaRecorder recorder;
    private MediaPlayer player;
    private File playingFile;
    private File recording;
    private final Set<String> selected = new LinkedHashSet<>();
    private static final class AudioFile {
        final Uri uri; final String name, folder; final long size;
        AudioFile(Uri uri, String name, String folder, long size) { this.uri = uri; this.name = name; this.folder = folder; this.size = size; }
    }

    private boolean handleRotary(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_SCROLL || scroll == null) return false;
        float delta = event.getAxisValue(MotionEvent.AXIS_SCROLL);
        if (delta == 0f) return false;
        scroll.smoothScrollBy(0, Math.round(-delta * dp(42)));
        return true;
    }

    @Override public boolean onGenericMotionEvent(MotionEvent event) {
        return handleRotary(event) || super.onGenericMotionEvent(event);
    }

    private void enableRotaryScrolling() {
        View.OnGenericMotionListener listener = (v, event) -> handleRotary(event);
        scroll.setOnGenericMotionListener(listener);
        page.setOnGenericMotionListener(listener);
    }

    private void handleBack() {
        if (player != null) {
            stopPlayback();
            if (info != null) info.setText("Stopped");
            return;
        }
        finish();
    }

    @Override public void onBackPressed() {
        handleBack();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK
                && event.getAction() == KeyEvent.ACTION_UP && player != null) {
            handleBack();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_OVERLAY, this::handleBack);
        }
        showHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (scroll != null) {
            scroll.postDelayed(() -> scroll.scrollTo(0, 0), 100);
        }
    }
    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    GradientDrawable pill(int color) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(38)); return d; }
    TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    void gap(int height) { TextView v = text("", 1, Color.BLACK, false); page.addView(v, new LinearLayout.LayoutParams(1, dp(height))); }
    Button action(String title, int color, int ink, Runnable run) {
        Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setTextSize(16); b.setTextColor(ink);
        b.setBackground(pill(color)); b.setOnClickListener(v -> run.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(64)); p.bottomMargin = dp(8); page.addView(b, p);
        return b;
    }
    Button compactAction(LinearLayout row, String title, Runnable run) {
        Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setTextSize(12);
        b.setTextColor(PALE); b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(3), 0, dp(3), 0);
        b.setBackground(pill(TEAL)); b.setOnClickListener(v -> run.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), 1);
        p.setMargins(dp(3), 0, dp(3), 0); row.addView(b, p); return b;
    }
    Button soundTile(LinearLayout row, File file, int weight) {
        String label = displayName(file);
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(15); b.setTextColor(Color.WHITE);
        b.setMaxLines(2); b.setEllipsize(TextUtils.TruncateAt.END); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackground(pill(BLUE)); b.setOnClickListener(v -> play(file));
        b.setOnLongClickListener(v -> { new AlertDialog.Builder(this).setTitle(label)
                .setItems(new String[]{"Rename", "Delete"}, (dialog, which) -> {
                    if (which == 0) rename(file); else delete(file);
                }).show(); return true; });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(65), weight);
        p.setMargins(dp(3), 0, dp(3), dp(7)); row.addView(b, p); return b;
    }
    File clips() { File dir = new File(getFilesDir(), "clips"); if (!dir.exists()) dir.mkdirs(); return dir; }
    String displayName(File f) {
        return f.getName().replaceFirst("\\.[^.]+$", "")
                .replaceFirst("^\\d{13}_", "").replaceFirst("_\\d{13}$", "").replace('_', ' ');
    }
    void showHome() {
        scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setSaveEnabled(false); scroll.setBackgroundColor(Color.BLACK);
        page = new LinearLayout(this); page.setPadding(dp(22), dp(4), dp(22), dp(24));
        page.setGravity(Gravity.CENTER_HORIZONTAL); page.setOrientation(LinearLayout.VERTICAL); scroll.addView(page); setContentView(scroll); enableRotaryScrolling();
        scroll.post(() -> scroll.scrollTo(0, 0));
        page.addView(text(new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date()), 18, 0xffd5d6dc, true));
        gap(7); page.addView(text("Soundboard", 21, Color.WHITE, true)); gap(1);
        info = text("Tap to play · hold to edit", 11, 0xffaeb9bd, false); page.addView(info); gap(8);
        LinearLayout tools = new LinearLayout(this); page.addView(tools);
        compactAction(tools, "＋ Files", this::showImport);
        compactAction(tools, "⌕ Find", () -> loadMyinstants(""));
        compactAction(tools, recorder == null ? "● Record" : "■ Stop",
                () -> { if (recorder == null) beginRecording(); else stopRecording(); });
        gap(8);
        File[] files = clips().listFiles(f -> f.isFile() && f.length() > 0);
        if (files == null || files.length == 0) {
            page.addView(text("No sounds yet", 17, Color.WHITE, true)); gap(6);
            page.addView(text("Find one on Myinstants or\nadd audio sent with WearFiles.", 12, 0xffaeb9bd, false)); return;
        }
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (int i = 0; i < files.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            page.addView(row, new LinearLayout.LayoutParams(-1, dp(72)));
            boolean single = files.length == 1 || i == files.length - 1;
            soundTile(row, files[i], single ? 2 : 1);
            if (!single) soundTile(row, files[i + 1], 1);
        }
    }
    void beginRecording() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7); return;
        }
        stopPlayback(); recording = new File(clips(), "Recording_" + System.currentTimeMillis() + ".m4a");
        try {
            recorder = new MediaRecorder(); recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); recorder.setAudioEncodingBitRate(96000);
            recorder.setAudioSamplingRate(44100); recorder.setOutputFile(recording.getAbsolutePath());
            recorder.prepare(); recorder.start(); showHome(); info.setText("Recording… tap Stop when done");
        } catch (Exception ex) { releaseRecorder(); if (recording != null) recording.delete(); info.setText("Could not start recording"); }
    }
    void stopRecording() {
        try { recorder.stop(); } catch (Exception ex) { if (recording != null) recording.delete(); }
        releaseRecorder(); showHome();
    }
    void releaseRecorder() { if (recorder != null) { recorder.release(); recorder = null; } }
    @Override public void onRequestPermissionsResult(int request, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(request, perms, grants);
        if (request == 7 && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) beginRecording();
        if (request == 8 && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) showImport();
    }
    void play(File f) {
        if (player != null && f.equals(playingFile)) { stopPlayback(); info.setText("Stopped"); return; }
        stopPlayback();
        try {
            player = new MediaPlayer(); player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            AudioManager am = (AudioManager)getSystemService(AUDIO_SERVICE);
            for (AudioDeviceInfo device : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                if (device.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) { player.setPreferredDevice(device); break; }
            }
            player.setDataSource(f.getAbsolutePath()); player.setOnCompletionListener(mp -> { stopPlayback(); if (info != null) info.setText("Ready"); });
            player.prepare(); player.start(); playingFile = f; info.setText("Playing " + displayName(f) + " · tap again to stop");
        } catch (Exception ex) { stopPlayback(); info.setText("Could not play this file"); }
    }
    void stopPlayback() { if (player != null) { try { player.stop(); } catch (Exception ignored) { } player.release(); player = null; } playingFile = null; }
    void rename(File f) {
        EditText input = new EditText(this); input.setSingleLine(true); input.setText(displayName(f));
        new AlertDialog.Builder(this).setTitle("Rename sound").setView(input).setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = input.getText().toString().trim().replaceAll("[^a-zA-Z0-9 _-]", "").replace(' ', '_');
                    if (!name.isEmpty()) { String ext = f.getName().replaceFirst("^.*(\\.[^.]+)$", "$1"); f.renameTo(new File(clips(), name + ext)); showHome(); }
                }).show();
    }
    void delete(File f) { new AlertDialog.Builder(this).setTitle("Delete sound?").setMessage(f.getName())
            .setNegativeButton("Cancel", null).setPositiveButton("Delete", (dialog, which) -> { stopPlayback(); f.delete(); showHome(); }).show(); }
    void startPage(String title, String subtitle) {
        scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setSaveEnabled(false); scroll.setBackgroundColor(Color.BLACK);
        page = new LinearLayout(this); page.setPadding(dp(25), dp(8), dp(25), dp(25));
        page.setGravity(Gravity.CENTER_HORIZONTAL); page.setOrientation(LinearLayout.VERTICAL); scroll.addView(page); setContentView(scroll); enableRotaryScrolling();
        scroll.post(() -> scroll.scrollTo(0, 0));
        page.addView(text(new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date()), 20, 0xffd5d6dc, true));
        gap(35); page.addView(text(title, 24, Color.WHITE, true)); gap(8);
        info = text(subtitle, 13, 0xffaeb9bd, false); page.addView(info); gap(18);
    }
    void showImport() {
        selected.clear();
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{permission}, 8); return;
        }
        startPage("Add sounds", "Scanning audio on your watch…");
        new Thread(() -> {
            try { List<AudioFile> files = scanAudio(); runOnUiThread(() -> showImportList(files)); }
            catch (Exception ex) { runOnUiThread(() -> { info.setText("Could not scan audio files"); action("‹  Sounds", TEAL, PALE, this::showHome); }); }
        }, "scan-audio").start();
    }
    List<AudioFile> scanAudio() {
        List<AudioFile> files = new ArrayList<>();
        String[] cols = Build.VERSION.SDK_INT >= 29
                ? new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.RELATIVE_PATH, MediaStore.Audio.Media.SIZE}
                : new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.SIZE};
        try (Cursor c = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols,
                MediaStore.Audio.Media.SIZE + ">0", null, MediaStore.Audio.Media.DATE_ADDED + " DESC")) {
            if (c == null) return files;
            while (c.moveToNext()) {
                long id = c.getLong(0); String name = c.getString(1); String folder = c.getString(2); long size = c.getLong(3);
                // MediaStore.Audio is Android's format-agnostic audio index. Do not
                // filter by filename extension, so every indexed audio format is
                // offered for import and playback compatibility can be tested.
                if (name != null)
                    files.add(new AudioFile(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id), name, folder, size));
            }
        }
        return files;
    }
    void showImportList(List<AudioFile> files) {
        files.sort((a, b) -> Boolean.compare(
                b.folder != null && b.folder.contains("Download/Received"),
                a.folder != null && a.folder.contains("Download/Received")));
        startPage("Add sounds", files.isEmpty() ? "No audio files found" : "Choose clips to add");
        if (files.isEmpty()) {
            page.addView(text("Send audio with WearFiles first.\nCheck its Received folder.", 13, 0xffaeb9bd, false)); gap(18);
        } else {
            Button add = action("Add selected (0)", BLUE, 0xff003941, () -> importSelected(files));
            EditText filter = new EditText(this); filter.setSingleLine(true); filter.setHint("Find a file");
            filter.setTextColor(Color.WHITE); filter.setHintTextColor(0xffaeb9bd);
            page.addView(filter, new LinearLayout.LayoutParams(-1, dp(48)));
            List<Button> rows = new ArrayList<>();
            for (AudioFile file : files) {
                String key = file.uri.toString();
                String subtitle = file.folder == null ? "" : " · " + file.folder.replaceAll("/+$", "");
                Button b = action("□  " + file.name + subtitle, TEAL, PALE, () -> {});
                rows.add(b);
                b.setOnClickListener(v -> {
                    if (!selected.add(key)) selected.remove(key);
                    b.setText((selected.contains(key) ? "☑  " : "□  ") + file.name + subtitle);
                    add.setText("Add selected (" + selected.size() + ")");
                });
            }
            filter.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String term = s.toString().toLowerCase(Locale.ROOT);
                    for (int i = 0; i < files.size(); i++) {
                        AudioFile f = files.get(i);
                        rows.get(i).setVisibility(f.name.toLowerCase(Locale.ROOT).contains(term)
                                || (f.folder != null && f.folder.toLowerCase(Locale.ROOT).contains(term)) ? View.VISIBLE : View.GONE);
                    }
                }
                public void afterTextChanged(Editable e) { }
            });
        }
        action("‹  Sounds", TEAL, PALE, this::showHome);
    }
    void importSelected(List<AudioFile> files) {
        if (selected.isEmpty()) { info.setText("Pick a sound first"); return; }
        info.setText("Adding " + selected.size() + " sound(s)…");
        Set<String> wanted = new LinkedHashSet<>(selected); selected.clear();
        new Thread(() -> {
            int count = 0;
            for (AudioFile file : files) {
                if (!wanted.contains(file.uri.toString())) continue;
                String safe = file.name.replaceAll("[^a-zA-Z0-9._ -]", "_");
                File target = new File(clips(), System.currentTimeMillis() + "_" + safe);
                try (InputStream in = getContentResolver().openInputStream(file.uri); FileOutputStream out = new FileOutputStream(target)) {
                    if (in == null) throw new Exception("File unavailable");
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                    count++;
                } catch (Exception ex) { target.delete(); }
            }
            int added = count;
            runOnUiThread(() -> { showHome(); info.setText("Added " + added + " sound(s)"); });
        }, "import-audio").start();
    }
    void loadMyinstants(String query) {
        startPage("Myinstants", query.isBlank() ? "Loading trending sounds…" : "Searching for “" + query + "”…");
        new Thread(() -> {
            try { List<MyinstantsClient.Sound> sounds = MyinstantsClient.list(query);
                runOnUiThread(() -> showMyinstants(query, sounds, null)); }
            catch (Exception ex) { runOnUiThread(() -> showMyinstants(query, new ArrayList<>(), "Could not load sounds")); }
        }, "myinstants-search").start();
    }
    void showMyinstants(String query, List<MyinstantsClient.Sound> sounds, String error) {
        startPage("Myinstants", error != null ? error : sounds.isEmpty() ? "No sounds found" : "Tap to save on your watch");
        EditText input = new EditText(this); input.setSingleLine(true); input.setHint("Search sounds"); input.setText(query);
        input.setTextColor(Color.WHITE); input.setHintTextColor(0xffaeb9bd);
        page.addView(input, new LinearLayout.LayoutParams(-1, dp(48)));
        action("Search", BLUE, 0xff003941, () -> loadMyinstants(input.getText().toString().trim()));
        if (!query.isBlank()) action("Trending", TEAL, PALE, () -> loadMyinstants(""));
        for (MyinstantsClient.Sound sound : sounds) action("＋  " + sound.name, TEAL, PALE, () -> addMyinstants(sound));
        action("‹  Sounds", TEAL, PALE, this::showHome);
    }
    void addMyinstants(MyinstantsClient.Sound sound) {
        info.setText("Adding " + sound.name + "…");
        new Thread(() -> {
            try { MyinstantsClient.download(sound, clips()); runOnUiThread(() -> { showHome(); info.setText("Added " + sound.name); }); }
            catch (Exception ex) { runOnUiThread(() -> info.setText("Download failed: " + ex.getMessage())); }
        }, "myinstants-download").start();
    }
    @Override protected void onDestroy() { stopPlayback(); releaseRecorder(); super.onDestroy(); }

    // Wear OS can finish the activity directly for a hardware Back press. Never let
    // a MediaPlayer survive that transition, even if the system skips callbacks.
    @Override protected void onStop() { stopPlayback(); super.onStop(); }
}
