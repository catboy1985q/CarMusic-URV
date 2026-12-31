package com.lenolang.carmusic;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** 多个命名歌单的本地持久化（SharedPreferences），并兼容旧版单歌单数据。 */
public class PlaylistStore {
    private static final String PREFS = "carmusic_playlist";
    private static final String KEY_SONGS_V1 = "songs_v1";
    private static final String KEY_PLAYLISTS = "playlists_v2";
    private static final String KEY_ACTIVE = "active_v2";
    private static final String SEP = "|";
    private static final String BLOCK = "===PL===";
    public static final String DEFAULT_NAME = "我的歌单";

    public static final class Playlist {
        public String name;
        public List<Song> songs = new ArrayList<Song>();

        public Playlist(String name) {
            this.name = name;
        }
    }

    public static List<Playlist> loadAll(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_PLAYLISTS, "");
        List<Playlist> list = new ArrayList<Playlist>();
        if (raw != null && raw.length() > 0) {
            String[] blocks = raw.split("\n" + BLOCK + "\n");
            for (String block : blocks) {
                if (block.length() == 0) {
                    continue;
                }
                int nl = block.indexOf('\n');
                String head = nl < 0 ? block : block.substring(0, nl);
                String name = dec(head.trim());
                if (name.length() == 0) {
                    name = DEFAULT_NAME;
                }
                Playlist p = new Playlist(name);
                if (nl >= 0) {
                    String[] lines = block.substring(nl + 1).split("\n");
                    for (String line : lines) {
                        Song s = parseSong(line);
                        if (s != null) {
                            p.songs.add(s);
                        }
                    }
                }
                list.add(p);
            }
        }
        if (list.size() == 0) {
            Playlist def = new Playlist(DEFAULT_NAME);
            String legacy = sp.getString(KEY_SONGS_V1, "");
            if (legacy != null && legacy.length() > 0) {
                for (String line : legacy.split("\n")) {
                    Song s = parseSong(line);
                    if (s != null) {
                        def.songs.add(s);
                    }
                }
            }
            list.add(def);
        }
        return list;
    }

    public static int loadActive(Context ctx, List<Playlist> list) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int idx = sp.getInt(KEY_ACTIVE, 0);
        if (idx < 0 || idx >= list.size()) {
            idx = 0;
        }
        return idx;
    }

    public static void saveAll(Context ctx, List<Playlist> list, int active) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(BLOCK).append('\n');
            }
            Playlist p = list.get(i);
            sb.append(enc(p.name)).append('\n');
            for (Song s : p.songs) {
                sb.append(enc(s.rid)).append(SEP)
                        .append(enc(s.name)).append(SEP)
                        .append(enc(s.artist)).append(SEP)
                        .append(enc(s.album)).append(SEP)
                        .append(enc(String.valueOf(s.duration))).append(SEP)
                        .append(enc(s.ext)).append(SEP)
                        .append(enc(s.sizeText)).append('\n');
            }
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_PLAYLISTS, sb.toString())
                .putInt(KEY_ACTIVE, active).commit();
    }

    public static boolean contains(List<Song> list, String rid) {
        if (rid == null || rid.length() == 0) {
            return false;
        }
        for (Song s : list) {
            if (rid.equals(s.rid)) {
                return true;
            }
        }
        return false;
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
