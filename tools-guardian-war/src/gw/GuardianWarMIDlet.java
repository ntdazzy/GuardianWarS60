package gw;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import javax.microedition.lcdui.Display;
import javax.microedition.media.Control;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.control.VolumeControl;
import javax.microedition.midlet.MIDlet;

/**
 * GuardianWarMIDlet v3.7 — Động cơ Âm thanh Bất Đồng Bộ chuẩn Symbian S60v3 (Nokia E72):
 * - Luồng Audio Worker riêng (hàng đợi vòng 16 lệnh): playSfx/playBgm trả về tức thì <0.001ms,
 *   không bao giờ giữ khóa stateLock hay làm khựng khung hình 60 Hz khi tạo/phát Player trên E72.
 * - Giới hạn tối đa 4 Player SFX đang prefetch (LRU deallocate/close kênh cũ nhất) + đệm byte[] RAM:
 *   tránh cạn kênh CMMFDevSound trên Nokia E72 (trước đây giữ 16 Player làm rớt sạch âm chiêu s09..s14!).
 * - Cân bằng âm lượng qua VolumeControl: BGM 55%, SFX 100% để tiếng chiêu thức nổi rõ trên nền nhạc.
 * - Bộ lọc ưu tiên theo thời lượng phát thực (activeSfxEndMs): đòn đánh thường/nhặt đồ (prio 0)
 *   không bao giờ cắt ngang âm chiêu thức (prio 2) hay tiếng Boss/Lên cấp (prio 3) đang vang.
 */
public final class GuardianWarMIDlet extends MIDlet implements Runnable {
    public static GuardianWarMIDlet instance;
    private GWCanvas canvas;

    private Player activeBgmPlayer = null;
    private int currentBgmTrack = -1;
    private boolean mp3Supported = false;
    private static final int[] LAST_PART = {18,17,3,16,16};
    private static final int[] LAST_MILLIS = {3000,1024,2576,1000,1000};
    private int pcmPart;
    private long pcmNext;
    private final Player[] midiFallbackPool = new Player[4];

    public static final int SFX_CLICK        = 0;
    public static final int SFX_BUILD        = 1;
    public static final int SFX_GACHA_TICK   = 2;
    public static final int SFX_GACHA_BASIC  = 3;
    public static final int SFX_GACHA_VIP    = 4;
    public static final int SFX_GACHA_REROLL = 5;
    public static final int SFX_LEVEL_UP     = 6;
    public static final int SFX_PICKUP       = 7;
    public static final int SFX_HIT          = 8;
    public static final int SFX_SK_SWORD     = 9;
    public static final int SFX_SK_ARROW     = 10;
    public static final int SFX_SK_FIRE      = 11;
    public static final int SFX_SK_THUNDER   = 12;
    public static final int SFX_SK_LASER     = 13;
    public static final int SFX_BOSS_ROAR    = 14;
    public static final int SFX_MIMIC_GOLD   = 15;
    public static final int SFX_SK_ICE       = 16;
    public static final int SFX_SK_DARK      = 17;
    public static final int SFX_SK_EARTH     = 18;
    public static final int SFX_SK_HEAL      = 19;
    public static final int SFX_SK_WIND      = 20;
    public static final int SFX_BOW_SHOT     = 21;
    public static final int SFX_COUNT        = 22;

    private static final String[] SFX_PATHS = {
        "/snd/s00.wav", "/snd/s01.wav", "/snd/s02.wav", "/snd/s03.wav",
        "/snd/s04.wav", "/snd/s05.wav", "/snd/s06.wav", "/snd/s07.wav",
        "/snd/s08.wav", "/snd/s09.wav", "/snd/s10.wav", "/snd/s11.wav",
        "/snd/s12.wav", "/snd/s13.wav", "/snd/s14.wav", "/snd/s15.wav",
        "/snd/s16.wav", "/snd/s17.wav", "/snd/s18.wav", "/snd/s19.wav",
        "/snd/s20.wav", "/snd/s21.wav"
    };

    // Thời lượng tương đối (ms) để âm ưu tiên thấp không cắt ngang chiêu đang vang
    private static final short[] SFX_DUR_MS = {
         90, 340,  90, 520, 750, 300, 560, 120,
         85, 380, 440, 500, 400, 480, 620, 420,
        420, 420, 450, 450, 400, 130
    };

