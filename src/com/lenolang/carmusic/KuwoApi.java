package com.lenolang.carmusic;

import android.util.Base64;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 酷我协议实现，参照 LenoMusicSources (Apache-2.0) 的明文协议复刻为 Java 7：
 *  - 搜索：http://www.kuwo.cn/search/searchMusicBykeyWord（可能 301 到 https）
 *  - 直链：http://nmobi.kuwo.cn/mobi.s?f=web&type=convert_url_with_sign（HTTP）
 *  - 歌词：http://newlyric.kuwo.cn/newlyric.lrc?<xor+base64>（HTTP + zlib + GB18030）
 */
public final class KuwoApi {
    private static final String SEARCH = "http://www.kuwo.cn/search/searchMusicBykeyWord";
    private static final String SIGNED = "http://nmobi.kuwo.cn/mobi.s?f=web&type=convert_url_with_sign";
    private static final String LYRICS = "http://newlyric.kuwo.cn/newlyric.lrc?";
    private static final String REFERER = "http://www.kuwo.cn/";
    private static final int TIMEOUT = 15000;

    private static final String[] SOURCES = new String[] {
            "kwplayerhd_ar_4.3.0.8_tianbao_T1A_qirui.apk",
            "kwplayercar_ar_6.0.0.9_B_jiakong_vh.apk",
            "kwplayercar_ar_6.0.1.0_apk_keluze.apk",
            "kwplayer_ar_4.4.2.7_B_nuoweida_vh.apk"
    };
    private static final String[] BRS = new String[] { "320kmp3", "128kmp3" };
    private static final String LYRIC_KEY = "yeelion";

    private KuwoApi() {}

    public static List<Song> search(String keyword, int limit) throws Exception {
        return search(keyword, limit, 0);
    }

