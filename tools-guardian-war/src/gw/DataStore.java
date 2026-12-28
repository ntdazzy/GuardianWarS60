package gw;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import javax.microedition.lcdui.Image;
import javax.microedition.rms.RecordStore;

/**
 * DataStore v3.0 — Cơ sở dữ liệu trung tâm Guardian War Ultimate Edition:
 * - Đầy đủ 56 Anh Hùng x 2 Kỹ năng thật (Skill 1 Lv.1 + Skill 2 Lv.10/20/40/50 từ HeroConfig gốc + Thức tỉnh Lv.71..80).
 * - Túi Đồ Rơi Trang Bị Thật (24 ô hành trang, 5 Phẩm chất Thường->Thần Thoại, Cường hóa +0..+20, Dòng phụ %Công/%Máu/%Chí mạng/%Hút máu/%Né).
 * - Lộ trình Xây dựng Công trình Làng Caerleon (WorldBuildingConfig), Mỏ Vàng & Mỏ Đá Tự Động (MiningInfoConfig), Thương Nhân Đổi Đồ (WorldNPCExchangeConfig).
 * - Sự kiện & Phúc lợi: Điểm danh 7 Ngày, Vòng quay May mắn, Chặt rừng nhận thưởng, Mã quà tặng Giftcode.
 * - Quản lý RAM Streaming thông minh cho Nokia E72: chỉ giữ đúng 1 bản đồ địa hình (/maps/m0..9.png) & 1 ảnh nền UI trong RAM tại mỗi thời điểm!
 */
public final class DataStore {
    private static final String RMS_NAME = "GW_E72_SAVE_V3";
    private static final int SAVE_MAGIC = 0x47575333; // 'GWS3'

    // 1. Dữ liệu tĩnh 56 Anh Hùng (GWD3)
    public static int heroCount;
    public static String[] heroName;
    public static String[] heroRole;
    public static String[] heroSkill1Name;
    public static String[] heroSkill2Name;
    public static short[] heroOrigId;
    public static byte[] heroGroup;     // 1=Sức mạnh, 2=Trí tuệ, 3=Nhanh nhẹn
    public static byte[] heroRarity;    // 0=Thường, 1=Hiếm, 2=Sử thi, 3=Huyền thoại
    public static byte[] heroIsRanged;
    public static byte[] heroSpd;
    public static short[] heroBaseHp;
    public static short[] heroBaseAtk;
    public static short[] heroHpPerLv;
    public static short[] heroAtkPerLv;
    public static short[] heroRange;
    public static byte[] heroCrit;
    public static byte[] heroSk1Vfx;
    public static byte[] heroSk1Icon;
    public static short[] heroSk1Cd;
    public static byte[] heroSk2Vfx;
    public static byte[] heroSk2Passive;
    public static short[] heroSk2Cd;

    // 2. Bảng chi phí Nâng cấp Tướng Lv.2..80
    public static final short[] upgFragCost = new short[81];
    public static final short[] upgMeatCost = new short[81];
    public static final short[] upgGoldCost = new short[81];
    public static final short[] upgAwakenCost = new short[81];

    // 3. Bảng 6 Cấp độ Cổng Khải Huyền
    public static final int[] gachaLvReq = new int[6];
    public static final byte[][] gachaRates = new byte[6][4];

    // 4. Quái (24), Đại Boss (16), Thú cưng (15), Trang bị gốc (40), Cổ vật (24)
    public static int enemyCount;
    public static String[] enemyName;
    public static byte[] enemyIsRanged;

    public static int bossCount;
    public static String[] bossName;
    public static byte[] bossAoeStyle;

    public static int petCount;
    public static String[] petName;
    public static byte[] petAtkPct;
    public static byte[] petHpPct;

    public static int eqCount;
    public static String[] eqName;
    public static byte[] eqSlot;
    public static byte[] eqTier;
    public static short[] eqAtk;
    public static short[] eqHp;
    public static byte[] eqCrit;

    public static int colCount;
    public static String[] colName;
    public static byte[] colStatType;
    public static byte[] colBonusPct;

    // 5. 20 Vùng đất 3 Thế Giới & 5 Hầm ngục Cuộn
    public static int zoneCount;
    public static String[] zoneName;
    public static byte[] zoneWorld;
    public static byte[] zoneBiome;
    public static byte[] zoneTree;
    public static short[] zoneFogWood;
    public static byte[] zoneRescueHero;
    public static short[] zoneRescueMeat;
    public static byte[] zoneRecLv;
    public static byte[] zoneEnemy1;
    public static byte[] zoneEnemy2;
    public static byte[] zoneBossIdx;
    public static byte[] zoneDungeonLink;

    public static int dungeonCount;
    public static String[] dungeonName;
    public static byte[] dungeonBiome;
    public static byte[] dungeonLv;
    public static byte[] dungeonE1;
    public static byte[] dungeonE2;
    public static byte[] dungeonBoss;

    // =========================================================================
    // TRẠNG THÁI NGƯỜI CHƠI & KHO VẬT PHẨM (LƯU OFFLINE TRONG RMS GWS3)
    // =========================================================================
    public static boolean hasSaveOnDisk;
    public static int playerLv = 1;
    public static int playerExp = 0;

    // 13 Tài nguyên & Vật phẩm chuẩn bản gốc
    public static int gold;
    public static int gems;
    public static int meat;
    public static int wood;
    public static int crystal;
    public static int scrolls;
    public static int petEggs;
    public static int refreshTickets;
    public static int awakenStones;
    public static int enhStones;     // Đá Cường Hóa Trang Bị (+1..+20)
    public static int pvpMedals;     // Huy Chương Đấu Trường
    public static int bossBadges;    // Huy Hiệu Boss Thế Giới
    public static int luckyTokens;   // Xu Vòng Quay May Mắn

    // Sân Huấn Luyện 2 Nhánh
    public static int stBranch1Lv = 0;
    public static final byte[] stBranch2Lv = new byte[6];

    // Mỏ Vàng & Mỏ Đá Lục Bảo Tự Động tại Làng Caerleon (MiningInfoConfig)
    public static int goldMineLv = 1;
    public static int crystalMineLv = 1;
    public static int storedMineGold = 0;
    public static int storedMineCrystal = 0;

    // Lộ trình Xây dựng 8 Công trình chính tại Làng Caerleon (WorldBuildingConfig):
    // 0:Cây ước nguyện, 1:Cổng khải huyền, 2:Bảng nhiệm vụ, 3:Cổng dịch chuyển,
    // 4:Lò rèn (5 Gỗ), 5:Sân huấn luyện (10 Gỗ), 6:Tháp mỏ tự động (12 Gỗ), 7:Khinh khí cầu & Trại Pet (15 Gỗ)
    public static final byte[] townBldgBuilt = new byte[8];
    public static final short[] townBldgWoodFed = new short[8];
    public static final short[] TOWN_BLDG_WOOD_REQ = { 0, 0, 0, 0, 5, 10, 12, 15 };

    // Đặc quyền & Xếp hạng
    public static int vipSkipAds = 0;
    public static int battlePassVip = 0;
    public static int darkTowerFloor = 1;
    public static int pvpRankPts = 1000;
    public static int bestWorldBossDmg = 0;
    public static int worldDifficultyLv = 1; // WorldLevelInfoConfig (1..10)

    // Tiến độ 56 Anh Hùng & Đội hình 6 người
    public static short[] heroLv;
    public static short[] heroShards;
    public static final int[] squad = new int[] { 0, -1, -1, -1, -1, -1 };

    // 15 Thú cưng
    public static byte[] petLv;
    public static byte[] petAwaken;
    public static int activePet = -1;

    // Hệ thống Trang Bị Mặc (6 Ô + Ô Nhẫn 6) KÈM Cấp Cường Hóa (+0..+20), Phẩm Chất (0..4) & Dòng Phụ!
    public static final int[] equipped = new int[] { -1, -1, -1, -1, -1, -1 };
    public static int equippedRing = -1;
    public static final byte[] eqSlotEnhLv = new byte[7];   // +0..+20 cho 6 ô + ô nhẫn (index 6)
    public static final byte[] eqSlotRarity = new byte[7];  // 0..4 (Thường -> Thần thoại)
    public static final byte[] eqSlotSubType = new byte[7]; // 0=%Công, 1=%Máu, 2=%Chí mạng, 3=%Hút máu, 4=%Né tránh
    public static final byte[] eqSlotSubVal = new byte[7];  // 0..25%
    public static byte[] eqOwned;

    // Hành trang 24 món Trang Bị Rơi Từ Quái / Boss / Rương (EquipmentInventoryConfig)
    public static final int BAG_SIZE = 24;
    public static final short[] bagEqId = new short[BAG_SIZE]; // -1 = trống
    public static final byte[] bagRarity = new byte[BAG_SIZE];
    public static final byte[] bagEnhLv = new byte[BAG_SIZE];
    public static final byte[] bagSubType = new byte[BAG_SIZE];
    public static final byte[] bagSubVal = new byte[BAG_SIZE];

    // 24 Cổ vật (6 Bộ Set x 4 món)
    public static byte[] colLv;

    // Nhiệm vụ, Sự kiện Điểm danh 7 Ngày, Chặt Rừng & Giftcode
    public static final short[] dailyProg = new short[5];
    public static final byte[] dailyClaimed = new byte[5];
    public static int bpExp = 0;
    public static int bpClaimedLv = 0;
    public static int dungeonDiff = 0;
    public static int pvpStatueLv = 0;
    public static byte tutorialDone = 0;
    public static int checkInMask = 0;       // Bitmask 7 ngày điểm danh
    public static int deforestClaimedLv = 0; // Mốc chặt rừng đã nhận
    public static int giftCodeMask = 0;      // Bitmask 4 Giftcode chính chủ

    // Tiến độ 20 Vùng đất 3 Thế Giới
    public static byte[] zoneUnlocked;
    public static short[] zoneWoodFed;
    public static byte[] zoneInnerFogCleared;
    public static short[] zoneInnerWoodFed;
    public static byte[] zoneRescueDone;
    public static byte[] zoneChestDone;
    public static byte[] zoneBossCleared;
    public static int currentZone = 0;

