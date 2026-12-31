package com.lenolang.carmusic;

import android.os.Build;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Android 4.2 (API 17) 默认未启用 TLSv1.2，而多数音乐接口跳转到 HTTPS。
 * 此处仅显式启用协议版本，仍使用系统默认证书校验，不降级信任链。
 */
public final class TlsCompat {
    private TlsCompat() {}

    public static void apply(HttpsURLConnection conn) {
        if (Build.VERSION.SDK_INT >= 21) {
            return;
        }
        try {
            SSLContext ctx;
            try {
                ctx = SSLContext.getInstance("TLSv1.2");
            } catch (NoSuchAlgorithmException e) {
                ctx = SSLContext.getInstance("TLS");
            }
            ctx.init(null, null, null);
            conn.setSSLSocketFactory(new Tls12Factory(ctx.getSocketFactory()));
        } catch (NoSuchAlgorithmException e) {
            // 设备 JSSE 异常时保留系统默认
        } catch (KeyManagementException e) {
            // 同上
        }
    }

    private static final class Tls12Factory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;

        Tls12Factory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        private Socket patch(Socket s) {
            if (s instanceof SSLSocket) {
                SSLSocket ssl = (SSLSocket) s;
                String[] supported = ssl.getSupportedProtocols();
                java.util.ArrayList<String> enabled = new java.util.ArrayList<String>();
                String[] want = new String[] { "TLSv1.2", "TLSv1.1", "TLSv1" };
                for (int i = 0; i < want.length; i++) {
                    for (int j = 0; j < supported.length; j++) {
                        if (want[i].equals(supported[j])) {
                            enabled.add(want[i]);
                            break;
                        }
                    }
                }
                if (enabled.size() > 0) {
                    ssl.setEnabledProtocols(enabled.toArray(new String[enabled.size()]));
                }
            }
            return s;
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket() throws IOException {
            return patch(delegate.createSocket());
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose)
                throws IOException {
            return patch(delegate.createSocket(s, host, port, autoClose));
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return patch(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort)
                throws IOException {
            return patch(delegate.createSocket(host, port, localHost, localPort));
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return patch(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(InetAddress address, int port,
                InetAddress localAddress, int localPort) throws IOException {
            return patch(delegate.createSocket(address, port, localAddress, localPort));
        }
    }
}