    public static List<Song> search(String keyword, int limit, int page) throws Exception {
        String url = SEARCH
                + "?vipver=1&client=kt&ft=music&cluster=0&strategy=2012"
                + "&encoding=utf8&rformat=json&mobi=1&issubtitle=1"
                + "&show_copyright_off=1&pn=" + Math.max(0, page)
                + "&rn=" + limit
                + "&all=" + HttpHelper.encode(keyword);
        String body = HttpHelper.getText(url, REFERER, TIMEOUT);
        JSONObject root = new JSONObject(body);
        JSONArray arr = root.optJSONArray("abslist");
        List<Song> out = new ArrayList<Song>();
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String rid = o.optString("MUSICRID", "");
            if (rid.startsWith("MUSIC_")) {
                rid = rid.substring(6);
            }
            String name = o.optString("SONGNAME", "").trim();
            if (rid.length() == 0 || name.length() == 0) {
                continue;
            }
            Song s = new Song();
            s.rid = rid;
            s.name = name;
            s.artist = o.optString("ARTIST", "").trim();
            s.album = o.optString("ALBUM", "").trim();
            s.duration = parseIntSafe(o.optString("DURATION", "0"));
            String[] best = bestFormat(o.optString("MINFO", ""));
            s.ext = best[0];
            s.sizeText = best[1];
            out.add(s);
        }
        return out;
    }

    private static int parseIntSafe(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /** MINFO: "level:ff,bitrate:2000,format:flac,size:52.83Mb;..." -> [format, sizeText] */
    private static String[] bestFormat(String minfo) {
        String[] result = new String[] { "", "" };
        if (minfo == null || minfo.length() == 0) {
            return result;
        }
        double bestSize = -1.0;
        String[] parts = minfo.split(";");
        for (int i = 0; i < parts.length; i++) {
            double size = parseSize(fieldOf(parts[i], "size"));
            if (size > bestSize) {
                bestSize = size;
                result[0] = fieldOf(parts[i], "format");
                result[1] = fieldOf(parts[i], "size");
            }
        }
        return result;
    }

    private static String fieldOf(String text, String key) {
        String needle = key + ":";
        int pos = text.indexOf(needle);
        if (pos < 0) {
            return "";
        }
        int start = pos + needle.length();
        int end = text.length();
        int c1 = text.indexOf(',', start);
        int c2 = text.indexOf(';', start);
        if (c1 >= 0 && c1 < end) {
            end = c1;
        }
        if (c2 >= 0 && c2 < end) {
            end = c2;
        }
        return text.substring(start, end).trim();
    }

    private static double parseSize(String raw) {
        if (raw == null) {
            return -1;
        }
        String s = raw.trim().toLowerCase();
        double factor;
        if (s.endsWith("kb")) {
            factor = 1024.0;
            s = s.substring(0, s.length() - 2).trim();
        } else if (s.endsWith("mb")) {
            factor = 1048576.0;
            s = s.substring(0, s.length() - 2).trim();
        } else if (s.endsWith("gb")) {
            factor = 1073741824.0;
            s = s.substring(0, s.length() - 2).trim();
        } else {
            return -1;
        }
        try {
            return Double.parseDouble(s) * factor;
        } catch (Exception e) {
            return -1;
        }
    }

    public static String directUrl(String rid) {
        for (int b = 0; b < BRS.length; b++) {
            for (int i = 0; i < SOURCES.length; i++) {
                String u = SIGNED + "&br=" + BRS[b] + "&rid=" + rid
                        + "&source=" + SOURCES[i] + "&user=0";
                try {
                    String body = HttpHelper.getText(u, REFERER, TIMEOUT);
                    JSONObject root = new JSONObject(body);
                    if (root.optInt("code", 0) != 200) {
                        continue;
                    }
                    JSONObject d = root.optJSONObject("data");
                    if (d == null) {
                        continue;
                    }
                    String link = d.optString("url", "").trim();
                    String fmt = d.optString("format", "").toLowerCase();
                    int br = d.optInt("bitrate", 0);
                    if (!link.startsWith("http") || br <= 1) {
                        continue;
                    }
                    if (!playable(fmt) || extOf(link).length() == 0) {
                        continue;
                    }
                    return link;
                } catch (Exception e) {
                    // 逐个 source 继续尝试
                }
            }
        }
        // 第三方兜底（与 LenoMusicSources 同口径）
        try {
            String body = HttpHelper.getText(
                    "http://music.nxinxz.com/kw.php?id=" + rid + "&level=lossless&type=json",
                    null, TIMEOUT);
            JSONObject root = new JSONObject(body);
            JSONObject d = root.optJSONObject("data");
            if (d != null) {
                String link = d.optString("url", "").trim();
                if (link.startsWith("http") && extOf(link).length() > 0) {
                    return link;
                }
            }
        } catch (Exception e) {
            // 拿不到就返回空串，由界面如实提示
        }
        return "";
    }

    private static boolean playable(String fmt) {
        return "mp3".equals(fmt) || "flac".equals(fmt) || "m4a".equals(fmt)
                || "ogg".equals(fmt) || "wav".equals(fmt) || "ape".equals(fmt);
    }

    public static String extOf(String link) {
        String low = link.toLowerCase();
        int q = low.indexOf('?');
        if (q >= 0) {
            low = low.substring(0, q);
        }
        String[] exts = new String[] { ".flac", ".mp3", ".m4a", ".ogg", ".wav", ".ape" };
        for (int i = 0; i < exts.length; i++) {
            if (low.endsWith(exts[i])) {
                return exts[i].substring(1);
            }
        }
        return "";
    }

    public static String lyric(String rid) {
        try {
            String plain = "user=12345,web,web,web&requester=localhost&req=1&rid=MUSIC_" + rid;
            byte[] pb = plain.getBytes("UTF-8");
            byte[] key = LYRIC_KEY.getBytes("ASCII");
            byte[] mixed = new byte[pb.length];
            for (int i = 0; i < pb.length; i++) {
                mixed[i] = (byte) (pb[i] ^ key[i % key.length]);
            }
            String param = Base64.encodeToString(mixed, Base64.NO_WRAP).replace("+", "%2B");
            byte[] raw = HttpHelper.get(LYRICS + param, REFERER, TIMEOUT);
            if (raw.length < 16) {
                return "";
            }
            int start = bodyStart(raw);
            if (start < 0 || start + 2 >= raw.length) {
                return "";
            }
            // 响应体是完整 zlib 流（78 9C 开头，尾部可能带 1 个额外字节）；
            // 用标准 zlib Inflater 解，避免 API 17 上裸 deflate(nowrap) 的兼容差异
            byte[] compressed = new byte[raw.length - start];
            System.arraycopy(raw, start, compressed, 0, compressed.length);
            if ((compressed[0] & 0x0f) != 8) {
                return "";
            }
            byte[] inflated = inflateZlib(compressed);
            if (inflated == null) {
                Log.w("CarMusic", "lyric inflate failed for rid=" + rid);
                return "";
            }
            return new String(inflated, "GB18030");
        } catch (Exception e) {
            Log.e("CarMusic", "lyric rid=" + rid + " error=" + e);
            return "";
        }
    }

    private static int bodyStart(byte[] raw) {
        for (int i = 0; i + 4 <= raw.length; i++) {
            if (raw[i] == '\r' && raw[i + 1] == '\n'
                    && raw[i + 2] == '\r' && raw[i + 3] == '\n') {
                return i + 4;
            }
        }
        for (int i = 0; i + 2 <= raw.length; i++) {
            if (raw[i] == '\n' && raw[i + 1] == '\n') {
                return i + 2;
            }
        }
        return -1;
    }

    private static byte[] inflateZlib(byte[] data) {
        Inflater inf = new Inflater();
        inf.setInput(data);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        try {
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n <= 0) {
                    if (inf.needsDictionary() || inf.needsInput()) {
                        return null;
                    }
                    break;
                }
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } catch (DataFormatException e) {
            return null;
        } finally {
            inf.end();
        }
    }
}