    // Chuỗi Nhiệm vụ Lộ trình Cốt truyện (StoryQuestConfig)
    public static int questIdx = 0;
    public static int questProgress = 0;
    public static int totalKills = 0;
    public static int totalChops = 0;
    public static int totalGachaSpins = 0;
    public static int totalBuilds = 0;

    // Cài đặt Âm thanh & MOD + AUTO FARM AFK 4 Chế độ (0=Tắt, 1=Farm Quái & Gỗ, 2=Auto Leo 20 Vùng, 3=Auto Phó Bản & Tháp)
    public static boolean modGodMode = false;
    public static int modDmgMult = 1;
    public static boolean modNoCooldown = false;
    public static boolean modFastSpeed = false;
    public static boolean modLuckyGacha = false;
    public static int modAutoFarmMode = 0;
    public static boolean bgmEnabled = true;
    public static boolean sfxEnabled = true;

    // Bộ đệm Chỉ số Chiến đấu O(1) (Dirty-Flag Cache) — loại bỏ hoàn toàn vòng lặp 56 tướng x 24 cổ vật mỗi đòn đánh 60 FPS!
    private static boolean statsDirty = true;
    private static int[] cachedHeroMaxHp;
    private static int[] cachedHeroAtk;
    private static byte[] cachedHeroCrit;
    private static int cachedSquadLifesteal = 0;
    private static int cachedSquadEvasion = 0;
    private static int cachedSquadPower = 0;

    // =========================================================================
    // BỘ ĐỆM ĐỒ HỌA STREAMING & TRUE-LRU (CHỈ GIỮ 1 MAP ĐỊA HÌNH TRONG RAM!)
    // =========================================================================
    public static Image imgIcons;
    public static Image imgSkillIcons;
    public static Image imgHeroIcons;
    public static Image imgBossIcons;
    public static Image imgPetIcons;
    public static Image imgUiSkin;
    public static Image imgProps;
    public static Image imgNpcs;
    public static Image imgProj;

    private static Image imgLogo;
    private static Image imgBldgTown;
    private static Image imgBldgField;
    private static Image imgEqIcons;
    private static Image imgColIcons;
    private static Image curMenuBg;
    private static int curMenuBgKind = 0;

    private static Image curMapImg;
    private static int curMapId = -1;

    private static final Image[] vfxStrips = new Image[DataStore.VFX_STRIP_COUNT];
    private static final int[] vfxCacheStamp = new int[DataStore.VFX_STRIP_COUNT];
    private static Image cachedPetSheet;
    private static int cachedPetIdx = -1;

    private static Image[] heroSheetCache;
    private static int[] heroCacheStamp;
    private static Image[] enemySheetCache;
    private static int[] enemyCacheStamp;
    private static Image[] bossSheetCache;
    private static int curCachedBoss = -1;
    private static int cacheClock = 1;

    public static final int MAX_RESOURCE = 999999999;
    public static final short MAX_HERO_LV = 80;
    public static final short MAX_SHARDS = 9999;

    public static final int BG_NONE   = 0;
    public static final int BG_GACHA  = 1;
    public static final int BG_HERO   = 2;
    public static final int BG_PET    = 3;
    public static final int BG_PVP    = 4;
    public static final int BG_TITLE  = 5;
    public static final int BG_FORGE  = 6;
    public static final int BG_WMAP1  = 7;
    public static final int BG_WMAP2  = 8;
    public static final int BG_WMAP3  = 9;

    public static int clampAdd(int cur, int delta) {
        if (delta <= 0) return cur;
        long sum = (long) cur + (long) delta;
        return sum > MAX_RESOURCE ? MAX_RESOURCE : (int) sum;
    }

    public static void addHeroShards(int hIdx, int delta) {
        if (hIdx < 0 || hIdx >= heroCount || delta <= 0) return;
        int sum = (int) heroShards[hIdx] + delta;
        if (sum > MAX_SHARDS) sum = MAX_SHARDS;
        heroShards[hIdx] = (short) sum;
    }

    public static int getPlayerExpReq(int lv) {
        return 40 + lv * 35 + (lv * lv) * 2;
    }

    public static boolean addPlayerExp(int expDelta) {
        if (expDelta <= 0 || playerLv >= 80) return false;
        playerExp += expDelta;
        boolean leveled = false;
        while (playerLv < 80) {
            int req = getPlayerExpReq(playerLv);
            if (playerExp >= req) {
                playerExp -= req;
                playerLv++;
                gems = clampAdd(gems, 30);
                gold = clampAdd(gold, 200 + playerLv * 35);
                luckyTokens = clampAdd(luckyTokens, 1);
                leveled = true;
            } else {
                break;
            }
        }
        return leveled;
    }

    // 0..11 = dải gốc (đã vẽ lại 01/02/03/07/08/11 bằng vfx_gen.py), 12 = Mưa hoa hồng (Poison Rose)
    public static final int VFX_STRIP_COUNT = 13;

    /**
     * Sửa dữ liệu chiêu thức trích xuất sai trong data.bin.
     * Mỗi dòng: chỉ số tướng, tiền tố tên (khóa an toàn), VFX chiêu 1, VFX chiêu 2 (-1 = giữ), tên chiêu 1, tên chiêu 2 (null = giữ).
     * VFX quyết định cả hình lẫn kiểu đánh: 0 chém vùng, 1 lốc xoáy quanh mình, 2 mưa tên 3 mũi, 3 nổ lửa,
     * 4 hồi máu, 5 sét nảy 4 mục tiêu, 6 băng nảy 4 mục tiêu, 7 trảm bóng tối 1 mục tiêu chí mạng,
     * 8 pháo năng lượng vùng, 9 địa chấn, 10 hào quang hồi + sát thương, 11 xúc tu chí mạng, 12 mưa hoa hồng.
     */
    private static final Object[][] SKILL_FIXES = {
        // Ánh xạ hiệu ứng sai so với tên chiêu
        { new int[] { 8, 7, 11 },   "Vampire",  null, null },
        { new int[] { 9, 1, -1 },   "Kazetsu",  null, null },              // Phong bộ -> lốc xoáy
        { new int[] { 10, 3, 8 },   "Dark Tem", null, null },              // Đạn lửa -> lửa, Cầu năng lượng -> pháo
        { new int[] { 12, -1, 10 }, "Armour",   null, null },              // Sức chống chịu -> hào quang
        { new int[] { 15, -1, 7 },  "Alice",    null, null },              // Ngắm tỉa -> 1 phát chí mạng
        { new int[] { 19, 6, -1 },  "Doctor",   null, null },              // Độc dược -> hàn độc
        { new int[] { 23, -1, 10 }, "Yoku",     null, null },              // Chuyển đổi trạng thái -> hào quang
        { new int[] { 28, -1, 10 }, "Hammer",   null, null },              // Khiêu chiến -> hào quang
        { new int[] { 31, 6, -1 },  "Poseidon", null, null },              // Sóng thần -> sóng nước/băng
        { new int[] { 33, -1, 9 },  "Panda",    null, null },              // Rừng trúc -> địa chấn
        { new int[] { 37, -1, 10 }, "Spear",    null, null },              // Trái tim dũng cảm -> hào quang
        { new int[] { 40, 3, -1 },  "Cannon",   null, null },              // Pháo lan rộng -> nổ lửa
        { new int[] { 43, 7, -1 },  "Pirate",   null, null },              // Phát bắn yếu huyệt -> chí mạng
        { new int[] { 45, -1, 5 },  "Mechaman", null, null },              // Ngục tù sấm sét -> sét
        { new int[] { 46, 1, -1 },  "Dark Bla", null, null },              // Bão kiếm -> lốc xoáy
        { new int[] { 48, 9, 4 },   "Treant",   null, null },              // Gọi đệ cây / Cây cối bành trướng
        // 7 tướng bị chép nhầm chiêu của Arthur (Đòn quyết định / Khích lệ)
        { new int[] { 47, 7, 11 },  "Joker",    "Lá bài tử thần", "Trò hề ma quái" },
        { new int[] { 50, 8, 11 },  "Demon",    "Nét bút quỷ", "Mực đen phong ấn" },
        { new int[] { 51, 12, 6 },  "Poison",   "Mưa hoa hồng độc", "Gai độc" },
        { new int[] { 52, 7, 11 },  "Void",     "Chém hư không", "Vực thẳm nuốt chửng" },
        { new int[] { 53, 7, 11 },  "Death",    "Lưỡi hái tử thần", "Gặt linh hồn" },
        { new int[] { 54, 9, 10 },  "Shield",   "Khiên chấn động", "Tường thành bất diệt" },
        { new int[] { 55, 8, 3 },   "Krixa",    "Pháo plasma", "Tên lửa chùm" },
    };

    // ---------------------------------------------------------------------
    // HIỆU ỨNG TRẠNG THÁI CỦA CHIÊU (khôi phục theo hệ StatusEffect của bản Android gốc:
    // TauntStatusEffect, FocusDefense/BattleEndure, Encourage/FrontlineCourage, HealInterval,
    // EvilCurse, Electrocute/EarthShake, Execute, BloodThirsty, Enrage/Frenzy)
    // ---------------------------------------------------------------------
    public static final byte FX_NONE = 0, FX_TAUNT = 1, FX_TEAM_DEF = 2, FX_TEAM_ATK = 3, FX_TEAM_HOT = 4,
        FX_CURSE = 5, FX_STUN = 6, FX_EXECUTE = 7, FX_LIFESTEAL = 8, FX_RAGE = 9;
    public static byte[] heroSk1Fx;
    public static byte[] heroSk2Fx;
    public static String[] heroFxDesc;

    private static final String[] FX_TAG_NAMES = {
        "", "Khiêu khích", "Giáp đội", "Công đội", "Hồi máu",
        "Nguyền", "Choáng", "Kết liễu", "Hút máu", "Cuồng nộ"
    };

