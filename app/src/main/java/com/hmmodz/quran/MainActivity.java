package com.hmmodz.quran;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import org.json.*;

public class MainActivity extends Activity {
    static final String API = "https://api.quran.com/api/v4";
    static final String TR = "https://raw.githubusercontent.com/AlfaazPlus/QuranApp/master/inventory/translations/in/in_ministry.json";
    static final String[] TEMA = {"Zamrud", "Lapis", "Senja", "Malam"};
    static final int[][] WARNA = {{0xff0d6e66, 0xff1c3f91}, {0xff263a9b, 0xff5a2a82}, {0xff8a3b52, 0xff2d2a63}, {0xff101820, 0xff000000}};

    final ExecutorService io = Executors.newSingleThreadExecutor(), unduhan = Executors.newSingleThreadExecutor();
    SharedPreferences pref;
    LinearLayout isi;
    TextView status;
    JSONArray surah;
    JSONObject terjemahan;
    Typeface arab;
    MediaPlayer player;
    int layar, buka;
    boolean sibuk;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        pref = getSharedPreferences("ui", 0);
        arab = Typeface.createFromAsset(getAssets(), "arab.ttf");
        LinearLayout akar = kolom();
        akar.setPadding(dp(12), dp(8), dp(12), 0);
        LinearLayout atas = baris();
        atas.addView(tombol("Daftar surah", v -> daftar()), bobot());
        atas.addView(tombol("Tampilan", v -> pengaturan()), bobot());
        akar.addView(atas);
        status = teks("", 14);
        akar.addView(status);
        ScrollView gulir = new ScrollView(this);
        isi = kolom();
        gulir.addView(isi);
        akar.addView(gulir, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(akar);
        latar();
        muatDaftar();
    }

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    LinearLayout kolom() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout baris() { return new LinearLayout(this); }
    LinearLayout.LayoutParams bobot() { return new LinearLayout.LayoutParams(0, -2, 1); }
    TextView teks(String s, int sp) { TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(Color.WHITE); t.setPadding(0, dp(4), 0, dp(4)); return t; }
    GradientDrawable kaca() {
        int a = pref.getInt("kaca", 35);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.argb(a + 35, 255, 255, 255), Color.argb(a, 255, 255, 255), Color.argb(a + 12, 255, 255, 255)});
        g.setCornerRadius(dp(pref.getInt("sudut", 22)));
        g.setStroke(dp(1), 0x66ffffff);
        return g;
    }
    Button tombol(String s, View.OnClickListener k) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setBackground(kaca()); b.setOnClickListener(k); return b; }
    LinearLayout kartu() {
        LinearLayout k = kolom();
        k.setBackground(kaca());
        k.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        isi.addView(k, p);
        return k;
    }
    void latar() {
        int[] w = WARNA[pref.getInt("tema", 0)];
        getWindow().setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR, w));
        getWindow().setStatusBarColor(w[0]);
        getWindow().setNavigationBarColor(w[1]);
    }

    File file(String nama) { return new File(getFilesDir(), nama); }
    File ambil(String url, String nama) throws IOException {
        File f = file(nama);
        if (f.exists()) return f;
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        File tmp = file(nama + ".tmp");
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            if (!tmp.renameTo(f)) throw new IOException("Gagal menyimpan");
        } finally { c.disconnect(); }
        return f;
    }
    JSONObject json(String url, String nama) throws Exception {
        File f = ambil(url, nama);
        byte[] b = new byte[(int) f.length()];
        try (DataInputStream in = new DataInputStream(new FileInputStream(f))) { in.readFully(b); }
        return new JSONObject(new String(b, "UTF-8"));
    }
    JSONObject teksArab(int n) throws Exception { return json(API + "/quran/verses/uthmani?chapter_number=" + n, "s" + n + ".json"); }
    synchronized JSONObject terjemah() throws Exception { if (terjemahan == null) terjemahan = json(TR, "id.json"); return terjemahan; }
    static String namaAudio(int n, int a) { return String.format(java.util.Locale.US, "%03d%03d.mp3", n, a); }
    static String urlAudio(int n, int a) { return "https://everyayah.com/data/Alafasy_128kbps/" + namaAudio(n, a); }

    void muatDaftar() {
        status.setText("Memuat daftar surah...");
        io.execute(() -> {
            try {
                JSONArray hasil = json(API + "/chapters?language=id", "daftar.json").getJSONArray("chapters");
                runOnUiThread(() -> { surah = hasil; daftar(); });
            } catch (Exception e) { runOnUiThread(() -> status.setText("Gagal memuat. Sambungkan internet, lalu tekan Daftar surah.")); }
        });
    }

    void bersih() { layar++; buka = 0; isi.removeAllViews(); status.setText(""); }

    void daftar() {
        stop();
        if (surah == null) { muatDaftar(); return; }
        bersih();
        EditText cari = new EditText(this);
        cari.setHint("Cari surah");
        cari.setSingleLine();
        cari.setTextColor(Color.WHITE);
        cari.setHintTextColor(0xbbffffff);
        isi.addView(cari);
        isi.addView(tombol("Unduh semua surah", v -> unduh(1, 114)));
        int terakhir = pref.getInt("terakhir", 0);
        if (terakhir > 0) isi.addView(tombol("Lanjutkan surah " + terakhir, v -> baca(terakhir)));
        final View[] item = new View[surah.length()];
        for (int i = 0; i < surah.length(); i++) {
            JSONObject s = surah.optJSONObject(i);
            int n = s.optInt("id");
            LinearLayout k = kartu();
            k.addView(teks(n + ". " + s.optString("name_simple") + " (" + s.optInt("verses_count") + " ayat)", 17));
            k.setOnClickListener(v -> baca(n));
            item[i] = k;
        }
        cari.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) {}
            public void onTextChanged(CharSequence q, int a, int b, int c) {
                for (int i = 0; i < item.length; i++) {
                    JSONObject s = surah.optJSONObject(i);
                    boolean cocok = (s.optInt("id") + " " + s.optString("name_simple")).toLowerCase().contains(q.toString().toLowerCase());
                    item[i].setVisibility(cocok ? View.VISIBLE : View.GONE);
                }
            }
        });
    }

    void baca(int n) {
        bersih();
        buka = n;
        int tiket = layar;
        status.setText("Memuat...");
        io.execute(() -> {
            try {
                JSONArray ayat = teksArab(n).getJSONArray("verses");
                JSONArray arti = terjemah().getJSONArray("suras").getJSONObject(n - 1).getJSONArray("ayas");
                runOnUiThread(() -> { if (tiket == layar) tampil(n, ayat, arti); });
            } catch (Exception e) { runOnUiThread(() -> { if (tiket == layar) status.setText("Surah belum diunduh dan internet tidak tersambung."); }); }
        });
    }

    void tampil(int n, JSONArray ayat, JSONArray arti) {
        status.setText("");
        pref.edit().putInt("terakhir", n).apply();
        int total = ayat.length();
        LinearLayout menu = baris();
        menu.addView(tombol("Putar", v -> putar(n, 1, total, true)), bobot());
        menu.addView(tombol("Stop", v -> stop()), bobot());
        menu.addView(tombol("Unduh", v -> unduh(n, n)), bobot());
        isi.addView(menu);
        for (int i = 0; i < total; i++) {
            int a = i + 1;
            LinearLayout k = kartu();
            TextView ar = teks(ayat.optJSONObject(i).optString("text_uthmani"), pref.getInt("arab", 30));
            ar.setTypeface(arab);
            ar.setTextDirection(View.TEXT_DIRECTION_RTL);
            ar.setGravity(Gravity.RIGHT);
            k.addView(ar, new LinearLayout.LayoutParams(-1, -2));
            if (pref.getBoolean("terj", true)) k.addView(teks(arti.optJSONObject(i).optString("translation").replaceAll("<fn[^>]*>.*?</fn>", ""), pref.getInt("latin", 16)));
            k.addView(tombol("Putar ayat " + a, v -> putar(n, a, total, false)));
        }
    }

    void stop() { if (player != null) { player.release(); player = null; } }

    void putar(int n, int a, int total, boolean lanjut) {
        stop();
        player = new MediaPlayer();
        try {
            File f = file(namaAudio(n, a));
            player.setDataSource(f.exists() ? f.getPath() : urlAudio(n, a));
            player.setOnPreparedListener(MediaPlayer::start);
            player.setOnCompletionListener(m -> { if (lanjut && a < total) putar(n, a + 1, total, true); });
            player.setOnErrorListener((m, x, y) -> { status.setText("Audio gagal diputar. Periksa internet atau unduh dulu."); return true; });
            player.prepareAsync();
        } catch (Exception e) { status.setText("Audio gagal diputar."); }
    }

    void unduh(int dari, int sampai) {
        if (sibuk) { status.setText("Masih ada unduhan yang berjalan."); return; }
        sibuk = true;
        boolean audio = pref.getBoolean("audio", false);
        unduhan.execute(() -> {
            String hasil = "Tersimpan. Bisa dibaca offline.";
            try {
                terjemah();
                for (int n = dari; n <= sampai && !isDestroyed(); n++) {
                    int total = teksArab(n).getJSONArray("verses").length();
                    lapor("Mengunduh surah " + n + "...");
                    for (int a = 1; audio && a <= total && !isDestroyed(); a++) {
                        lapor("Surah " + n + ": audio " + a + "/" + total);
                        ambil(urlAudio(n, a), namaAudio(n, a));
                    }
                }
            } catch (Exception e) { hasil = "Unduhan berhenti. Periksa internet dan ruang penyimpanan, lalu ulangi."; }
            lapor(hasil);
            runOnUiThread(() -> sibuk = false);
        });
    }
    void lapor(String s) { runOnUiThread(() -> status.setText(s)); }

    void pengaturan() {
        stop();
        bersih();
        LinearLayout k = kartu();
        k.addView(tombol("Tema: " + TEMA[pref.getInt("tema", 0)], v -> {
            pref.edit().putInt("tema", (pref.getInt("tema", 0) + 1) % TEMA.length).apply();
            latar();
            pengaturan();
        }));
        geser(k, "Ketebalan kaca", "kaca", 10, 110, 35);
        geser(k, "Lengkung sudut", "sudut", 4, 36, 22);
        geser(k, "Ukuran Arab", "arab", 24, 52, 30);
        geser(k, "Ukuran terjemahan", "latin", 13, 24, 16);
        saklar(k, "Tampilkan terjemahan", "terj", true);
        saklar(k, "Unduh audio juga (ukuran besar)", "audio", false);
    }
    void geser(LinearLayout k, String label, String kunci, int min, int max, int awal) {
        TextView t = teks(label + ": " + pref.getInt(kunci, awal), 15);
        SeekBar s = new SeekBar(this);
        s.setMax(max - min);
        s.setProgress(pref.getInt(kunci, awal) - min);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int p, boolean user) { pref.edit().putInt(kunci, p + min).apply(); t.setText(label + ": " + (p + min)); }
            public void onStartTrackingTouch(SeekBar x) {}
            public void onStopTrackingTouch(SeekBar x) { k.setBackground(kaca()); }
        });
        k.addView(t);
        k.addView(s);
    }
    void saklar(LinearLayout k, String label, String kunci, boolean awal) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(Color.WHITE);
        s.setChecked(pref.getBoolean(kunci, awal));
        s.setOnCheckedChangeListener((x, on) -> pref.edit().putBoolean(kunci, on).apply());
        k.addView(s);
    }

    @Override public void onBackPressed() { if (buka != 0 || isi.getChildCount() == 1) daftar(); else super.onBackPressed(); }
    @Override protected void onDestroy() { stop(); io.shutdownNow(); unduhan.shutdownNow(); super.onDestroy(); }
}