    private static final int BGM_VOL_LEVEL = 55;
    private static final int SFX_VOL_LEVEL = 100;
    private static final int MAX_CACHED_SFX_PLAYERS = 4;

    private final byte[][] sfxBytes = new byte[SFX_COUNT][];
    private final Player[] sfxPool = new Player[SFX_COUNT];
    private final int[] sfxLruStamp = new int[SFX_COUNT];
    private int sfxLruClock = 0;
    private Player activeSfxPlayer = null;
    private long lastSfxTimeMs = 0L;
    private long activeSfxEndMs = 0L;
    private int lastSfxPriority = 0;

    // Hàng đợi vòng bất đồng bộ cho Audio Worker
    private static final int Q_SIZE = 16;
    private static final int CMD_PLAY_BGM   = 1;
    private static final int CMD_STOP_BGM   = 2;
    private static final int CMD_PLAY_SFX   = 3;
    private static final int CMD_STOP_SFX   = 4;
    private static final int CMD_SHUTDOWN   = 5;
    private static final int CMD_PAUSE      = 6;

    private final Object audioLock = new Object();
    private final int[] qCmd = new int[Q_SIZE];
    private final int[] qArg = new int[Q_SIZE];
    private int qHead = 0;
    private int qTail = 0;
    private boolean audioRunning = false;

    public GuardianWarMIDlet() {
        instance = this;
        mp3Supported = detectHardwareMp3Support();
        startAudioWorker();
    }

    private void startAudioWorker() {
        synchronized (audioLock) {
            if (!audioRunning) {
                audioRunning = true;
                Thread t = new Thread(this);
                t.start();
            }
        }
    }

    private void enqueueAudio(int cmd, int arg) {
        synchronized (audioLock) {
            if (!audioRunning && cmd != CMD_SHUTDOWN) return;
            int next = (qTail + 1) & (Q_SIZE - 1);
            if (next == qHead) {
                // Hàng đợi đầy -> bỏ lệnh SFX cũ nhất để không bao giờ nghẽn
                qHead = (qHead + 1) & (Q_SIZE - 1);
            }
            qCmd[qTail] = cmd;
            qArg[qTail] = arg;
            qTail = next;
            audioLock.notify();
        }
    }

    public void run() {
        while (true) {
            int cmd, arg;
            synchronized (audioLock) {
                while (qHead == qTail && audioRunning) {
                    long delay = pcmNext == 0 ? 0 : pcmNext - System.currentTimeMillis();
                    if (delay < 1 && pcmNext != 0) break;
                    try { audioLock.wait(delay); } catch (InterruptedException ie) {}
                }
                if (!audioRunning && qHead == qTail) break;
                if (qHead == qTail) {
                    cmd = CMD_PLAY_BGM;
                    arg = currentBgmTrack;
                } else {
                    cmd = qCmd[qHead];
                    arg = qArg[qHead];
                    qHead = (qHead + 1) & (Q_SIZE - 1);
                }
            }
            if (cmd == CMD_PLAY_BGM) doPlayBgm(arg);
            else if (cmd == CMD_STOP_BGM) doStopBgm();
            else if (cmd == CMD_PLAY_SFX) {
                if (pcmNext > 0 && System.currentTimeMillis() >= pcmNext) doPlayBgm(currentBgmTrack);
                doPlaySfx(arg);
            }
            else if (cmd == CMD_STOP_SFX) doStopActiveSfx();
            else if (cmd == CMD_PAUSE) {
                // Giải phóng toàn bộ kênh CMMFDevSound khi có cuộc gọi đến trên Nokia S60v3
                doCloseBgm();
                doCloseAllSfx();
            } else if (cmd == CMD_SHUTDOWN) {
                doCloseBgm();
                doCloseCachedMidi();
                doCloseAllSfx();
                break;
            }
        }
    }

