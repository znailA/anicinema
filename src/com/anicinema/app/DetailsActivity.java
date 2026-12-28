package com.anicinema.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** شاشة التفاصيل: معلومات الأنمي + تشغيل الحلقات من مصادر البث. */
public class DetailsActivity extends Activity {

    private int id;
    private AniList.Anime anime;

    private ProgressBar progress;
    private TextView errorTv;
    private Button retryBtn;
    private View contentBox;

    private ImageView poster;
    private TextView titleTv;
    private TextView englishTv;
    private TextView metaTv;
    private TextView descTv;
    private TextView genresTv;
    private TextView epsLabel;
    private LinearLayout episodesBox;
    private Button btnSite;
    private Button btnCrunchy;
    private Button btnCopy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        id = getIntent().getIntExtra("id", 0);
        if (id <= 0) {
            finish();
            return;
        }

        progress = (ProgressBar) findViewById(R.id.progress);
        errorTv = (TextView) findViewById(R.id.errorTv);
        retryBtn = (Button) findViewById(R.id.retryBtn);
        contentBox = findViewById(R.id.contentBox);
        poster = (ImageView) findViewById(R.id.poster);
        titleTv = (TextView) findViewById(R.id.titleTv);
        englishTv = (TextView) findViewById(R.id.englishTv);
        metaTv = (TextView) findViewById(R.id.metaTv);
        descTv = (TextView) findViewById(R.id.descTv);
        genresTv = (TextView) findViewById(R.id.genresTv);
        epsLabel = (TextView) findViewById(R.id.epsLabel);
        episodesBox = (LinearLayout) findViewById(R.id.episodesBox);
        btnSite = (Button) findViewById(R.id.btnSite);
        btnCrunchy = (Button) findViewById(R.id.btnCrunchy);
        btnCopy = (Button) findViewById(R.id.btnCopy);

        retryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });
        btnSite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (anime == null) return;
                PlayerActivity.open(DetailsActivity.this, siteSearchUrl());
            }
        });
        btnCrunchy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (anime == null) return;
                if (anime.streams.isEmpty()) {
                    Toast.makeText(DetailsActivity.this, R.string.no_streams, Toast.LENGTH_SHORT).show();
                } else {
                    PlayerActivity.open(DetailsActivity.this, anime.streams.get(0).url);
                }
            }
        });
        btnCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyLink();
            }
        });

        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        errorTv.setVisibility(View.GONE);
        retryBtn.setVisibility(View.GONE);
        contentBox.setVisibility(View.GONE);

        AniList.detail(id, new Util.Callback<AniList.Anime>() {
            @Override
            public void onResult(AniList.Anime result) {
                progress.setVisibility(View.GONE);
                if (result.id <= 0) {
                    errorTv.setText(R.string.err_generic);
                    errorTv.setVisibility(View.VISIBLE);
                    retryBtn.setVisibility(View.VISIBLE);
                    return;
                }
                populate(result);
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                errorTv.setText(R.string.err_network);
                errorTv.setVisibility(View.VISIBLE);
                retryBtn.setVisibility(View.VISIBLE);
            }
        });
    }

    private void populate(AniList.Anime a) {
        anime = a;
        contentBox.setVisibility(View.VISIBLE);

        Images.load(poster, a.cover);

        boolean romajiEmpty = a.romaji == null || a.romaji.trim().isEmpty();
        titleTv.setText(romajiEmpty ? a.english : a.romaji);
        boolean englishSame = a.english != null && a.english.equals(a.romaji);
        englishTv.setText((romajiEmpty || englishSame || a.english == null || a.english.trim().isEmpty())
                ? "" : a.english);

        metaTv.setText(buildMeta(a));
        descTv.setText(Util.stripHtml(a.description).isEmpty() ? "لا يوجد وصف." : Util.stripHtml(a.description));
        genresTv.setText(a.genres.isEmpty() ? "" : "التصنيفات: " + Util.join(a.genres, " · "));

        episodesBox.removeAllViews();
        if (!a.streams.isEmpty()) {
            epsLabel.setVisibility(View.VISIBLE);
            for (AniList.StreamLink s : a.streams) {
                episodesBox.addView(episodeButton(s));
            }
        } else {
            epsLabel.setVisibility(View.GONE);
        }
    }

    private Button episodeButton(final AniList.StreamLink s) {
        Button b = new Button(this);
        b.setBackgroundResource(R.drawable.bg_btn_ghost);
        b.setTextColor(getResources().getColor(R.color.text));
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        String label = s.title;
        if (s.site != null && !s.site.isEmpty()) label += "  ·  " + s.site;
        b.setText(label);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(6);
        b.setLayoutParams(p);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PlayerActivity.open(DetailsActivity.this, s.url);
            }
        });
        return b;
    }

    private String buildMeta(AniList.Anime a) {
        List<String> parts = new ArrayList<String>();
        if (a.score > 0) parts.add("★ " + a.score + "%");
        if (a.episodes > 0) parts.add(a.episodes + " حلقة");
        if (a.format != null && !a.format.isEmpty()) parts.add(a.format);
        parts.add(statusArabic(a.status));
        if (a.year > 0) parts.add(String.valueOf(a.year));
        return Util.join(parts, " · ");
    }

    private String statusArabic(String st) {
        if (st == null) return "";
        if (st.equals("FINISHED")) return "منتهي";
        if (st.equals("RELEASING")) return "يُعرض الآن";
        if (st.equals("NOT_YET_RELEASED")) return "قريباً";
        if (st.equals("CANCELLED")) return "ملغي";
        return st;
    }

    private String siteSearchUrl() {
        String base = getSharedPreferences("app", MODE_PRIVATE).getString("site_base", "https://gogoanime3.co");
        try {
            return base + "/search.html?keyword=" + URLEncoder.encode(anime.title(), "UTF-8");
        } catch (Exception e) {
            return base;
        }
    }

    private void copyLink() {
        if (anime == null) return;
        String link = anime.streams.isEmpty() ? siteSearchUrl() : anime.streams.get(0).url;
        String text = anime.title() + "\n" + link;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("anime", text));
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
