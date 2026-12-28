package com.anicinema.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** عميل واجهة AniList العامة (GraphQL) — الكتالوج والبحث والتفاصيل. */
public final class AniList {

    public static final String ENDPOINT = "https://graphql.anilist.co";

    private static final String FIELDS =
            "id title{romaji english} coverImage{large extraLarge} averageScore episodes format seasonYear popularity";

    public static class StreamLink {
        public String title;
        public String url;
        public String site;

        StreamLink(String title, String url, String site) {
            this.title = title == null ? "" : title;
            this.url = url == null ? "" : url;
            this.site = site == null ? "" : site;
        }
    }

    public static class Anime {
        public int id;
        public String romaji = "";
        public String english = "";
        public String cover = "";
        public int score;
        public int episodes;
        public String format = "";
        public int year;
        public int popularity;
        public String status = "";
        public String description = "";
        public List<String> genres = new ArrayList<>();
        public List<StreamLink> streams = new ArrayList<>();

        /** أفضل عنوان للعرض والبحث. */
        public String title() {
            if (english != null && !english.trim().isEmpty()) return english.trim();
            return romaji.trim();
        }
    }

    private AniList() {
    }

    public static void trending(final Util.Callback<List<Anime>> cb) {
        query("query{ Page(perPage: 30){ media(type: ANIME, sort: TRENDING_DESC, isAdult: false){ " + FIELDS + " } } }",
                null, listCb(cb));
    }

    public static void search(String q, final Util.Callback<List<Anime>> cb) {
        try {
            JSONObject vars = new JSONObject();
            vars.put("q", q == null ? "" : q);
            query("query($q: String){ Page(perPage: 30){ media(type: ANIME, search: $q, isAdult: false){ " + FIELDS + " } } }",
                    vars, listCb(cb));
        } catch (Exception e) {
            Util.post(new Runnable() {
                @Override
                public void run() {
                    cb.onError(e.getMessage() == null ? "error" : e.getMessage());
                }
            });
        }
    }

    public static void detail(int id, final Util.Callback<Anime> cb) {
        try {
            JSONObject vars = new JSONObject();
            vars.put("id", id);
            query("query($id: Int){ Media(id: $id, type: ANIME){ " + FIELDS + " description status genres"
                    + " streamingEpisodes{ title url site } } }", vars, new Util.Callback<String>() {
                @Override
                public void onResult(String body) {
                    cb.onResult(parseDetail(body));
                }

                @Override
                public void onError(String message) {
                    cb.onError(message);
                }
            });
        } catch (Exception e) {
            Util.post(new Runnable() {
                @Override
                public void run() {
                    cb.onError(e.getMessage() == null ? "error" : e.getMessage());
                }
            });
        }
    }

    private static Util.Callback<String> listCb(final Util.Callback<List<Anime>> cb) {
        return new Util.Callback<String>() {
            @Override
            public void onResult(String body) {
                cb.onResult(parseList(body));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        };
    }

    private static void query(String q, JSONObject vars, final Util.Callback<String> cb) {
        Util.runAsync(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("query", q);
                    if (vars != null) body.put("variables", vars);
                    final String out = Util.httpPost(ENDPOINT, body.toString(), null);
                    Util.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onResult(out);
                        }
                    });
                } catch (final Exception e) {
                    Util.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onError(e.getMessage() == null ? "network error" : e.getMessage());
                        }
                    });
                }
            }
        });
    }

    static List<Anime> parseList(String body) {
        List<Anime> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(body);
            if (root.has("errors")) throw new RuntimeException("API errors: " + root.getJSONArray("errors").toString());
            JSONObject data = root.optJSONObject("data");
            if (data == null) return out;
            JSONObject page = data.optJSONObject("Page");
            if (page == null) return out;
            JSONArray media = page.optJSONArray("media");
            if (media == null) return out;
            for (int i = 0; i < media.length(); i++) out.add(parseMedia(media.getJSONObject(i)));
        } catch (Exception e) {
            // يعاد قائمة فارغة عند خطأ تحليل
        }
        return out;
    }

    private static Anime parseDetail(String body) {
        Anime a = new Anime();
        try {
            JSONObject root = new JSONObject(body);
            if (root.has("errors")) throw new RuntimeException("API errors");
            JSONObject media = root.optJSONObject("data").optJSONObject("Media");
            if (media != null) a = parseMedia(media);
        } catch (Exception ignored) {
        }
        return a;
    }

    private static Anime parseMedia(JSONObject m) {
        Anime a = new Anime();
        a.id = m.optInt("id");
        JSONObject t = m.optJSONObject("title");
        if (t != null) {
            a.romaji = t.optString("romaji");
            a.english = t.optString("english");
        }
        JSONObject c = m.optJSONObject("coverImage");
        if (c != null) {
            a.cover = c.optString("large");
            if (a.cover == null || a.cover.isEmpty()) a.cover = c.optString("extraLarge");
        }
        a.score = m.optInt("averageScore");
        a.episodes = m.optInt("episodes");
        a.format = m.optString("format");
        a.year = m.optInt("seasonYear");
        a.popularity = m.optInt("popularity");
        a.status = m.optString("status");
        a.description = m.optString("description");
        JSONArray g = m.optJSONArray("genres");
        if (g != null) {
            for (int i = 0; i < g.length(); i++) a.genres.add(g.optString(i));
        }
        JSONArray s = m.optJSONArray("streamingEpisodes");
        if (s != null) {
            for (int i = 0; i < s.length(); i++) {
                JSONObject e = s.optJSONObject(i);
                if (e != null) {
                    a.streams.add(new StreamLink(e.optString("title"), e.optString("url"), e.optString("site")));
                }
            }
        }
        return a;
    }
}