    private static boolean detectHardwareMp3Support() {
        try {
            String[] types = Manager.getSupportedContentTypes(null);
            if (types != null && types.length > 0) {
                for (int i = 0; i < types.length; i++) {
                    String t = types[i];
                    if (t != null && (t.indexOf("mpeg") >= 0 || t.indexOf("mp3") >= 0 || t.indexOf("MP3") >= 0)) {
                        return true;
                    }
                }
                return false;
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setPlayerVolume(Player p, int level) {
        if (p == null) return;
        try {
            Control c = p.getControl("VolumeControl");
            if (c instanceof VolumeControl) {
                ((VolumeControl) c).setLevel(level);
            }
        } catch (Throwable t) {}
    }

    protected void startApp() {
        startAudioWorker();
        if (canvas == null) {
            PixFont.init();
            DataStore.init();
            canvas = new GWCanvas(this);
            Display.getDisplay(this).setCurrent(canvas);
            canvas.startLoop();
        } else {
            Display.getDisplay(this).setCurrent(canvas);
            canvas.resumeLoop();
            if (DataStore.bgmEnabled && currentBgmTrack >= 0) {
                playBgm(currentBgmTrack);
            }
        }
    }

    protected void pauseApp() {
        if (canvas != null) {
            canvas.pauseLoop();
        }
        enqueueAudio(CMD_PAUSE, 0);
        if (canvas != null && canvas.isInGameplay()) {
            canvas.saveProgress();
        }
    }

    protected void destroyApp(boolean unconditional) {
        if (canvas != null) {
            if (canvas.isInGameplay()) {
                canvas.saveProgress();
            }
            canvas.stopLoop();
        }
        synchronized (audioLock) {
            audioRunning = false;
            qHead = qTail = 0;
            qCmd[qTail] = CMD_SHUTDOWN;
            qArg[qTail] = 0;
            qTail = 1;
            audioLock.notify();
        }
    }

    public void quitGame() {
        destroyApp(true);
        notifyDestroyed();
    }

    public void playBgm(int trackIdx) {
        enqueueAudio(CMD_PLAY_BGM, trackIdx);
    }

    public void stopBgm() {
        enqueueAudio(CMD_STOP_BGM, 0);
    }

    private static int getSfxPriority(int sfxId) {
        if (sfxId == SFX_BOSS_ROAR || sfxId == SFX_GACHA_VIP || sfxId == SFX_LEVEL_UP || sfxId == SFX_BUILD) return 3;
        if ((sfxId >= SFX_SK_SWORD && sfxId <= SFX_SK_LASER) || (sfxId >= SFX_SK_ICE && sfxId <= SFX_SK_WIND)) return 2;
        if (sfxId == SFX_HIT || sfxId == SFX_BOW_SHOT || sfxId == SFX_PICKUP) return 0;
        return 1;
    }

    public void playSfx(int sfxId) {
        if (!DataStore.sfxEnabled || sfxId < 0 || sfxId >= SFX_COUNT) return;
        int prio = getSfxPriority(sfxId);
        long now = System.currentTimeMillis();
        synchronized (audioLock) {
            // Âm ưu tiên thấp (đòn đánh thường / nhặt đồ) KHÔNG cắt ngang chiêu thức đang phát
            if (prio < lastSfxPriority && now < activeSfxEndMs) {
                return;
            }
            long minGap = (prio >= 3) ? 80L : ((prio == 2) ? 240L : ((prio == 1) ? 85L : 210L));
            if (now - lastSfxTimeMs < minGap && prio <= lastSfxPriority) {
                return;
            }
            lastSfxTimeMs = now;
            lastSfxPriority = prio;
            activeSfxEndMs = now + SFX_DUR_MS[sfxId];
        }
        enqueueAudio(CMD_PLAY_SFX, sfxId);
    }

    private byte[] loadSfxBytes(int sfxId) {
        if (sfxBytes[sfxId] != null) return sfxBytes[sfxId];
        InputStream is = null;
        try {
            is = getClass().getResourceAsStream(SFX_PATHS[sfxId]);
            if (is == null) return null;
            ByteArrayOutputStream bos = new ByteArrayOutputStream(6144);
            byte[] buf = new byte[1024];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            sfxBytes[sfxId] = bos.toByteArray();
            return sfxBytes[sfxId];
        } catch (Exception e) {
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Exception e2) {}
            }
        }
    }

    private void evictOldestSfxPlayerIfFull(int keepId) {
        int loaded = 0;
        int oldestIdx = -1;
        int oldestStamp = Integer.MAX_VALUE;
        for (int i = 0; i < SFX_COUNT; i++) {
            if (sfxPool[i] != null) {
                loaded++;
                if (i != keepId && sfxLruStamp[i] < oldestStamp) {
                    oldestStamp = sfxLruStamp[i];
                    oldestIdx = i;
                }
            }
        }
        if (loaded >= MAX_CACHED_SFX_PLAYERS && oldestIdx >= 0) {
            Player old = sfxPool[oldestIdx];
            if (activeSfxPlayer == old) activeSfxPlayer = null;
            sfxPool[oldestIdx] = null;
            try { old.stop(); } catch (Exception e) {}
            try { old.deallocate(); } catch (Exception e) {}
            try { old.close(); } catch (Exception e) {}
        }
    }

    private void doPlaySfx(int sfxId) {
        if (!DataStore.sfxEnabled || sfxId < 0 || sfxId >= SFX_COUNT) return;
        doStopActiveSfx();

        Player sp = sfxPool[sfxId];
        if (sp != null && sp.getState() == 0) {
            sp.close();
            sp = sfxPool[sfxId] = null;
        }
        if (sp == null) {
            byte[] raw = loadSfxBytes(sfxId);
            if (raw == null) return;
            evictOldestSfxPlayerIfFull(sfxId);
            try {
                sp = Manager.createPlayer(new ByteArrayInputStream(raw), "audio/x-wav");
                if (sp == null) return;
                sp.realize();
                sp.prefetch();
                setPlayerVolume(sp, SFX_VOL_LEVEL);
                sfxPool[sfxId] = sp;
            } catch (Exception e) {
                if (sp != null) {
                    try { sp.close(); } catch (Exception e2) {}
                }
                return;
            }
        }

        sfxLruStamp[sfxId] = ++sfxLruClock;
        try {
            if (sp.getState() == Player.STARTED) {
                try { sp.stop(); } catch (Exception e1) {}
            }
            try { sp.setMediaTime(0L); } catch (Exception e2) {}
            setPlayerVolume(sp, SFX_VOL_LEVEL);
            sp.start();
            activeSfxPlayer = sp;
        } catch (Exception e) {
            // Kênh bị thu hồi sau cuộc gọi trên S60v3 -> giải phóng & tạo lại 1 lần ngay
            try { sp.deallocate(); } catch (Exception e2) {}
            try { sp.close(); } catch (Exception e2) {}
            sfxPool[sfxId] = null;
        }
    }

    private void doPlayBgm(int trackIdx) {
        if (trackIdx < 0) trackIdx = 0;
        if (trackIdx > 4) trackIdx = 4;
        if (!DataStore.bgmEnabled) {
            doCloseBgm();
            return;
        }
        if (trackIdx == currentBgmTrack && pcmNext > 0) {
            if (System.currentTimeMillis() < pcmNext) return;
            pcmPart = pcmPart == LAST_PART[trackIdx] ? 0 : pcmPart+1;
            doCloseBgm();
        } else if (trackIdx != currentBgmTrack || activeBgmPlayer == null) {
            pcmPart = 0;
        }
        if (trackIdx == currentBgmTrack && activeBgmPlayer != null) {
            try {
                setPlayerVolume(activeBgmPlayer, BGM_VOL_LEVEL);
                if (activeBgmPlayer.getState() == Player.STARTED) return;
                activeBgmPlayer.start();
                return;
            } catch (Exception e) {}
        }
        doCloseBgm();
        currentBgmTrack = trackIdx;

        // Ưu tiên 1: Phát trực tiếp file MP3 nhạc gốc bản Android qua DSP phần cứng Nokia E72 (âm lượng 55% nhường SFX)
        if (mp3Supported) {
            InputStream is = null;
            try {
                is = getClass().getResourceAsStream("/snd/bgm" + trackIdx + ".mp3");
                if (is != null) {
                    Player p = Manager.createPlayer(is, "audio/mpeg");
                    if (p != null) {
                        p.realize();
                        p.prefetch();
                        setPlayerVolume(p, BGM_VOL_LEVEL);
                        p.setLoopCount(-1);
                        p.start();
                        activeBgmPlayer = p;
                        return;
                    }
                }
            } catch (Exception mp3Err) {
                mp3Supported = false;
                if (is != null) {
                    try { is.close(); } catch (Exception e2) {}
                }
            }
        }

        // Giả lập không khai báo MP3. Dùng bản WAV của cùng bài, tránh nạp bộ nhạc cụ MIDI lớn.
        InputStream wav = null;
        Player wavePlayer = null;
        try {
            wav = getClass().getResourceAsStream("/pcm/" + trackIdx + "-" + pcmPart + ".wav");
            if (wav != null) {
                int millis = pcmPart == LAST_PART[trackIdx] ? LAST_MILLIS[trackIdx] : 4000;
                wavePlayer = Manager.createPlayer(wav, "audio/x-wav");
                if (wavePlayer != null) {
                    wavePlayer.realize();
                    wavePlayer.prefetch();
                    setPlayerVolume(wavePlayer, BGM_VOL_LEVEL);
                    wavePlayer.start();
                    activeBgmPlayer = wavePlayer;
                    wav.close();
                    pcmNext = System.currentTimeMillis() + millis;
                    return;
                }
            }
        } catch (Exception e) {
            if (wavePlayer != null) wavePlayer.close();
            if (wav != null) try { wav.close(); } catch (Exception ignored) {}
        }

        // Dự phòng khi máy không mở được WAV: Tái sử dụng 4 kênh MIDI (chỉ nạp khi trống > 16MB để tránh OOM soundbank trên E72i 24MB)
        if (Runtime.getRuntime().freeMemory() < 16L * 1024L * 1024L) return;
        InputStream midIs = null;
        try {
            int midIdx = trackIdx < 4 ? trackIdx : 3;
            Player p = midiFallbackPool[midIdx];
            if (p == null) {
                midIs = getClass().getResourceAsStream("/bgm" + midIdx + ".mid");
                if (midIs != null) {
                    p = Manager.createPlayer(midIs, "audio/midi");
                    if (p != null) {
                        p.realize();
                        p.prefetch();
                        p.setLoopCount(-1);
                        midiFallbackPool[midIdx] = p;
                    }
                }
            }
            if (p != null) {
                try { p.setMediaTime(0L); } catch (Exception e2) {}
                setPlayerVolume(p, BGM_VOL_LEVEL);
                p.start();
                activeBgmPlayer = p;
            }
        } catch (Throwable midErr) {
            if (midIs != null) {
                try { midIs.close(); } catch (Exception e2) {}
            }
        }
    }

    private void doStopBgm() {
        if (pcmNext != 0) { doCloseBgm(); return; }
        if (activeBgmPlayer != null) {
            try { activeBgmPlayer.stop(); } catch (Exception e) {}
        }
    }

    private void doCloseBgm() {
        pcmNext = 0;
        if (activeBgmPlayer != null) {
            boolean isPooledMidi = false;
            for (int i = 0; i < 4; i++) {
                if (midiFallbackPool[i] == activeBgmPlayer) {
                    isPooledMidi = true;
                    break;
                }
            }
            if (activeBgmPlayer.getState() != 0) try { activeBgmPlayer.stop(); } catch (Exception e) {}
            if (!isPooledMidi) {
                try { activeBgmPlayer.deallocate(); } catch (Exception e) {}
                try { activeBgmPlayer.close(); } catch (Exception e) {}
            }
            activeBgmPlayer = null;
        }
    }

    private void doCloseCachedMidi() {
        for (int i = 0; i < 4; i++) {
            if (midiFallbackPool[i] != null) {
                try { midiFallbackPool[i].stop(); } catch (Exception e) {}
                try { midiFallbackPool[i].close(); } catch (Exception e) {}
                midiFallbackPool[i] = null;
            }
        }
    }

    private void doStopActiveSfx() {
        if (activeSfxPlayer != null) {
            if (activeSfxPlayer.getState() == 0) activeSfxPlayer.close();
            else try { activeSfxPlayer.stop(); } catch (Exception e) {}
            activeSfxPlayer = null;
        }
    }

    private void doCloseAllSfx() {
        doStopActiveSfx();
        for (int i = 0; i < SFX_COUNT; i++) {
            if (sfxPool[i] != null) {
                try { sfxPool[i].stop(); } catch (Exception e) {}
                try { sfxPool[i].deallocate(); } catch (Exception e) {}
                try { sfxPool[i].close(); } catch (Exception e) {}
                sfxPool[i] = null;
            }
        }
    }
}
