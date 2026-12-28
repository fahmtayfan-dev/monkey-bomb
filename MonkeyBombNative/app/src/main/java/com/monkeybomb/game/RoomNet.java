package com.monkeybomb.game;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * روم محلية بالسوكتات: الهوست يفتح سيرفر على نفس الواي فاي،
 * والباقي يدخل بكود من ٥ حروف بيحمل عنوان الهوست على الشبكة المحلية.
 * البروتوكول سطور نصية: TYPE|key=value|key=value والقيم URL-encoded.
 */
public final class RoomNet {
    private RoomNet() {}

    public static final int PORT = 47654;
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    public interface Listener {
        void onMessage(Conn conn, String type, Map<String, String> fields);
        void onDisconnect(Conn conn);
        void onError(String message);
    }

    public static class Conn {
        public String playerId;
        private final Socket socket;
        private final BufferedWriter out;
        private volatile boolean open = true;

        Conn(Socket socket) throws Exception {
            this.socket = socket;
            this.out = new BufferedWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        public synchronized void send(String type, Map<String, String> fields) {
            if (!open) return;
            try {
                StringBuilder sb = new StringBuilder(type);
                if (fields != null) {
                    for (Map.Entry<String, String> e : fields.entrySet()) {
                        sb.append('|').append(e.getKey()).append('=')
                                .append(URLEncoder.encode(e.getValue() == null ? "" : e.getValue(), "UTF-8"));
                    }
                }
                out.write(sb.toString());
                out.write('\n');
                out.flush();
            } catch (Exception ignored) {
                close();
            }
        }

        public void close() {
            open = false;
            try { socket.close(); } catch (Exception ignored) {}
        }

        public boolean isOpen() { return open && !socket.isClosed(); }
    }

    public static Map<String, String> fields(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    private static void readLoop(Conn conn, Socket socket, Listener listener) {
        new Thread(() -> {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = in.readLine()) != null) {
                    if (line.isEmpty()) continue;
                    String[] parts = line.split("\\|", -1);
                    Map<String, String> f = new LinkedHashMap<>();
                    for (int i = 1; i < parts.length; i++) {
                        int eq = parts[i].indexOf('=');
                        if (eq > 0) {
                            f.put(parts[i].substring(0, eq),
                                    URLDecoder.decode(parts[i].substring(eq + 1), "UTF-8"));
                        }
                    }
                    listener.onMessage(conn, parts[0], f);
                }
            } catch (Exception ignored) {
            } finally {
                conn.close();
                listener.onDisconnect(conn);
            }
        }, "room-reader").start();
    }

    // ------------------------------------------------------------ host

    public static class Host {
        private ServerSocket server;
        private final List<Conn> conns = new CopyOnWriteArrayList<>();
        private volatile boolean running;

        public void start(Listener listener) throws Exception {
            server = new ServerSocket();
            server.setReuseAddress(true);
            server.bind(new java.net.InetSocketAddress(PORT));
            running = true;
            new Thread(() -> {
                while (running) {
                    try {
                        Socket s = server.accept();
                        s.setTcpNoDelay(true);
                        Conn conn = new Conn(s);
                        conns.add(conn);
                        readLoop(conn, s, new Listener() {
                            @Override
                            public void onMessage(Conn c, String type, Map<String, String> f) {
                                listener.onMessage(c, type, f);
                            }

                            @Override
                            public void onDisconnect(Conn c) {
                                conns.remove(c);
                                listener.onDisconnect(c);
                            }

                            @Override
                            public void onError(String message) {
                                listener.onError(message);
                            }
                        });
                    } catch (Exception e) {
                        if (running) listener.onError("السيرفر وقف: " + e.getMessage());
                        break;
                    }
                }
            }, "room-host").start();
        }

        public void broadcast(String type, Map<String, String> fields) {
            for (Conn c : conns) c.send(type, fields);
        }

        public List<Conn> conns() { return conns; }

        public void stop() {
            running = false;
            for (Conn c : conns) c.close();
            conns.clear();
            try { if (server != null) server.close(); } catch (Exception ignored) {}
        }
    }

    // ------------------------------------------------------------ client

    public static Conn connect(String hostIp, Listener listener) throws Exception {
        Socket s = new Socket();
        s.connect(new java.net.InetSocketAddress(hostIp, PORT), 8000);
        s.setTcpNoDelay(true);
        Conn conn = new Conn(s);
        readLoop(conn, s, listener);
        return conn;
    }

    // ------------------------------------------------------------ code <-> ip

    /** عنوان الجهاز على الواي فاي المحلي (192.168.x.y غالبًا). */
    public static String localIp() {
        try {
            List<String> candidates = new ArrayList<>();
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) {
                        candidates.add(a.getHostAddress());
                    }
                }
            }
            Collections.sort(candidates);
            for (String ip : candidates) if (ip.startsWith("192.168.")) return ip;
            if (!candidates.isEmpty()) return candidates.get(0);
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * الكود ٥ حروف: آخر رقمين من عنوان الهوست (x.y) متشفرين base32 في ٤ حروف + حرف تحقق.
     * اللي يدخل بيبني العنوان من أول رقمين بتوعه هو + الرقمين من الكود،
     * فبيشتغل على نفس الواي فاي / الهوت سبوت.
     */
    public static String codeForIp(String ip) {
        if (ip == null) return null;
        String[] p = ip.split("\\.");
        if (p.length != 4) return null;
        int v = Integer.parseInt(p[2]) * 256 + Integer.parseInt(p[3]);
        StringBuilder sb = new StringBuilder();
        int tmp = v;
        for (int i = 0; i < 4; i++) {
            sb.append(CODE_CHARS.charAt(tmp % 32));
            tmp /= 32;
        }
        sb.append(CODE_CHARS.charAt((v * 7 + 13) % 32));
        return sb.toString();
    }

    public static String ipForCode(String code, String myIp) {
        if (code == null || myIp == null) return null;
        code = code.trim().toUpperCase();
        if (code.length() != 5) return null;
        int v = 0;
        for (int i = 3; i >= 0; i--) {
            int idx = CODE_CHARS.indexOf(code.charAt(i));
            if (idx < 0) return null;
            v = v * 32 + idx;
        }
        if (CODE_CHARS.charAt((v * 7 + 13) % 32) != code.charAt(4)) return null;
        String[] p = myIp.split("\\.");
        if (p.length != 4) return null;
        return p[0] + "." + p[1] + "." + (v / 256) + "." + (v % 256);
    }
}
