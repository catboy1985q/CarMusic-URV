package com.lenolang.carmusic;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** 按歌手分类的歌手列表与当前选中歌手持久化（SharedPreferences）。 */
public class ArtistStore {
    private static final String PREFS = "carmusic_artists";
    private static final String KEY_CUSTOM = "custom_v1";
    private static final String KEY_CURRENT = "current_v1";
    private static final String SEP = "\n";

    private static final String[] BUILTIN = new String[] {
            "周杰伦", "林俊杰", "陈奕迅", "薛之谦", "邓紫棋",
            "五月天", "李荣浩", "毛不易", "Beyond", "Taylor Swift"
    };

    public static List<String> loadAll(Context ctx) {
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < BUILTIN.length; i++) {
            out.add(BUILTIN[i]);
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_CUSTOM, "");
        if (raw != null && raw.length() > 0) {
            String[] parts = raw.split(SEP);
            for (int i = 0; i < parts.length; i++) {
                String name = dec(parts[i].trim());
                if (name.length() > 0 && !contains(out, name)) {
                    out.add(name);
                }
            }
        }
        return out;
    }

    public static boolean addCustom(Context ctx, List<String> all, String name) {
        if (name == null || name.trim().length() == 0 || contains(all, name.trim())) {
            return false;
        }
        all.add(name.trim());
        save(ctx, all, name.trim());
        return true;
    }

    public static String loadCurrent(Context ctx, List<String> all) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String cur = sp.getString(KEY_CURRENT, "");
        if (cur != null && contains(all, cur)) {
            return cur;
        }
        return all.size() > 0 ? all.get(0) : "";
    }

    public static void saveCurrent(Context ctx, String current) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_CURRENT, current == null ? "" : current).commit();
    }

    private static void save(Context ctx, List<String> all, String current) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            String name = all.get(i);
            if (!isBuiltin(name)) {
                if (sb.length() > 0) {
                    sb.append(SEP);
                }
                sb.append(enc(name));
            }
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_CUSTOM, sb.toString())
                .putString(KEY_CURRENT, current).commit();
    }

    private static boolean isBuiltin(String name) {
        for (int i = 0; i < BUILTIN.length; i++) {
            if (BUILTIN[i].equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(List<String> list, String name) {
        for (int i = 0; i < list.size(); i++) {
            if (name.equalsIgnoreCase(list.get(i))) {
                return true;
            }
        }
        return false;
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
