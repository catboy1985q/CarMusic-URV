package com.lenolang.carmusic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 标准 LRC 解析：支持一行多时间戳、毫秒两位或三位、译文同行合并。 */
public final class Lrc {
    private static final Pattern TIME = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");

    public static final class Line {
        public final long timeMs;
        public final String text;

        Line(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    private final List<Line> lines = new ArrayList<Line>();
    private String raw = "";

    public void parse(String lrc) {
        lines.clear();
        raw = lrc == null ? "" : lrc;
        Map<Long, String> byTime = new TreeMap<Long, String>();
        String[] rows = raw.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i].trim();
            if (row.length() == 0) {
                continue;
            }
            Matcher m = TIME.matcher(row);
            long[] times = new long[8];
            int count = 0;
            int lastEnd = 0;
            while (m.find() && count < times.length) {
                int min = Integer.parseInt(m.group(1));
                int sec = Integer.parseInt(m.group(2));
                int frac = 0;
                String f = m.group(3);
                if (f != null && f.length() > 0) {
                    if (f.length() == 1) {
                        frac = Integer.parseInt(f) * 100;
                    } else if (f.length() == 2) {
                        frac = Integer.parseInt(f) * 10;
                    } else {
                        frac = Integer.parseInt(f.substring(0, 3));
                    }
                }
                times[count++] = (min * 60L + sec) * 1000L + frac;
                lastEnd = m.end();
            }
            if (count == 0) {
                continue;
            }
            String text = row.substring(lastEnd).trim();
            if (text.length() == 0) {
                continue;
            }
            for (int k = 0; k < count; k++) {
                long t = times[k];
                String prev = byTime.get(t);
                byTime.put(t, prev == null ? text : prev + " / " + text);
            }
        }
        for (Map.Entry<Long, String> e : byTime.entrySet()) {
            lines.add(new Line(e.getKey(), e.getValue()));
        }
    }

    public int indexAt(long posMs) {
        if (lines.size() == 0) {
            return -1;
        }
        int lo = 0;
        int hi = lines.size() - 1;
        int ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (lines.get(mid).timeMs <= posMs) {
                ans = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return ans;
    }

    public String raw() {
        return raw;
    }

    public List<Line> lines() {
        return lines;
    }
}
