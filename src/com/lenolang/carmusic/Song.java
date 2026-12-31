package com.lenolang.carmusic;

public class Song {
    public String rid = "";
    public String name = "";
    public String artist = "";
    public String album = "";
    public int duration = 0;
    public String ext = "";
    public String sizeText = "";
    public String url = "";
    public String lyric = "";

    public String display() {
        return name + " - " + artist;
    }

    public String sub() {
        StringBuilder sb = new StringBuilder();
        if (album != null && album.length() > 0) {
            sb.append(album);
        }
        if (duration > 0) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(formatDuration(duration));
        }
        if (ext != null && ext.length() > 0) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(ext);
        }
        if (sizeText != null && sizeText.length() > 0) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(sizeText);
        }
        return sb.toString();
    }

    public static String formatDuration(int sec) {
        if (sec <= 0) {
            return "";
        }
        int m = sec / 60;
        int s = sec % 60;
        return m + ":" + (s < 10 ? "0" : "") + s;
    }
}
