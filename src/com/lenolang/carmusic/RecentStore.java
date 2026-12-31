package com.lenolang.carmusic;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** 最近播放列表本地持久化（SharedPreferences），最新播放的在最前面，最多保留 50 首。 */
public class RecentStore {
    private static final String PREFS = "carmusic_recent";
    private static final String KEY_RECENT = "recent_v1";
    private static final String SEP = "|";
    public static final int MAX_ITEMS = 50;

    private RecentStore() {}

    public static List<Song> load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_RECENT, "");
        List<Song> list = new ArrayList<Song>();
        if (raw != null && raw.length() > 0) {
            String[] lines = raw.split("\n");
            for (int i = 0; i < lines.length; i++) {
                Song s = parseSong(lines[i]);
                if (s != null && s.rid.length() > 0) {
                    list.add(s);
                }
            }
        }
        return list;
    }

    /** 记录一次播放：去重后插到最前，超过上限截断，并立即落盘。 */
    public static void add(Context ctx, List<Song> list, Song song) {
        if (song == null || song.rid == null || song.rid.length() == 0) {
            return;
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            if (song.rid.equals(list.get(i).rid)) {
                list.remove(i);
            }
        }
        list.add(0, song);
        while (list.size() > MAX_ITEMS) {
            list.remove(list.size() - 1);
        }
        save(ctx, list);
    }

    public static void clear(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_RECENT).commit();
    }

    private static void save(Context ctx, List<Song> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            Song s = list.get(i);
            sb.append(enc(s.rid)).append(SEP)
                    .append(enc(s.name)).append(SEP)
                    .append(enc(s.artist)).append(SEP)
                    .append(enc(s.album)).append(SEP)
                    .append(enc(String.valueOf(s.duration))).append(SEP)
                    .append(enc(s.ext)).append(SEP)
                    .append(enc(s.sizeText));
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_RECENT, sb.toString()).commit();
    }

    private static Song parseSong(String line) {
        if (line == null || line.length() == 0) {
            return null;
        }
        String[] f = line.split("\\" + SEP, -1);
        if (f.length < 3) {
            return null;
        }
        Song s = new Song();
        s.rid = dec(f[0]);
        s.name = dec(f[1]);
        s.artist = dec(f[2]);
        if (f.length > 3) {
            s.album = dec(f[3]);
        }
        if (f.length > 4) {
            try {
                s.duration = Integer.parseInt(dec(f[4]));
            } catch (NumberFormatException e) {
                s.duration = 0;
            }
        }
        if (f.length > 5) {
            s.ext = dec(f[5]);
        }
        if (f.length > 6) {
            s.sizeText = dec(f[6]);
        }
        return s;
    }

    private static String enc(String v) {
        if (v == null) {
            return "";
        }
        try {
            return URLEncoder.encode(v, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }

    private static String dec(String v) {
        if (v == null) {
            return "";
        }
        try {
            return URLDecoder.decode(v, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return v;
        }
    }
}
