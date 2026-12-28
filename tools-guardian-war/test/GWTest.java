import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.microemu.DisplayAccess;
import org.microemu.MIDletAccess;
import org.microemu.MIDletBridge;

/**
 * GUARDIAN WAR E72 — Trình test A-Z hiển thị trực quan (MicroEmulator 2.0.4, 320x240).
 *
 * java GWTest <outDir> <script.txt> [--headless] [--interactive]
 *
 * Kịch bản (mỗi dòng):
 *   ## Tiêu đề phần          -> mở phần mới trong báo cáo
 *   S tên Chú thích ...      -> chụp màn hình
 *   ? field op value         -> kiểm tra (op: == != > < >= <=, value có thể là @field = giá trị lúc MARK)
 *   MARK                     -> lưu ảnh chụp trạng thái để so sánh @field
 *   // ghi chú                -> bỏ qua
 *   còn lại: các lệnh cách nhau bởi dấu cách:
 *     W<ms> chờ | P<mã> bấm-nhả | H<mã>:<ms> giữ | R<mã>:<n> giữ + n lần lặp phím
 * Mã phím: -1 lên -2 xuống -3 trái -4 phải -5 OK -6 chọn trái -7 chọn phải;
 *          chữ = mã ASCII (bàn phím E72: r=1 t=2 y=3 f=4 g=5 h=6 v=7 b=8 n=9 m=0 u=* j=#).
 */