    private static final byte T = FX_TAUNT, D = FX_TEAM_DEF, A = FX_TEAM_ATK, H = FX_TEAM_HOT,
        C = FX_CURSE, S = FX_STUN, X = FX_EXECUTE, L = FX_LIFESTEAL, R = FX_RAGE, O = FX_NONE;

    /** Cặp {chiêu 1, chiêu 2} cho 56 tướng theo đúng tên chiêu gốc. */
    private static final byte[] HERO_SKILL_FX = {
        X, A,   // 0  Arthur: Đòn quyết định / Khích lệ
        O, S,   // 1  Woddy: Chặt gỗ / Bổ rìu
        O, H,   // 2  Dryad Renna: Đá chữa lành / Phước lành
        O, O,   // 3  Nimer: Thợ săn kho báu / (nội tại)
        O, O,   // 4  Racher: Bắn liên hoàn / (nội tại)
        O, O,   // 5  Jena: Chữa lành / (nội tại)
        X, O,   // 6  Blade Kyrico: Tấn công điểm yếu / Dao hỗn loạn
        R, L,   // 7  Werewolf Jack: Giận dữ / Gọi trăng
        L, C,   // 8  Vampire Merlyn: Bầy quỷ dơi / Ác mộng đẫm máu
        R, O,   // 9  Kazetsu: Phong bộ / Cuồng phong
        O, C,   // 10 Dark Temarin: Đạn lửa / Cầu năng lượng
        A, H,   // 11 Kitsune Mako: Ban phước / Tái sinh
        S, T,   // 12 Armour Barde: Cú bổ ngàn cân / Sức chống chịu
        O, C,   // 13 Fire Spirit Auri: Hỏa đạn / Đất bùng cháy
        O, O,   // 14 Frost Meridan: Bắn uy lực / (nội tại)
        O, X,   // 15 Alice Gunslinger: Nổ lửa / Ngắm tỉa
        O, D,   // 16 Witch Morgan: Phép chữa lành / Bí thuật
        O, S,   // 17 Ninja Kaiden: Phóng phi tiêu / Bom khói
        O, S,   // 18 Wizard Gundarf: Tia chớp / Giật sét khổng lồ
        C, C,   // 19 Doctor Vex: Độc dược / Đại dịch bệnh
        O, O,   // 20 Sword Fish Taiki: Chém rộng / Lốc xoáy kiếm
        O, H,   // 21 St.Lucia: Cầu nguyện / Thanh tẩy
        S, D,   // 22 Valkyrie Arael: Ánh sáng trừng phạt / Hào quang nữ thần
        O, R,   // 23 Yoku: Cột năng lượng / Chuyển đổi trạng thái
        X, O,   // 24 Pike Thrust: Đâm xuyên / (nội tại)
        R, L,   // 25 Berserker Uld: Điên loạn / Cuồng sát
        O, T,   // 26 Warrior Ivarr: Chém lửa / Siêu chống chịu
        O, D,   // 27 Taoist Laozi: Liên hoàn kích / Bất khả xâm phạm
        S, T,   // 28 Hammer Grimli: Búa bổ / Khiêu chiến
        S, S,   // 29 Winter: Vụ nổ băng giá / Mưa băng
        O, O,   // 30 Dancer Luna: Ném quạt / Quạt quay
        S, O,   // 31 Poseidon: Sóng thần / Bão tố
        O, S,   // 32 Monka: Nộ long cước / Đại địa chấn
        R, D,   // 33 Panda Jianjun: Cuồng đao / Rừng trúc
        X, O,   // 34 Huntress Itzel: Xuyên táo / Bão giáo
        O, R,   // 35 Druid Bakhul: Vuốt hoang dã / Linh hồn hoang dã
        H, O,   // 36 Boomerang: Đặc tính tự nhiên / Boomerang cháy rực
        O, A,   // 37 Spear Man Leo: Ném lao / Trái tim dũng cảm
        S, O,   // 38 Monkey King: Gậy thần / (nội tại)
        O, C,   // 39 Dragon Archer: Tên nổ / Hơi thở của rồng
        O, S,   // 40 Cannon Girl: Pháo lan rộng / Bom băng
        S, C,   // 41 Elementalist: Lửa và băng / Bậc thầy nguyên tố
        O, O,   // 42 Sword Saint: Kiếm bay / Bão kiếm
        X, S,   // 43 Pirate: Phát bắn yếu huyệt / Mưa bom
        X, A,   // 44 King Arthur: Nhát chém hủy diệt / Khích lệ nâng cấp
        O, S,   // 45 Mechaman: Tên lửa đuổi / Ngục tù sấm sét
        O, L,   // 46 Dark Blade: Bão kiếm / Bóng ma
        X, C,   // 47 Joker: Lá bài tử thần / Trò hề ma quái
        T, H,   // 48 Treant: Gọi đệ cây / Cây cối bành trướng
        S, A,   // 49 Knight Cavalry: Đập hai lần / Cổ vũ đầu chiến tuyến
        O, S,   // 50 Demon Brush: Nét bút quỷ / Mực đen phong ấn
        C, O,   // 51 Poison Rose: Mưa hoa hồng độc / Gai độc
        X, C,   // 52 Void Knight: Chém hư không / Vực thẳm nuốt chửng
        X, L,   // 53 Death Reaper: Lưỡi hái tử thần / Gặt linh hồn
        S, T,   // 54 Shield Knight: Khiên chấn động / Tường thành bất diệt
        O, S,   // 55 Krixa-0: Pháo plasma / Tên lửa chùm
    };

    private static void applySkillFixes() {
        heroSk1Fx = new byte[heroCount];
        heroSk2Fx = new byte[heroCount];
        int n = HERO_SKILL_FX.length / 2;
        for (int h = 0; h < heroCount && h < n; h++) {
            heroSk1Fx[h] = HERO_SKILL_FX[h * 2];
            heroSk2Fx[h] = HERO_SKILL_FX[h * 2 + 1];
        }
        for (int i = 0; i < SKILL_FIXES.length; i++) {
            int[] v = (int[]) SKILL_FIXES[i][0];
            int h = v[0];
            if (h < 0 || h >= heroCount || !heroName[h].startsWith((String) SKILL_FIXES[i][1])) continue;
            if (v[1] >= 0) heroSk1Vfx[h] = (byte) v[1];
            if (v[2] >= 0) heroSk2Vfx[h] = (byte) v[2];
            if (SKILL_FIXES[i][2] != null) heroSkill1Name[h] = (String) SKILL_FIXES[i][2];
            if (SKILL_FIXES[i][3] != null) heroSkill2Name[h] = (String) SKILL_FIXES[i][3];
        }
        // Suy ra nhãn vai trò thực tế & chuỗi hiệu ứng gọn từ chính bộ chiêu gốc (0 cấp phát khi vẽ)
        heroFxDesc = new String[heroCount];
        for (int h = 0; h < heroCount; h++) {
            int f1 = heroSk1Fx[h] & 0xFF;
            int f2 = heroSk2Fx[h] & 0xFF;
            boolean heal1 = ((heroSk1Vfx[h] & 0xFF) == 4);
            if (f1 == FX_TAUNT || f2 == FX_TAUNT) heroRole[h] = "Đỡ đòn";
            else if (heal1 || f1 == FX_TEAM_HOT || f2 == FX_TEAM_HOT) heroRole[h] = "Hỗ trợ";
            else if (f1 == FX_TEAM_DEF || f2 == FX_TEAM_DEF) heroRole[h] = "Hộ vệ";
            else if (f1 == FX_EXECUTE || f2 == FX_EXECUTE || f1 == FX_LIFESTEAL || f2 == FX_LIFESTEAL) heroRole[h] = "Sát thủ";
            else if (f1 == FX_RAGE || f2 == FX_RAGE) heroRole[h] = "Đấu sĩ";
            else if (f1 == FX_CURSE || f2 == FX_CURSE || f1 == FX_STUN || f2 == FX_STUN) heroRole[h] = (heroGroup[h] == 2) ? "Pháp sư" : "Khống chế";
            else if (heroIsRanged[h] != 0) heroRole[h] = (heroGroup[h] == 2) ? "Pháp sư" : "Xạ thủ";
            else heroRole[h] = "Chiến binh";

            String s1 = (f1 > 0 && f1 < FX_TAG_NAMES.length) ? FX_TAG_NAMES[f1] : "";
            String s2 = (f2 > 0 && f2 < FX_TAG_NAMES.length && f2 != f1) ? FX_TAG_NAMES[f2] : "";
            if (s1.length() > 0 && s2.length() > 0) heroFxDesc[h] = s1 + " • " + s2;
            else if (s1.length() > 0) heroFxDesc[h] = s1;
            else heroFxDesc[h] = s2;
        }
    }

