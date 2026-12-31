package com.lenolang.carmusic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 发现页数据源：基于已验证稳定的酷我搜索接口构建榜单/热歌分类与心动电台，
 * 不依赖需要签名或已退役的排行榜 API。
 */
public final class DiscoverStore {
    /** [显示名, 搜索关键词] —— 关键词经实测返回热度相关歌曲。 */
    public static final String[][] CHARTS = new String[][] {
            { "热歌榜", "热歌" },
            { "新歌速递", "新歌" },
            { "华语流行", "华语流行" },
            { "经典怀旧", "经典" },
            { "摇滚", "摇滚" },
            { "民谣", "民谣" },
            { "电子", "电子" },
            { "古风", "古风" }
    };

    private DiscoverStore() {}

    public static String chartKeyword(String label) {
        for (int i = 0; i < CHARTS.length; i++) {
            if (CHARTS[i][0].equals(label)) {
                return CHARTS[i][1];
            }
        }
        return CHARTS[0][1];
    }

    public static List<Song> chart(String keyword, int limit) throws Exception {
        return KuwoApi.search(keyword, limit, 0);
    }

    /**
     * 心动电台：按红心歌曲的歌手频次取前 4 位，搜索其热歌并去重混合；
     * 没有红心时回退到热歌榜。
     */
    public static List<Song> heartRadio(List<Song> liked, int maxArtists,
                                        int perArtist, int limit) throws Exception {
        final Map<String, Integer> freq = new HashMap<String, Integer>();
        if (liked != null) {
            for (int i = 0; i < liked.size(); i++) {
                Song s = liked.get(i);
                String a = s == null || s.artist == null ? "" : s.artist.trim();
                if (a.length() == 0 || "未知".equals(a)) {
                    continue;
                }
                Integer n = freq.get(a);
                freq.put(a, n == null ? 1 : n + 1);
            }
        }
        List<String> artists = new ArrayList<String>(freq.keySet());
        Collections.sort(artists, new java.util.Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                int diff = freq.get(b) - freq.get(a);
                return diff != 0 ? diff : a.compareTo(b);
            }
        });

        List<Song> out = new ArrayList<Song>();
        Map<String, Boolean> seen = new HashMap<String, Boolean>();
        int artistsUsed = Math.min(maxArtists, artists.size());
        for (int i = 0; i < artistsUsed; i++) {
            List<Song> found;
            try {
                found = KuwoApi.search(artists.get(i), perArtist, 0);
            } catch (Exception ignored) {
                continue;
            }
            for (int j = 0; j < found.size(); j++) {
                Song s = found.get(j);
                if (!seen.containsKey(s.rid)) {
                    seen.put(s.rid, Boolean.TRUE);
                    out.add(s);
                }
            }
        }
        if (out.size() == 0) {
            return chart(CHARTS[0][1], limit);
        }
        Collections.shuffle(out, new Random());
        if (out.size() > limit) {
            return new ArrayList<Song>(out.subList(0, limit));
        }
        return out;
    }
}