public class GWTest {
    static Object canvas;
    static DisplayAccess da;
    static String outDir;
    static final Object frameLock = new Object();
    static BufferedImage live = new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB);
    static int[] livePx = new int[320 * 240];
    static volatile String stepLabel = "Khởi động";
    static int pass, fail;
    static final List<String[]> checks = new ArrayList<String[]>();   // {section, expr, actual, PASS/FAIL}
    static final List<String[]> shots = new ArrayList<String[]>();    // {section, file, caption, state}
    static final List<String> errors = Collections.synchronizedList(new ArrayList<String>());
    static final Map<String, Long> mark = new HashMap<String, Long>();
    static String section = "";
    static int shotNo = 0;
    static JFrame frame;
    static JLabel status;

    public static void main(String[] args) throws Exception {
        outDir = args[0];
        List<String> lines = readLines(new File(args[1]));
        boolean headless = false, interactive = false;
        for (int i = 2; i < args.length; i++) {
            if (args[i].equals("--headless")) headless = true;
            if (args[i].equals("--interactive")) interactive = true;
        }
        File od = new File(outDir);
        od.mkdirs();
        for (File f : od.listFiles()) if (f.getName().endsWith(".png")) f.delete();
        installErrorTap();

        Thread emu = new Thread(new Runnable() {
            public void run() {
                org.microemu.app.Headless.main(new String[] { "--resizableDevice", "320", "240", "gw.GuardianWarMIDlet" });
            }
        });
        emu.setDaemon(true);
        emu.start();
        for (int i = 0; i < 300 && canvas == null; i++) {
            Thread.sleep(100);
            MIDletAccess ma = MIDletBridge.getMIDletAccess();
            if (ma == null || ma.getDisplayAccess() == null) continue;
            da = ma.getDisplayAccess();
            Object cur = da.getCurrent();
            if (cur != null && cur.getClass().getName().equals("gw.GWCanvas")) canvas = cur;
        }
        if (canvas == null) { System.out.println("FAIL: game canvas not shown"); System.exit(2); }
        if (!headless) openWindow(interactive);

        long t0 = System.currentTimeMillis();
        for (String raw : lines) {
            String ln = raw.trim();
            if (ln.length() == 0 || ln.startsWith("//")) continue;
            if (ln.startsWith("## ")) { section = ln.substring(3).trim(); stepLabel = section; log("== " + section); continue; }
            if (ln.startsWith("S ")) { String[] p = ln.substring(2).trim().split("\\s+", 2); shot(p[0], p.length > 1 ? p[1] : p[0]); continue; }
            if (ln.startsWith("? ")) { check(ln.substring(2).trim()); continue; }
            if (ln.equals("MARK")) { doMark(); continue; }
            for (String t : ln.split("\\s+")) runToken(t);
        }
        long secs = (System.currentTimeMillis() - t0) / 1000;
        writeReport(secs);
        log("RESULT pass=" + pass + " fail=" + fail + " shots=" + shotNo + " errors=" + errors.size() + " time=" + secs + "s");
        if (interactive && !headless) {
            stepLabel = "Chơi tay: phím mũi tên / Enter=OK / F1=chọn trái / F2,Esc=chọn phải / chữ & số theo E72";
            log("INTERACTIVE: close the window to exit");
            while (frame.isDisplayable()) Thread.sleep(500);
        }
        System.exit(fail == 0 && errors.isEmpty() ? 0 : 1);
    }

    // ---------------------------------------------------------------- input
    static void runToken(String t) throws Exception {
        if (t.length() == 0) return;
        char c = t.charAt(0);
        String a = t.substring(1);
        if (c == 'W') Thread.sleep(Long.parseLong(a));
        else if (c == 'P') { int k = Integer.parseInt(a); da.keyPressed(k); Thread.sleep(70); da.keyReleased(k); Thread.sleep(70); }
        else if (c == 'H') { String[] p = a.split(":"); int k = Integer.parseInt(p[0]); da.keyPressed(k); Thread.sleep(Long.parseLong(p[1])); da.keyReleased(k); Thread.sleep(40); }
        else if (c == 'R') { String[] p = a.split(":"); int k = Integer.parseInt(p[0]); int n = Integer.parseInt(p[1]); da.keyPressed(k); for (int i = 0; i < n; i++) { Thread.sleep(90); da.keyRepeated(k); } Thread.sleep(60); da.keyReleased(k); Thread.sleep(60); }
        else throw new IllegalArgumentException("Bad token: " + t);
    }

    // ---------------------------------------------------------------- state
    static Field findField(String name) throws Exception {
        ClassLoader cl = canvas.getClass().getClassLoader();
        for (String cn : new String[] { "gw.GWCanvas", "gw.DataStore", "gw.UIRenderer" }) {
            try {
                Field f = Class.forName(cn, false, cl).getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) { }
        }
        throw new NoSuchFieldException(name);
    }

    static long val(String name) throws Exception {
        int lb = name.indexOf('[');
        if (lb > 0 && name.endsWith("]")) {
            String base = name.substring(0, lb);
            int idx = Integer.parseInt(name.substring(lb + 1, name.length() - 1));
            Field f = findField(base);
            Object arr = f.get(java.lang.reflect.Modifier.isStatic(f.getModifiers()) ? null : canvas);
            Object el = java.lang.reflect.Array.get(arr, idx);
            if (el instanceof Boolean) return ((Boolean) el).booleanValue() ? 1 : 0;
            return ((Number) el).longValue();
        }
        Field f = findField(name);
        Object v = f.get(java.lang.reflect.Modifier.isStatic(f.getModifiers()) ? null : canvas);
        if (v instanceof Boolean) return ((Boolean) v).booleanValue() ? 1 : 0;
        return ((Number) v).longValue();
    }

    static final String[] STATE_FIELDS = { "appState", "menuState", "playMode", "currentZone", "leaderX", "leaderY", "questIdx", "questProgress", "modAutoFarmMode", "gold", "gems", "wood", "playerLv", "tickCount" };

    static String stateLine() {
        StringBuilder sb = new StringBuilder();
        for (String n : STATE_FIELDS) {
            try { sb.append(n).append('=').append(val(n)).append(' '); } catch (Exception e) { }
        }
        return sb.toString().trim();
    }

    static void doMark() throws Exception {
        for (String n : STATE_FIELDS) mark.put(n, Long.valueOf(val(n)));
        for (String n : new String[] { "hubCursor", "titleCursor", "teleCursor", "chalTab", "chalCursor", "petTab", "bagTab", "rosterTab" }) {
            try { mark.put(n, Long.valueOf(val(n))); } catch (Exception e) { }
        }
    }

    static void check(String expr) {
        String[] p = expr.split("\\s+");
        String actual = "?";
        boolean ok = false;
        try {
            long a = val(p[0]);
            actual = Long.toString(a);
            long b = p[2].startsWith("@") ? mark.get(p[2].substring(1)).longValue() : Long.parseLong(p[2]);
            String op = p[1];
            ok = op.equals("==") ? a == b : op.equals("!=") ? a != b : op.equals(">") ? a > b : op.equals("<") ? a < b : op.equals(">=") ? a >= b : a <= b;
            if (p[2].startsWith("@")) actual = a + " (trước: " + b + ")";
        } catch (Exception e) {
            actual = "LỖI: " + e;
        }
        if (ok) pass++; else fail++;
        checks.add(new String[] { section, expr, actual, ok ? "PASS" : "FAIL" });
        log((ok ? "PASS " : "FAIL ") + expr + "  -> " + actual);
    }

    // ---------------------------------------------------------------- frames
    static Object gameLock;

    static void grab() throws Exception {
        Field f = Class.forName("javax.microedition.lcdui.game.GameCanvas").getDeclaredField("offscreenBuffer");
        f.setAccessible(true);
        javax.microedition.lcdui.Image img = (javax.microedition.lcdui.Image) f.get(canvas);
        if (gameLock == null) {
            Field lf = canvas.getClass().getDeclaredField("stateLock");
            lf.setAccessible(true);
            gameLock = lf.get(canvas);
        }
        // Khóa cùng stateLock của game -> không bao giờ chụp trúng khung đang vẽ dở
        synchronized (gameLock) {
            synchronized (frameLock) {
                img.getRGB(livePx, 0, 320, 0, 0, 320, 240);
                live.setRGB(0, 0, 320, 240, livePx, 0, 320);
            }
        }
    }

    static void shot(String name, String caption) throws Exception {
        Thread.sleep(40);
        grab();
        shotNo++;
        String file = String.format("%02d-%s.png", shotNo, name);
        synchronized (frameLock) { ImageIO.write(live, "png", new File(outDir, file)); }
        shots.add(new String[] { section, file, caption, stateLine() });
        log("SHOT " + file + "  | " + caption);
    }

    static void openWindow(final boolean interactive) {
        frame = new JFrame("GUARDIAN WAR E72 — Test A-Z (MicroEmulator 320x240, x2)");
        final JPanel panel = new JPanel() {
            protected void paintComponent(Graphics g) {
                synchronized (frameLock) { g.drawImage(live, 0, 0, 640, 480, null); }
            }
        };
        panel.setPreferredSize(new Dimension(640, 480));
        status = new JLabel(" ");
        status.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        frame.getContentPane().add(panel, BorderLayout.CENTER);
        frame.getContentPane().add(status, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        final long[] lastTick = { 0, System.currentTimeMillis() };
        final int[] tps = { 0 };
        new javax.swing.Timer(33, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    grab();
                    long now = System.currentTimeMillis();
                    if (now - lastTick[1] >= 1000) {
                        long tc = val("tickCount");
                        tps[0] = (int) ((tc - lastTick[0]) * 1000 / (now - lastTick[1]));
                        lastTick[0] = tc;
                        lastTick[1] = now;
                    }
                    status.setText(String.format(" %s | logic %d tick/s | PASS %d FAIL %d | ảnh %d", stepLabel, tps[0], pass, fail, shotNo));
                } catch (Exception ex) { }
                panel.repaint();
            }
        }).start();
        if (interactive) {
            final Set<Integer> held = new HashSet<Integer>();
            frame.addKeyListener(new KeyAdapter() {
                int map(KeyEvent e) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_UP: return -1;
                        case KeyEvent.VK_DOWN: return -2;
                        case KeyEvent.VK_LEFT: return -3;
                        case KeyEvent.VK_RIGHT: return -4;
                        case KeyEvent.VK_ENTER: return -5;
                        case KeyEvent.VK_F1: return -6;
                        case KeyEvent.VK_F2: case KeyEvent.VK_ESCAPE: return -7;
                        case KeyEvent.VK_BACK_SPACE: return -8;
                    }
                    char ch = Character.toLowerCase(e.getKeyChar());
                    if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '*' || ch == '#' || ch == ' ') return ch;
                    return 0;
                }
                public void keyPressed(KeyEvent e) {
                    int k = map(e);
                    if (k == 0 || da == null) return;
                    if (held.contains(k)) da.keyRepeated(k); else { held.add(k); da.keyPressed(k); }
                }
                public void keyReleased(KeyEvent e) {
                    int k = map(e);
                    if (k == 0 || da == null) return;
                    held.remove(k);
                    da.keyReleased(k);
                }
            });
        }
    }

    // ---------------------------------------------------------------- errors / log
    static void installErrorTap() {
        final PrintStream orig = System.err;
        System.setErr(new PrintStream(new OutputStream() {
            StringBuilder sb = new StringBuilder();
            public void write(int b) {
                orig.write(b);
                if (b == '\n') {
                    String s = sb.toString().trim();
                    sb.setLength(0);
                    boolean benign = s.contains("javax.sound") || s.contains("Midi") || s.contains("MediaException")
                        || s.contains("UnsupportedAudioFile") || s.contains("Headless.java") || s.startsWith("at ") || s.startsWith("headless arguments");
                    if ((s.contains("Exception") || s.contains("Error")) && !benign) errors.add("[" + section + "] " + s);
                } else if (b != '\r') sb.append((char) b);
            }
        }, true));
    }

    static void log(String s) { System.out.println(s); }

    static List<String> readLines(File f) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
        List<String> out = new ArrayList<String>();
        String l;
        while ((l = r.readLine()) != null) out.add(l);
        r.close();
        return out;
    }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    static void writeReport(long secs) throws IOException {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html lang=vi><meta charset=utf-8><title>Guardian War E72 — Test A-Z</title><style>")
         .append("body{background:#14100c;color:#eee;font-family:Segoe UI,Arial;margin:20px}h1{color:#ffd848}h2{color:#7fe0a0;border-bottom:1px solid #553;padding-bottom:4px;margin-top:34px}")
         .append(".g{display:flex;flex-wrap:wrap;gap:14px}.c{background:#221a12;border:1px solid #4a3a26;border-radius:6px;padding:8px;width:640px}")
         .append(".c img{width:640px;height:480px;image-rendering:pixelated;display:block}.cap{font-weight:600;margin:6px 0 2px}.st{font:11px Consolas,monospace;color:#9a9}")
         .append("table{border-collapse:collapse;font-size:13px}td,th{border:1px solid #443;padding:3px 8px}.P{color:#6f6}.F{color:#f66;font-weight:700}.sum{font-size:18px}</style>");
        h.append("<h1>GUARDIAN WAR E72 — Test A-Z trên MicroEmulator 320×240</h1>");
        h.append("<p class=sum>Kiểm tra: <b class=P>").append(pass).append(" PASS</b> / <b class=").append(fail > 0 ? "F" : "P").append('>').append(fail)
         .append(" FAIL</b> &nbsp;•&nbsp; Ảnh: ").append(shotNo).append(" &nbsp;•&nbsp; Lỗi runtime: <b class=").append(errors.isEmpty() ? "P" : "F").append('>').append(errors.size())
         .append("</b> &nbsp;•&nbsp; Thời gian: ").append(secs).append("s</p>");
        if (!errors.isEmpty()) {
            h.append("<h2>Lỗi runtime</h2><pre class=F>");
            for (String e : errors) h.append(esc(e)).append('\n');
            h.append("</pre>");
        }
        h.append("<h2>Bảng kiểm tra</h2><table><tr><th>Phần</th><th>Kiểm tra</th><th>Thực tế</th><th>KQ</th></tr>");
        for (String[] c : checks) h.append("<tr><td>").append(esc(c[0])).append("</td><td>").append(esc(c[1])).append("</td><td>").append(esc(c[2]))
            .append("</td><td class=").append(c[3].charAt(0)).append('>').append(c[3]).append("</td></tr>");
        h.append("</table>");
        String cur = null;
        for (String[] s : shots) {
            if (!s[0].equals(cur)) { if (cur != null) h.append("</div>"); cur = s[0]; h.append("<h2>").append(esc(cur)).append("</h2><div class=g>"); }
            h.append("<div class=c><img src='").append(s[1]).append("'><div class=cap>").append(esc(s[1])).append(" — ").append(esc(s[2]))
             .append("</div><div class=st>").append(esc(s[3])).append("</div></div>");
        }
        if (cur != null) h.append("</div>");
        h.append("</html>");
        Writer w = new OutputStreamWriter(new FileOutputStream(new File(outDir, "index.html")), "UTF-8");
        w.write(h.toString());
        w.close();

        Writer t = new OutputStreamWriter(new FileOutputStream(new File(outDir, "report.txt")), "UTF-8");
        t.write("PASS " + pass + " FAIL " + fail + " SHOTS " + shotNo + " ERRORS " + errors.size() + " TIME " + secs + "s\n\n");
        for (String[] c : checks) t.write(c[3] + "  [" + c[0] + "] " + c[1] + "  -> " + c[2] + "\n");
        t.write("\n");
        for (String e : errors) t.write("ERROR " + e + "\n");
        for (String[] s : shots) t.write("SHOT " + s[1] + " | " + s[2] + " | " + s[3] + "\n");
        t.close();
    }
}
