package com.anicinema.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** الشاشة الرئيسية: الأنمي الرائج + البحث عن الأنمي. */
public class MainActivity extends Activity {

    private EditText searchBox;
    private ListView list;
    private ProgressBar progress;
    private TextView emptyText;

    private final List<AniList.Anime> items = new ArrayList<AniList.Anime>();
    private AnimeAdapter adapter;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        searchBox = (EditText) findViewById(R.id.searchBox);
        Button btnSearch = (Button) findViewById(R.id.btnSearch);
        Button btnSettings = (Button) findViewById(R.id.btnSettings);
        list = (ListView) findViewById(R.id.list);
        progress = (ProgressBar) findViewById(R.id.progress);
        emptyText = (TextView) findViewById(R.id.emptyText);

        adapter = new AnimeAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= items.size()) return;
                AniList.Anime a = items.get(position);
                Intent i = new Intent(MainActivity.this, DetailsActivity.class);
                i.putExtra("id", a.id);
                startActivity(i);
            }
        });

        searchBox.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    doSearch();
                    return true;
                }
                return false;
            }
        });
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doSearch();
            }
        });
        btnSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });

        loadTrending();
    }

    private void doSearch() {
        String q = searchBox.getText().toString().trim();
        if (q.isEmpty()) {
            loadTrending();
            return;
        }
        runQuery(true, q);
    }

    private void loadTrending() {
        runQuery(false, null);
    }

    private void runQuery(final boolean isSearch, final String q) {
        if (busy) return;
        busy = true;
        progress.setVisibility(View.VISIBLE);
        emptyText.setVisibility(View.GONE);

        Util.Callback<List<AniList.Anime>> cb = new Util.Callback<List<AniList.Anime>>() {
            @Override
            public void onResult(List<AniList.Anime> result) {
                busy = false;
                progress.setVisibility(View.GONE);
                items.clear();
                items.addAll(result);
                adapter.notifyDataSetChanged();
                if (items.isEmpty()) {
                    emptyText.setText(isSearch ? getString(R.string.no_results) : getString(R.string.err_network));
                    emptyText.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                busy = false;
                progress.setVisibility(View.GONE);
                if (items.isEmpty()) {
                    emptyText.setText(R.string.err_network);
                    emptyText.setVisibility(View.VISIBLE);
                }
            }
        };

        if (isSearch) {
            AniList.search(q, cb);
        } else {
            AniList.trending(cb);
        }
    }

    private void showSettings() {
        LinearLayout lp = new LinearLayout(this);
        lp.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(18 * getResources().getDisplayMetrics().density);
        lp.setPadding(pad, pad, pad, 0);

        final EditText site = new EditText(this);
        site.setText(getSiteBase());
        site.setHint(R.string.site_url_hint);
        site.setTextColor(getResources().getColor(android.R.color.black));
        lp.addView(site);

        TextView info = new TextView(this);
        info.setText(R.string.about_text);
        info.setTextSize(12);
        info.setTextColor(getResources().getColor(android.R.color.darker_gray));
        info.setPadding(0, 16, 0, 8);
        lp.addView(info);

        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_site)
                .setView(lp)
                .setPositiveButton("حفظ", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String v = site.getText().toString().trim().replaceAll("/+$", "");
                        getSharedPreferences("app", MODE_PRIVATE).edit().putString("site_base", v).apply();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String getSiteBase() {
        return getSharedPreferences("app", MODE_PRIVATE).getString("site_base", "https://gogoanime3.co");
    }

    private class AnimeAdapter extends BaseAdapter {

        class Holder {
            ImageView poster;
            TextView title;
            TextView sub;
            TextView score;
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return items.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Holder h;
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_anime, parent, false);
                h = new Holder();
                h.poster = (ImageView) convertView.findViewById(R.id.itemPoster);
                h.title = (TextView) convertView.findViewById(R.id.itemTitle);
                h.sub = (TextView) convertView.findViewById(R.id.itemSub);
                h.score = (TextView) convertView.findViewById(R.id.itemScore);
                convertView.setTag(h);
            } else {
                h = (Holder) convertView.getTag();
            }

            AniList.Anime a = items.get(position);
            h.title.setText(a.title());
            h.sub.setText(metaOf(a));
            h.score.setText("★ " + (a.score > 0 ? a.score + "%" : getString(R.string.score_none)));
            Images.load(h.poster, a.cover);
            return convertView;
        }
    }

    private String metaOf(AniList.Anime a) {
        List<String> parts = new ArrayList<String>();
        if (a.year > 0) parts.add(String.valueOf(a.year));
        if (a.format != null && !a.format.isEmpty()) parts.add(a.format);
        if (a.episodes > 0) parts.add(a.episodes + " حلقة");
        return Util.join(parts, " · ");
    }
}
