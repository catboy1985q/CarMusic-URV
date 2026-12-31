package com.lenolang.carmusic;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import javax.net.ssl.HttpsURLConnection;

/**
 * API 17 兼容的 HTTP/HTTPS 客户端。
 * 手工跟随重定向，确保 http -> https 跳转时也能套上 TLSv1.2 兼容层。
 */
public final class HttpHelper {
    public static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36";
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 5;

    private HttpHelper() {}

    public static String encode(String s) throws IOException {
        return URLEncoder.encode(s, "UTF-8");
    }

    public static byte[] get(String url, String referer, int timeoutMs) throws IOException {
        return request("GET", url, null, referer, timeoutMs);
    }

    public static byte[] postForm(String url, String formBody, String referer, int timeoutMs)
            throws IOException {
        return request("POST", url, formBody, referer, timeoutMs);
    }

    public static String getText(String url, String referer, int timeoutMs) throws IOException {
        return new String(get(url, referer, timeoutMs), "UTF-8");
    }

    private static byte[] request(String method, String url, String body,
            String referer, int timeoutMs) throws IOException {
        String current = url;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            URL u = new URL(current);
            HttpURLConnection conn;
            if ("https".equalsIgnoreCase(u.getProtocol())) {
                HttpsURLConnection https = (HttpsURLConnection) u.openConnection();
                TlsCompat.apply(https);
                conn = https;
            } else {
                conn = (HttpURLConnection) u.openConnection();
            }
            conn.setRequestMethod(method);
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "*/*");
            if (referer != null && referer.length() > 0) {
                conn.setRequestProperty("Referer", referer);
            }
            if (body != null) {
                byte[] out = body.getBytes("UTF-8");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Content-Length", String.valueOf(out.length));
                OutputStream os = conn.getOutputStream();
                try {
                    os.write(out);
                } finally {
                    os.close();
                }
            }
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.length() == 0) {
                    throw new IOException("重定向缺少 Location");
                }
                if (loc.startsWith("/")) {
                    current = u.getProtocol() + "://" + u.getHost() + loc;
                } else {
                    current = loc;
                }
                if (code == 303) {
                    method = "GET";
                    body = null;
                }
                continue;
            }
            InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (is == null) {
                conn.disconnect();
                throw new IOException("HTTP " + code);
            }
            try {
                byte[] data = readAll(is, MAX_BYTES);
                if (code >= 400) {
                    throw new IOException("HTTP " + code);
                }
                return data;
            } finally {
                is.close();
                conn.disconnect();
            }
        }
        throw new IOException("重定向次数过多");
    }

    private static byte[] readAll(InputStream is, int limit) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            if (bos.size() + n > limit) {
                throw new IOException("响应体过大");
            }
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