    public static void init() {
        if (heroCount > 0) return;
        try {
            Class loaderCls = (GuardianWarMIDlet.instance != null) ? GuardianWarMIDlet.instance.getClass() : (new DataStore()).getClass();
            InputStream raw = loaderCls.getResourceAsStream("/data.bin");
            DataInputStream dis = new DataInputStream(raw);
            int m0 = dis.readByte(), m1 = dis.readByte(), m2 = dis.readByte(), m3 = dis.readByte();
            if (m0 != 'G' || m1 != 'W' || m2 != 'D' || m3 != '3') {
                throw new RuntimeException("Bad GWD3");
            }

            heroCount = dis.readUnsignedShort();
            heroName = new String[heroCount];
            heroRole = new String[heroCount];
            heroSkill1Name = new String[heroCount];
            heroSkill2Name = new String[heroCount];
            heroOrigId = new short[heroCount];
            heroGroup = new byte[heroCount];
            heroRarity = new byte[heroCount];
            heroIsRanged = new byte[heroCount];
            heroSpd = new byte[heroCount];
            heroBaseHp = new short[heroCount];
            heroBaseAtk = new short[heroCount];
            heroHpPerLv = new short[heroCount];
            heroAtkPerLv = new short[heroCount];
            heroRange = new short[heroCount];
            heroCrit = new byte[heroCount];
            heroSk1Vfx = new byte[heroCount];
            heroSk1Icon = new byte[heroCount];
            heroSk1Cd = new short[heroCount];
            heroSk2Vfx = new byte[heroCount];
            heroSk2Passive = new byte[heroCount];
            heroSk2Cd = new short[heroCount];

            for (int i = 0; i < heroCount; i++) {
                heroName[i] = dis.readUTF();
                heroRole[i] = dis.readUTF();
                heroSkill1Name[i] = dis.readUTF();
                heroSkill2Name[i] = dis.readUTF();
                heroOrigId[i] = (short) dis.readUnsignedShort();
                heroGroup[i] = (byte) dis.readUnsignedByte();
                heroRarity[i] = (byte) dis.readUnsignedByte();
                heroIsRanged[i] = (byte) dis.readUnsignedByte();
                heroSpd[i] = (byte) dis.readUnsignedByte();
                heroBaseHp[i] = (short) dis.readUnsignedShort();
                heroBaseAtk[i] = (short) dis.readUnsignedShort();
                heroHpPerLv[i] = (short) dis.readUnsignedShort();
                heroAtkPerLv[i] = (short) dis.readUnsignedShort();
                heroRange[i] = (short) dis.readUnsignedByte();
                heroCrit[i] = (byte) dis.readUnsignedByte();
                heroSk1Vfx[i] = (byte) dis.readUnsignedByte();
                heroSk1Icon[i] = (byte) dis.readUnsignedByte();
                heroSk1Cd[i] = (short) dis.readUnsignedShort();
                heroSk2Vfx[i] = (byte) dis.readUnsignedByte();
                heroSk2Passive[i] = (byte) dis.readUnsignedByte();
                heroSk2Cd[i] = (short) dis.readUnsignedShort();
            }
            applySkillFixes();

            for (int lv = 2; lv <= 80; lv++) {
                upgFragCost[lv] = (short) dis.readUnsignedShort();
                upgMeatCost[lv] = (short) dis.readUnsignedShort();
                upgGoldCost[lv] = (short) dis.readUnsignedShort();
                upgAwakenCost[lv] = (short) dis.readUnsignedShort();
            }

            for (int gi = 0; gi < 6; gi++) {
                gachaLvReq[gi] = dis.readInt();
                for (int r = 0; r < 4; r++) {
                    gachaRates[gi][r] = (byte) dis.readUnsignedByte();
                }
            }

            enemyCount = dis.readUnsignedShort();
            enemyName = new String[enemyCount];
            enemyIsRanged = new byte[enemyCount];
            for (int i = 0; i < enemyCount; i++) {
                enemyName[i] = dis.readUTF();
                dis.readUnsignedShort();
                enemyIsRanged[i] = (byte) dis.readUnsignedByte();
            }

            bossCount = dis.readUnsignedShort();
            bossName = new String[bossCount];
            bossAoeStyle = new byte[bossCount];
            for (int i = 0; i < bossCount; i++) {
                bossName[i] = dis.readUTF();
                dis.readUnsignedShort();
                bossAoeStyle[i] = (byte) dis.readUnsignedByte();
            }

            petCount = dis.readUnsignedShort();
            petName = new String[petCount];
            petAtkPct = new byte[petCount];
            petHpPct = new byte[petCount];
            for (int i = 0; i < petCount; i++) {
                petName[i] = dis.readUTF();
                petAtkPct[i] = (byte) dis.readUnsignedByte();
                petHpPct[i] = (byte) dis.readUnsignedByte();
            }

            eqCount = dis.readUnsignedShort();
            eqName = new String[eqCount];
            eqSlot = new byte[eqCount];
            eqTier = new byte[eqCount];
            eqAtk = new short[eqCount];
            eqHp = new short[eqCount];
            eqCrit = new byte[eqCount];
            for (int i = 0; i < eqCount; i++) {
                eqName[i] = dis.readUTF();
                eqSlot[i] = (byte) dis.readUnsignedByte();
                eqTier[i] = (byte) dis.readUnsignedByte();
                eqAtk[i] = (short) dis.readUnsignedShort();
                eqHp[i] = (short) dis.readUnsignedShort();
                eqCrit[i] = (byte) dis.readUnsignedByte();
            }

            colCount = dis.readUnsignedShort();
            colName = new String[colCount];
            colStatType = new byte[colCount];
            colBonusPct = new byte[colCount];
            for (int i = 0; i < colCount; i++) {
                colName[i] = dis.readUTF();
                colStatType[i] = (byte) dis.readUnsignedByte();
                colBonusPct[i] = (byte) dis.readUnsignedByte();
            }

            zoneCount = dis.readUnsignedShort();
            zoneName = new String[zoneCount];
            zoneWorld = new byte[zoneCount];
            zoneBiome = new byte[zoneCount];
            zoneTree = new byte[zoneCount];
            zoneFogWood = new short[zoneCount];
            zoneRescueHero = new byte[zoneCount];
            zoneRescueMeat = new short[zoneCount];
            zoneRecLv = new byte[zoneCount];
            zoneEnemy1 = new byte[zoneCount];
            zoneEnemy2 = new byte[zoneCount];
            zoneBossIdx = new byte[zoneCount];
            zoneDungeonLink = new byte[zoneCount];
            for (int i = 0; i < zoneCount; i++) {
                zoneName[i] = dis.readUTF();
                dis.readUnsignedByte();
                zoneWorld[i] = (byte) dis.readUnsignedByte();
                zoneBiome[i] = (byte) dis.readUnsignedByte();
                zoneTree[i] = (byte) dis.readUnsignedByte();
                zoneFogWood[i] = (short) dis.readUnsignedShort();
                zoneRescueHero[i] = dis.readByte();
                zoneRescueMeat[i] = (short) dis.readUnsignedShort();
                zoneRecLv[i] = (byte) dis.readUnsignedByte();
                zoneEnemy1[i] = (byte) dis.readUnsignedByte();
                zoneEnemy2[i] = (byte) dis.readUnsignedByte();
                zoneBossIdx[i] = dis.readByte();
                zoneDungeonLink[i] = dis.readByte();
            }

            dungeonCount = dis.readUnsignedShort();
            dungeonName = new String[dungeonCount];
            dungeonBiome = new byte[dungeonCount];
            dungeonLv = new byte[dungeonCount];
            dungeonE1 = new byte[dungeonCount];
            dungeonE2 = new byte[dungeonCount];
            dungeonBoss = new byte[dungeonCount];
            for (int i = 0; i < dungeonCount; i++) {
                dungeonName[i] = dis.readUTF();
                dungeonBiome[i] = (byte) dis.readUnsignedByte();
                dungeonLv[i] = (byte) dis.readUnsignedByte();
                dungeonE1[i] = (byte) dis.readUnsignedByte();
                dungeonE2[i] = (byte) dis.readUnsignedByte();
                dungeonBoss[i] = (byte) dis.readUnsignedByte();
            }
            dis.close();

            heroLv = new short[heroCount];
            heroShards = new short[heroCount];
            cachedHeroMaxHp = new int[heroCount];
            cachedHeroAtk = new int[heroCount];
            cachedHeroCrit = new byte[heroCount];
            petLv = new byte[petCount];
            petAwaken = new byte[petCount];
            eqOwned = new byte[eqCount];
            colLv = new byte[colCount];

            zoneUnlocked = new byte[zoneCount];
            zoneWoodFed = new short[zoneCount];
            zoneInnerFogCleared = new byte[zoneCount];
            zoneInnerWoodFed = new short[zoneCount];
            zoneRescueDone = new byte[zoneCount];
            zoneChestDone = new byte[zoneCount];
            zoneBossCleared = new byte[zoneCount];

            heroSheetCache = new Image[heroCount];
            heroCacheStamp = new int[heroCount];
            enemySheetCache = new Image[enemyCount];
            enemyCacheStamp = new int[enemyCount];
            bossSheetCache = new Image[bossCount];

            imgIcons = Image.createImage("/icons.png");
            imgSkillIcons = Image.createImage("/skicons.png");
            imgHeroIcons = Image.createImage("/hicons.png");
            imgBossIcons = Image.createImage("/bicons.png");
            imgPetIcons = Image.createImage("/picons.png");
            imgUiSkin = Image.createImage("/ui/uiskin.png");
            imgProps = Image.createImage("/props.png");
            imgNpcs = Image.createImage("/npcs.png");
            imgProj = Image.createImage("/vfx/proj.png");

            checkSaveExists();
            resetNewGame(false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    // STREAMING BẢN ĐỒ ĐỊA HÌNH PRE-PAINTED & HIỆU ỨNG ĐA FRAME (NHẸ RAM TUYỆT ĐỐI!)
    // =========================================================================
    public static Image getMapImage(int mapId) {
        if (mapId < 0 || mapId > 9) mapId = 0;
        if (curMapId == mapId && curMapImg != null) return curMapImg;
        curMapImg = null;
        curMapId = -1;
        freeMenuAssets();
        freeLogoImage();
        System.gc();
        try {
            curMapImg = Image.createImage("/maps/m" + mapId + ".png");
            curMapId = mapId;
        } catch (Throwable t) {
            for (int i = 0; i < 12; i++) vfxStrips[i] = null;
            System.gc();
            try {
                curMapImg = Image.createImage("/maps/m" + mapId + ".png");
                curMapId = mapId;
            } catch (Throwable t2) {
                curMapImg = null;
            }
        }
        return curMapImg;
    }

    public static Image getVfxStrip(int fxId) {
        int id = (fxId >= 0 && fxId < VFX_STRIP_COUNT) ? fxId : 0;
        if (vfxStrips[id] != null) {
            vfxCacheStamp[id] = ++cacheClock;
            return vfxStrips[id];
        }
        int loaded = 0, oldestIdx = -1, oldestStamp = Integer.MAX_VALUE;
        for (int i = 0; i < VFX_STRIP_COUNT; i++) {
            if (vfxStrips[i] != null) {
                loaded++;
                if (vfxCacheStamp[i] < oldestStamp) {
                    oldestStamp = vfxCacheStamp[i];
                    oldestIdx = i;
                }
            }
        }
        if (loaded >= 4 && oldestIdx >= 0) {
            vfxStrips[oldestIdx] = null;
        }
        try {
            String p = "/vfx/fx" + (id < 10 ? ("0" + id) : Integer.toString(id)) + ".png";
            vfxStrips[id] = Image.createImage(p);
            vfxCacheStamp[id] = ++cacheClock;
        } catch (Throwable t) {}
        return vfxStrips[id];
    }

    public static Image getLogoImage() {
        if (imgLogo == null) {
            try { imgLogo = Image.createImage("/logo.png"); } catch (Throwable t) {}
        }
        return imgLogo;
    }

    public static void freeLogoImage() {
        imgLogo = null;
    }

    public static Image getMenuBackdrop(int kind) {
        if (kind <= BG_NONE) return null;
        if (curMenuBgKind == kind && curMenuBg != null) return curMenuBg;
        curMenuBg = null;
        curMenuBgKind = BG_NONE;
        // Giải phóng các dải VFX chiến đấu tạm thời khi mở Menu toàn màn hình để giữ đỉnh RAM S60v3 luôn < 3.5 MB!
        for (int i = 0; i < 12; i++) {
            if (i != 0 && i != 10) vfxStrips[i] = null;
        }
        for (int i = 0; i < enemyCount; i++) {
            enemySheetCache[i] = null;
        }
        System.gc();
        String path;
        switch (kind) {
            case BG_GACHA: path = "/ui/bg_gacha.png"; break;
            case BG_HERO:  path = "/ui/bg_hero.png";  break;
            case BG_PET:   path = "/ui/bg_pet.png";   break;
            case BG_PVP:   path = "/ui/bg_pvp.png";   break;
            case BG_TITLE: path = "/ui/bg_title.png"; break;
            case BG_FORGE: path = "/ui/bg_forge.png"; break;
            case BG_WMAP1: path = "/ui/wmap1.png";    break;
            case BG_WMAP2: path = "/ui/wmap2.png";    break;
            case BG_WMAP3: path = "/ui/wmap3.png";    break;
            default:       return null;
        }
        try {
            curMenuBg = Image.createImage(path);
            curMenuBgKind = kind;
        } catch (Throwable t) {
            curMenuBg = null;
        }
        return curMenuBg;
    }

    public static Image getEqIconsSheet() {
        if (imgEqIcons == null) {
            try { imgEqIcons = Image.createImage("/eqicons.png"); } catch (Throwable t) {}
        }
        return imgEqIcons;
    }

    public static Image getColIconsSheet() {
        if (imgColIcons == null) {
            try { imgColIcons = Image.createImage("/colicons.png"); } catch (Throwable t) {}
        }
        return imgColIcons;
    }

    public static void freeMenuAssets() {
        curMenuBg = null;
        curMenuBgKind = BG_NONE;
        System.gc();
        imgEqIcons = null;
        imgColIcons = null;
    }

    public static Image getTownBldgSheet() {
        imgBldgField = null;
        if (imgBldgTown == null) {
            try { imgBldgTown = Image.createImage("/bldg_town.png"); } catch (Throwable t) {}
        }
        return imgBldgTown;
    }

    public static Image getFieldBldgSheet() {
        imgBldgTown = null;
        if (imgBldgField == null) {
            try { imgBldgField = Image.createImage("/bldg_field.png"); } catch (Throwable t) {}
        }
        return imgBldgField;
    }

    public static Image getActivePetSheet() {
        if (activePet < 0 || activePet >= petCount) return null;
        if (cachedPetIdx == activePet && cachedPetSheet != null) return cachedPetSheet;
        cachedPetSheet = null;
        cachedPetIdx = -1;
        try {
            String p = "/p/" + (activePet < 10 ? ("0" + activePet) : Integer.toString(activePet)) + ".png";
            cachedPetSheet = Image.createImage(p);
            cachedPetIdx = activePet;
        } catch (Throwable t) {}
        return cachedPetSheet;
    }

    public static Image getHeroSheet(int idx) {
        if (idx < 0 || idx >= heroCount) return null;
        if (heroSheetCache[idx] != null) {
            heroCacheStamp[idx] = ++cacheClock;
            return heroSheetCache[idx];
        }
        int loaded = 0, oldestIdx = -1, oldestStamp = Integer.MAX_VALUE;
        for (int i = 0; i < heroCount; i++) {
            if (heroSheetCache[i] != null) {
                loaded++;
                if (!isInSquad(i) && heroCacheStamp[i] < oldestStamp) {
                    oldestStamp = heroCacheStamp[i];
                    oldestIdx = i;
                }
            }
        }
        if (loaded >= 7 && oldestIdx >= 0) {
            heroSheetCache[oldestIdx] = null;
        }
        try {
            String p = "/h/" + (idx < 10 ? ("0" + idx) : Integer.toString(idx)) + ".png";
            heroSheetCache[idx] = Image.createImage(p);
            heroCacheStamp[idx] = ++cacheClock;
        } catch (Throwable t) {
            for (int i = 0; i < heroCount; i++) if (!isInSquad(i)) heroSheetCache[i] = null;
            System.gc();
            try {
                String p = "/h/" + (idx < 10 ? ("0" + idx) : Integer.toString(idx)) + ".png";
                heroSheetCache[idx] = Image.createImage(p);
                heroCacheStamp[idx] = ++cacheClock;
            } catch (Throwable t2) {}
        }
        return heroSheetCache[idx];
    }

    public static Image getEnemySheet(int idx) {
        if (idx < 0 || idx >= enemyCount) return null;
        if (enemySheetCache[idx] != null) {
            enemyCacheStamp[idx] = ++cacheClock;
            return enemySheetCache[idx];
        }
        int loaded = 0, oldestIdx = -1, oldestStamp = Integer.MAX_VALUE;
        for (int i = 0; i < enemyCount; i++) {
            if (enemySheetCache[i] != null) {
                loaded++;
                if (enemyCacheStamp[i] < oldestStamp) {
                    oldestStamp = enemyCacheStamp[i];
                    oldestIdx = i;
                }
            }
        }
        if (loaded >= 3 && oldestIdx >= 0) enemySheetCache[oldestIdx] = null;
        try {
            String p = "/e/" + (idx < 10 ? ("0" + idx) : Integer.toString(idx)) + ".png";
            enemySheetCache[idx] = Image.createImage(p);
            enemyCacheStamp[idx] = ++cacheClock;
        } catch (Throwable t) {}
        return enemySheetCache[idx];
    }

    public static Image getBossSheet(int idx) {
        if (idx < 0 || idx >= bossCount) return null;
        if (bossSheetCache[idx] != null) return bossSheetCache[idx];
        if (curCachedBoss >= 0 && curCachedBoss < bossCount) bossSheetCache[curCachedBoss] = null;
        try {
            String p = "/b/" + (idx < 10 ? ("0" + idx) : Integer.toString(idx)) + ".png";
            bossSheetCache[idx] = Image.createImage(p);
            curCachedBoss = idx;
        } catch (Throwable t) {}
        return bossSheetCache[idx];
    }

    public static boolean isInSquad(int heroIdx) {
        int maxS = maxSquadSlots();
        for (int i = 0; i < maxS; i++) if (squad[i] == heroIdx) return true;
        return false;
    }

    public static int maxSquadSlots() {
        int s = 3 + (stBranch2Lv[0] & 0xFF);
        return s > 6 ? 6 : (s < 3 ? 3 : s);
    }

    public static int getGachaLevel() {
        for (int i = 0; i < 5; i++) {
            if (totalGachaSpins < gachaLvReq[i]) return i + 1;
        }
        return 6;
    }

    public static boolean isTownZone(int zIdx) {
        return zIdx == 0 || zIdx == 10 || zIdx == 15;
    }

    /** Phẩm chất hiển thị 0..4 của Anh hùng (Tướng Thức tỉnh Lv.71..80 lên bậc 4 Đỏ-Vàng VIP nhất!). */
    public static int getHeroVisualRarity(int hIdx) {
        if (hIdx < 0 || hIdx >= heroCount) return 0;
        if (heroLv[hIdx] > 70) return 4;
        return heroRarity[hIdx] & 3;
    }

    // =========================================================================
    // KHO HÀNH TRANG RƠI ĐỒ THẬT & CƯỜNG HÓA +20 & BỘ SƯU TẬP CỔ VẬT 6 SET!
    // =========================================================================
    public static int countBagItems() {
        int c = 0;
        for (int i = 0; i < BAG_SIZE; i++) if (bagEqId[i] >= 0) c++;
        return c;
    }

    public static int addDroppedEquipmentToBag(int eqId, int rarity, int subType, int subVal) {
        if (eqId < 0 || eqId >= eqCount) return -1;
        eqOwned[eqId] = 1;
        for (int i = 0; i < BAG_SIZE; i++) {
            if (bagEqId[i] < 0) {
                bagEqId[i] = (short) eqId;
                bagRarity[i] = (byte) (rarity < 0 ? 0 : (rarity > 4 ? 4 : rarity));
                bagEnhLv[i] = 0;
                bagSubType[i] = (byte) (subType & 7);
                bagSubVal[i] = (byte) subVal;
                return i;
            }
        }
        // Kho đầy -> tự động tách thành Vàng + Đá Cường Hóa!
        gold = clampAdd(gold, 80 + rarity * 90);
        enhStones = clampAdd(enhStones, 1 + rarity);
        return -2;
    }

    public static void equipBagItem(int bagSlot) {
        if (bagSlot < 0 || bagSlot >= BAG_SIZE || bagEqId[bagSlot] < 0) return;
        int newEq = bagEqId[bagSlot];
        int slot = eqSlot[newEq] & 0xFF;
        if (slot > 6) slot = 0;

        int prevEq = (slot == 6) ? equippedRing : equipped[slot];
        byte prevRar = eqSlotRarity[slot];
        byte prevEnh = eqSlotEnhLv[slot];
        byte prevST = eqSlotSubType[slot];
        byte prevSV = eqSlotSubVal[slot];

        if (slot == 6) equippedRing = newEq;
        else equipped[slot] = newEq;
        eqSlotRarity[slot] = bagRarity[bagSlot];
        eqSlotEnhLv[slot] = bagEnhLv[bagSlot];
        eqSlotSubType[slot] = bagSubType[bagSlot];
        eqSlotSubVal[slot] = bagSubVal[bagSlot];

        if (prevEq >= 0) {
            bagEqId[bagSlot] = (short) prevEq;
            bagRarity[bagSlot] = prevRar;
            bagEnhLv[bagSlot] = prevEnh;
            bagSubType[bagSlot] = prevST;
            bagSubVal[bagSlot] = prevSV;
        } else {
            bagEqId[bagSlot] = -1;
        }
        markStatsDirty();
    }

    /** Đánh giá điểm sức mạnh món đồ để Mặc Tối Ưu 1 Chạm (Phím 2 trong Túi đồ hoặc Auto-Farm). */
    public static int scoreEquipmentPiece(int eqId, int rar, int enh, int subVal) {
        if (eqId < 0 || eqId >= eqCount) return -1;
        int multPct = 100 + enh * 12 + rar * 15;
        int aVal = (eqAtk[eqId] * multPct) / 100 + (eqAtk[eqId] > 0 ? enh * 4 : 0);
        int hVal = (eqHp[eqId] * multPct) / 100 + (eqHp[eqId] > 0 ? enh * 18 : 0);
        return aVal * 4 + hVal / 3 + (eqCrit[eqId] & 0xFF) * 14 + subVal * 18 + rar * 45;
    }

    /** Tự động mặc toàn bộ trang bị mạnh hơn trong hành trang 24 ô và tách đồ xám dư thừa khi túi gần đầy. */
    public static int autoEquipBestFromBag(boolean salvageInferiorWhenFull) {
        int equippedUpgrades = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int b = 0; b < BAG_SIZE; b++) {
                int bid = bagEqId[b];
                if (bid < 0 || bid >= eqCount) continue;
                int slot = eqSlot[bid] & 0xFF;
                if (slot > 6) slot = 0;
                int curEq = (slot == 6) ? equippedRing : equipped[slot];
                int curSc = (curEq >= 0) ? scoreEquipmentPiece(curEq, eqSlotRarity[slot] & 0xFF, eqSlotEnhLv[slot] & 0xFF, eqSlotSubVal[slot] & 0xFF) : -1;
                int bagSc = scoreEquipmentPiece(bid, bagRarity[b] & 0xFF, bagEnhLv[b] & 0xFF, bagSubVal[b] & 0xFF);
                if (bagSc > curSc) {
                    equipBagItem(b);
                    equippedUpgrades++;
                }
            }
        }
        if (salvageInferiorWhenFull && countBagItems() >= 18) {
            for (int b = 0; b < BAG_SIZE; b++) {
                if (bagEqId[b] >= 0 && (bagRarity[b] & 0xFF) <= 1 && (bagEnhLv[b] & 0xFF) == 0) {
                    salvageBagItem(b);
                }
            }
        }
        if (equippedUpgrades > 0) markStatsDirty();
        return equippedUpgrades;
    }

    public static int salvageBagItem(int bagSlot) {
        if (bagSlot < 0 || bagSlot >= BAG_SIZE || bagEqId[bagSlot] < 0) return 0;
        int rar = bagRarity[bagSlot] & 0xFF;
        int enh = bagEnhLv[bagSlot] & 0xFF;
        int gainStones = 2 + rar * 2 + enh * 2;
        int gainGold = 120 + rar * 150 + enh * 100;
        enhStones = clampAdd(enhStones, gainStones);
        gold = clampAdd(gold, gainGold);
        bagEqId[bagSlot] = -1;
        return gainStones;
    }

    public static int getSetTotalStars(int setIdx) {
        int base = (setIdx & 7) * 4;
        int sum = 0;
        for (int k = 0; k < 4 && base + k < colCount; k++) {
            sum += colLv[base + k] & 0xFF;
        }
        return sum;
    }

    // =========================================================================
    // CÔNG THỨC CHỈ SỐ CHIẾN ĐẤU CHUẨN BẢN ANDROID GỐC
    // =========================================================================
    public static int getCollectionHpBonusPct(int grp) {
        int pct = (stBranch2Lv[2] & 0xFF) * 5;
        for (int i = 0; i < heroCount; i++) {
            int lv = heroLv[i];
            if (lv <= 0) continue;
            if (heroGroup[i] == grp) {
                if (lv >= 5)  pct += 5;
                if (lv >= 25) pct += 5;
                if (lv >= 45) pct += 5;
            }
            if (lv >= 60) pct += 10;
            if (lv >= 70) pct += 10;
            if (lv >= 80) pct += 10;
        }
        for (int c = 0; c < colCount; c++) {
            if (colLv[c] > 0 && colStatType[c] == 1) pct += colBonusPct[c] * colLv[c];
        }
        // Set Bonus của 6 Bộ Cổ vật (CollectibleSetConfig: đạt 3/6/10 sao cộng thêm %Máu & %Công!)
        for (int s = 0; s < 6; s++) {
            int st = getSetTotalStars(s);
            if ((s & 1) == 1) {
                if (st >= 3) pct += 5;
                if (st >= 6) pct += 8;
                if (st >= 10) pct += 12;
            }
        }
        if (activePet >= 0 && activePet < petCount && petLv[activePet] > 0) {
            pct += (petHpPct[activePet] & 0xFF) + (petLv[activePet] - 1) * 3 + (petAwaken[activePet] & 0xFF) * 6;
        }
        for (int s = 0; s < 7; s++) {
            int eid = (s == 6) ? equippedRing : equipped[s];
            if (eid >= 0 && eqSlotSubType[s] == 1) pct += eqSlotSubVal[s] & 0xFF;
        }
        return pct;
    }

    public static int getCollectionAtkBonusPct(int grp) {
        int pct = (stBranch2Lv[1] & 0xFF) * 5;
        for (int i = 0; i < heroCount; i++) {
            int lv = heroLv[i];
            if (lv <= 0) continue;
            if (heroGroup[i] == grp) {
                if (lv >= 15) pct += 5;
                if (lv >= 35) pct += 5;
                if (lv >= 55) pct += 5;
            }
            if (lv >= 65) pct += 10;
            if (lv >= 75) pct += 10;
        }
        for (int c = 0; c < colCount; c++) {
            if (colLv[c] > 0 && colStatType[c] == 0) pct += colBonusPct[c] * colLv[c];
        }
        for (int s = 0; s < 6; s++) {
            int st = getSetTotalStars(s);
            if ((s & 1) == 0) {
                if (st >= 3) pct += 5;
                if (st >= 6) pct += 8;
                if (st >= 10) pct += 12;
            }
        }
        if (activePet >= 0 && activePet < petCount && petLv[activePet] > 0) {
            pct += (petAtkPct[activePet] & 0xFF) + (petLv[activePet] - 1) * 3 + (petAwaken[activePet] & 0xFF) * 6;
        }
        for (int s = 0; s < 7; s++) {
            int eid = (s == 6) ? equippedRing : equipped[s];
            if (eid >= 0 && eqSlotSubType[s] == 0) pct += eqSlotSubVal[s] & 0xFF;
        }
        return pct;
    }

    public static int getBranch1FlatHp()  { return ((stBranch1Lv + 1) / 2) * 12; }
    public static int getBranch1FlatAtk() { return (stBranch1Lv / 2) * 3; }

    public static int getEquippedHpFlat() {
        int flat = getBranch1FlatHp();
        for (int s = 0; s < 7; s++) {
            int id = (s == 6) ? equippedRing : equipped[s];
            if (id >= 0 && id < eqCount) {
                int base = eqHp[id];
                int enh = eqSlotEnhLv[s] & 0xFF;
                int rar = eqSlotRarity[s] & 0xFF;
                flat += base + (base * (enh * 12 + rar * 15)) / 100 + enh * 18;
            }
        }
        return flat;
    }

    public static int getEquippedAtkFlat() {
        int flat = getBranch1FlatAtk();
        for (int s = 0; s < 7; s++) {
            int id = (s == 6) ? equippedRing : equipped[s];
            if (id >= 0 && id < eqCount) {
                int base = eqAtk[id];
                int enh = eqSlotEnhLv[s] & 0xFF;
                int rar = eqSlotRarity[s] & 0xFF;
                flat += base + (base * (enh * 12 + rar * 15)) / 100 + enh * 4;
            }
        }
        return flat;
    }

    public static void sanitizeSquad() {
        if (heroLv == null || heroCount <= 0) return;
        boolean changed = false;
        for (int i = 0; i < 6; i++) {
            int h = squad[i];
            if (h < 0) continue;
            if (h >= heroCount || heroLv[h] <= 0) {
                squad[i] = -1;
                changed = true;
                continue;
            }
            for (int j = 0; j < i; j++) {
                if (squad[j] == h) {
                    squad[i] = -1;
                    changed = true;
                    break;
                }
            }
        }
        int maxS = maxSquadSlots();
        int write = 0;
        for (int i = 0; i < maxS; i++) {
            if (squad[i] >= 0) {
                if (write != i) {
                    squad[write] = squad[i];
                    squad[i] = -1;
                    changed = true;
                }
                write++;
            }
        }
        for (int i = maxS; i < 6; i++) {
            if (squad[i] >= 0) {
                squad[i] = -1;
                changed = true;
            }
        }
        if (squad[0] < 0) {
            for (int h = 0; h < heroCount; h++) {
                if (heroLv[h] > 0) {
                    squad[0] = h;
                    changed = true;
                    break;
                }
            }
        }
        if (changed) statsDirty = true;
    }

    public static void markStatsDirty() {
        statsDirty = true;
    }

    private static void ensureStatsCached() {
        sanitizeSquad();
        if (!statsDirty) return;
        statsDirty = false;
        int hpFlat = getEquippedHpFlat();
        int atkFlat = getEquippedAtkFlat();

        int[] grpHpPct = new int[4];
        int[] grpAtkPct = new int[4];
        for (int g = 1; g <= 3; g++) {
            grpHpPct[g] = getCollectionHpBonusPct(g);
            grpAtkPct[g] = getCollectionAtkBonusPct(g);
        }

        int eqCritBonus = (stBranch2Lv[3] & 0xFF) * 2;
        int ls = 0;
        int ev = 0;
        for (int s = 0; s < 7; s++) {
            int id = (s == 6) ? equippedRing : equipped[s];
            if (id >= 0 && id < eqCount) {
                eqCritBonus += eqCrit[id];
                int st = eqSlotSubType[s];
                int sv = eqSlotSubVal[s] & 0xFF;
                if (st == 2) eqCritBonus += sv;
                else if (st == 3) ls += sv;
                else if (st == 4) ev += sv;
            }
        }
        for (int c = 0; c < colCount; c++) {
            if (colLv[c] > 0 && colStatType[c] == 3) eqCritBonus += colBonusPct[c] * colLv[c];
        }
        cachedSquadLifesteal = ls > 45 ? 45 : ls;
        cachedSquadEvasion = ev > 40 ? 40 : ev;

        for (int h = 0; h < heroCount; h++) {
            int lv = heroLv[h] > 0 ? heroLv[h] : 1;
            int grp = heroGroup[h];
            if (grp < 1 || grp > 3) grp = 1;
            int awkHp = (lv > 70) ? ((lv - 70) * 140) : 0;
            int awkAtk = (lv > 70) ? ((lv - 70) * 28) : 0;
            int rawHp = heroBaseHp[h] + (lv - 1) * heroHpPerLv[h] + awkHp + hpFlat;
            int rawAtk = heroBaseAtk[h] + (lv - 1) * heroAtkPerLv[h] + awkAtk + atkFlat;
            cachedHeroMaxHp[h] = (rawHp * (100 + grpHpPct[grp])) / 100;
            cachedHeroAtk[h] = (rawAtk * (100 + grpAtkPct[grp])) / 100;
            int cr = (heroCrit[h] & 0xFF) + eqCritBonus;
            cachedHeroCrit[h] = (byte) (cr > 85 ? 85 : cr);
        }

        int pwr = 0;
        int maxS = maxSquadSlots();
        for (int i = 0; i < maxS; i++) {
            int h = squad[i];
            if (h >= 0 && h < heroCount && heroLv[h] > 0) {
                pwr += cachedHeroAtk[h] * 4 + cachedHeroMaxHp[h] / 3 + heroLv[h] * 20;
            }
        }
        cachedSquadPower = pwr;
    }

    public static int getHeroMaxHp(int hIdx) {
        ensureStatsCached();
        return (hIdx >= 0 && hIdx < heroCount) ? cachedHeroMaxHp[hIdx] : 100;
    }

    public static int getHeroAtk(int hIdx) {
        ensureStatsCached();
        return (hIdx >= 0 && hIdx < heroCount) ? cachedHeroAtk[hIdx] : 20;
    }

    public static int getHeroCrit(int hIdx) {
        ensureStatsCached();
        return (hIdx >= 0 && hIdx < heroCount) ? (cachedHeroCrit[hIdx] & 0xFF) : 5;
    }

    public static int getSquadLifestealPct() {
        ensureStatsCached();
        return cachedSquadLifesteal;
    }

    public static int getSquadEvasionPct() {
        ensureStatsCached();
        return cachedSquadEvasion;
    }

    public static int getHeroSkillPowerBonusPct(int hIdx) {
        int lv = heroLv[hIdx];
        int b = 0;
        if (lv >= 20) b += 40;
        if (lv >= 40) b += 55;
        if (lv > 70)  b += (lv - 70) * 10;
        return b;
    }

    public static int getGatherPowerBonusPct() {
        return 100 + (stBranch2Lv[4] & 0xFF) * 20;
    }

    public static int getResourceDropMultPct() {
        int pct = 100;
        for (int c = 0; c < colCount; c++) {
            if (colLv[c] > 0 && colStatType[c] == 2) pct += colBonusPct[c] * colLv[c];
        }
        if (vipSkipAds != 0) pct += 50;
        return pct;
    }

    public static int getSquadPower() {
        ensureStatsCached();
        return cachedSquadPower;
    }

    public static int findHeroByOrigId(int origId) {
        for (int i = 0; i < heroCount; i++) {
            if ((heroOrigId[i] & 0xFFFF) == origId) return i;
        }
        return -1;
    }

    public static void resetNewGame(boolean skipPrologue) {
        playerLv = 1;
        playerExp = 0;
        gold = 600;
        gems = 350;
        meat = 60;
        wood = 12;
        crystal = 8;
        scrolls = 2;
        petEggs = 2;
        refreshTickets = 3;
        awakenStones = 0;
        enhStones = 8;
        pvpMedals = 0;
        bossBadges = 0;
        luckyTokens = 3;

        stBranch1Lv = 0;
        for (int i = 0; i < 6; i++) stBranch2Lv[i] = 0;

        goldMineLv = 1;
        crystalMineLv = 1;
        storedMineGold = 120;
        storedMineCrystal = 6;

        for (int i = 0; i < 8; i++) {
            townBldgBuilt[i] = (byte) (i < 4 ? 1 : 0);
            townBldgWoodFed[i] = 0;
        }

        vipSkipAds = 0;
        battlePassVip = 0;
        darkTowerFloor = 1;
        pvpRankPts = 1000;
        bestWorldBossDmg = 0;
        worldDifficultyLv = 1;

        for (int i = 0; i < heroCount; i++) {
            heroLv[i] = 0;
            heroShards[i] = 0;
        }
        heroLv[0] = 1;
        heroShards[0] = 5;

        int rennaIdx = findHeroByOrigId(1003);
        if (rennaIdx < 0) rennaIdx = 2;
        heroLv[rennaIdx] = 1;
        heroShards[rennaIdx] = 5;

        squad[0] = 0;
        squad[1] = rennaIdx;
        for (int i = 2; i < 6; i++) squad[i] = -1;

        for (int i = 0; i < petCount; i++) {
            petLv[i] = 0;
            petAwaken[i] = 0;
        }
        petLv[0] = 1;
        activePet = 0;

        for (int s = 0; s < 6; s++) equipped[s] = -1;
        equippedRing = -1;
        for (int s = 0; s < 7; s++) {
            eqSlotEnhLv[s] = 0;
            eqSlotRarity[s] = 0;
            eqSlotSubType[s] = 0;
            eqSlotSubVal[s] = 0;
        }
        for (int i = 0; i < eqCount; i++) eqOwned[i] = 0;
        eqOwned[0] = 1;
        equipped[0] = 0;
        eqSlotRarity[0] = 0;

        for (int i = 0; i < BAG_SIZE; i++) bagEqId[i] = -1;
        // Quà hành trang tân thủ: Khiên chiến đấu Hiếm (+4% Máu) để người chơi thử ngay tính năng Mặc & Cường hóa!
        addDroppedEquipmentToBag(6, 1, 1, 4);

        for (int i = 0; i < colCount; i++) colLv[i] = 0;
        for (int i = 0; i < 5; i++) {
            dailyProg[i] = 0;
            dailyClaimed[i] = 0;
        }
        bpExp = 0;
        bpClaimedLv = 0;
        dungeonDiff = 0;
        pvpStatueLv = 0;
        tutorialDone = (byte) (skipPrologue ? 1 : 0);
        checkInMask = 0;
        deforestClaimedLv = 0;
        giftCodeMask = 0;

        for (int i = 0; i < zoneCount; i++) {
            zoneUnlocked[i] = 0;
            zoneWoodFed[i] = 0;
            zoneInnerFogCleared[i] = 0;
            zoneInnerWoodFed[i] = 0;
            zoneRescueDone[i] = 0;
            zoneChestDone[i] = 0;
            zoneBossCleared[i] = 0;
        }
        zoneUnlocked[0] = 1;
        zoneUnlocked[1] = 1;
        zoneInnerFogCleared[0] = 1;
        currentZone = 0;

        questIdx = 0;
        questProgress = 0;
        totalKills = 0;
        totalChops = 0;
        totalGachaSpins = 0;
        totalBuilds = 0;

        modGodMode = false;
        modDmgMult = 1;
        modNoCooldown = false;
        modFastSpeed = false;
        modLuckyGacha = false;
        modAutoFarmMode = 0;
        markStatsDirty();
    }

    public static void addHeroToSquadIfRoom(int hIdx) {
        sanitizeSquad();
        if (hIdx < 0 || hIdx >= heroCount || heroLv[hIdx] <= 0) return;
        if (isInSquad(hIdx)) return;
        int maxS = maxSquadSlots();
        for (int i = 0; i < maxS; i++) {
            if (squad[i] < 0) {
                squad[i] = hIdx;
                markStatsDirty();
                return;
            }
        }
    }

    public static void autoAssignBestSquad() {
        markStatsDirty();
        int maxS = maxSquadSlots();
        boolean[] picked = new boolean[heroCount];
        for (int s = 0; s < 6; s++) squad[s] = -1;
        for (int slot = 0; slot < maxS; slot++) {
            int bestH = -1;
            int bestScore = -1;
            for (int h = 0; h < heroCount; h++) {
                if (!picked[h] && heroLv[h] > 0) {
                    int sc = getHeroAtk(h) * 4 + getHeroMaxHp(h) / 3 + heroRarity[h] * 220 + heroLv[h] * 25;
                    if (sc > bestScore) {
                        bestScore = sc;
                        bestH = h;
                    }
                }
            }
            if (bestH < 0) break;
            picked[bestH] = true;
            squad[slot] = bestH;
        }
        if (squad[0] < 0) squad[0] = 0;
        markStatsDirty();
    }

    // =========================================================================
    // LƯU & TẢI TIẾN ĐỘ OFFLINE QUA RMS (GWS3)
    // =========================================================================
    public static void checkSaveExists() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RMS_NAME, false);
            hasSaveOnDisk = (rs.getNumRecords() > 0);
        } catch (Exception e) {
            hasSaveOnDisk = false;
        } finally {
            if (rs != null) {
                try { rs.closeRecordStore(); } catch (Exception e2) {}
            }
        }
    }

    public static synchronized boolean saveGame() {
        RecordStore rs = null;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(1536);
            DataOutputStream dos = new DataOutputStream(bos);
            dos.writeInt(SAVE_MAGIC);
            dos.writeInt(playerLv);
            dos.writeInt(playerExp);
            dos.writeInt(gold);
            dos.writeInt(gems);
            dos.writeInt(meat);
            dos.writeInt(wood);
            dos.writeInt(crystal);
            dos.writeInt(scrolls);
            dos.writeInt(petEggs);
            dos.writeInt(refreshTickets);
            dos.writeInt(awakenStones);
            dos.writeInt(enhStones);
            dos.writeInt(pvpMedals);
            dos.writeInt(bossBadges);
            dos.writeInt(luckyTokens);

            dos.writeInt(stBranch1Lv);
            for (int i = 0; i < 6; i++) dos.writeByte(stBranch2Lv[i]);

            dos.writeInt(goldMineLv);
            dos.writeInt(crystalMineLv);
            dos.writeInt(storedMineGold);
            dos.writeInt(storedMineCrystal);
            for (int i = 0; i < 8; i++) {
                dos.writeByte(townBldgBuilt[i]);
                dos.writeShort(townBldgWoodFed[i]);
            }

            dos.writeInt(vipSkipAds);
            dos.writeInt(battlePassVip);
            dos.writeInt(darkTowerFloor);
            dos.writeInt(pvpRankPts);
            dos.writeInt(bestWorldBossDmg);
            dos.writeInt(worldDifficultyLv);
            dos.writeInt(currentZone);
            dos.writeInt(questIdx);
            dos.writeInt(questProgress);
            dos.writeInt(totalKills);
            dos.writeInt(totalChops);
            dos.writeInt(totalGachaSpins);
            dos.writeInt(totalBuilds);
            dos.writeInt(bpExp);
            dos.writeInt(bpClaimedLv);
            dos.writeInt(dungeonDiff);
            dos.writeInt(pvpStatueLv);
            dos.writeByte(tutorialDone);
            dos.writeInt(checkInMask);
            dos.writeInt(deforestClaimedLv);
            dos.writeInt(giftCodeMask);

            for (int i = 0; i < 5; i++) {
                dos.writeShort(dailyProg[i]);
                dos.writeByte(dailyClaimed[i]);
            }
            for (int i = 0; i < heroCount; i++) {
                dos.writeShort(heroLv[i]);
                dos.writeShort(heroShards[i]);
            }
            for (int i = 0; i < 6; i++) dos.writeInt(squad[i]);
            dos.writeInt(activePet);
            for (int i = 0; i < petCount; i++) {
                dos.writeByte(petLv[i]);
                dos.writeByte(petAwaken[i]);
            }
            for (int i = 0; i < 6; i++) dos.writeInt(equipped[i]);
            dos.writeInt(equippedRing);
            for (int s = 0; s < 7; s++) {
                dos.writeByte(eqSlotEnhLv[s]);
                dos.writeByte(eqSlotRarity[s]);
                dos.writeByte(eqSlotSubType[s]);
                dos.writeByte(eqSlotSubVal[s]);
            }
            for (int i = 0; i < eqCount; i++) dos.writeByte(eqOwned[i]);
            for (int i = 0; i < BAG_SIZE; i++) {
                dos.writeShort(bagEqId[i]);
                dos.writeByte(bagRarity[i]);
                dos.writeByte(bagEnhLv[i]);
                dos.writeByte(bagSubType[i]);
                dos.writeByte(bagSubVal[i]);
            }
            for (int i = 0; i < colCount; i++) dos.writeByte(colLv[i]);
            for (int i = 0; i < zoneCount; i++) {
                dos.writeByte(zoneUnlocked[i]);
                dos.writeShort(zoneWoodFed[i]);
                dos.writeByte(zoneInnerFogCleared[i]);
                dos.writeShort(zoneInnerWoodFed[i]);
                dos.writeByte(zoneRescueDone[i]);
                dos.writeByte(zoneChestDone[i]);
                dos.writeByte(zoneBossCleared[i]);
            }
            dos.writeBoolean(modGodMode);
            dos.writeInt(modDmgMult);
            dos.writeBoolean(modNoCooldown);
            dos.writeBoolean(modFastSpeed);
            dos.writeBoolean(modLuckyGacha);
            dos.writeBoolean(bgmEnabled);
            dos.writeBoolean(sfxEnabled);
            dos.writeByte(modAutoFarmMode);
            dos.flush();

            byte[] payload = bos.toByteArray();
            rs = RecordStore.openRecordStore(RMS_NAME, true);
            if (rs.getNumRecords() == 0) rs.addRecord(payload, 0, payload.length);
            else rs.setRecord(1, payload, 0, payload.length);
            hasSaveOnDisk = true;
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (rs != null) {
                try { rs.closeRecordStore(); } catch (Exception e2) {}
            }
        }
    }

    public static synchronized boolean loadGame() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RMS_NAME, false);
            if (rs.getNumRecords() == 0) return false;
            byte[] payload = rs.getRecord(1);
            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(payload));
            if (dis.readInt() != SAVE_MAGIC) return false;

            playerLv = dis.readInt();
            playerExp = dis.readInt();
            gold = dis.readInt();
            gems = dis.readInt();
            meat = dis.readInt();
            wood = dis.readInt();
            crystal = dis.readInt();
            scrolls = dis.readInt();
            petEggs = dis.readInt();
            refreshTickets = dis.readInt();
            awakenStones = dis.readInt();
            enhStones = dis.readInt();
            pvpMedals = dis.readInt();
            bossBadges = dis.readInt();
            luckyTokens = dis.readInt();

            stBranch1Lv = dis.readInt();
            for (int i = 0; i < 6; i++) stBranch2Lv[i] = dis.readByte();

            goldMineLv = dis.readInt();
            crystalMineLv = dis.readInt();
            storedMineGold = dis.readInt();
            storedMineCrystal = dis.readInt();
            for (int i = 0; i < 8; i++) {
                townBldgBuilt[i] = dis.readByte();
                townBldgWoodFed[i] = dis.readShort();
            }

            vipSkipAds = dis.readInt();
            battlePassVip = dis.readInt();
            darkTowerFloor = dis.readInt();
            pvpRankPts = dis.readInt();
            bestWorldBossDmg = dis.readInt();
            worldDifficultyLv = dis.readInt();
            currentZone = dis.readInt();
            questIdx = dis.readInt();
            questProgress = dis.readInt();
            totalKills = dis.readInt();
            totalChops = dis.readInt();
            totalGachaSpins = dis.readInt();
            totalBuilds = dis.readInt();
            bpExp = dis.readInt();
            bpClaimedLv = dis.readInt();
            dungeonDiff = dis.readInt();
            pvpStatueLv = dis.readInt();
            tutorialDone = dis.readByte();
            checkInMask = dis.readInt();
            deforestClaimedLv = dis.readInt();
            giftCodeMask = dis.readInt();

            for (int i = 0; i < 5; i++) {
                dailyProg[i] = dis.readShort();
                dailyClaimed[i] = dis.readByte();
            }
            for (int i = 0; i < heroCount; i++) {
                heroLv[i] = dis.readShort();
                heroShards[i] = dis.readShort();
            }
            for (int i = 0; i < 6; i++) squad[i] = dis.readInt();
            activePet = dis.readInt();
            for (int i = 0; i < petCount; i++) {
                petLv[i] = dis.readByte();
                petAwaken[i] = dis.readByte();
            }
            for (int i = 0; i < 6; i++) equipped[i] = dis.readInt();
            equippedRing = dis.readInt();
            for (int s = 0; s < 7; s++) {
                eqSlotEnhLv[s] = dis.readByte();
                eqSlotRarity[s] = dis.readByte();
                eqSlotSubType[s] = dis.readByte();
                eqSlotSubVal[s] = dis.readByte();
            }
            for (int i = 0; i < eqCount; i++) eqOwned[i] = dis.readByte();
            for (int i = 0; i < BAG_SIZE; i++) {
                bagEqId[i] = dis.readShort();
                bagRarity[i] = dis.readByte();
                bagEnhLv[i] = dis.readByte();
                bagSubType[i] = dis.readByte();
                bagSubVal[i] = dis.readByte();
            }
            for (int i = 0; i < colCount; i++) colLv[i] = dis.readByte();
            for (int i = 0; i < zoneCount; i++) {
                zoneUnlocked[i] = dis.readByte();
                zoneWoodFed[i] = dis.readShort();
                zoneInnerFogCleared[i] = dis.readByte();
                zoneInnerWoodFed[i] = dis.readShort();
                zoneRescueDone[i] = dis.readByte();
                zoneChestDone[i] = dis.readByte();
                zoneBossCleared[i] = dis.readByte();
            }
            modGodMode = dis.readBoolean();
            modDmgMult = dis.readInt();
            modNoCooldown = dis.readBoolean();
            modFastSpeed = dis.readBoolean();
            modLuckyGacha = dis.readBoolean();
            bgmEnabled = dis.readBoolean();
            sfxEnabled = dis.readBoolean();
            modAutoFarmMode = (dis.available() > 0) ? (dis.readByte() & 3) : 0;
            dis.close();
            if (squad[0] < 0) squad[0] = 0;
            markStatsDirty();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (rs != null) {
                try { rs.closeRecordStore(); } catch (Exception e2) {}
            }
        }
    }
}
