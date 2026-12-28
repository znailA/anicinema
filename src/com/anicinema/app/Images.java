package com.anicinema.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** محمّل صور بوسترات مع ذاكرة تخزين مؤقت وضغط تلقائي. */
public final class Images {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(
            (int) (Runtime.getRuntime().maxMemory() / 16)) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Set<String> INFLIGHT = Collections.synchronizedSet(new HashSet<String>());

    public static void load(final ImageView iv, final String url) {
        if (url == null || url.isEmpty()) return;
        Bitmap cached = CACHE.get(url);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        final Integer tag = Integer.valueOf(iv.hashCode());
        iv.setTag(tag);
        iv.setImageBitmap(null);
        if (!INFLIGHT.add(url)) return;
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final Bitmap bm = fetch(url);
                    if (bm != null) {
                        CACHE.put(url, bm);
                        Util.post(new Runnable() {
                            @Override
                            public void run() {
                                if (tag.equals(iv.getTag())) iv.setImageBitmap(bm);
                            }
                        });
                    }
                } catch (Exception ignored) {
                } finally {
                    INFLIGHT.remove(url);
                }
            }
        });
    }

    private static Bitmap fetch(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", Util.UA);
        int code = c.getResponseCode();
        if (code >= 400) {
            c.disconnect();
            return null;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;
        Bitmap bm = BitmapFactory.decodeStream(c.getInputStream(), null, opts);
        c.disconnect();
        if (bm == null) return null;
        // ضغط الصور الكبيرة لتوفير الذاكرة
        int w = bm.getWidth();
        int max = 600;
        if (w > max) {
            int h = bm.getHeight() * max / w;
            Bitmap scaled = Bitmap.createScaledBitmap(bm, max, h, true);
            if (scaled != bm) bm.recycle();
            bm = scaled;
        }
        return bm;
    }

    private Images() {
    }
}
