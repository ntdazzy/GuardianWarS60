package gw;

import java.util.Random;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 * UIRenderer v3.0 — Giao diện Medieval Gỗ Sồi - Sắt Rèn - Hoàng Kim chuẩn Guardian War gốc (60 FPS):
 * - Khung 5 Phẩm chất (Thường -> Hiếm -> Sử thi -> Huyền thoại quét ánh kim -> Thần thoại/Thức tỉnh Long Hỏa VIP nhất).
 * - Hiệu ứng Roll Gacha 60 FPS (Đèn rọi giảm tốc + Cột sáng thiên đỉnh + Nổ mảnh pha lê + Pháo hoa + Rung chấn) + AUTO ROLL 4 chế độ.
 * - Đủ 12 Menu chính (4x3 ô rộng 75px không cắt chữ): Anh hùng (Skill 1 + Skill 2 thật), Chiêu mộ, Túi đồ (24 ô rơi đồ + Cường hóa +20 + 6 Set Cổ vật + Kho 13 vật phẩm),
 *   Lò rèn (Thợ rèn động + Rèn đồ + Chế nhẫn), Huấn luyện 2 Nhánh, Thú cưng (Ấp trứng + 15 Pet + Ấn chú), Lộ trình World Map thật (wmap1..3 + Độ khó Thế giới),
 *   Thách thức (5 Hầm ngục 4 độ khó + Đột kích 3 thẻ Buff + Tháp + Kho báu 60s + PvP + Lucifer + Shop Huy chương), Nhiệm vụ, Mỏ & Đổi đồ, Sự kiện & Giftcode, Cửa hàng Miễn phí.
 */
public final class UIRenderer {
    public static final int MENU_NONE       = 0;
    public static final int MENU_HUB        = 1;
    public static final int MENU_ROSTER     = 2;
    public static final int MENU_GACHA      = 3;
    public static final int MENU_BAG        = 4;
    public static final int MENU_FORGE      = 5;
    public static final int MENU_TRAINING   = 6;
    public static final int MENU_PET        = 7;
    public static final int MENU_ROADMAP    = 8;
    public static final int MENU_CHALLENGE  = 9;
    public static final int MENU_QUEST      = 10;
    public static final int MENU_MINE       = 11;
    public static final int MENU_EVENT      = 12;
    public static final int MENU_VIP_SHOP   = 13;
    public static final int MENU_SETTINGS   = 14;
    public static final int MENU_MOD        = 15;
    public static final int MENU_HELP       = 16;
    public static final int MENU_RAID_CARDS = 17;
    public static final int MENU_PVP_STATS  = 18;

    // Giữ hằng bí danh tương thích cho phím tắt dịch chuyển
    public static final int MENU_TELEPORT   = MENU_ROADMAP;

    public static final String[] HUB_NAMES = {
        "Anh hùng", "Chiêu mộ", "Túi đồ", "Lò rèn",
        "Huấn luyện", "Thú cưng", "Lộ trình", "Thách thức",
        "Nhiệm vụ", "Mỏ & Đổi", "Sự kiện", "Cửa hàng"
    };

    public static final String[] RARITY_NAMES = {
        "Thường", "Hiếm", "Sử thi", "Huyền thoại", "Thần thoại"
    };
    public static final int[] RARITY_COLORS = {
        0x9AA4B4, 0x38A8FF, 0xD462FF, 0xFFC828, 0xFF5824
    };
    public static final String[] AUTO_FARM_MODES = {
        "Tắt", "Quái & Gỗ", "Leo 20 Vùng", "Cày Phó Bản"
    };
    public static final String[] GROUP_NAMES = { "", "Sức mạnh", "Trí tuệ", "Nhanh nhẹn" };
    public static final String[] SLOT_NAMES = { "Vũ khí", "Khiên", "Bùa", "Mũ", "Giáp", "Giày", "Nhẫn" };
    public static final String[] SUBSTAT_NAMES = { "Công", "Máu", "Chí mạng", "Hút máu", "Né tránh" };
    public static final String[] DIFF_NAMES = { "Dễ", "Thường", "Khó", "Địa ngục" };

    public static final String[] SET_NAMES = {
        "Bộ Thánh Quang", "Bộ Huyết Long", "Bộ Tinh Linh",
        "Bộ Băng Vương", "Bộ Lôi Thần", "Bộ Hắc Ám"
    };

    // 6 Kỹ năng Nhánh 2 Sân huấn luyện (icon 58..63 trong /skicons.png 8x8)
    public static final String[] ST_BRANCH2_NAMES = {
        "Thành viên tối đa",
        "Tấn công đội",
        "Máu toàn đội",
        "Tỷ lệ chí mạng",
        "Sát thương chặt đào",
        "Trại & Hồi sinh"
    };
    public static final byte[] ST_BRANCH2_MAX = { 3, 10, 10, 10, 10, 10 };
    private static final byte[] ST_BRANCH2_SKICON = { 58, 59, 60, 61, 62, 63 };

    // 6 Thẻ Buff Đột kích hầm ngục
    public static final String[] RAID_BUFF_NAMES = {
        "Tăng sát thương", "Tăng chí mạng", "Hồi máu nhóm",
        "Giảm hồi chiêu", "Giáp hộ thể", "Hồi sinh đội"
    };
    public static final String[] RAID_BUFF_VALS = {
        "+25% Công", "+15% Chí mạng", "+60% Máu",
        "-25% Hồi chiêu", "+25% Giáp", "Hồi +15% Giáp"
    };

    // 4 Tháp Thử Thách (khớp đúng heroGroup: 1=Sức mạnh, 2=Trí tuệ, 3=Nhanh nhẹn!)
    public static final String[] TOWER_NAMES = {
        "Tháp bóng tối", "Tháp Sức mạnh", "Tháp Trí tuệ", "Tháp Nhanh nhẹn"
    };
    public static final String[] TOWER_SHORT_NAMES = {
        "Tháp tối", "Tháp SM", "Tháp TT", "Tháp NN"
    };

    // Cửa hàng gốc 3 Tab (Mở khóa Miễn phí 100%)
    public static final String[] SHOP_PACK_NAMES = {
        "Gói khởi đầu King Arthur",
        "Đặc quyền Trại VIP",
        "Battle Pass Cao cấp",
        "Gói Thánh nữ Renna",
        "Gói Mako & Poseidon",
        "Gói Yoku & Merlyn",
        "Gói Đá thức tỉnh VIP"
    };
    private static final int[][] SHOP_PACK_ICONS = {
        { 6,  60,  0,  3500, 1048 },
        { 1,  800, 10, 15,   0    },
        { 6,  80,  1,  3000, 1040 },
        { 6,  70,  2,  600,  1003 },
        { 6,  90,  6,  90,   1012 },
        { 6,  90,  6,  90,   1025 },
        { 11, 350, 12, 80,   0    }
    };
    private static final String[] SHOP_PACK_V1 = { "+60", "+800", "+80", "+70", "+90", "+90", "+350" };
    private static final String[] SHOP_PACK_V2 = { "+3500", "+15", "+3000", "+600", "+90", "+90", "+80" };
    private static final String[] SHOP_RES_V1  = { "+12K", "+60K", "+12K", "+6000", "+30" };
    private static final String[] SHOP_RES_V2  = { "", "", "", "+2500", "+120" };

    public static final String[] SHOP_CHEST_NAMES = {
        "Hòm đồng", "Hòm bạc", "Hòm hoàng kim", "Hòm thú cưng", "Hòm thần thoại"
    };
    private static final String[] SHOP_CHEST_TAGS = {
        "Vàng + Cổ vật", "Mảnh tướng + Đá", "Tướng Sử thi+ & Đồ",
        "Trứng Pet + Đá", "Tướng Vàng + Đồ Đỏ"
    };

    public static final String[] SHOP_RES_NAMES = {
        "Rương Kim cương", "Núi Vàng Caerleon", "Kho Thịt nướng",
        "Kho Gỗ & Lục bảo", "Bộ Vé & Đá cường hóa"
    };
    private static final int[][] SHOP_RES_ICONS = {
        { 1,  12000, -1, 0    },
        { 0,  60000, -1, 0    },
        { 2,  12000, -1, 0    },
        { 3,  6000,  4,  2500 },
        { 10, 30,    12, 120  }
    };

    // 5 Nhiệm vụ Hàng ngày
    public static final String[] DAILY_NAMES = {
        "Tiêu diệt 10 quái",
        "Thu thập 15 tài nguyên",
        "Chiêu mộ 1 lần",
        "Nâng cấp tướng 2 lần",
        "Vào Thách thức 1 lần"
    };
    public static final int[] DAILY_REQS = { 10, 15, 1, 2, 1 };
    public static final int[] DAILY_GEMS = { 60, 60, 80, 80, 100 };

    // 5 Nhiệm vụ Hàng tuần (chuẩn WeeklyQuestConfig + 5 Rương mốc 20/40/60/80/100 điểm!)
    public static final String[] WEEKLY_NAMES = {
        "Tiêu diệt 150 quái",
        "Hạ gục 5 Đại Boss",
        "Thu thập 120 Gỗ/Đá",
        "Chiêu mộ 10 lần",
        "Tham gia 8 Thách thức"
    };
    public static final int[] WEEKLY_REQS = { 150, 5, 120, 10, 8 };
    public static final int[] WEEKLY_GEMS = { 120, 150, 120, 150, 180 };

    // Bảng chuỗi tĩnh Zero-GC cho khung Cường hóa, Ngày điểm danh, Chặt rừng, Giftcode, MOD
    private static final String[] PLUS_ENH_STRS = {
        "", "+1", "+2", "+3", "+4", "+5", "+6", "+7", "+8", "+9", "+10",
        "+11", "+12", "+13", "+14", "+15", "+16", "+17", "+18", "+19", "+20"
    };
    private static final String[] DAY_LABELS = {
        "Ngày 1", "Ngày 2", "Ngày 3", "Ngày 4", "Ngày 5", "Ngày 6", "Ngày 7"
    };
    private static final String[] DEFOREST_LABELS = {
        "Mốc 10 lần", "Mốc 30 lần", "Mốc 60 lần", "Mốc 120 lần", "Mốc 250 lần", "Mốc 500 lần"
    };
    private static final String[] DEFOREST_REWS = {
        "+80 KC +2 Xu", "+150 KC +2 Xu", "+250 KC +2 Xu", "+400 KC +2 Xu", "+700 KC +2 Xu", "+1200 KC +2 Xu"
    };
    private static final String[] GIFT_CODE_LABELS = {
        "CODE: GUARDIAN888", "CODE: CAERLEONVIP", "CODE: PIXELHERO60", "CODE: E72MASTER"
    };
    private static final String[] MOD_AUTO_ROWS = {
        "Auto Farm (Phím 7): Tắt",
        "Auto Farm (Phím 7): Quái & Gỗ",
        "Auto Farm (Phím 7): Leo 20 Vùng",
        "Auto Farm (Phím 7): Cày Phó Bản"
    };
    private static final String[] GACHA_MULT_LBL = { "", "x1", "x2", "x3" };

    // 4 Mã Giftcode chính chủ nhận quà 1 chạm
    public static final String[] GIFT_CODES = {
        "GUARDIAN888", "CAERLEONVIP", "PIXELHERO60", "E72MASTER"
    };
    public static final String[] GIFT_DESC = {
        "+888 KC • +10 Vé", "+5000 Vàng • +30 Đá CH", "+5 Trứng • +5 Xu quay", "+60 Mảnh Wukong • +80 Đá TT"
    };

    // 6 Mốc Sự kiện Chặt rừng (DeforestEventConfig)
    public static final int[] DEFOREST_GOALS = { 10, 30, 60, 120, 250, 500 };
    public static final int[] DEFOREST_GEMS  = { 80, 150, 250, 400, 700, 1200 };

    // 8 Ô Vòng quay may mắn (SpinnerEventConfig)
    public static final String[] WHEEL_LABELS = {
        "+2000 Vàng", "+150 KC", "+15 Đá CH", "Đồ Sử thi+",
        "+3 Vé Gacha", "+3 Trứng", "+25 Đá TT", "Đồ Thần thoại!"
    };
    private static final int[] WHEEL_ICONS = { 0, 1, 12, 15, 10, 7, 11, 15 };

    // Tọa độ Nút Bản đồ Lộ trình Thế giới 1 (10 nút), Thế giới 2 (5 nút), Thế giới 3 (5 nút) trên khung 304x118
    private static final short[][] WMAP_NODE_X = {
        { 34, 72, 114, 152, 118, 166, 206, 246, 232, 278 },
        { 42, 102, 162, 222, 276 },
        { 40, 98,  160, 220, 278 }
    };
    private static final short[][] WMAP_NODE_Y = {
        { 86, 56, 44, 74, 108, 112, 78, 48, 110, 84 },
        { 92, 54, 98, 52,  84  },
        { 88, 48, 94, 54,  88  }
    };

    // Con trỏ điều hướng các Menu
    public static int hubCursor = 0;

    public static int rosterTab = 0;
    public static int rosterPos = 0;
    public static final int[] rosterViewList = new int[60];
    public static int rosterViewCount = 0;

    // Túi đồ (3 Tab: 0=Hành trang 24 ô & Mặc, 1=24 Cổ vật 6 Set, 2=Kho 13 vật phẩm)
    public static int bagTab = 0;
    public static int bagCursor = 0;

    // Lò rèn (2 Tab: 0=Rèn 6 món, 1=Chế & Cường hóa 4 Nhẫn)
    public static int forgeTab = 0;
    public static int forgeCursor = 0;

    // Huấn luyện (2 Tab), Thú cưng (3 Tab: 0=Ấp trứng, 1=15 Pet, 2=Ấn chú)
    public static int trainTab = 0;
    public static int trainCursor = 0;
    public static int petTab = 0;
    public static int petCursor = 0;
    public static int petHatchAnimTicks = 0;
    public static int petLastHatched = 0;

    // Lộ trình World Map (3 Tab Thế giới 1/2/3)
    public static int teleWorldTab = 0;
    public static int teleCursor = 0;

    // Thách thức (3 Tab + Cửa hàng Huy chương con)
    public static int chalTab = 0;
    public static int chalCursor = 0;
    public static int pvpOppSeed = 1;
    public static boolean medalShopOpen = false;
    public static int medalShopCursor = 0;

    // Nhiệm vụ (3 Tab), Mỏ & Đổi đồ (2 Tab), Sự kiện (4 Tab)
    public static int questTab = 0;
    public static int questCursor = 0;
    public static int mineTab = 0;
    public static int mineCursor = 0;
    public static int eventTab = 0;
    public static int eventCursor = 0;
    public static int wheelSpinTicks = 0;
    public static int wheelSlot = 0;
    public static int wheelTarget = 0;

    // Cửa hàng (3 Tab + Hoạt ảnh mở hòm 4 frame), Cài đặt, MOD, Chọn thẻ Raid
    public static int shopTab = 0;
    public static int shopCursor = 0;
    public static int shopBoxAnimTicks = 0;
    public static int setCursor = 0;
    public static int modCursor = 0;
    public static final int[] raidChoices = new int[] { 0, 1, 2 };
    public static int raidCardCursor = 0;

    // Cổng khải huyền 60 FPS + AUTO ROLL 4 Chế độ!
    public static final String[] AUTO_ROLL_MODES = {
        "Auto: Tắt", "Auto: Tất cả", "Auto: Tím+", "Auto: Vàng"
    };
    public static int gachaAutoMode = 0; // 0=Off, 1=All, 2=Epic+, 3=Legend only
    public static int gachaAutoDelay = 0;
    public static int gachaMult = 1;
    public static final int[] gachaCards = new int[] { 0, 6, 9 };
    public static final int[] gachaBaseFrags = new int[] { 8, 15, 45 };
    public static final boolean[] gachaClaimed = new boolean[] { false, false, false };
    public static boolean gachaReady = false;
    public static int gachaHighlight = -1;
    public static int gachaSpinTicks = 0;
    public static int gachaBurstTicks = 0;
    public static int gachaBurstCard = -1;
    private static int gachaTargetCard = 0;

    // Bộ đệm chuỗi & mảng tĩnh Zero-GC ở 60 FPS (loại bỏ hoàn toàn cấp phát mảng/chuỗi tạm mỗi khung hình!)
    public static String activeSoftToastText = null;
    public static int activeSoftToastCol = 0;

    private static int cacheLv = -1, cacheGold = -1, cacheGems = -1, cacheMeat = -1, cacheWood = -1, cacheCrystal = -1;
    private static String strLv = "Lv.1", strGold = "0", strGems = "0", strMeat = "0", strWood = "0", strCrystal = "0";
    private static int cacheSqAliveKey = -1, cacheComboCnt = -1, cacheMineGoldBadge = -1, cacheBagCnt = -1, cachePetEggCnt = -1, cacheDefTreePct = -1;
    private static String strSqAlive = "1 / 1", strCombo = "Combo x3", strMineBadge = "+0", strDefTreeHp = "Cây 100%";
    private static int cacheHubPwr = -1;
    private static String strHubPwr = "LC: 0";
    private static int cacheGachaKey = -1, cacheGachaSoftKey = -1;
    private static String strGachaLv = "", strGachaRate = "", strGachaSoftMid = "";
    private static int cacheMineGKey = -1, cacheMineCKey = -1, cacheChopsTotal = -1;
    private static String strMineGLv = "", strMineGStore = "", strMineGCost = "";
    private static String strMineCLv = "", strMineCStore = "", strMineCCost = "", strChopsTotal = "";
    private static int cacheTrLv = -1, cacheTrCrys = -1;
    private static String strTrLv = "", strTrStat = "", strTrCost = "";
    private static int cacheRostKey = -1, cacheRostResKey = -1;
    private static String strRostTitle = "", strRostRarLv = "", strRostGrp = "", strRostHp = "", strRostAtk = "", strRostCrit = "";
    private static String strRostSk2 = "", strRostFx = "", strRostC1 = "", strRostC2 = "";
    private static int cacheBagDetKey = -1, cacheBagResKey = -1;
    private static String strBagNm = "", strBagSt = "", strBagEnh = "";
    private static final int[] cacheRostRowKey = { -1, -1, -1, -1, -1 };
    private static final String[] strRostRowTitle = new String[5];
    private static final String[] strRostRowSub = new String[5];
    private static final int[] cacheMatVal = { -1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1 };
    private static final String[] strMatVal = new String[13];
    private static int cacheMatCurKey = -1;
    private static String strMatCur = "";
    private static final int[] cacheForgeRowKey = { -1, -1, -1, -1, -1, -1 };
    private static final String[] strForgeTitle = new String[6];
    private static final String[] strForgeSub = new String[6];
    private static final String[] strForgeCost1 = new String[6];
    private static final int[] cacheRingRowKey = { -1, -1, -1, -1 };
    private static final String[] strRingTitle = new String[4];
    private static final String[] strRingSub = new String[4];
    private static final String[] strRingCost = new String[4];
    private static final int[] cacheTr2Key = { -1, -1, -1, -1, -1, -1 };
    private static final String[] strTr2Title = new String[6];
    private static final int[] cachePetRowKey = { -1, -1, -1, -1, -1 };
    private static final String[] strPetTitle = new String[5];
    private static final String[] strPetSub = new String[5];
    private static final String[] strPetCost = new String[5];
    private static int cacheWmapKey = -1;
    private static String strWmapDiff = "", strWmapTitle = "", strWmapStat = "", strWmapRescue = "", strWmapBoss = "", strWmapSoft = "";
    private static int cacheChalKey = -1, cacheMedalKey = -1;
    private static final String[] strChalTitle = new String[6];
    private static final String[] strChalSub = new String[6];
    private static String strChalScrolls = "", strChalSoftMid = "", strMedalPvp = "", strMedalBoss = "", strPvpSeasonLine = "";
    private static String strPvpHead = "", strPvpReward = "";
    private static final String[] strPvpRowDmg = new String[6];
    private static final String[] strPvpRowHeal = new String[6];
    private static int pvpMvpSlot = 0;
    private static long pvpMaxBarDmg = 1L;
    private static int cacheTraderPos = -1;
    private static String strTraderPage = "1/18";
    private static int cacheOutpostKey = -1;
    private static final String[] strOutpostCost = new String[10];
    private static int cacheQuestKey = -1;
    private static String strQTitle = "", strQGem = "", strQGold = "", strQBldg = "", strQWp = "", strQBpTitle = "", strQBpSub = "";
    private static final String[] strQRow = new String[5];
    private static final String[] strQSub = new String[5];

    private static final String[] TITLE_OPTS = { "Tiếp tục", "Bắt đầu mới", "Hướng dẫn", "Thoát" };
    private static final int[] QUICK_ICONS = { 0, 1, 6, 11 };
    private static final String[] AUTO_FARM_BADGES = { "", "AUTO: Quái & Gỗ", "AUTO: Leo 20 Vùng", "AUTO: Cày Phó Bản" };
    private static final String[] TAB_ROSTER = { "Đang hoạt động", "Đã sẵn sàng", "Chưa có" };
    private static final String[] TAB_BAG = { "Trang bị (0)", "Cổ vật 6 Bộ", "Kho vật phẩm" };
    private static final String[] TAB_FORGE = { "Rèn Trang Bị", "Chế Tác Nhẫn" };
    private static final String[] TAB_TRAIN = { "Nhánh 1 (240 Cấp)", "Nhánh 2 (Đội hình)" };
    private static final String[] TAB_PET = { "Ấp trứng (0)", "Thú cưng", "Ấn chú" };
    private static final String[] TAB_WMAP = { "Thế giới 1", "Thế giới 2", "Thế giới 3" };
    private static final String[] TAB_CHAL = { "Hầm ngục", "Thử thách", "Đấu trường" };
    private static final String[] TAB_QUEST = { "Chính tuyến", "Hàng ngày", "Hàng tuần", "B.Pass" };
    private static final String[] TAB_MINE = { "Mỏ Tự Động", "Thương Nhân", "Công Trình" };
    public static final String[] PVP_BUFF_TAGS = { "+20%Công", "+15%CM", "+35%STCM", "+10%Hút", "+20%Giáp", "+15%C/G" };
    public static final int[] PVP_BUFF_COLORS = { 0xFF9838, 0xFFE848, 0xFF5878, 0x60FF88, 0x60C8FF, 0xE090FF };
    private static final String[] TAB_EVENT = { "Điểm danh", "Vòng quay", "Chặt rừng", "Giftcode" };
    private static final String[] TAB_SHOP = { "Gói đặc biệt", "Hòm báu", "Tài nguyên" };
    private static final String[] COL_STAT_NAMES = { "Tấn công", "Máu", "Tài nguyên", "Chí mạng" };
    private static final String[] MAT_NAMES = {
        "Vàng", "Kim cương", "Thịt nướng", "Gỗ sồi",
        "Đá lục bảo", "Cuộn hầm ngục", "Trứng thú cưng", "Vé làm mới",
        "Đá thức tỉnh", "Đá cường hóa", "Huy chương PvP", "Huy hiệu Boss",
        "Xu may mắn"
    };
    private static final int[] MAT_ICONS = { 0, 1, 2, 3, 4, 5, 7, 10, 11, 12, 13, 14, 15 };
    private static final int[] MAT_VALS_BUF = new int[13];
    private static final String[] MEDAL_ITEMS = {
        "+30 Mảnh King Arthur (20 HC PvP)",
        "+30 Mảnh Monkey King (20 HH Boss)",
        "+40 Đá Thức Tỉnh (15 HC PvP)",
        "Rương Đồ Thần Thoại (25 HH Boss)"
    };
    private static final String[] CHAL_TAB1_REWARDS = {
        "Kim cương • Mảnh tướng • Trang bị rơi",
        "Đấu trường Núi Vàng • Mưa Vàng & Đá CH",
        "Trứng thú cưng • Đá ấn chú",
        "Nâng sao Cổ vật 6 Bộ • Đá lục bảo",
        "Bảo vệ Cây Ước Nguyện khỏi 3 đợt quái"
    };
    private static final String[] BLDG_HINT_NAMES = {
        "", "", "", "", "Lò rèn (5 Gỗ)", "Sân huấn luyện (10 Gỗ)", "Tháp mỏ tự động (12 Gỗ)", "Khinh khí cầu (15 Gỗ)"
    };
    public static final int TRADER_COUNT = 18;
    public static final String[] TRADER_DEALS = {
        "Đổi 30 Gỗ -> +600 Vàng",
        "Đổi 40 Thịt -> +12 Đá CH",
        "Đổi 25 Gỗ + 15 Đá -> +3 Vé Gacha",
        "Đổi 30 Đá lục bảo -> +2 Cuộn",
        "Đổi 1500 Vàng -> +15 Đá TT",
        "Đổi 20 Gỗ -> +80 Thịt",
        "Đổi 50 Thịt -> +900 Vàng",
        "Đổi 800 Vàng -> +40 Gỗ",
        "Đổi 45 Gỗ -> +20 Đá lục bảo",
        "Đổi 1200 Vàng -> +25 Đá lục bảo",
        "Đổi 60 Thịt -> +20 Đá lục bảo",
        "Đổi 25 Đá lục bảo -> +25 Đá CH",
        "Đổi 40 Đá lục bảo -> +3 Trứng Pet",
        "Đổi 2500 Vàng -> +4 Vé Gacha",
        "Đổi 3000 Vàng -> +3 Cuộn hầm ngục",
        "Đổi 80 Gỗ + 40 Đá -> +2 Xu may mắn",
        "Đổi 120 KC -> +35 Đá thức tỉnh",
        "Đổi 200 KC -> +15 Mảnh Tướng Vàng"
    };
    // Mã tài nguyên: 0=Vàng, 1=KC, 2=Thịt, 3=Gỗ, 4=Đá LB, 5=Cuộn, 6=Trứng, 7=Vé, 8=Đá TT, 9=Đá CH, 10=Xu, 13=Mảnh Vàng
    public static final byte[] TRADER_R1   = {  3,  2,  3,  4,  0,  3,  2,  0,  3,  0,  2,  4,  4,  0,  0,  3,  1,  1 };
    public static final short[] TRADER_A1  = { 30, 40, 25, 30, 1500, 20, 50, 800, 45, 1200, 60, 25, 40, 2500, 3000, 80, 120, 200 };
    public static final byte[] TRADER_R2   = { -1, -1,  4, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,  4, -1, -1 };
    public static final short[] TRADER_A2  = {  0,  0, 15,  0,  0,  0,  0,  0,  0,  0,  0,  0,  0,  0,  0, 40,  0,  0 };
    public static final byte[] TRADER_OUT  = {  0,  9,  7,  5,  8,  2,  0,  3,  4,  4,  4,  9,  6,  7,  5, 10,  8, 13 };
    public static final short[] TRADER_AMT = { 600, 12, 3,  2, 15, 80, 900, 40, 20, 25, 20, 25, 3,  4,  3,  2, 35, 15 };

    public static int getResAmount(int code) {
        switch (code) {
            case 0: return DataStore.gold;
            case 1: return DataStore.gems;
            case 2: return DataStore.meat;
            case 3: return DataStore.wood;
            case 4: return DataStore.crystal;
            default: return 0;
        }
    }
    public static boolean canAffordTrade(int i) {
        if (i < 0 || i >= TRADER_COUNT) return false;
        if (getResAmount(TRADER_R1[i]) < TRADER_A1[i]) return false;
        if (TRADER_R2[i] >= 0 && getResAmount(TRADER_R2[i]) < TRADER_A2[i]) return false;
        return true;
    }
    public static boolean canBuildOutpost(int i) {
        if (i < 0 || i >= DataStore.OUTPOST_COUNT) return false;
        if (DataStore.outpostBuilt[i] != 0) return false;
        int zReq = DataStore.OUTPOST_ZONE_REQ[i] & 0xFF;
        if (DataStore.zoneUnlocked[zReq] == 0) return false;
        if (DataStore.wood < DataStore.OUTPOST_WOOD_REQ[i]) return false;
        int extra = DataStore.OUTPOST_EXTRA_RES[i] == 0 ? DataStore.gold : DataStore.crystal;
        return extra >= DataStore.OUTPOST_EXTRA_REQ[i];
    }
    private static final String[] DAILY_GIFTS = { "+200 KC", "+5 Vé", "+3 Trứng", "+30 Đá CH", "+3 Cuộn", "+40 Đá TT", "Tướng Vàng!" };
    private static final int[] DAILY_ICONS = { 1, 10, 7, 12, 5, 11, 15 };
    private static final int[] WHEEL_X = { 20, 114, 208, 208, 208, 114, 20, 20 };
    private static final int[] WHEEL_Y = { 46, 46, 46, 98, 150, 150, 150, 98 };
    private static final String[] HELP_LINES = {
        "Di chuyển: Phím điều hướng hoặc 2 4 6 8",
        "Đi chéo: 1 3 9   •   Tương tác: OK / 5",
        "Phím 7: Bật / đổi AUTO FARM",
        "Phím chọn trái: Chiêu mộ (2: Auto Roll)",
        "Phím chọn phải: Menu 12 tính năng",
        "Menu: 1 Cường hóa • 3 Đội mạnh • 7 Tối ưu",
        "Phím 0: Bản đồ Thế giới",
        "Phím #: Cửa hàng   •   Phím *: MOD"
    };

    // =========================================================================
    // BỘ VẼ KHUNG GỖ SỒI MEDIEVAL - ĐINH TÁN VÀNG - KHUNG 5 PHẨM CHẤT 60 FPS!
    // =========================================================================
    public static void drawWoodWindow(Graphics g, int x, int y, int w, int h) {
        g.setColor(0x120A05);
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(0x362114);
        g.fillRect(x + 2, y + 2, w - 4, h - 4);
        // Vân gỗ sồi ngang tối giản (bước 13px nhẹ GPU/JNI mà vẫn sang trọng)
        g.setColor(0x3F2718);
        for (int py = y + 8; py < y + h - 4; py += 13) {
            g.drawLine(x + 3, py, x + w - 4, py);
        }
        // Khung đồng hoàng kim vát cạnh 3D
        g.setColor(0xD8A254);
        g.drawLine(x + 1, y + 1, x + w - 2, y + 1);
        g.drawLine(x + 1, y + 1, x + 1, y + h - 2);
        g.setColor(0x825424);
        g.drawLine(x + 1, y + h - 2, x + w - 2, y + h - 2);
        g.drawLine(x + w - 2, y + 1, x + w - 2, y + h - 2);
        g.setColor(0x1E1109);
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
        // 4 Đinh tán vàng ở 4 góc
        g.setColor(0xFFE47A);
        g.fillRect(x + 2, y + 2, 2, 2);
        g.fillRect(x + w - 4, y + 2, 2, 2);
        g.fillRect(x + 2, y + h - 4, 2, 2);
        g.fillRect(x + w - 4, y + h - 4, 2, 2);
    }

    /** Ô danh sách theo bậc Phẩm chất (làm nổi bật rõ rệt từ Thường xám -> Huyền thoại Hoàng kim -> Thần thoại Long Hỏa ★VIP!). */
    public static void drawRarityHeroRow(Graphics g, int x, int y, int w, int h, int rar, boolean selected, int tick) {
        int bg, topHi, border;
        switch (rar) {
            case 4:
                bg = selected ? 0x681E14 : 0x46130E;
                topHi = selected ? 0x862A1A : 0x5A1A12;
                border = (((tick >> 2) & 1) == 0) ? 0xFFE864 : 0xFF5424;
                break;
            case 3:
                bg = selected ? 0x5E3E14 : 0x3A250C;
                topHi = selected ? 0x764E1A : 0x4A3010;
                border = selected ? 0xFFF078 : 0xE6B028;
                break;
            case 2:
                bg = selected ? 0x48225C : 0x2C143A;
                topHi = selected ? 0x5A2C72 : 0x381A4A;
                border = selected ? 0xF298FF : 0xB84CE6;
                break;
            case 1:
                bg = selected ? 0x1E3E68 : 0x142744;
                topHi = selected ? 0x285084 : 0x1A3358;
                border = selected ? 0x88D4FF : 0x3292E6;
                break;
            default:
                drawWoodSlot(g, x, y, w, h, selected);
                return;
        }
        g.setColor(bg);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.setColor(topHi);
        g.fillRect(x + 2, y + 2, w - 4, (h - 4) >> 1);
        g.setColor(0x120A06);
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(border);
        g.drawRect(x + 1, y + 1, w - 3, h - 3);
        if (rar >= 3) {
            g.setColor(rar == 4 ? 0xFFF288 : 0xFFE474);
            g.fillRect(x + 2, y + 2, 2, 2);
            g.fillRect(x + w - 4, y + 2, 2, 2);
            g.fillRect(x + 2, y + h - 4, 2, 2);
            g.fillRect(x + w - 4, y + h - 4, 2, 2);
        }
        if (selected) {
            g.setColor(0xFFFFFF);
            g.drawRect(x, y, w - 1, h - 1);
        }
    }

    public static void drawWoodSlot(Graphics g, int x, int y, int w, int h, boolean selected) {
        g.setColor(selected ? 0x5A391D : 0x26170D);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        if (selected) {
            g.setColor(0x6C4524);
            g.fillRect(x + 2, y + 2, w - 4, (h - 4) >> 1);
            g.setColor(0x140B05);
            g.drawRect(x, y, w - 1, h - 1);
            g.setColor(0xFFE45C);
            g.drawRect(x + 1, y + 1, w - 3, h - 3);
        } else {
            g.setColor(0x160C06);
            g.drawRect(x, y, w - 1, h - 1);
            g.setColor(0x744E2A);
            g.drawRect(x + 1, y + 1, w - 3, h - 3);
        }
    }

    public static void drawPanel(Graphics g, int x, int y, int w, int h, int bgCol, int borderCol) {
        g.setColor(0x100A06);
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(bgCol);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.setColor(borderCol);
        g.drawRect(x + 1, y + 1, w - 3, h - 3);
    }

    public static void drawTabBar(Graphics g, String[] tabs, int activeTab) {
        int n = tabs.length;
        int gap = 2;
        int totalW = 312 - (n - 1) * gap;
        int tw = totalW / n;
        for (int t = 0; t < n; t++) {
            int tx = 4 + t * (tw + gap);
            boolean act = (t == activeTab);
            g.setColor(0x120A05);
            g.drawRect(tx, 19, tw - 1, 18);
            g.setColor(act ? 0x9C5E1E : 0x2A190E);
            g.fillRect(tx + 1, 20, tw - 2, 16);
            if (act) {
                g.setColor(0xBA7428);
                g.fillRect(tx + 2, 21, tw - 4, 7);
                g.setColor(0xFFE464);
                g.drawRect(tx + 1, 20, tw - 3, 16);
            } else {
                g.setColor(0x6E4928);
                g.drawRect(tx + 1, 20, tw - 3, 16);
            }
            PixFont.drawCenterClipped(g, tabs[t], tx + (tw >> 1), 21, tw - 4, act ? PixFont.COL_GOLD : PixFont.COL_WHITE);
        }
    }

    public static void drawTitleRibbon(Graphics g, int cx, int y, String title) {
        if (DataStore.imgUiSkin != null) {
            g.drawRegion(DataStore.imgUiSkin, 184, 0, 72, 22, Sprite.TRANS_NONE, cx - 72, y, Graphics.TOP | Graphics.LEFT);
            g.drawRegion(DataStore.imgUiSkin, 184, 0, 72, 22, Sprite.TRANS_MIRROR, cx, y, Graphics.TOP | Graphics.LEFT);
        } else {
            drawPanel(g, cx - 72, y, 144, 20, 0x8E2220, 0xFFE058);
        }
        PixFont.drawCenterClipped(g, title, cx, y + 3, 136, PixFont.COL_GOLD);
    }

    /** Nút bấm 3D nổi khối gốc: variant 0=Vàng, 1=Xanh lá, 2=Lam, 3=Đỏ. */
    public static void drawBevelButton(Graphics g, int x, int y, int w, String label, int variant) {
        if (DataStore.imgUiSkin != null && w == 88 && (variant == 0 || variant == 1)) {
            g.drawRegion(DataStore.imgUiSkin, variant == 1 ? 144 : 128, variant == 1 ? 50 : 24, 88, 22, Sprite.TRANS_NONE, x, y, Graphics.TOP | Graphics.LEFT);
            PixFont.drawCenterClipped(g, label, x + 44, y + 3, 82, PixFont.COL_WHITE);
            return;
        }
        if (DataStore.imgUiSkin != null && w == 56 && (variant == 2 || variant == 3)) {
            g.drawRegion(DataStore.imgUiSkin, 196, variant == 2 ? 74 : 120, 56, 20, Sprite.TRANS_NONE, x, y, Graphics.TOP | Graphics.LEFT);
            PixFont.drawCenterClipped(g, label, x + 28, y + 2, 50, PixFont.COL_WHITE);
            return;
        }
        int topC, botC, rimC;
        switch (variant) {
            case 1:  topC = 0x56C838; botC = 0x2E8E20; rimC = 0xA8FF78; break;
            case 2:  topC = 0x3898E8; botC = 0x1E62B0; rimC = 0x92D8FF; break;
            case 3:  topC = 0xE04434; botC = 0x9E2018; rimC = 0xFF9888; break;
            default: topC = 0xF4A824; botC = 0xC26E10; rimC = 0xFFE878; break;
        }
        g.setColor(0x120A05);
        g.drawRect(x, y, w - 1, 19);
        g.setColor(botC);
        g.fillRect(x + 1, y + 1, w - 2, 17);
        g.setColor(topC);
        g.fillRect(x + 1, y + 1, w - 2, 9);
        g.setColor(rimC);
        g.drawLine(x + 2, y + 1, x + w - 3, y + 1);
        PixFont.drawCenterClipped(g, label, x + (w >> 1), y + 2, w - 6, PixFont.COL_WHITE);
    }

    public static void drawHudIcon(Graphics g, int iconIdx, int x, int y) {
        if (DataStore.imgIcons == null || iconIdx < 0) return;
        if (iconIdx > 15) iconIdx = 15;
        g.drawRegion(DataStore.imgIcons, (iconIdx % 8) * 14, (iconIdx / 8) * 14, 14, 14, Sprite.TRANS_NONE, x, y, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawSkillIcon(Graphics g, int skIdx, int x, int y) {
        if (DataStore.imgSkillIcons == null) return;
        int idx = skIdx & 63;
        g.drawRegion(DataStore.imgSkillIcons, (idx % 8) * 16, (idx / 8) * 16, 16, 16, Sprite.TRANS_NONE, x, y, Graphics.TOP | Graphics.LEFT);
    }

    /**
     * Vẽ khung 5 Phẩm chất 30x30 (từ Thường xám sắt "lỏ nhất" -> Thần Thoại/Thức Tỉnh Long Hỏa "VIP nhất")
     * kèm hiệu ứng quét ánh kim chéo 60 FPS cho bậc 3 (Huyền thoại) & tia lửa Long Hỏa xoay quanh bậc 4 (Thần thoại)!
     */
    public static void drawRarityFrame30(Graphics g, int rar, int x, int y, int tick) {
        int r = rar < 0 ? 0 : (rar > 4 ? 4 : rar);
        if (DataStore.imgUiSkin != null) {
            g.drawRegion(DataStore.imgUiSkin, r * 30, 146, 30, 30, Sprite.TRANS_NONE, x, y, Graphics.TOP | Graphics.LEFT);
        } else {
            drawPanel(g, x, y, 30, 30, 0x241812, RARITY_COLORS[r]);
        }
        if (r == 2) {
            // Đốm sáng ma thuật góc cho Sử thi
            if (((tick >> 3) & 1) == 0) {
                g.setColor(0xF8B8FF);
                g.fillRect(x + 2, y + 2, 2, 2);
                g.fillRect(x + 26, y + 26, 2, 2);
            }
        } else if (r == 3) {
            // Ánh kim hoàng gia quét dọc viền cho Huyền thoại
            int sweep = (tick >> 1) % 36;
            if (sweep < 26) {
                g.setColor(0xFFFFB8);
                g.fillRect(x + 2 + sweep, y + 1, 3, 2);
                g.fillRect(x + 27 - sweep, y + 27, 3, 2);
            }
        } else if (r == 4) {
            // Hào quang Long Hỏa Đỏ-Vàng nhấp nháy + hạt lửa bay quanh viền VIP nhất!
            g.setColor(((tick >> 2) & 1) == 0 ? 0xFFF068 : 0xFF4824);
            g.drawRect(x - 1, y - 1, 31, 31);
            int orb = (tick >> 1) % 28;
            g.setColor(0xFFFFA8);
            g.fillRect(x + 1 + orb, y - 1, 2, 2);
            g.fillRect(x + 28 - orb, y + 29, 2, 2);
            g.fillRect(x - 1, y + 1 + orb, 2, 2);
            g.fillRect(x + 29, y + 28 - orb, 2, 2);
        }
    }

    public static void drawHeroPortrait30(Graphics g, int hIdx, int x, int y, int tick) {
        if (hIdx < 0 || hIdx >= DataStore.heroCount) return;
        int visRar = DataStore.getHeroVisualRarity(hIdx);
        drawRarityFrame30(g, visRar, x, y, tick);
        if (DataStore.imgHeroIcons != null) {
            g.drawRegion(DataStore.imgHeroIcons, (hIdx % 8) * 24, (hIdx / 8) * 24, 24, 24, Sprite.TRANS_NONE, x + 3, y + 3, Graphics.TOP | Graphics.LEFT);
        }
        if (DataStore.squad[0] == hIdx && DataStore.imgUiSkin != null) {
            g.drawRegion(DataStore.imgUiSkin, 20, 120, 16, 16, Sprite.TRANS_NONE, x + 16, y - 5, Graphics.TOP | Graphics.LEFT);
        }
    }

    public static void drawEqIconInRarity30(Graphics g, int eqId, int rar, int enhLv, int x, int y, int tick) {
        drawRarityFrame30(g, eqId >= 0 ? rar : 0, x, y, tick);
        if (eqId >= 0 && eqId < DataStore.eqCount) {
            Image eqImg = DataStore.getEqIconsSheet();
            if (eqImg != null) {
                int sl = DataStore.eqSlot[eqId] & 0xFF;
                int tr = (sl == 6) ? (eqId - 36) : (DataStore.eqTier[eqId] & 0xFF);
                if (tr < 0) tr = 0;
                if (tr > 5) tr = 5;
                if (sl > 6) sl = 0;
                g.drawRegion(eqImg, tr * 20, sl * 20, 20, 20, Sprite.TRANS_NONE, x + 5, y + 5, Graphics.TOP | Graphics.LEFT);
            }
            if (enhLv > 0 && enhLv < PLUS_ENH_STRS.length) {
                PixFont.drawRight(g, PLUS_ENH_STRS[enhLv], x + 29, y + 15, enhLv >= 10 ? PixFont.COL_GOLD : PixFont.COL_GREEN);
            }
        }
    }

    public static void drawBossIcon(Graphics g, int bIdx, int x, int y) {
        if (bIdx < 0 || bIdx >= DataStore.bossCount) return;
        drawRarityFrame30(g, 4, x, y, 0);
        if (bIdx >= 16) {
            g.drawRegion(DataStore.desertIcons, (bIdx - 16)*24, 0, 24, 24, Sprite.TRANS_NONE, x+3, y+3, Graphics.TOP | Graphics.LEFT);
        } else if (DataStore.imgBossIcons != null) {
            g.drawRegion(DataStore.imgBossIcons, (bIdx % 4) * 24, (bIdx / 4) * 24, 24, 24, Sprite.TRANS_NONE, x + 3, y + 3, Graphics.TOP | Graphics.LEFT);
        }
    }

    public static void drawQuestArrow(Graphics g, int dir8, int cx, int cy) {
        if (DataStore.imgUiSkin == null) return;
        g.drawRegion(DataStore.imgUiSkin, (dir8 & 7) * 20, 76, 20, 20, Sprite.TRANS_NONE, cx - 10, cy - 10, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawSoftBar(Graphics g, String leftTxt, String midTxt, String rightTxt) {
        g.setColor(0x1E120A);
        g.fillRect(0, 224, 320, 16);
        g.setColor(0xA67438);
        g.drawLine(0, 224, 320, 224);

        if (activeSoftToastText != null) {
            int leftW = (leftTxt != null) ? (6 + PixFont.stringWidth(leftTxt)) : 4;
            int rightW = (rightTxt != null) ? (6 + PixFont.stringWidth(rightTxt)) : 4;
            int gapAvail = 320 - leftW - rightW - 6;
            int toastW = PixFont.stringWidth(activeSoftToastText);
            if (toastW + 10 <= gapAvail) {
                if (leftTxt != null) PixFont.draw(g, leftTxt, 4, 225, PixFont.COL_GOLD);
                if (rightTxt != null) PixFont.drawRight(g, rightTxt, 316, 225, PixFont.COL_WHITE);
                int pw = toastW + 10;
                int px = leftW + 3 + ((gapAvail - pw) >> 1);
                g.setColor(0x3B2312);
                g.fillRect(px, 224, pw, 16);
                g.setColor(0xFFE058);
                g.drawRect(px, 224, pw - 1, 15);
                PixFont.drawCenter(g, activeSoftToastText, px + (pw >> 1), 225, activeSoftToastCol);
            } else {
                int pw = toastW + 14;
                if (pw > 314) pw = 314;
                int px = 160 - (pw >> 1);
                g.setColor(0x3B2312);
                g.fillRect(px, 224, pw, 16);
                g.setColor(0xFFE058);
                g.drawRect(px, 224, pw - 1, 15);
                PixFont.drawCenterClipped(g, activeSoftToastText, 160, 225, 304, activeSoftToastCol);
            }
            return;
        }

        int leftEnd = 4;
        int rightStart = 316;
        if (leftTxt != null) {
            PixFont.draw(g, leftTxt, 4, 225, PixFont.COL_GOLD);
            leftEnd = 6 + PixFont.stringWidth(leftTxt);
        }
        if (rightTxt != null) {
            PixFont.drawRight(g, rightTxt, 316, 225, PixFont.COL_WHITE);
            rightStart = 314 - PixFont.stringWidth(rightTxt);
        }
        if (midTxt != null) {
            int availW = rightStart - leftEnd - 4;
            int midCx = (leftTxt != null || rightTxt != null) ? ((leftEnd + rightStart) >> 1) : 160;
            PixFont.drawCenterClipped(g, midTxt, midCx, 225, availW > 36 ? availW : 280, PixFont.COL_GREEN);
        }
    }

    public static void drawTopCurrencyBar(Graphics g) {
        g.setColor(0x22140B);
        g.fillRect(0, 0, 320, 18);
        g.setColor(0x9E6C34);
        g.drawLine(0, 17, 320, 17);

        if (DataStore.playerLv != cacheLv) { cacheLv = DataStore.playerLv; strLv = "Lv." + cacheLv; }
        if (DataStore.gold != cacheGold) { cacheGold = DataStore.gold; strGold = PixFont.fmtNum(cacheGold); }
        if (DataStore.gems != cacheGems) { cacheGems = DataStore.gems; strGems = PixFont.fmtNum(cacheGems); }
        if (DataStore.meat != cacheMeat) { cacheMeat = DataStore.meat; strMeat = PixFont.fmtNum(cacheMeat); }
        if (DataStore.wood != cacheWood) { cacheWood = DataStore.wood; strWood = PixFont.fmtNum(cacheWood); }
        if (DataStore.crystal != cacheCrystal) { cacheCrystal = DataStore.crystal; strCrystal = PixFont.fmtNum(cacheCrystal); }

        g.setColor(0x4E2E16);
        g.fillRect(2, 2, 35, 14);
        g.setColor(0xFFE054);
        g.drawRect(2, 2, 34, 13);
        int expReq = DataStore.getPlayerExpReq(DataStore.playerLv);
        int expW = (expReq > 0) ? ((DataStore.playerExp * 32) / expReq) : 0;
        if (expW > 32) expW = 32;
        g.setColor(0x48F088);
        g.fillRect(3, 13, expW, 2);
        PixFont.drawCenter(g, strLv, 19, 1, PixFont.COL_GOLD);

        drawHudIcon(g, 0, 39, 2);
        PixFont.drawClipped(g, strGold, 55, 2, 39, DataStore.gold > 0 ? PixFont.COL_GOLD : PixFont.COL_RED);

        drawHudIcon(g, 1, 97, 2);
        PixFont.drawClipped(g, strGems, 113, 2, 39, DataStore.gems > 0 ? PixFont.COL_BLUE : PixFont.COL_RED);

        drawHudIcon(g, 2, 155, 2);
        PixFont.drawClipped(g, strMeat, 171, 2, 37, DataStore.meat > 0 ? PixFont.COL_WHITE : PixFont.COL_RED);

        drawHudIcon(g, 3, 211, 2);
        PixFont.drawClipped(g, strWood, 227, 2, 37, DataStore.wood > 0 ? PixFont.COL_GREEN : PixFont.COL_RED);

        drawHudIcon(g, 4, 267, 2);
        PixFont.drawClipped(g, strCrystal, 283, 2, 35, DataStore.crystal > 0 ? PixFont.COL_GREEN : PixFont.COL_RED);
    }

    // =========================================================================
    // DỮ LIỆU DANH SÁCH ANH HÙNG & LOGIC GACHA 60 FPS + AUTO ROLL 4 CHẾ ĐỘ!
    // =========================================================================
    public static void rebuildRosterList() {
        rosterViewCount = 0;
        if (rosterTab == 0) {
            int maxS = DataStore.maxSquadSlots();
            for (int s = 0; s < maxS; s++) {
                int h = DataStore.squad[s];
                if (h >= 0 && h < DataStore.heroCount && DataStore.heroLv[h] > 0) {
                    rosterViewList[rosterViewCount++] = h;
                }
            }
        } else if (rosterTab == 1) {
            for (int h = 0; h < DataStore.heroCount; h++) {
                if (DataStore.heroLv[h] > 0 && !DataStore.isInSquad(h)) {
                    rosterViewList[rosterViewCount++] = h;
                }
            }
        } else {
            for (int h = 0; h < DataStore.heroCount; h++) {
                if (DataStore.heroLv[h] <= 0) {
                    rosterViewList[rosterViewCount++] = h;
                }
            }
        }
        if (rosterPos >= rosterViewCount) rosterPos = rosterViewCount > 0 ? (rosterViewCount - 1) : 0;
        if (rosterPos < 0) rosterPos = 0;
    }

    public static int getSelectedRosterHero() {
        if (rosterViewCount <= 0) return 0;
        if (rosterPos < 0 || rosterPos >= rosterViewCount) rosterPos = 0;
        return rosterViewList[rosterPos];
    }

    public static int getWorldZoneStart(int wTab) {
        if (wTab == 0) return 0;
        if (wTab == 1) return 10;
        return 15;
    }

    public static int getWorldZoneLen(int wTab) {
        return (wTab == 0) ? 10 : 5;
    }

    public static int getGachaClaimedCount() {
        int c = 0;
        for (int i = 0; i < 3; i++) if (gachaClaimed[i]) c++;
        return c;
    }

    public static int getNextGachaCostAmount() {
        int claimed = getGachaClaimedCount();
        if (claimed == 0) return 100 * gachaMult;
        if (claimed == 1) return 150 * gachaMult;
        return (gachaMult == 1) ? 400 : ((gachaMult == 2) ? 600 : 800);
    }

    public static boolean isNextGachaCostGold() {
        return getGachaClaimedCount() == 0;
    }

    public static void ensureGachaRolled(Random rng) {
        if (!gachaReady) rollGachaCards(rng);
    }

    public static void rollGachaCards(Random rng) {
        gachaReady = true;
        gachaHighlight = -1;
        gachaSpinTicks = 0;
        gachaBurstTicks = 0;
        gachaBurstCard = -1;
        for (int i = 0; i < 3; i++) gachaClaimed[i] = false;

        int glvIdx = DataStore.getGachaLevel() - 1;
        int rCommon = DataStore.gachaRates[glvIdx][0] & 0xFF;
        int rRare   = DataStore.gachaRates[glvIdx][1] & 0xFF;
        int rEpic   = DataStore.gachaRates[glvIdx][2] & 0xFF;

        for (int c = 0; c < 3; c++) {
            int wantRarity;
            int roll = (rng.nextInt() & 0x7FFFFFFF) % 100;
            if (DataStore.modLuckyGacha) {
                wantRarity = (roll < 72) ? 3 : 2;
            } else {
                if (roll < rCommon) wantRarity = 0;
                else if (roll < rCommon + rRare) wantRarity = 1;
                else if (roll < rCommon + rRare + rEpic) wantRarity = 2;
                else wantRarity = 3;
            }
            int picked = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
            for (int tries = 0; tries < 56; tries++) {
                int cand = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
                if (DataStore.heroRarity[cand] == wantRarity) {
                    boolean dup = false;
                    for (int prev = 0; prev < c; prev++) if (gachaCards[prev] == cand) dup = true;
                    if (!dup) { picked = cand; break; }
                }
            }
            gachaCards[c] = picked;
            int r = DataStore.heroRarity[picked];
            int jitter = (rng.nextInt() & 3);
            gachaBaseFrags[c] = (r == 3) ? (45 + jitter) : ((r == 2) ? (28 + jitter * 2) : ((r == 1) ? (14 + jitter) : (5 + (jitter & 1) * 2)));
        }
    }

    public static int getCardScaledFrags(int slot) {
        int f = gachaBaseFrags[slot] * gachaMult;
        if (DataStore.modLuckyGacha) f *= 5;
        return f;
    }

    public static boolean boardHasUnclaimedMinRarity(int minRar) {
        for (int i = 0; i < 3; i++) {
            if (!gachaClaimed[i] && DataStore.heroRarity[gachaCards[i]] >= minRar) return true;
        }
        return false;
    }

    private static int gachaDuration, gachaBurstLength, paidFragments, drawnMode, lastHop;
    private static String winName, winReward;
    private static final int[] RAY_X = {100,87,50,0,-50,-87,-100,-87,-50,0,50,87};
    private static final int[] RAY_Y = {0,50,87,100,87,50,0,-50,-87,-100,-87,-50};
    private static final String[] cardLabel = new String[3];
    private static final int[] cardKey = {-1,-1,-1};

    public static void startSingleGachaSpin(Random rng) {
        int pool = 0;
        drawnMode = gachaAutoMode;
        int min = drawnMode == 3 ? 3 : drawnMode == 2 ? 2 : 0;
        for (int i=0; i<3; i++) {
            if (gachaClaimed[i] || DataStore.heroRarity[gachaCards[i]] < min) continue;
            pool++;
            if ((rng.nextInt() & 0x7FFFFFFF) % pool == 0) gachaTargetCard = i;
        }
        if (pool == 0) return;
        paidFragments = getCardScaledFrags(gachaTargetCard);
        gachaHighlight = gachaTargetCard;
        gachaDuration = getGachaClaimedCount() == 2 ? 10 : drawnMode > 0 ? 17 : 38;
        gachaSpinTicks = gachaDuration;
        lastHop = 0;
        gachaBurstTicks = 0;
    }

    public static void finishSpin(GWCanvas canvas, Random rng) {
        if (gachaSpinTicks <= 0) return;
        gachaSpinTicks = 0;
        gachaHighlight = gachaTargetCard;
        grantGachaCard(canvas,rng,gachaTargetCard);
    }

    public static void updateGachaAnim(GWCanvas canvas, Random rng) {
        if (gachaSpinTicks > 0) {
            int t = gachaDuration - gachaSpinTicks + 1;
            int unclaimed = 3 - getGachaClaimedCount();
            int hops = unclaimed * (drawnMode > 0 ? 2 : 3);
            int hop = (hops*t*(2*gachaDuration-t))/(gachaDuration*gachaDuration);
            while (lastHop < hop) {
                lastHop++;
                do { gachaHighlight = (gachaHighlight + 1) % 3; } while (gachaClaimed[gachaHighlight]);
                GuardianWarMIDlet.instance.playSfx(GuardianWarMIDlet.SFX_GACHA_TICK);
            }
            if (gachaSpinTicks == 1) finishSpin(canvas,rng);
            else gachaSpinTicks--;
            return;
        }
        if (gachaBurstTicks > 0) {
            if (--gachaBurstTicks == 0) closeReveal(rng);
            return;
        }


        // Máy trạng thái AUTO ROLL 4 chế độ ở 60 FPS!
        if (gachaAutoMode > 0) {
            if (gachaAutoDelay > 0) {
                gachaAutoDelay--;
                return;
            }
            gachaAutoDelay = 8;
            int minRar = (gachaAutoMode == 3) ? 3 : ((gachaAutoMode == 2) ? 2 : 0);
            if (boardHasUnclaimedMinRarity(minRar)) {
                int cost = getNextGachaCostAmount();
                if (isNextGachaCostGold()) {
                    if (DataStore.gold >= cost) {
                        DataStore.gold -= cost;
                        startSingleGachaSpin(rng);
                    } else {
                        gachaAutoMode = 0;
                        canvas.showToast("Auto dừng: Hết Vàng", PixFont.COL_RED);
                    }
                } else {
                    if (DataStore.gems >= cost) {
                        DataStore.gems -= cost;
                        startSingleGachaSpin(rng);
                    } else if (tryPayRefreshBoard(canvas, rng, false)) {
                        // Không đủ KC rút thẻ 2/3 nhưng còn Vé làm mới -> tự đổi bảng mới rút bằng Vàng!
                    } else {
                        gachaAutoMode = 0;
                        canvas.showToast("Auto dừng: Hết Kim cương", PixFont.COL_RED);
                    }
                }
            } else {
                if (!tryPayRefreshBoard(canvas, rng, true)) {
                    gachaAutoMode = 0;
                }
            }
        }
    }

    public static boolean tryPayRefreshBoard(GWCanvas canvas, Random rng, boolean notifyFail) {
        if (DataStore.vipSkipAds != 0) {
            rollGachaCards(rng);
            if (GuardianWarMIDlet.instance != null) GuardianWarMIDlet.instance.playSfx(GuardianWarMIDlet.SFX_GACHA_REROLL);
            return true;
        }
        if (DataStore.refreshTickets > 0) {
            DataStore.refreshTickets--;
            rollGachaCards(rng);
            if (GuardianWarMIDlet.instance != null) GuardianWarMIDlet.instance.playSfx(GuardianWarMIDlet.SFX_GACHA_REROLL);
            return true;
        }
        if (DataStore.gems >= 20) {
            DataStore.gems -= 20;
            rollGachaCards(rng);
            if (GuardianWarMIDlet.instance != null) GuardianWarMIDlet.instance.playSfx(GuardianWarMIDlet.SFX_GACHA_REROLL);
            return true;
        }
        if (notifyFail) canvas.showToast("Hết Vé làm mới", PixFont.COL_RED);
        return false;
    }

    private static void grantGachaCard(GWCanvas canvas, Random rng, int slot) {
        gachaClaimed[slot] = true;
        gachaBurstCard = slot;
        gachaBurstTicks = gachaBurstLength = drawnMode > 0 ? 30 : 88;

        int hIdx = gachaCards[slot];
        int rar = DataStore.heroRarity[hIdx];
        int frags = paidFragments;
        int before = DataStore.heroShards[hIdx];
        boolean unlocked = DataStore.heroLv[hIdx] == 0;
        DataStore.totalGachaSpins++;
        DataStore.addDailyProg(2, 1);
        DataStore.addWeeklyProg(3, 1);
        DataStore.bpExp += 25;

        if (GuardianWarMIDlet.instance != null) {
            GuardianWarMIDlet.instance.playSfx(rar >= 2 ? GuardianWarMIDlet.SFX_GACHA_VIP : GuardianWarMIDlet.SFX_GACHA_BASIC);
        }
        if (rar >= 2) {
            canvas.triggerScreenShake(rar == 3 ? 12 : 7);
        }

        if (DataStore.heroLv[hIdx] == 0) {
            DataStore.heroLv[hIdx] = 1;
            DataStore.addHeroShards(hIdx, frags);
            DataStore.addHeroToSquadIfRoom(hIdx);
            canvas.syncSquadFromData();
            canvas.healEntireSquad();
        } else {
            DataStore.addHeroShards(hIdx, frags);
        }
        winName = DataStore.heroName[hIdx];
        int received = DataStore.heroShards[hIdx] - before;
        winReward = (unlocked ? "Tướng mới  •  " : "") + (received == 0 ? "Đầy mảnh" : "+" + received + " mảnh");
        canvas.toastTicks = 0;
        if (!DataStore.saveGame()) {
            gachaAutoMode = 0;
            canvas.showToast("Không thể lưu",PixFont.COL_RED);
        }
    }

    // =========================================================================
    // 1. MÀN HÌNH TIÊU ĐỀ MEDIEVAL PIXEL ART (60 FPS)
    // =========================================================================
    public static void drawTitleScreen(Graphics g, int cursor, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_TITLE);
        if (bg != null) {
            g.drawImage(bg, 0, 0, Graphics.TOP | Graphics.LEFT);
        } else {
            g.setColor(0x22160E);
            g.fillRect(0, 0, 320, 240);
        }

        Image logo = DataStore.getLogoImage();
        if (logo != null) {
            int bob = ((tick >> 4) & 1);
            g.drawImage(logo, 160, 14 + bob, Graphics.TOP | Graphics.HCENTER);
        }

        drawWoodWindow(g, 92, 124, 136, 94);
        for (int i = 0; i < 4; i++) {
            int oy = 130 + i * 21;
            if (cursor == i) {
                drawBevelButton(g, 100, oy, 120, TITLE_OPTS[i], (i == 0 && !DataStore.hasSaveOnDisk) ? 3 : 0);
            } else {
                int col = (i == 0 && !DataStore.hasSaveOnDisk) ? PixFont.COL_RED : PixFont.COL_WHITE;
                PixFont.drawCenter(g, TITLE_OPTS[i], 160, oy + 2, col);
            }
        }
        drawSoftBar(g, "Chọn", null, "Thoát");
    }

    // =========================================================================
    // 2. HỘP THOẠI CHÂN DUNG KIỂU GUNDAM & HUD CHIẾN TRƯỜNG 60 FPS
    // =========================================================================
    public static void drawDialogueBox(Graphics g, boolean isBoss, int portraitIdx, String speaker, String line) {
        drawWoodWindow(g, 6, 162, 308, 58);
        if (isBoss) {
            drawBossIcon(g, portraitIdx, 13, 175);
        } else {
            drawHeroPortrait30(g, portraitIdx, 13, 175, 0);
        }
        PixFont.draw(g, speaker, 48, 167, isBoss ? PixFont.COL_RED : PixFont.COL_GOLD);
        PixFont.drawWrapped(g, line, 48, 183, 258, 2, PixFont.COL_WHITE);
        drawSoftBar(g, "Bỏ qua", "Tiếp", null);
    }

    public static void drawFieldHud(Graphics g, GWCanvas cv) {
        drawTopCurrencyBar(g);

        if (cv.playMode == GWCanvas.MODE_TUTORIAL) {
            drawWoodSlot(g, 2, 20, 128, 17, false);
            PixFont.drawClipped(g, "Lâu Đài Bóng Tối", 6, 21, 120, PixFont.COL_GOLD);
            drawWoodSlot(g, 132, 20, 186, 17, false);
            drawHudIcon(g, 12, 136, 21);
            PixFont.drawClipped(g, cv.getTutorialObjectiveText(), 152, 21, 162, PixFont.COL_GREEN);
            drawSoftBar(g, "Bỏ qua", cv.getContextPrompt(), null);
            return;
        }

        boolean showBossHud = cv.isNearBossForHud();
        if (showBossHud) {
            drawWoodWindow(g, 30, 19, 260, 23);
            int bw = (int) (((long) cv.bossHp * 250L) / cv.bossMaxHp);
            if (bw < 0) bw = 0;
            if (bw > 250) bw = 250;
            g.setColor(0x521210);
            g.fillRect(35, 24, 250, 13);
            g.setColor(0xD82820);
            g.fillRect(35, 24, bw, 13);
            g.setColor(0xFF6848);
            g.fillRect(35, 24, bw, 5);
            PixFont.drawCenterClipped(g, cv.getBossHudText(), 160, 23, 246, PixFont.COL_GOLD);
        } else {
            drawWoodSlot(g, 2, 20, 146, 17, false);
            PixFont.drawClipped(g, cv.getModeLocationTitle(), 6, 21, 138, PixFont.COL_GOLD);

            drawWoodSlot(g, 150, 20, 168, 17, false);
            drawHudIcon(g, 12, 152, 21);
            PixFont.drawClipped(g, cv.getQuestShortText(), 168, 21, 147, PixFont.COL_GREEN);
            // Thanh tiến độ nhiệm vụ mảnh dưới đáy ô (xanh -> vàng khi gần xong)
            int qpm = cv.getQuestProgressPermille();
            g.setColor(0x2A1A0E);
            g.fillRect(153, 34, 162, 2);
            int qw = (qpm * 162) / 1000;
            if (qw > 0) {
                g.setColor(qpm >= 750 ? 0xFFD848 : 0x48E078);
                g.fillRect(153, 34, qw, 2);
            }
        }

        int infoY = showBossHud ? 44 : 39;
        drawWoodSlot(g, 2, infoY, 62, 16, false);
        int sqPct = cv.getSquadHpPercent();
        g.setColor(sqPct > 35 ? 0x2E9E44 : 0xC43224);
        g.fillRect(4, infoY + 2, (58 * sqPct) / 100, 12);
        int aliveKey = (cv.getAliveSquadCount() << 8) | cv.getActiveSquadCount();
        if (aliveKey != cacheSqAliveKey) {
            cacheSqAliveKey = aliveKey;
            strSqAlive = (aliveKey >> 8) + " / " + (aliveKey & 0xFF);
        }
        PixFont.drawCenter(g, strSqAlive, 33, infoY, PixFont.COL_WHITE);

        // Huy hiệu Cây Ước Nguyện (MODE_DEFENSE), AUTO FARM AFK & Chuỗi COMBO Liên Trảm (Zero-GC)!
        int nextBadgeX = 66;
        if (cv.playMode == GWCanvas.MODE_DEFENSE) {
            int tp = cv.getDefenseTreeHpPercent();
            if (tp != cacheDefTreePct) {
                cacheDefTreePct = tp;
                strDefTreeHp = "Cây " + tp + "%";
            }
            drawWoodSlot(g, nextBadgeX, infoY, 74, 16, tp <= 35);
            g.setColor(tp > 35 ? 0x2E9E44 : 0xC43224);
            g.fillRect(nextBadgeX + 2, infoY + 2, (70 * tp) / 100, 12);
            PixFont.drawCenterClipped(g, strDefTreeHp, nextBadgeX + 37, infoY, 68, PixFont.COL_WHITE);
            nextBadgeX += 77;
        }
        int afMode = DataStore.modAutoFarmMode;
        if (afMode > 0 && afMode < AUTO_FARM_BADGES.length && nextBadgeX + 108 <= 318) {
            boolean blink = ((cv.tickCount >> 4) & 1) == 0;
            drawWoodSlot(g, nextBadgeX, infoY, 108, 16, blink);
            PixFont.drawCenterClipped(g, AUTO_FARM_BADGES[afMode], nextBadgeX + 54, infoY, 102, blink ? PixFont.COL_GOLD : PixFont.COL_GREEN);
            nextBadgeX += 111;
        }
        if (cv.comboCount >= 3 && nextBadgeX + 72 <= 318) {
            if (cv.comboCount != cacheComboCnt) {
                cacheComboCnt = cv.comboCount;
                strCombo = "Combo x" + cacheComboCnt;
            }
            drawWoodSlot(g, nextBadgeX, infoY, 72, 16, true);
            PixFont.drawCenterClipped(g, strCombo, nextBadgeX + 36, infoY, 68, cv.comboCount >= 10 ? PixFont.COL_VIP : PixFont.COL_GOLD);
        }

        // Nút thông báo Mỏ tự động đầy ở góc trái dưới khi có Vàng mỏ chờ thu hoạch
        if (DataStore.storedMineGold >= 250 && cv.playMode == GWCanvas.MODE_WORLD && DataStore.isTownZone(DataStore.currentZone)) {
            if (DataStore.storedMineGold != cacheMineGoldBadge) {
                cacheMineGoldBadge = DataStore.storedMineGold;
                strMineBadge = "+" + PixFont.fmtNum(cacheMineGoldBadge);
            }
            drawWoodSlot(g, 2, 204, 82, 18, ((cv.tickCount >> 4) & 1) == 0);
            drawHudIcon(g, 0, 5, 206);
            PixFont.drawClipped(g, strMineBadge, 20, 205, 60, PixFont.COL_GOLD);
        }

        if (DataStore.imgUiSkin != null) {
            for (int qi = 0; qi < 4; qi++) {
                drawWoodSlot(g, 228 + qi * 23, 201, 22, 22, false);
                g.drawRegion(DataStore.imgUiSkin, QUICK_ICONS[qi] * 20, 96, 20, 20, Sprite.TRANS_NONE, 229 + qi * 23, 202, Graphics.TOP | Graphics.LEFT);
            }
        }
        String ctxPrompt = cv.getContextPrompt();
        if (ctxPrompt == null && cv.playMode != GWCanvas.MODE_WORLD && cv.playMode != GWCanvas.MODE_TUTORIAL) {
            ctxPrompt = "0: Về Làng";
        }
        drawSoftBar(g, "Chiêu mộ", ctxPrompt, "Menu");
    }

    // =========================================================================
    // 3. ĐIỀU PHỐI 17 BẢNG GIAO DIỆN GỐC V3.0
    // =========================================================================
    public static void tickEvents(GWCanvas cv) {
        if (wheelSpinTicks > 0) {
            wheelSpinTicks--;
            if ((wheelSpinTicks % (wheelSpinTicks > 20 ? 3 : 5)) == 0) {
                wheelSlot = (wheelSlot + 1) & 7;
                if (GuardianWarMIDlet.instance != null) GuardianWarMIDlet.instance.playSfx(GuardianWarMIDlet.SFX_GACHA_TICK);
            }
            if (wheelSpinTicks == 0) {
                wheelSlot = wheelTarget;
                cv.grantLuckyWheelPrize(wheelTarget);
            }
        }
        if (shopBoxAnimTicks > 0) shopBoxAnimTicks--;
        if (petHatchAnimTicks > 0) petHatchAnimTicks--;

    }

    public static void drawActiveMenu(Graphics g, int menuState, GWCanvas cv, int tick) {
        if (menuState != MENU_HELP && menuState != MENU_RAID_CARDS && menuState != MENU_PVP_STATS) {
            drawTopCurrencyBar(g);
        }
        switch (menuState) {
            case MENU_HUB:        drawHubDockMenu(g, tick); break;
            case MENU_ROSTER:     drawRosterMenu(g, tick); break;
            case MENU_GACHA:      drawGachaMenu(g, tick); break;
            case MENU_BAG:        drawBagMenu(g, tick); break;
            case MENU_FORGE:      drawForgeMenu(g, tick); break;
            case MENU_TRAINING:   drawTrainingTreeMenu(g); break;
            case MENU_PET:        drawPetMenu(g, tick); break;
            case MENU_ROADMAP:    drawRoadmapWorldMapMenu(g, tick); break;
            case MENU_CHALLENGE:  drawChallengeMenu(g); break;
            case MENU_QUEST:      drawQuestAndPassMenu(g); break;
            case MENU_MINE:       drawMineAndTraderMenu(g, tick); break;
            case MENU_EVENT:      drawEventsAndGiftMenu(g, tick); break;
            case MENU_VIP_SHOP:   drawShopMenu(g, tick); break;
            case MENU_SETTINGS:   drawSettingsMenu(g); break;
            case MENU_MOD:        drawFloatingModOverlay(g); break;
            case MENU_HELP:       drawHelpMenu(g); break;
            case MENU_RAID_CARDS: drawRaidCardPickOverlay(g); break;
            case MENU_PVP_STATS:  drawPvpStatsModal(g, cv); break;
        }
    }

    // -------------------------------------------------------------------------
    // LƯỚI 12 BIỂU TƯỢNG MENU CHÍNH (4x3 — MỖI Ô RỘNG 75PX KHÔNG BAO GIỜ CẮT CHỮ!)
    // -------------------------------------------------------------------------
    private static void drawHubDockMenu(Graphics g, int tick) {
        g.setColor(0x160E08);
        g.fillRect(0, 18, 320, 206);
        drawWoodWindow(g, 2, 20, 316, 202);
        int pwr = DataStore.getSquadPower();
        if (pwr != cacheHubPwr) {
            cacheHubPwr = pwr;
            strHubPwr = "LC: " + PixFont.fmtNum(pwr);
        }
        drawTitleRibbon(g, 160, 22, strHubPwr);

        boolean hasBagUpg = DataStore.hasStrongerBagEquipment();
        boolean hasQuestNotif = DataStore.hasAnyQuestNotification();
        for (int i = 0; i < 12; i++) {
            int col = i % 4;
            int row = i / 4;
            int bx = 6 + col * 77;
            int by = 46 + row * 57;
            boolean sel = (hubCursor == i);
            drawWoodSlot(g, bx, by, 75, 54, sel);

            if (DataStore.imgUiSkin != null) {
                int bob = (sel && ((tick >> 3) & 1) == 0) ? -1 : 0;
                g.drawRegion(DataStore.imgUiSkin, i * 20, 96, 20, 20, Sprite.TRANS_NONE, bx + 27, by + 8 + bob, Graphics.TOP | Graphics.LEFT);
            }
            // Chấm đỏ thông báo thông minh: Túi có đồ mạnh hơn / Nhiệm vụ & BP xong / Mỏ đầy / Điểm danh
            boolean badge = (i == 2 && hasBagUpg)
                || (i == 8 && hasQuestNotif)
                || (i == 9 && DataStore.storedMineGold >= 200)
                || (i == 10 && DataStore.checkInMask < 127);
            if (badge) {
                g.setColor(0xFF3020);
                g.fillArc(bx + 48, by + 5, 7, 7, 0, 360);
                g.setColor(0xFFFF90);
                g.fillRect(bx + 50, by + 7, 2, 2);
            }
            PixFont.drawCenterClipped(g, HUB_NAMES[i], bx + 37, by + 33, 71, sel ? PixFont.COL_GOLD : PixFont.COL_WHITE);
        }
        drawSoftBar(g, "Chọn", "9: Cài đặt • *: MOD", "Trở về");
    }

    // -------------------------------------------------------------------------
    // 1. DANH SÁCH ANH HÙNG (KHUNG 5 PHẨM CHẤT + SKILL 1 & SKILL 2 THẬT 100%)
    // -------------------------------------------------------------------------
    private static void drawRosterMenu(Graphics g, int tick) {
        rebuildRosterList();
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_HERO);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x281A10); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_ROSTER, rosterTab);

        if (rosterViewCount == 0) {
            drawWoodWindow(g, 4, 39, 140, 182);
            PixFont.drawCenter(g, "Trống", 74, 120, PixFont.COL_WHITE);
        } else {
            int start = rosterPos - 2;
            if (start < 0) start = 0;
            if (start > rosterViewCount - 5) start = rosterViewCount - 5;
            if (start < 0) start = 0;

            for (int row = 0; row < 5; row++) {
                int vi = start + row;
                if (vi >= rosterViewCount) break;
                int hi = rosterViewList[vi];
                int ry = 39 + row * 36;
                boolean sel = (vi == rosterPos);
                int lv = DataStore.heroLv[hi];
                int visRar = DataStore.getHeroVisualRarity(hi);

                drawRarityHeroRow(g, 3, ry, 142, 35, lv > 0 ? visRar : 0, sel, tick);
                drawHeroPortrait30(g, hi, 6, ry + 2, tick);

                int rk = (hi << 20) | ((lv & 0xFF) << 12) | ((visRar & 7) << 9) | (DataStore.heroShards[hi] & 0x1FF);
                if (rk != cacheRostRowKey[row]) {
                    cacheRostRowKey[row] = rk;
                    strRostRowTitle[row] = (visRar >= 4 ? "★ " : "") + DataStore.heroName[hi];
                    strRostRowSub[row] = (lv > 0) ? ("Lv." + lv + " • " + DataStore.heroRole[hi]) : ("Mảnh: " + DataStore.heroShards[hi] + " / 5");
                }
                PixFont.drawClipped(g, strRostRowTitle[row], 39, ry + 2, 102, PixFont.vipPulseColor(visRar, tick));
                if (lv > 0) {
                    PixFont.drawClipped(g, strRostRowSub[row], 39, ry + 17, 102, visRar >= 3 ? PixFont.COL_GOLD : PixFont.COL_GREEN);
                } else {
                    int shHave = DataStore.heroShards[hi];
                    PixFont.drawClipped(g, strRostRowSub[row], 39, ry + 17, 102, shHave >= 5 ? PixFont.COL_GREEN : PixFont.COL_RED);
                }
            }
        }

        int h = getSelectedRosterHero();
        int visRar = DataStore.getHeroVisualRarity(h);
        int lv = DataStore.heroLv[h];
        drawWoodWindow(g, 147, 39, 170, 182);
        // Viền kép nổi bật theo Phẩm chất (bậc 3 Vàng Hoàng Gia, bậc 4 Long Hỏa ★VIP nhấp nháy rực rỡ!)
        int cardBorder = (visRar >= 4) ? ((((tick >> 2) & 1) == 0) ? 0xFFF070 : 0xFF4C22) : RARITY_COLORS[visRar];
        g.setColor(cardBorder);
        g.drawRect(149, 41, 165, 177);
        if (visRar >= 3) {
            g.drawRect(150, 42, 163, 175);
        }

        // Hào quang bệ đứng cho Tướng Huyền thoại / Thần thoại ★VIP!
        if (visRar >= 3) {
            g.setColor(visRar >= 4 ? ((((tick >> 2) & 1) == 0) ? 0xFF5420 : 0xFFD838) : 0xC8941C);
            g.drawArc(152, 68, 46, 16, 0, 360);
        }
        if (DataStore.imgUiSkin != null) {
            g.drawRegion(DataStore.imgUiSkin, 128, 0, 56, 24, Sprite.TRANS_NONE, 148, 64, Graphics.TOP | Graphics.LEFT);
        }
        Image sh = DataStore.getHeroSheet(h);
        if (sh != null) {
            int af = (tick >> 4) & 1;
            g.drawRegion(sh, af * 40, 0, 40, 40, Sprite.TRANS_NONE, 155, 42, Graphics.TOP | Graphics.LEFT);
        }

        int hHp = DataStore.getHeroMaxHp(h);
        int hAtk = DataStore.getHeroAtk(h);
        int hCr = DataStore.getHeroCrit(h);
        int rKey = (h << 20) ^ (lv << 12) ^ (hHp & 0xFFF) ^ (hAtk << 4) ^ (hCr << 1);
        if (rKey != cacheRostKey) {
            cacheRostKey = rKey;
            strRostTitle = (visRar >= 4 ? "★ " : "") + DataStore.heroName[h];
            strRostRarLv = RARITY_NAMES[visRar] + (lv <= 0 ? " • Khóa" : (" • Lv." + lv + (lv > 70 ? " ★" : "")));
            strRostGrp = "Hệ " + GROUP_NAMES[DataStore.heroGroup[h]] + (lv > 70 ? " [VIP]" : "");
            strRostHp = PixFont.fmtNum(hHp);
            strRostAtk = PixFont.fmtNum(hAtk);
            strRostCrit = hCr + "% CM";
            strRostSk2 = (DataStore.heroSk2Passive[h] != 0 ? "Nội: " : "2: ") + DataStore.heroSkill2Name[h];
            boolean hasFxDesc = (DataStore.heroFxDesc != null && DataStore.heroFxDesc[h].length() > 0);
            strRostFx = (lv >= 10 && hasFxDesc) ? ("Hiệu ứng: " + DataStore.heroFxDesc[h]) : getHeroNextUnlockShort(h, lv);
            cacheRostResKey = -1;
        }
        PixFont.drawClipped(g, strRostTitle, 196, 42, 117, PixFont.vipPulseColor(visRar, tick));
        PixFont.drawClipped(g, strRostRarLv, 196, 55, 117, PixFont.vipPulseColor(visRar, tick));
        PixFont.drawClipped(g, strRostGrp, 196, 68, 117, lv > 70 ? PixFont.COL_GOLD : PixFont.COL_WHITE);

        drawHudIcon(g, 9, 152, 85);
        PixFont.drawClipped(g, strRostHp, 168, 85, 50, PixFont.COL_WHITE);
        drawHudIcon(g, 8, 219, 85);
        PixFont.drawClipped(g, strRostAtk, 235, 85, 44, PixFont.COL_WHITE);
        PixFont.drawRight(g, strRostCrit, 312, 85, PixFont.COL_GREEN);

        // Hộp KỸ NĂNG 1 + KỸ NĂNG 2 THẬT 100% từ HeroConfig gốc!
        drawWoodSlot(g, 151, 100, 162, 58, false);
        drawSkillIcon(g, DataStore.heroSk1Icon[h] & 63, 154, 103);
        PixFont.drawClipped(g, DataStore.heroSkill1Name[h], 173, 103, 136, PixFont.COL_GOLD);

        boolean sk2Unl = (lv >= 10);
        boolean sk2Pas = (DataStore.heroSk2Passive[h] != 0);
        PixFont.drawClipped(g, strRostSk2, 154, 121, 157, sk2Unl ? (sk2Pas ? PixFont.COL_GREEN : PixFont.COL_PURPLE) : PixFont.COL_WHITE);
        PixFont.drawClipped(g, strRostFx, 154, 138, 157, sk2Unl ? PixFont.COL_GOLD : PixFont.COL_BLUE);

        int rrKey = (DataStore.heroShards[h] << 18) ^ (DataStore.meat << 6) ^ DataStore.awakenStones ^ (lv << 10);
        if (lv <= 0) {
            boolean canUnl = (DataStore.heroShards[h] >= 5);
            if (rrKey != cacheRostResKey) { cacheRostResKey = rrKey; strRostC1 = DataStore.heroShards[h] + " / 5"; }
            drawHudIcon(g, 6, 184, 161);
            PixFont.draw(g, strRostC1, 201, 161, canUnl ? PixFont.COL_GREEN : PixFont.COL_RED);
            drawBevelButton(g, 188, 178, 88, "Mở khóa", canUnl ? 1 : 3);
        } else if (lv < 70) {
            int reqF = DataStore.upgFragCost[lv + 1] & 0xFFFF;
            int reqM = DataStore.upgMeatCost[lv + 1] & 0xFFFF;
            boolean afford = (DataStore.heroShards[h] >= reqF && DataStore.meat >= reqM);
            if (rrKey != cacheRostResKey) {
                cacheRostResKey = rrKey;
                strRostC1 = DataStore.heroShards[h] + "/" + reqF;
                strRostC2 = PixFont.fmtNum(DataStore.meat) + "/" + reqM;
            }
            drawHudIcon(g, 6, 152, 161);
            PixFont.drawClipped(g, strRostC1, 168, 161, 60, DataStore.heroShards[h] >= reqF ? PixFont.COL_GREEN : PixFont.COL_RED);
            drawHudIcon(g, 2, 229, 161);
            PixFont.drawClipped(g, strRostC2, 245, 161, 66, DataStore.meat >= reqM ? PixFont.COL_GREEN : PixFont.COL_RED);
            drawBevelButton(g, 188, 178, 88, "Nâng cấp", afford ? 1 : 3);
        } else if (lv < 80) {
            int reqG = DataStore.upgGoldCost[lv + 1] & 0xFFFF;
            int reqA = DataStore.upgAwakenCost[lv + 1] & 0xFFFF;
            boolean afford = (DataStore.gold >= reqG && DataStore.awakenStones >= reqA);
            if (rrKey != cacheRostResKey) {
                cacheRostResKey = rrKey;
                strRostC1 = PixFont.fmtNum(reqG);
                strRostC2 = DataStore.awakenStones + "/" + reqA;
            }
            drawHudIcon(g, 0, 152, 161);
            PixFont.drawClipped(g, strRostC1, 168, 161, 60, DataStore.gold >= reqG ? PixFont.COL_GOLD : PixFont.COL_RED);
            drawHudIcon(g, 11, 229, 161);
            PixFont.drawClipped(g, strRostC2, 245, 161, 66, DataStore.awakenStones >= reqA ? PixFont.COL_GREEN : PixFont.COL_RED);
            drawBevelButton(g, 188, 178, 88, "Thức tỉnh", afford ? 0 : 3);
        } else {
            PixFont.drawCenter(g, "★ THẦN THOẠI MAX ★", 232, 178, PixFont.vipPulseColor(4, tick));
        }
        PixFont.drawCenterClipped(g, "1: Nhanh • 3: Đội mạnh", 232, 202, 158, PixFont.COL_GOLD);
        drawSoftBar(g, DataStore.isInSquad(h) ? "Rút đội" : "Xuất trận", "Nâng cấp", "Trở về");
    }

    private static String getHeroNextUnlockShort(int h, int lv) {
        String grp = GROUP_NAMES[DataStore.heroGroup[h]];
        if (lv < 5)  return "Lv.5: +5% Máu " + grp;
        if (lv < 10) return "Lv.10: Mở Chiêu 2";
        if (lv < 15) return "Lv.15: +5% Công " + grp;
        if (lv < 20) return "Lv.20: +40% Uy lực chiêu";
        if (lv < 25) return "Lv.25: +5% Máu " + grp;
        if (lv < 35) return "Lv.35: +5% Công " + grp;
        if (lv < 45) return "Lv.45: +5% Máu " + grp;
        if (lv < 60) return "Lv.60: +10% Máu đội";
        if (lv <= 70) return "Lv.71: Thức tỉnh ★VIP";
        if (lv < 80) return "Lv.80: Đỉnh cao ★VIP";
        return "Đã mở toàn bộ mốc";
    }

    // -------------------------------------------------------------------------
    // 2. CỔNG KHẢI HUYỀN 60 FPS (CỘT SÁNG + NỔ PHA LÊ + PHÁO HOA + AUTO ROLL!)
    // -------------------------------------------------------------------------
    public static void closeReveal(Random rng) {
        gachaBurstTicks = 0;
        gachaBurstCard = gachaHighlight = -1;
        if (getGachaClaimedCount() == 3) rollGachaCards(rng);
    }

    private static void drawGachaReveal(Graphics g, int tick) {
        int h = gachaCards[gachaBurstCard], rarity = DataStore.heroRarity[h];
        int age = gachaBurstLength - gachaBurstTicks;
        int col = RARITY_COLORS[rarity];
        int spark = rarity == 3 ? 0xFFF1A0 : rarity == 2 ? 0xF8ACFF : 0xACEDFF;
        int bg = rarity == 3 ? 0x422510 : rarity == 2 ? 0x32194A : 0x102342;
        int mask = age < 8 ? 8-age : 0;
        int x = 160 + (gachaBurstCard - 1)*mask*12;
        int y = 108 - (age < 9 ? age : age < 18 ? 18-age : 0);
        g.setClip(6,49,308,128);
        g.setColor(0x100E21);
        g.fillRect(6,49,308,128);
        g.setColor(bg);
        g.fillArc(34,36,252,145,0,360);
        g.setColor(col);
        g.drawRect(7,50,305,125);
        g.drawRect(10,53,299,119);
        for (int i=0;i<12;i++) {
            int k = (i + (age>>2))%12;
            int len = 35 + (i*17+age*3)%57;
            int px = x + RAY_X[k]*len/100, py = y + RAY_Y[k]*len/200;
            g.setColor((i&1)==0 ? col : spark);
            g.drawLine(x+RAY_X[k]*24/100,y+RAY_Y[k]*12/100,px,py);
            g.setColor(spark);
            g.fillRect(px-2,py,5,1);
            g.fillRect(px,py-2,1,5);
        }
        // Hai nhóm hạt lấp lánh đi lên, luôn nằm ngoài khung chữ.
        for (int i=0;i<24;i++) {
            int px = 17 + ((i*79 + h*17) % 283);
            int py = 164 - (age*(1+(i&1))+i*23)%102;
            if (px > 64 && px < 255 && (py < 76 || py > 130)) continue;
            g.setColor((i&1)==0 ? col : spark);
            int side = (i+age/4)%5==0 ? 2 : 0;
            g.drawLine(px-side,py,px+side,py);
            g.drawLine(px,py-side,px,py+side);
        }
        g.setColor(0x140E23);
        g.fillArc(x-39,y+8,78,16,0,360);
        for (int i=0;i<3;i++) {
            int r = 21+(age*2+i*9)%24;
            g.setColor(i == 0 ? 0xFFFFFF : i == 1 ? col : spark);
            g.drawArc(x-r,y+15-r/5,2*r,r*2/5,0,360);
        }
        if (rarity >= 2) {
            for (int dir=-1;dir<=1;dir+=2) {
                for (int k=0;k<5;k++) {
                    int a = x + dir*(19+k*5), b = y+7-k*4;
                    int c = x + dir*(47+k*6), f = y-3-k*5;
                    g.setColor(col);
                    g.drawLine(a+dir*4,b+3,c,f);
                    g.setColor(spark);
                    g.drawLine(a,b,c,f);
                }
            }
        }
        Image hero = DataStore.getHeroSheet(h);
        if (hero != null) {
            int af = age < 8 ? 2+(age/3)%3 : age < 24 ? 5+((age-8)/5)%3 : (tick>>4)&1;
            g.drawRegion(hero,40*af,0,40,40,Sprite.TRANS_NONE,x-20,y-24,Graphics.TOP|Graphics.LEFT);
        }
        g.setColor(0x120F1D);
        g.fillRect(68,55,184,17);
        g.fillRect(38,133,244,36);
        PixFont.drawCenter(g,RARITY_NAMES[rarity],160,56,PixFont.rarityColor(rarity));
        PixFont.drawCenterClipped(g,winName,160,134,234,PixFont.COL_WHITE);
        PixFont.drawCenterClipped(g,winReward,160,151,234,PixFont.COL_GOLD);
        g.setClip(0,0,320,240);
    }



    private static void drawGachaMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_GACHA);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x161224); g.fillRect(0, 18, 320, 206); }

        int glv = DataStore.getGachaLevel();
        int glvIdx = glv - 1;
        drawWoodWindow(g, 5, 19, 310, 29);
        int gKey = (glv << 20) | (DataStore.totalGachaSpins & 0xFFFFF);
        if (gKey != cacheGachaKey) {
            cacheGachaKey = gKey;
            strGachaLv = "Cổng Cấp " + glv + (glv < 6 ? (" (" + DataStore.totalGachaSpins + "/" + DataStore.gachaLvReq[glvIdx] + ")") : " (MAX)");
            strGachaRate = "Tỉ lệ: " + DataStore.gachaRates[glvIdx][0] + "%/" + DataStore.gachaRates[glvIdx][1]
                + "%/" + DataStore.gachaRates[glvIdx][2] + "%/" + DataStore.gachaRates[glvIdx][3] + "%";
        }
        PixFont.drawClipped(g, strGachaLv, 10, 21, 165, PixFont.COL_GOLD);

        // Huy hiệu x1/x2/x3 (Phím 1) & AUTO ROLL (Phím 2)
        drawBevelButton(g, 178, 23, 38, GACHA_MULT_LBL[gachaMult & 3], gachaMult == 3 ? 3 : (gachaMult == 2 ? 2 : 0));
        drawBevelButton(g, 219, 23, 91, AUTO_ROLL_MODES[gachaAutoMode], gachaAutoMode == 3 ? 0 : (gachaAutoMode > 0 ? 1 : 2));
        PixFont.draw(g, strGachaRate, 10, 33, PixFont.COL_GREEN);

        if (gachaBurstTicks > 0) drawGachaReveal(g, tick);
        else for (int c = 0; c < 3; c++) {
            int cx = 8 + c * 103;
            int cy = 50;
            int hIdx = gachaCards[c];
            int rar = DataStore.heroRarity[hIdx];
            boolean claimed = gachaClaimed[c];
            boolean hi = (gachaHighlight == c);
            int border = hi ? (((tick >> 1) & 1) == 0 ? 0xFFFFFF : 0xFFE458) : (claimed ? 0x4A3A2C : RARITY_COLORS[rar]);

            // Nền thẻ gỗ-đá cổ ngữ + khung phẩm chất đôi cho Tím/Vàng
            g.setColor(hi ? 0x3E2E54 : 0x1A1624);
            g.fillRect(cx + 1, cy + 1, 96, 124);
            g.setColor(border);
            g.drawRect(cx, cy, 97, 125);
            if (rar >= 2 || hi) {
                g.drawRect(cx + 1, cy + 1, 95, 123);
            }

            // Thanh tiêu đề Phẩm chất trên đỉnh thẻ
            g.setColor((claimed) ? 0x3A322E : RARITY_COLORS[rar]);
            g.fillRect(cx + 2, cy + 2, 94, 15);
            PixFont.drawCenter(g, (claimed) ? "Đã chiêu mộ" : RARITY_NAMES[rar], cx + 49, cy + 2, PixFont.COL_WHITE);

            if (DataStore.imgUiSkin != null) {
                int bob = ((tick + c * 7) >> 3) & 1;
                if (!claimed) {
                    g.drawRegion(DataStore.imgUiSkin, (rar & 3) * 32, 0, 32, 48, Sprite.TRANS_NONE, cx + 33, cy + 18 + bob, Graphics.TOP | Graphics.LEFT);
                }
                g.drawRegion(DataStore.imgUiSkin, 128, 0, 56, 24, Sprite.TRANS_NONE, cx + 21, cy + 58, Graphics.TOP | Graphics.LEFT);
            }

            Image sh = DataStore.getHeroSheet(hIdx);
            if (sh != null) {
                int af = claimed ? 0 : ((tick >> 4) & 1);
                g.drawRegion(sh, af * 40, 0, 40, 40, Sprite.TRANS_NONE, cx + 29, cy + 34, Graphics.TOP | Graphics.LEFT);
            }

            drawWoodSlot(g, cx + 3, cy + 80, 92, 43, hi);
            PixFont.drawCenterClipped(g, DataStore.heroName[hIdx], cx + 49, cy + 82, 86, PixFont.rarityColor(rar));
            PixFont.drawCenterClipped(g, GROUP_NAMES[DataStore.heroGroup[hIdx]], cx + 49, cy + 95, 86, PixFont.COL_WHITE);
            boolean isNew = (DataStore.heroLv[hIdx] == 0);
            int qty = getCardScaledFrags(c);
            int key = qty*4 + (isNew ? 1 : 0) + (claimed ? 2 : 0);
            if (cardKey[c] != key) {
                cardKey[c] = key;
                cardLabel[c] = claimed ? "★ ĐÃ NHẬN" : (isNew ? "MỚI +" : "+") + qty;
            }
            String fTxt = cardLabel[c];
            PixFont.drawCenterClipped(g, fTxt, cx + 49, cy + 108, 86, isNew ? PixFont.COL_GOLD : PixFont.COL_GREEN);
        }

        // 2 Nút chuẩn gốc dưới chân: Đổi anh hùng & Chiêu mộ / TIẾP TỤC
        if (gachaBurstTicks > 0) {
            drawWoodWindow(g,8,178,304,43);
            PixFont.drawCenter(g,GROUP_NAMES[DataStore.heroGroup[gachaCards[gachaBurstCard]]],160,182,PixFont.COL_GREEN);
            PixFont.drawCenter(g,gachaAutoMode > 0 ? "Tự quay tiếp" : "OK để tiếp tục",160,199,PixFont.COL_WHITE);
            drawSoftBar(g,null,AUTO_ROLL_MODES[gachaAutoMode],"Trở về");
            return;
        }
        drawWoodWindow(g, 8, 178, 146, 43);
        PixFont.drawCenter(g, "Đổi anh hùng", 81, 182, PixFont.COL_WHITE);
        if (DataStore.vipSkipAds != 0) {
            PixFont.drawCenter(g, "Miễn phí (VIP)", 81, 199, PixFont.COL_GREEN);
        } else if (DataStore.refreshTickets > 0) {
            drawHudIcon(g, 10, 44, 200);
            PixFont.draw(g, "1 (" + DataStore.refreshTickets + ")", 61, 200, PixFont.COL_GOLD);
        } else {
            drawHudIcon(g, 1, 56, 200);
            PixFont.draw(g, "20", 73, 200, DataStore.gems >= 20 ? PixFont.COL_BLUE : PixFont.COL_RED);
        }

        int cost = getNextGachaCostAmount();
        boolean useGold = isNextGachaCostGold();
        drawWoodWindow(g, 160, 178, 152, 43);
        g.setColor(0xFFE048);
        g.drawRect(161, 179, 149, 40);
        PixFont.drawCenter(g, useGold ? "Chiêu mộ" : "TIẾP TỤC", 236, 182, PixFont.COL_GOLD);
        drawHudIcon(g, useGold ? 0 : 1, 206, 200);
        boolean canPay = useGold ? (DataStore.gold >= cost) : (DataStore.gems >= cost);
        PixFont.draw(g, PixFont.intStr(cost), 223, 200, canPay ? PixFont.COL_GREEN : PixFont.COL_RED);

        int gsKey = (gachaMult << 4) | gachaAutoMode;
        if (gsKey != cacheGachaSoftKey) {
            cacheGachaSoftKey = gsKey;
            strGachaSoftMid = "1: x" + gachaMult + " • 2: " + AUTO_ROLL_MODES[gachaAutoMode];
        }
        drawSoftBar(g, "Đổi tướng", strGachaSoftMid, "Trở về");
    }

    // -------------------------------------------------------------------------
    // 3. TÚI ĐỒ V3.0 (HÀNH TRANG RƠI ĐỒ 24 Ô + CƯỜNG HÓA +20 + 6 BỘ CỔ VẬT + KHO 13 VẬT PHẨM!)
    // -------------------------------------------------------------------------
    private static void drawBagMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_FORGE);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x28180E); g.fillRect(0, 18, 320, 206); }

        int bCnt = DataStore.countBagItems();
        if (bCnt != cacheBagCnt) {
            cacheBagCnt = bCnt;
            TAB_BAG[0] = "Trang bị (" + bCnt + ")";
        }
        drawTabBar(g, TAB_BAG, bagTab);

        if (bagTab == 0) {
            // Hàng trên: 7 Ô Trang bị đang mặc (0..5 + 6=Nhẫn) với khung 5 Phẩm chất + cấp +0..+20!
            drawWoodWindow(g, 4, 39, 312, 46);
            for (int s = 0; s < 7; s++) {
                int sx = 9 + s * 43;
                int eid = (s == 6) ? DataStore.equippedRing : DataStore.equipped[s];
                boolean selEq = (bagCursor == s);
                if (selEq) {
                    g.setColor(0xFFE458);
                    g.drawRect(sx - 2, 40, 33, 33);
                }
                drawEqIconInRarity30(g, eid, DataStore.eqSlotRarity[s], DataStore.eqSlotEnhLv[s], sx, 42, tick);
                PixFont.drawCenterClipped(g, SLOT_NAMES[s], sx + 15, 73, 41, selEq ? PixFont.COL_GOLD : PixFont.COL_WHITE);
            }

            // Hàng giữa: Lưới 24 Ô Hành trang rơi từ Quái/Boss (hiển thị trang 8x2 = 16 ô hoặc trượt mượt)
            drawWoodWindow(g, 4, 87, 312, 74);
            int bagIdxSel = bagCursor - 7;
            int pageBase = (bagIdxSel >= 16) ? 8 : 0;
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 8; c++) {
                    int bi = pageBase + r * 8 + c;
                    int bx = 10 + c * 37;
                    int by = 92 + r * 33;
                    boolean selB = (bagCursor == 7 + bi);
                    drawEqIconInRarity30(g, DataStore.bagEqId[bi], DataStore.bagRarity[bi], DataStore.bagEnhLv[bi], bx, by, tick);
                    if (selB) {
                        g.setColor(0xFFFFFF);
                        g.drawRect(bx - 1, by - 1, 31, 31);
                    }
                }
            }

            // Hàng dưới: Chi tiết món đang trỏ + Cường hóa +0..+20 + Dòng phụ!
            drawWoodWindow(g, 4, 163, 312, 59);
            int inspectEq = -1, rar = 0, enh = 0, subT = 0, subV = 0;
            boolean isEquippedSlot = (bagCursor < 7);
            if (isEquippedSlot) {
                int s = bagCursor;
                inspectEq = (s == 6) ? DataStore.equippedRing : DataStore.equipped[s];
                rar = DataStore.eqSlotRarity[s];
                enh = DataStore.eqSlotEnhLv[s];
                subT = DataStore.eqSlotSubType[s];
                subV = DataStore.eqSlotSubVal[s];
            } else {
                int bi = bagCursor - 7;
                if (bi >= 0 && bi < DataStore.BAG_SIZE) {
                    inspectEq = DataStore.bagEqId[bi];
                    rar = DataStore.bagRarity[bi];
                    enh = DataStore.bagEnhLv[bi];
                    subT = DataStore.bagSubType[bi];
                    subV = DataStore.bagSubVal[bi];
                }
            }

            if (inspectEq >= 0) {
                int stoneCost = 2 + enh * 2;
                int goldCost = 150 + enh * 120;
                int bdKey = (inspectEq << 20) ^ (rar << 16) ^ (enh << 10) ^ (subT << 6) ^ subV;
                if (bdKey != cacheBagDetKey) {
                    cacheBagDetKey = bdKey;
                    strBagNm = DataStore.eqName[inspectEq] + (enh > 0 ? (" +" + enh) : "") + " [" + RARITY_NAMES[rar] + "]";
                    int multPct = 100 + enh * 12 + rar * 15;
                    int aVal = (DataStore.eqAtk[inspectEq] * multPct) / 100 + (DataStore.eqAtk[inspectEq] > 0 ? enh * 4 : 0);
                    int hVal = (DataStore.eqHp[inspectEq] * multPct) / 100 + (DataStore.eqHp[inspectEq] > 0 ? enh * 18 : 0);
                    strBagSt = "+" + aVal + " Công   +" + hVal + " Máu"
                        + (subV > 0 ? ("   +" + subV + "% " + SUBSTAT_NAMES[subT % 5]) : "");
                    cacheBagResKey = -1;
                }
                int brKey = (DataStore.enhStones << 10) ^ stoneCost ^ goldCost;
                if (brKey != cacheBagResKey) {
                    cacheBagResKey = brKey;
                    strBagEnh = "1: CH " + DataStore.enhStones + "/" + stoneCost + " • " + PixFont.fmtNum(goldCost) + "V";
                }
                PixFont.drawClipped(g, strBagNm, 10, 166, 298, PixFont.vipPulseColor(rar, tick));
                PixFont.drawClipped(g, strBagSt, 10, 181, 298, PixFont.COL_GREEN);
                boolean canEnh = (DataStore.enhStones >= stoneCost && DataStore.gold >= goldCost);
                drawHudIcon(g, 12, 10, 198);
                PixFont.drawClipped(g, strBagEnh, 26, 198, 210, canEnh ? PixFont.COL_GOLD : PixFont.COL_RED);
                if (!isEquippedSlot) {
                    PixFont.drawRight(g, "3: Tách", 308, 198, PixFont.COL_WHITE);
                } else {
                    PixFont.drawRight(g, "7: Tối ưu", 308, 198, PixFont.COL_GOLD);
                }
            } else {
                PixFont.drawCenter(g, "Ô trống • Phím 7: Mặc tối ưu", 160, 184, PixFont.COL_WHITE);
            }
            drawSoftBar(g, isEquippedSlot ? "Cường hóa" : "Mặc đồ", "1:CH • 7:Tối ưu • 3:Tách", "Trở về");

        } else if (bagTab == 1) {
            // 24 Cổ vật chia làm 6 Bộ Set (CollectibleSetConfig: 3/6/10 sao kích hoạt Set Bonus!)
            Image colImg = DataStore.getColIconsSheet();
            int curSet = bagCursor / 4;
            int setStars = DataStore.getSetTotalStars(curSet);
            drawWoodWindow(g, 4, 39, 312, 24);
            String setBuff = ((curSet & 1) == 0 ? "Công" : "Máu") + (setStars >= 10 ? " +25%" : (setStars >= 6 ? " +13%" : (setStars >= 3 ? " +5%" : " (3★: +5%)")));
            PixFont.drawClipped(g, SET_NAMES[curSet % 6] + " (" + setStars + "★): " + setBuff, 10, 44, 298, setStars >= 3 ? PixFont.COL_GOLD : PixFont.COL_GREEN);

            int start = bagCursor - 2;
            if (start < 0) start = 0;
            if (start > DataStore.colCount - 5) start = DataStore.colCount - 5;
            for (int r = 0; r < 5; r++) {
                int ci = start + r;
                if (ci >= DataStore.colCount) break;
                int ry = 65 + r * 31;
                boolean sel = (ci == bagCursor);
                int clv = DataStore.colLv[ci] & 0xFF;
                drawWoodSlot(g, 4, ry, 312, 30, sel);
                drawRarityFrame30(g, clv >= 5 ? 4 : (clv >= 3 ? 3 : (clv >= 1 ? 2 : 0)), 6, ry, tick);
                if (colImg != null) {
                    g.drawRegion(colImg, (ci % 6) * 20, (ci / 6) * 20, 20, 20, Sprite.TRANS_NONE, 11, ry + 5, Graphics.TOP | Graphics.LEFT);
                }
                PixFont.drawClipped(g, DataStore.colName[ci] + " (" + clv + "★/5★)", 40, ry + 1, 268, clv > 0 ? PixFont.COL_GOLD : PixFont.COL_WHITE);
                int bonus = DataStore.colBonusPct[ci] * (clv > 0 ? clv : 1);
                PixFont.drawClipped(g, "+" + bonus + "% " + COL_STAT_NAMES[DataStore.colStatType[ci] & 3], 40, ry + 15, 175, PixFont.COL_GREEN);
                if (clv < 5) {
                    PixFont.drawRight(g, "20 Đá", 308, ry + 15, DataStore.crystal >= 20 ? PixFont.COL_GOLD : PixFont.COL_RED);
                } else {
                    PixFont.drawRight(g, "Tối đa", 308, ry + 15, PixFont.COL_GOLD);
                }
            }
            drawSoftBar(g, "Nâng sao", null, "Trở về");

        } else {
            // Tab 2: Kho 13 Vật phẩm & Tài nguyên trực quan (4x4 ô — vật phẩm = 0 tô Đỏ báo thiếu rõ ràng, Zero-GC!)
            MAT_VALS_BUF[0] = DataStore.gold;
            MAT_VALS_BUF[1] = DataStore.gems;
            MAT_VALS_BUF[2] = DataStore.meat;
            MAT_VALS_BUF[3] = DataStore.wood;
            MAT_VALS_BUF[4] = DataStore.crystal;
            MAT_VALS_BUF[5] = DataStore.scrolls;
            MAT_VALS_BUF[6] = DataStore.petEggs;
            MAT_VALS_BUF[7] = DataStore.refreshTickets;
            MAT_VALS_BUF[8] = DataStore.awakenStones;
            MAT_VALS_BUF[9] = DataStore.enhStones;
            MAT_VALS_BUF[10] = DataStore.pvpMedals;
            MAT_VALS_BUF[11] = DataStore.bossBadges;
            MAT_VALS_BUF[12] = DataStore.luckyTokens;
            if (bagCursor >= 13) bagCursor = 0;
            drawWoodWindow(g, 4, 39, 312, 146);
            for (int i = 0; i < 13; i++) {
                int col = i % 4;
                int row = i / 4;
                int ix = 10 + col * 76;
                int iy = 44 + row * 34;
                boolean sel = (bagCursor == i);
                drawWoodSlot(g, ix, iy, 73, 32, sel);
                drawHudIcon(g, MAT_ICONS[i], ix + 5, iy + 9);
                int valCol = (MAT_VALS_BUF[i] <= 0) ? PixFont.COL_RED : (sel ? PixFont.COL_GOLD : PixFont.COL_WHITE);
                if (MAT_VALS_BUF[i] != cacheMatVal[i] || strMatVal[i] == null) {
                    cacheMatVal[i] = MAT_VALS_BUF[i];
                    strMatVal[i] = PixFont.fmtNum(MAT_VALS_BUF[i]);
                }
                PixFont.drawClipped(g, strMatVal[i], ix + 22, iy + 9, 48, valCol);
            }
            drawWoodWindow(g, 4, 187, 312, 34);
            int curVal = MAT_VALS_BUF[bagCursor];
            int mk = (bagCursor << 24) ^ curVal;
            if (mk != cacheMatCurKey) {
                cacheMatCurKey = mk;
                strMatCur = MAT_NAMES[bagCursor] + ": " + curVal + (curVal <= 0 ? " (Thiếu)" : "");
            }
            PixFont.drawCenter(g, strMatCur, 160, 195, curVal <= 0 ? PixFont.COL_RED : PixFont.COL_GOLD);
            drawSoftBar(g, "Dùng nhanh", null, "Trở về");
        }
    }

    // -------------------------------------------------------------------------
    // 4. LÒ RÈN CHUYÊN BIỆT (THỢ RÈN ĐỘNG ĐẬP ĐE 60 FPS + RÈN 6 Ô + CHẾ 4 NHẪN!)
    // -------------------------------------------------------------------------
    private static void drawForgeMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_FORGE);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x28160C); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_FORGE, forgeTab);

        if (forgeTab == 0) {
            for (int s = 0; s < 6; s++) {
                int ry = 40 + s * 30;
                boolean sel = (forgeCursor == s);
                drawWoodSlot(g, 4, ry, 250, 29, sel);
                int eqId = DataStore.equipped[s];
                int tier = (eqId >= 0) ? DataStore.eqTier[eqId] : -1;
                int rar = (tier >= 5) ? 4 : (tier >= 4 ? 3 : (tier >= 2 ? 2 : (tier >= 1 ? 1 : 0)));
                if (eqId >= 0 && (DataStore.eqSlotRarity[s] & 0xFF) > rar) rar = DataStore.eqSlotRarity[s] & 0xFF;
                drawEqIconInRarity30(g, eqId, rar, DataStore.eqSlotEnhLv[s], 6, ry, tick);

                int fk = (eqId + 2) | ((tier + 2) << 8);
                if (fk != cacheForgeRowKey[s]) {
                    cacheForgeRowKey[s] = fk;
                    strForgeTitle[s] = SLOT_NAMES[s] + ": " + (eqId >= 0 ? DataStore.eqName[eqId] : "Chưa rèn");
                    if (tier >= 5 && eqId >= 0) {
                        strForgeSub[s] = "Bậc Tối Đa • +" + DataStore.eqAtk[eqId] + " Công  +" + DataStore.eqHp[eqId] + " Máu";
                        strForgeCost1[s] = "";
                    } else {
                        int gC = 120 * (tier + 2) * (tier + 2);
                        strForgeSub[s] = "";
                        strForgeCost1[s] = PixFont.fmtNum(gC);
                    }
                }
                PixFont.drawClipped(g, strForgeTitle[s], 40, ry + 1, 210, PixFont.vipPulseColor(rar, tick));
                if (tier >= 5) {
                    PixFont.drawClipped(g, strForgeSub[s], 40, ry + 14, 210, PixFont.COL_GOLD);
                } else {
                    int gCost = 120 * (tier + 2) * (tier + 2);
                    int cCost = (tier + 1) * 6;
                    drawHudIcon(g, 0, 40, ry + 14);
                    PixFont.draw(g, strForgeCost1[s], 56, ry + 14, DataStore.gold >= gCost ? PixFont.COL_GOLD : PixFont.COL_RED);
                    drawHudIcon(g, 4, 118, ry + 14);
                    PixFont.draw(g, PixFont.intStr(cCost), 134, ry + 14, DataStore.crystal >= cCost ? PixFont.COL_GREEN : PixFont.COL_RED);
                }
            }
            // Khung phải: NPC Thợ rèn đập búa hoạt ảnh 60 FPS sống động!
            drawWoodWindow(g, 257, 39, 59, 180);
            if (DataStore.imgNpcs != null) {
                int nf = (tick >> 3) & 3;
                g.drawRegion(DataStore.imgNpcs, nf * 36, 0, 36, 36, Sprite.TRANS_NONE, 268, 72, Graphics.TOP | Graphics.LEFT);
            }
            PixFont.drawCenter(g, "Thợ Rèn", 286, 116, PixFont.COL_GOLD);
            PixFont.drawWrappedCenter(g, "Phím 1 Rèn hết!", 286, 144, 52, 3, PixFont.COL_GREEN);
            drawSoftBar(g, "Rèn đồ", "Phím 1: Rèn nhanh", "Trở về");
        } else {
            for (int r = 0; r < 4; r++) {
                int eqId = 36 + r;
                int ry = 42 + r * 44;
                boolean sel = (forgeCursor == r);
                boolean owned = (DataStore.eqOwned[eqId] != 0);
                boolean eqp = (DataStore.equippedRing == eqId);
                int rRar = eqp && (DataStore.eqSlotRarity[6] & 0xFF) > (r + 1) ? (DataStore.eqSlotRarity[6] & 0xFF) : (r + 1);
                drawWoodSlot(g, 6, ry, 308, 41, sel);
                drawEqIconInRarity30(g, eqId, rRar, eqp ? DataStore.eqSlotEnhLv[6] : 0, 10, ry + 5, tick);
                int rrk = (eqId << 2) | (eqp ? 2 : 0) | (owned ? 1 : 0);
                if (rrk != cacheRingRowKey[r]) {
                    cacheRingRowKey[r] = rrk;
                    strRingTitle[r] = DataStore.eqName[eqId] + (eqp ? " [Đang đeo]" : "");
                    strRingSub[r] = "+" + DataStore.eqAtk[eqId] + " Công  +" + DataStore.eqHp[eqId] + " Máu  +" + DataStore.eqCrit[eqId] + "% CM";
                    strRingCost[r] = ((r + 1) * 40) + " Đá";
                }
                PixFont.drawClipped(g, strRingTitle[r], 45, ry + 4, 262, PixFont.vipPulseColor(rRar, tick));
                PixFont.drawClipped(g, strRingSub[r], 45, ry + 21, 200, PixFont.COL_GREEN);
                if (!owned) {
                    int rCost = (r + 1) * 40;
                    PixFont.drawRight(g, strRingCost[r], 308, ry + 21, DataStore.crystal >= rCost ? PixFont.COL_GOLD : PixFont.COL_RED);
                } else {
                    PixFont.drawRight(g, "Đã chế", 308, ry + 21, PixFont.COL_GOLD);
                }
            }
            drawSoftBar(g, "Chế / Đeo", "Phím 1: Cường hóa Nhẫn", "Trở về");
        }
    }

    // -------------------------------------------------------------------------
    // 5. SÂN HUẤN LUYỆN 2 NHÁNH GỐC
    // -------------------------------------------------------------------------
    private static void drawTrainingTreeMenu(Graphics g) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_PET);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x221A12); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_TRAIN, trainTab);

        if (trainTab == 0) {
            drawWoodWindow(g, 8, 41, 304, 178);
            int lv = DataStore.stBranch1Lv;
            if (lv != cacheTrLv) {
                cacheTrLv = lv;
                strTrLv = "Cấp " + lv + " / 240";
                strTrStat = "+" + DataStore.getBranch1FlatHp() + " Máu   +" + DataStore.getBranch1FlatAtk() + " Tấn công";
                cacheTrCrys = -1;
            }
            drawTitleRibbon(g, 160, 45, strTrLv);
            PixFont.drawCenter(g, strTrStat, 160, 70, PixFont.COL_GREEN);

            int baseNode = (lv > 2) ? (lv - 2) : 0;
            if (baseNode > 235) baseNode = 235;
            g.setColor(0xC89448);
            g.fillRect(34, 108, 252, 3);
            for (int k = 0; k < 5; k++) {
                int nid = baseNode + k;
                int nx = 24 + k * 59;
                boolean unlocked = (nid < lv);
                boolean current = (nid == lv);
                drawWoodSlot(g, nx, 90, 38, 38, current);
                if (unlocked) {
                    g.setColor(0x48E878);
                    g.drawRect(nx + 1, 91, 35, 35);
                }
                boolean isHpNode = ((nid & 1) == 0);
                drawSkillIcon(g, isHpNode ? 56 : 57, nx + 11, 94);
                PixFont.drawCenter(g, isHpNode ? "+12" : "+3", nx + 19, 112, unlocked ? PixFont.COL_GREEN : PixFont.COL_WHITE);
                PixFont.drawCenter(g, PixFont.intStr(nid + 1), nx + 19, 130, current ? PixFont.COL_GOLD : PixFont.COL_WHITE);
            }

            if (lv < 240) {
                int cCost = 1 + (lv / 3);
                boolean afford = (DataStore.crystal >= cCost);
                int trCk = (DataStore.crystal << 8) ^ cCost;
                if (trCk != cacheTrCrys) {
                    cacheTrCrys = trCk;
                    strTrCost = PixFont.fmtNum(DataStore.crystal) + " / " + cCost;
                }
                drawHudIcon(g, 4, 122, 156);
                PixFont.draw(g, strTrCost, 140, 156, afford ? PixFont.COL_GREEN : PixFont.COL_RED);
                drawBevelButton(g, 116, 178, 88, "Nâng cấp", afford ? 1 : 3);
            } else {
                PixFont.drawCenter(g, "ĐÃ ĐẠT TỐI ĐA 240", 160, 178, PixFont.COL_GOLD);
            }
            drawSoftBar(g, "Nâng cấp", "Phím 1: Nâng nhanh x10", "Trở về");
        } else {
            for (int i = 0; i < 6; i++) {
                int ry = 40 + i * 30;
                boolean sel = (trainCursor == i);
                int lv = DataStore.stBranch2Lv[i] & 0xFF;
                int mx = ST_BRANCH2_MAX[i];
                drawWoodSlot(g, 6, ry, 308, 29, sel);
                drawSkillIcon(g, ST_BRANCH2_SKICON[i], 11, ry + 6);
                int tk2 = (lv << 4) | (i == 0 ? DataStore.maxSquadSlots() : 0);
                if (tk2 != cacheTr2Key[i]) {
                    cacheTr2Key[i] = tk2;
                    String valStr = (i == 0) ? (" (" + DataStore.maxSquadSlots() + " người)") : (" Lv." + lv + "/" + mx);
                    strTr2Title[i] = ST_BRANCH2_NAMES[i] + valStr;
                }
                PixFont.drawClipped(g, strTr2Title[i], 33, ry + 1, 274, lv >= mx ? PixFont.COL_GOLD : PixFont.COL_WHITE);
                if (lv >= mx) {
                    PixFont.draw(g, "Đã đạt tối đa", 33, ry + 14, PixFont.COL_GREEN);
                } else {
                    int wCost = (i == 0) ? ((lv + 1) * 35) : ((lv + 1) * 20);
                    int cCost = (i == 0) ? ((lv + 1) * 10) : ((lv + 1) * 6);
                    drawHudIcon(g, 3, 33, ry + 14);
                    PixFont.draw(g, PixFont.intStr(wCost), 49, ry + 14, DataStore.wood >= wCost ? PixFont.COL_GREEN : PixFont.COL_RED);
                    drawHudIcon(g, 4, 102, ry + 14);
                    PixFont.draw(g, PixFont.intStr(cCost), 118, ry + 14, DataStore.crystal >= cCost ? PixFont.COL_GREEN : PixFont.COL_RED);
                }
            }
            drawSoftBar(g, "Nâng cấp", null, "Trở về");
        }
    }

    // -------------------------------------------------------------------------
    // 6. THÚ CƯNG 3 TAB (ẤP TRỨNG GACHA + 15 THÚ CƯNG + ẤN CHÚ ★1..★5)
    // -------------------------------------------------------------------------
    private static void drawPetMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_PET);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x1E2E1E); g.fillRect(0, 18, 320, 206); }

        if (DataStore.petEggs != cachePetEggCnt) {
            cachePetEggCnt = DataStore.petEggs;
            TAB_PET[0] = "Ấp trứng (" + cachePetEggCnt + ")";
        }
        drawTabBar(g, TAB_PET, petTab);

        if (petTab == 0) {
            drawWoodWindow(g, 16, 42, 288, 176);
            drawTitleRibbon(g, 160, 46, "Tổ Ấp Thú Cưng");
            if (DataStore.imgUiSkin != null) {
                g.drawRegion(DataStore.imgUiSkin, 128, 0, 56, 24, Sprite.TRANS_NONE, 132, 118, Graphics.TOP | Graphics.LEFT);
            }
            if (petHatchAnimTicks > 0 && DataStore.imgPetIcons != null) {
                Image fx = DataStore.getVfxStrip(10);
                if (fx != null) {
                    int ff = ((24 - petHatchAnimTicks) >> 2) % 6;
                    g.drawRegion(fx, ff * 52, 0, 52, 52, Sprite.TRANS_NONE, 134, 78, Graphics.TOP | Graphics.LEFT);
                }
                g.drawRegion(DataStore.imgPetIcons, (petLastHatched % 5) * 20, (petLastHatched / 5) * 20, 20, 20, Sprite.TRANS_NONE, 150, 96, Graphics.TOP | Graphics.LEFT);
                PixFont.drawCenter(g, "Nở ra: " + DataStore.petName[petLastHatched] + "!", 160, 144, PixFont.COL_GOLD);
            } else {
                int shake = ((tick >> 3) & 1) * 2;
                drawRarityFrame30(g, 3, 145 + shake, 92, tick);
                drawHudIcon(g, 7, 153 + shake, 100);
                PixFont.drawCenter(g, "Trứng đang có: " + DataStore.petEggs, 160, 144, DataStore.petEggs > 0 ? PixFont.COL_GREEN : PixFont.COL_RED);
            }
            drawBevelButton(g, 62, 176, 88, "Ấp 1 Trứng", DataStore.petEggs >= 1 ? 1 : 3);
            drawBevelButton(g, 170, 176, 88, "1: Ấp x5", DataStore.petEggs >= 5 ? 0 : 3);
            drawSoftBar(g, "Ấp trứng", "Phím 1: Ấp nhanh x5", "Trở về");
            return;
        }

        int start = petCursor - 2;
        if (start < 0) start = 0;
        if (start > DataStore.petCount - 5) start = DataStore.petCount - 5;
        for (int r = 0; r < 5; r++) {
            int pi = start + r;
            if (pi >= DataStore.petCount) break;
            int ry = 40 + r * 36;
            boolean sel = (pi == petCursor);
            int plv = DataStore.petLv[pi] & 0xFF;
            int awk = DataStore.petAwaken[pi] & 0xFF;
            boolean act = (DataStore.activePet == pi);
            int pRar = awk >= 3 ? 4 : (plv >= 5 ? 3 : (plv > 0 ? 2 : 0));
            drawWoodSlot(g, 6, ry, 308, 35, sel);
            drawRarityFrame30(g, pRar, 9, ry + 2, tick);
            if (DataStore.imgPetIcons != null) {
                g.drawRegion(DataStore.imgPetIcons, (pi % 5) * 20, (pi / 5) * 20, 20, 20, Sprite.TRANS_NONE, 14, ry + 7, Graphics.TOP | Graphics.LEFT);
            }
            int pk = (pi << 16) | ((plv & 0x3F) << 8) | ((awk & 7) << 4) | ((petTab & 3) << 1) | (act ? 1 : 0);
            if (pk != cachePetRowKey[r]) {
                cachePetRowKey[r] = pk;
                strPetTitle[r] = DataStore.petName[pi] + (plv > 0 ? (" Lv." + plv + (awk > 0 ? (" ★" + awk) : "")) : " [Chưa có]") + (act ? " [Theo]" : "");
                int aPct = (DataStore.petAtkPct[pi] & 0xFF) + (plv > 0 ? (plv - 1) * 3 : 0) + awk * 6;
                int hPct = (DataStore.petHpPct[pi] & 0xFF) + (plv > 0 ? (plv - 1) * 3 : 0) + awk * 6;
                String pSkill = (pi < DataStore.PET_ACT_NAMES.length)
                    ? (DataStore.PET_ACT_NAMES[pi] + " / " + DataStore.PET_PAS_NAMES[pi])
                    : ("+" + aPct + "%C +" + hPct + "%M");
                strPetSub[r] = "+" + aPct + "%C +" + hPct + "%M • " + pSkill;
                strPetCost[r] = (petTab == 1) ? (plv >= 20 ? "Tối đa" : "2 Trứng") : (awk >= 5 ? "★5 MAX" : (((awk + 1) * 15) + " Đá"));
            }
            PixFont.drawClipped(g, strPetTitle[r], 43, ry + 2, 206, act ? PixFont.COL_GOLD : (plv > 0 ? PixFont.vipPulseColor(pRar, tick) : PixFont.COL_WHITE));
            if (petTab == 1) {
                PixFont.drawRight(g, strPetCost[r], 308, ry + 2, (plv >= 20 || DataStore.petEggs >= 2) ? PixFont.COL_GOLD : PixFont.COL_RED);
            } else {
                int awkCost = (awk + 1) * 15;
                PixFont.drawRight(g, strPetCost[r], 308, ry + 2, (awk >= 5 || (plv > 0 && DataStore.crystal >= awkCost)) ? PixFont.COL_GOLD : PixFont.COL_RED);
            }
            PixFont.drawClipped(g, strPetSub[r], 43, ry + 18, 265, PixFont.COL_GREEN);
        }
        drawSoftBar(g, petTab == 1 ? "Theo / Nâng" : "Khắc Ấn chú", null, "Trở về");
    }

    // -------------------------------------------------------------------------
    // 7. LỘ TRÌNH & BẢN ĐỒ 3 THẾ GIỚI CHÍNH CHỦ (/ui/wmap1..3.png + ĐỘ KHÓ THẾ GIỚI!)
    // -------------------------------------------------------------------------
    private static void drawRoadmapWorldMapMenu(Graphics g, int tick) {
        drawWoodWindow(g, 0, 18, 320, 206);
        drawTabBar(g, TAB_WMAP, teleWorldTab);

        int zBase = getWorldZoneStart(teleWorldTab);
        int zLen = getWorldZoneLen(teleWorldTab);
        if (teleCursor >= zLen) teleCursor = 0;

        // Khung Bản đồ Thế giới thật 304x118 từ worldmap 1 / World2_minimap 1 / w3_minimap 1!
        Image wmImg = DataStore.getMenuBackdrop(DataStore.BG_WMAP1 + teleWorldTab);
        if (wmImg != null) {
            g.drawRegion(wmImg, 0, 0, 304, 118, Sprite.TRANS_NONE, 8, 39, Graphics.TOP | Graphics.LEFT);
        } else {
            g.setColor(0x22382C);
            g.fillRect(8, 39, 304, 118);
        }
        g.setColor(0xD8A254);
        g.drawRect(7, 38, 305, 119);

        // Nối đường Lộ trình giữa các Vùng đất trên World Map
        short[] nxs = WMAP_NODE_X[teleWorldTab];
        short[] nys = WMAP_NODE_Y[teleWorldTab];
        for (int i = 0; i < zLen - 1; i++) {
            int x1 = 8 + nxs[i], y1 = 28 + nys[i];
            int x2 = 8 + nxs[i + 1], y2 = 28 + nys[i + 1];
            boolean unlNext = (DataStore.zoneUnlocked[zBase + i + 1] != 0);
            g.setColor(0x140C06);
            g.drawLine(x1, y1 + 1, x2, y2 + 1);
            g.setColor(unlNext ? 0xFFE268 : 0x7E6858);
            g.drawLine(x1, y1, x2, y2);
        }

        // Vẽ từng Nút Vùng Đất Lộ Trình trên bản đồ
        for (int i = 0; i < zLen; i++) {
            int zi = zBase + i;
            int nx = 8 + nxs[i];
            int ny = 28 + nys[i];
            boolean unl = (DataStore.zoneUnlocked[zi] != 0);
            boolean sel = (i == teleCursor);
            boolean cur = (zi == DataStore.currentZone);

            if (sel) {
                int pulse = ((tick >> 3) & 1) * 2;
                g.setColor(0xFFFF88);
                g.drawArc(nx - 9 - pulse, ny - 9 - pulse, 18 + pulse * 2, 18 + pulse * 2, 0, 360);
            }
            g.setColor(0x120A05);
            g.fillArc(nx - 7, ny - 7, 14, 14, 0, 360);
            g.setColor(cur ? 0x48FF88 : (unl ? (DataStore.zoneBossCleared[zi] != 0 ? 0xFFC828 : 0x38A8FF) : 0x8E3030));
            g.fillArc(nx - 5, ny - 5, 10, 10, 0, 360);

            if (sel) {
                drawQuestArrow(g, 2, nx, ny - 15 - ((tick >> 2) & 3));
            }
        }

        int selZ = zBase + teleCursor;
        boolean selUnl = (DataStore.zoneUnlocked[selZ] != 0);
        int builtCnt = countBuiltTownBuildings();
        int wk = (selZ << 16) | (DataStore.worldDifficultyLv << 10) | (DataStore.currentZone << 5)
            | (selUnl ? 16 : 0) | (DataStore.zoneRescueDone[selZ] != 0 ? 8 : 0)
            | (DataStore.zoneBossCleared[selZ] != 0 ? 4 : 0) ^ (builtCnt << 24);
        if (wk != cacheWmapKey) {
            cacheWmapKey = wk;
            strWmapDiff = "1: Cấp TG " + DataStore.worldDifficultyLv;
            strWmapTitle = (selZ + 1) + ". " + DataStore.zoneName[selZ] + " (Lv." + (DataStore.zoneRecLv[selZ] & 0xFF) + ")";
            strWmapStat = selZ == DataStore.currentZone ? "[Hiện tại]" : (selUnl ? "[Đã mở]" : (DataStore.zoneFogWood[selZ] + " Gỗ"));
            int rescueH = DataStore.zoneRescueHero[selZ];
            strWmapRescue = (rescueH >= 0)
                ? ("Cứu: " + DataStore.heroName[rescueH] + (DataStore.zoneRescueDone[selZ] != 0 ? " (Xong)" : ""))
                : "Khu an toàn & Công trình Làng";
            int bossI = DataStore.zoneBossIdx[selZ];
            strWmapBoss = (bossI >= 0)
                ? ("Trùm: " + DataStore.bossName[bossI] + (DataStore.zoneBossCleared[selZ] != 0 ? " (Đã diệt)" : ""))
                : ("Công trình đã xây: " + builtCnt + "/8");
            strWmapSoft = "1:Độ khó TG (+" + ((DataStore.worldDifficultyLv - 1) * 25) + "% Quà)";
        }

        // Huy hiệu Cấp Độ Thế Giới (WorldLevelInfoConfig Lv.1..10) góc phải trên bản đồ
        drawWoodSlot(g, 214, 41, 95, 16, false);
        PixFont.drawCenter(g, strWmapDiff, 261, 41, PixFont.COL_GOLD);

        // Bảng Thông tin Lộ trình chi tiết của Vùng đang chọn (Cứu tướng nào, Boss nào, Mở sương mù bao nhiêu Gỗ!)
        drawWoodWindow(g, 6, 159, 308, 63);
        PixFont.drawClipped(g, strWmapTitle, 12, 162, 215, selUnl ? PixFont.COL_GOLD : PixFont.COL_RED);
        PixFont.drawRight(g, strWmapStat, 308, 162, selUnl ? PixFont.COL_GREEN : PixFont.COL_RED);
        PixFont.drawClipped(g, strWmapRescue, 12, 179, 294, DataStore.zoneRescueDone[selZ] != 0 ? PixFont.COL_GREEN : PixFont.COL_BLUE);
        PixFont.drawClipped(g, strWmapBoss, 12, 196, 294, DataStore.zoneBossCleared[selZ] != 0 ? PixFont.COL_GOLD : PixFont.COL_RED);
        drawSoftBar(g, "Đi tới", strWmapSoft, "Trở về");
    }

    private static int countBuiltTownBuildings() {
        int c = 0;
        for (int i = 0; i < 8; i++) if (DataStore.townBldgBuilt[i] != 0) c++;
        return c;
    }

    // -------------------------------------------------------------------------
    // 8. THÁCH THỨC 3 TAB + SHOP ĐỔI HUY CHƯƠNG PVP & BOSS THẾ GIỚI!
    // -------------------------------------------------------------------------
    private static void drawChallengeMenu(Graphics g) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_PVP);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x1E1420); g.fillRect(0, 18, 320, 206); }

        if (medalShopOpen) {
            int mk = (DataStore.pvpMedals << 16) ^ DataStore.bossBadges;
            if (mk != cacheMedalKey) {
                cacheMedalKey = mk;
                strMedalPvp = "PvP: " + DataStore.pvpMedals;
                strMedalBoss = "Boss: " + DataStore.bossBadges;
            }
            drawWoodWindow(g, 10, 24, 300, 194);
            drawTitleRibbon(g, 160, 27, "Shop Huy Chương");
            drawHudIcon(g, 13, 24, 50);
            PixFont.draw(g, strMedalPvp, 41, 50, DataStore.pvpMedals > 0 ? PixFont.COL_GOLD : PixFont.COL_RED);
            drawHudIcon(g, 14, 168, 50);
            PixFont.draw(g, strMedalBoss, 185, 50, DataStore.bossBadges > 0 ? PixFont.COL_PURPLE : PixFont.COL_RED);

            for (int i = 0; i < 4; i++) {
                int ry = 70 + i * 33;
                drawWoodSlot(g, 18, ry, 284, 30, medalShopCursor == i);
                boolean ok = (i == 0 && DataStore.pvpMedals >= 20)
                    || (i == 1 && DataStore.bossBadges >= 20)
                    || (i == 2 && DataStore.pvpMedals >= 15)
                    || (i == 3 && DataStore.bossBadges >= 25);
                PixFont.drawClipped(g, MEDAL_ITEMS[i], 26, ry + 7, 268, ok ? PixFont.COL_GOLD : PixFont.COL_RED);
            }
            drawSoftBar(g, "Đổi thưởng", null, "Trở về");
            return;
        }

        drawTabBar(g, TAB_CHAL, chalTab);

        if (chalTab == 0) {
            int ck = (0 << 28) ^ (DataStore.dungeonDiff << 20) ^ DataStore.scrolls;
            if (ck != cacheChalKey) {
                cacheChalKey = ck;
                strChalScrolls = DataStore.scrolls + "/1 Cuộn";
                strChalSoftMid = "Phím 1: " + DIFF_NAMES[DataStore.dungeonDiff];
                for (int i = 0; i < DataStore.dungeonCount && i < 6; i++) {
                    int recLv = (DataStore.dungeonLv[i] & 0xFF) + DataStore.dungeonDiff * 12;
                    strChalTitle[i] = DataStore.dungeonName[i] + " [" + DIFF_NAMES[DataStore.dungeonDiff] + "]";
                    strChalSub[i] = "Lv." + recLv + " • Trùm " + DataStore.bossName[DataStore.dungeonBoss[i] & 0xFF];
                }
            }
            for (int i = 0; i < 6; i++) {
                int ry = 40 + i * 30;
                boolean sel = (chalCursor == i);
                drawWoodSlot(g, 6, ry, 308, 29, sel);
                if (i < DataStore.dungeonCount) {
                    drawHudIcon(g, 5, 11, ry + 7);
                    PixFont.drawClipped(g, strChalTitle[i], 30, ry + 1, 224, PixFont.COL_WHITE);
                    PixFont.drawRight(g, strChalScrolls, 308, ry + 1, DataStore.scrolls > 0 ? PixFont.COL_GOLD : PixFont.COL_RED);
                    PixFont.drawClipped(g, strChalSub[i], 30, ry + 14, 276, PixFont.COL_GREEN);
                } else {
                    drawSkillIcon(g, 0, 10, ry + 6);
                    PixFont.drawClipped(g, "Đột kích hầm ngục (Chọn Thẻ Buff)", 30, ry + 1, 276, PixFont.COL_GOLD);
                    PixFont.drawClipped(g, "Rơi Trang bị Sử thi+ & Đá thức tỉnh", 30, ry + 14, 276, PixFont.COL_GREEN);
                }
            }
            drawSoftBar(g, "Tham gia", strChalSoftMid, "Trở về");
        } else if (chalTab == 1) {
            int tType = DataStore.activeTowerType & 3;
            int tFl = DataStore.getActiveTowerFloor();
            int ck = (1 << 28) ^ (tType << 16) ^ tFl;
            if (ck != cacheChalKey) {
                cacheChalKey = ck;
                strChalTitle[0] = TOWER_NAMES[tType] + " • Tầng " + tFl;
                strChalSub[0] = (tType == 0) ? "Tướng Bóng Đêm • 1: Đổi 4 Tháp" : ("+35% Hệ " + GROUP_NAMES[tType] + " • 1: Đổi Tháp");
            }
            for (int i = 0; i < 5; i++) {
                int ry = 42 + i * 35;
                drawWoodSlot(g, 6, ry, 308, 33, chalCursor == i);
                String mTitle = (i == 0) ? strChalTitle[0]
                    : (i == 1 ? "Kho báu khổng lồ (60 giây)"
                    : (i == 2 ? "Hầm ngục thú cưng"
                    : (i == 3 ? "Kho báu của nữ hoàng" : "Bảo vệ Caerleon (3 đợt)")));
                PixFont.drawClipped(g, mTitle, 14, ry + 2, 292, PixFont.COL_GOLD);
                PixFont.drawClipped(g, i == 0 ? strChalSub[0] : CHAL_TAB1_REWARDS[i], 14, ry + 17, 292, PixFont.COL_GREEN);
            }
            drawSoftBar(g, "Tham gia", "1: Đổi 4 Tháp", "Trở về");
        } else {
            int wb = DataStore.activeWorldBoss & 1;
            int wbRec = (wb == 0) ? DataStore.bestWorldBossDmg : DataStore.bestWorldBoss2Dmg;
            int seas = DataStore.pvpSeason % 6;
            int ck = (2 << 28) ^ (pvpOppSeed * 31) ^ (DataStore.pvpRankPts * 7) ^ (DataStore.pvpStatueLv << 20)
                ^ wbRec ^ (wb << 25) ^ (seas << 17) ^ (DataStore.pvpMedals << 10) ^ DataStore.bossBadges;
            if (ck != cacheChalKey) {
                cacheChalKey = ck;
                strChalTitle[0] = "Đấu trường 6v6 • Đối thủ #" + ((pvpOppSeed % 9) + 1) + " (LC " + PixFont.fmtNum(1200 + DataStore.pvpRankPts * 3) + ")";
                strChalTitle[1] = "Đấu trường 6v6 • Cao thủ #" + (((pvpOppSeed + 3) % 9) + 1) + " (LC " + PixFont.fmtNum(1600 + DataStore.pvpRankPts * 4) + ")";
                strChalTitle[2] = "Đổi mùa Buff (Mùa " + (seas + 1) + "/6) & Làm mới";
                strChalTitle[3] = "Tượng Hộ Vệ Lv." + DataStore.pvpStatueLv + "/5 (+" + (DataStore.pvpStatueLv * 8) + "% Công/Máu PvP)";
                strChalTitle[4] = (wb == 0 ? "Trùm TG 1: Lucifer" : "Trùm TG 2: Bạch tuộc bóng đêm") + " (" + PixFont.fmtNum(wbRec) + ")";
                strPvpSeasonLine = "Mùa " + (seas + 1) + ": " + PVP_BUFF_TAGS[DataStore.getPvpSlotBuff(0)]
                    + " • " + PVP_BUFF_TAGS[DataStore.getPvpSlotBuff(1)] + " • " + PVP_BUFF_TAGS[DataStore.getPvpSlotBuff(2)];
                strChalSoftMid = "1: Shop HC • 3: Đổi Trùm";
            }
            boolean canUpgStatue = (DataStore.pvpStatueLv >= 5) || (DataStore.gold >= 500 && DataStore.wood >= 20);
            for (int i = 0; i < 5; i++) {
                int ry = 42 + i * 35;
                drawWoodSlot(g, 6, ry, 308, 33, chalCursor == i);
                int rCol = (i <= 1) ? PixFont.COL_GOLD : (i == 2 ? PixFont.COL_WHITE : (i == 3 ? (canUpgStatue ? (DataStore.pvpStatueLv >= 5 ? PixFont.COL_GOLD : PixFont.COL_GREEN) : PixFont.COL_RED) : PixFont.COL_VIP));
                if (i <= 1) {
                    PixFont.drawClipped(g, strChalTitle[i], 14, ry + 2, 292, rCol);
                    PixFont.drawClipped(g, strPvpSeasonLine, 14, ry + 17, 292, PixFont.COL_GREEN);
                } else if (i == 4) {
                    PixFont.drawClipped(g, strChalTitle[4], 14, ry + 2, 260, rCol);
                    PixFont.drawClipped(g, wb == 0 ? "Phím 3: Đổi sang Bạch tuộc bóng đêm" : "Triệu hồi xúc tu • +25% HH Boss", 14, ry + 17, 260, PixFont.COL_GREEN);
                    drawBossIcon(g, wb == 0 ? DataStore.LUCIFER : DataStore.DARK_OCTOPUS, 281, ry + 1);
                } else {
                    PixFont.drawClipped(g, strChalTitle[i], 14, ry + 9, 292, rCol);
                }
            }
            drawSoftBar(g, "Chiến", strChalSoftMid, "Trở về");
        }
    }

    public static void preparePvpStatsStrings(GWCanvas cv) {
        strPvpHead = (cv.pvpLastWon ? "THẮNG 6v6" : "THUA 6v6") + " • Mùa " + ((DataStore.pvpSeason % 6) + 1);
        strPvpReward = cv.pvpLastWon
            ? ("+" + cv.pvpLastMedals + " HC PvP • +" + cv.pvpLastPts + " Điểm • +180 KC")
            : ("+" + cv.pvpLastMedals + " HC PvP • Cố lên lần sau!");
        long maxD = 1L, bestScore = -1L;
        pvpMvpSlot = 0;
        for (int i = 0; i < 6; i++) {
            long d = cv.pvpHeroDmg[i], h = cv.pvpHeroHeal[i];
            if (d > maxD) maxD = d;
            if (cv.pvpHeroIdSnap[i] >= 0 && d + h > bestScore) {
                bestScore = d + h;
                pvpMvpSlot = i;
            }
            int dC = d > DataStore.MAX_RESOURCE ? DataStore.MAX_RESOURCE : (int) d;
            int hC = h > DataStore.MAX_RESOURCE ? DataStore.MAX_RESOURCE : (int) h;
            strPvpRowDmg[i] = "ST " + PixFont.fmtNum(dC);
            strPvpRowHeal[i] = hC > 0 ? ("HM " + PixFont.fmtNum(hC)) : "";
        }
        pvpMaxBarDmg = maxD;
    }

    private static void drawPvpStatsModal(Graphics g, GWCanvas cv) {
        g.setColor(0x140D1A);
        g.fillRect(0, 0, 320, 240);
        drawWoodWindow(g, 6, 6, 308, 212);
        drawTitleRibbon(g, 160, 9, strPvpHead);
        PixFont.drawCenterClipped(g, strPvpReward, 160, 34, 294, cv.pvpLastWon ? PixFont.COL_GOLD : PixFont.COL_RED);
        for (int i = 0; i < 6; i++) {
            int ry = 50 + i * 27;
            int hi = cv.pvpHeroIdSnap[i];
            drawWoodSlot(g, 12, ry, 296, 25, i == pvpMvpSlot && hi >= 0);
            if (hi < 0 || hi >= DataStore.heroCount) {
                PixFont.draw(g, "Ô " + (i + 1) + " • Trống", 20, ry + 6, PixFont.COL_WHITE);
                continue;
            }
            if (DataStore.imgHeroIcons != null) {
                g.drawRegion(DataStore.imgHeroIcons, (hi & 7) * 24, (hi >> 3) * 24, 24, 24, Sprite.TRANS_NONE, 14, ry + 1, Graphics.TOP | Graphics.LEFT);
            }
            int bType = DataStore.getPvpSlotBuff(i);
            PixFont.drawClipped(g, DataStore.heroName[hi], 42, ry + 1, 108, i == pvpMvpSlot ? PixFont.COL_GOLD : PixFont.COL_WHITE);
            PixFont.draw(g, PVP_BUFF_TAGS[bType], 42, ry + 13, PVP_BUFF_COLORS[bType]);
            // Thanh sát thương tỉ lệ
            int bw = (int) ((cv.pvpHeroDmg[i] * 84L) / pvpMaxBarDmg);
            if (bw < 2 && cv.pvpHeroDmg[i] > 0) bw = 2;
            if (bw > 84) bw = 84;
            g.setColor(0x1E140E);
            g.fillRect(154, ry + 4, 84, 7);
            g.setColor(i == pvpMvpSlot ? 0xFFD038 : 0xFF8838);
            g.fillRect(154, ry + 4, bw, 7);
            PixFont.drawRight(g, strPvpRowDmg[i], 303, ry + 1, PixFont.COL_GOLD);
            if (strPvpRowHeal[i].length() > 0) {
                PixFont.drawRight(g, strPvpRowHeal[i], 303, ry + 13, PixFont.COL_GREEN);
            } else if (i == pvpMvpSlot) {
                PixFont.drawRight(g, "MVP", 303, ry + 13, PixFont.COL_VIP);
            }
        }
        drawSoftBar(g, "Đóng", "0: Lộ trình", "Trở về");
    }

    private static void drawRaidCardPickOverlay(Graphics g) {
        drawWoodWindow(g, 10, 30, 300, 180);
        drawTitleRibbon(g, 160, 34, "Chọn Một Thẻ!");
        for (int c = 0; c < 3; c++) {
            int bIdx = raidChoices[c] % 6;
            int cx = 18 + c * 96;
            boolean sel = (raidCardCursor == c);
            drawWoodSlot(g, cx, 60, 90, 138, sel);
            if (DataStore.imgUiSkin != null) {
                g.drawRegion(DataStore.imgUiSkin, 48 + bIdx * 24, 118, 24, 24, Sprite.TRANS_NONE, cx + 33, 74, Graphics.TOP | Graphics.LEFT);
            }
            PixFont.drawWrappedCenter(g, RAID_BUFF_NAMES[bIdx], cx + 45, 108, 82, 2, PixFont.COL_GOLD);
            PixFont.drawCenterClipped(g, RAID_BUFF_VALS[bIdx], cx + 45, 152, 82, PixFont.COL_GREEN);
        }
        drawSoftBar(g, "Chọn thẻ", null, null);
    }

    // -------------------------------------------------------------------------
    // 9. NHIỆM VỤ & LỘ TRÌNH CHÍNH TUYẾN + HÀNG NGÀY + BATTLE PASS
    // -------------------------------------------------------------------------
    private static void drawQuestAndPassMenu(Graphics g) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_HERO);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x221810); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_QUEST, questTab);

        if (questTab == 0) {
            int builtCnt = countBuiltTownBuildings();
            int qk = (0 << 28) ^ (DataStore.questIdx << 8) ^ builtCnt;
            if (qk != cacheQuestKey) {
                cacheQuestKey = qk;
                strQTitle = "Đã xong " + DataStore.questIdx + "/126";
                strQGem = DataStore.questIdx >= 126 ? "-" : "+" + (100 + (DataStore.questIdx + 1) * 8);
                strQGold = DataStore.questIdx >= 126 ? "-" : "+" + (450 + (DataStore.questIdx + 1) * 90);
                strQBldg = "Lộ trình Xây dựng Caerleon: " + builtCnt + "/8";
                strQRow[0] = getNextUnbuiltBuildingHint();
            }
            drawWoodWindow(g, 10, 44, 300, 172);
            drawTitleRibbon(g, 160, 48, strQTitle);
            PixFont.drawCenterClipped(g, GWCanvas.lastQuestBannerText, 160, 78, 280, PixFont.COL_WHITE);

            drawHudIcon(g, 1, 96, 104);
            PixFont.draw(g, strQGem, 112, 104, PixFont.COL_BLUE);
            drawHudIcon(g, 0, 172, 104);
            PixFont.draw(g, strQGold, 188, 104, PixFont.COL_GOLD);

            // Tiến độ Lộ trình Xây dựng Công trình Làng Caerleon (WorldBuildingConfig)
            drawWoodSlot(g, 18, 128, 284, 52, false);
            PixFont.drawCenter(g, strQBldg, 160, 133, PixFont.COL_GOLD);
            PixFont.drawCenterClipped(g, strQRow[0], 160, 152, 272, PixFont.COL_GREEN);
            PixFont.drawCenter(g, "Tự động trao thưởng ngay khi hoàn thành", 160, 192, PixFont.COL_WHITE);
            drawSoftBar(g, null, null, "Trở về");
        } else if (questTab == 1) {
            int qk = (1 << 28);
            for (int i = 0; i < 5; i++) qk = qk * 31 + DataStore.dailyProg[i] * 3 + DataStore.dailyClaimed[i];
            if (qk != cacheQuestKey) {
                cacheQuestKey = qk;
                for (int i = 0; i < 5; i++) {
                    int dp = DataStore.dailyProg[i] > DAILY_REQS[i] ? DAILY_REQS[i] : DataStore.dailyProg[i];
                    strQRow[i] = DAILY_NAMES[i] + " (" + dp + "/" + DAILY_REQS[i] + ")";
                    strQSub[i] = "+" + DAILY_GEMS[i];
                }
            }
            boolean allDailyDone = true;
            for (int i = 0; i < 5; i++) {
                int ry = 42 + i * 35;
                boolean done = (DataStore.dailyProg[i] >= DAILY_REQS[i]);
                boolean clm = (DataStore.dailyClaimed[i] != 0);
                if (!clm) allDailyDone = false;
                drawWoodSlot(g, 6, ry, 308, 33, questCursor == i);
                PixFont.drawClipped(g, strQRow[i], 12, ry + 2, 216, PixFont.COL_WHITE);
                drawHudIcon(g, 1, 12, ry + 17);
                PixFont.draw(g, strQSub[i], 28, ry + 17, PixFont.COL_BLUE);
                String st = clm ? "Đã nhận" : (done ? "NHẬN!" : "Đang làm");
                PixFont.drawRight(g, st, 306, ry + 9, clm ? PixFont.COL_WHITE : (done ? PixFont.COL_GOLD : PixFont.COL_RED));
            }
            drawSoftBar(g, "Nhận thưởng", allDailyDone ? "1: Ngày mới" : null, "Trở về");
        } else if (questTab == 2) {
            int wPts = DataStore.weeklyPts;
            int qk = (2 << 28) ^ (wPts << 12) ^ (DataStore.weeklyBoxMask << 6);
            for (int i = 0; i < 5; i++) qk = qk * 31 + DataStore.weeklyProg[i] * 3 + DataStore.weeklyClaimed[i];
            if (qk != cacheQuestKey) {
                cacheQuestKey = qk;
                strQWp = "Điểm: " + wPts + "/100";
                for (int i = 0; i < 5; i++) {
                    int wp = DataStore.weeklyProg[i] > WEEKLY_REQS[i] ? WEEKLY_REQS[i] : DataStore.weeklyProg[i];
                    strQRow[i] = WEEKLY_NAMES[i] + " (" + wp + "/" + WEEKLY_REQS[i] + ")";
                    strQSub[i] = "+20đ • +" + WEEKLY_GEMS[i] + " KC";
                }
            }
            // Nhiệm vụ Hàng tuần + Thanh 5 Rương Mốc (20/40/60/80/100 điểm chuẩn WeeklyQuestMilestoneConfig!)
            drawWoodWindow(g, 6, 39, 308, 28);
            PixFont.draw(g, strQWp, 12, 42, PixFont.COL_GOLD);
            boolean hasBox = false;
            for (int bi = 0; bi < 5; bi++) {
                int bx = 116 + bi * 38;
                int req = (bi + 1) * 20;
                boolean open = (DataStore.weeklyBoxMask & (1 << bi)) != 0;
                boolean ready = !open && wPts >= req;
                if (ready) hasBox = true;
                g.setColor(open ? 0x3C342C : (ready ? 0xB87818 : 0x26180E));
                g.fillRect(bx, 42, 34, 21);
                g.setColor(ready ? 0xFFF068 : (open ? 0x6E5E4E : 0x8E6030));
                g.drawRect(bx, 42, 33, 20);
                PixFont.drawCenter(g, open ? "OK" : PixFont.intStr(req), bx + 17, 44, ready ? PixFont.COL_GOLD : (open ? PixFont.COL_GREEN : PixFont.COL_WHITE));
            }
            for (int i = 0; i < 5; i++) {
                int ry = 70 + i * 30;
                boolean done = (DataStore.weeklyProg[i] >= WEEKLY_REQS[i]);
                boolean clm = (DataStore.weeklyClaimed[i] != 0);
                drawWoodSlot(g, 6, ry, 308, 29, questCursor == i);
                PixFont.drawClipped(g, strQRow[i], 12, ry + 1, 218, PixFont.COL_WHITE);
                PixFont.drawClipped(g, strQSub[i], 12, ry + 14, 180, PixFont.COL_BLUE);
                String st = clm ? "Đã nhận" : (done ? "NHẬN!" : "Đang làm");
                PixFont.drawRight(g, st, 306, ry + 7, clm ? PixFont.COL_WHITE : (done ? PixFont.COL_GOLD : PixFont.COL_RED));
            }
            drawSoftBar(g, "Nhận", hasBox ? "1: Mở Rương!" : (DataStore.weeklyBoxMask == 31 ? "1: Tuần mới" : "1: Rương mốc"), "Trở về");
        } else {
            int bpLv = 1 + (DataStore.bpExp / 100);
            if (bpLv > 30) bpLv = 30;
            int qk = (3 << 28) ^ (bpLv << 12) ^ (DataStore.bpClaimedLv << 4) ^ (DataStore.battlePassVip != 0 ? 1 : 0);
            if (qk != cacheQuestKey) {
                cacheQuestKey = qk;
                strQBpTitle = "Battle Pass " + bpLv + "/30";
                strQBpSub = "Đã nhận tới Cấp " + DataStore.bpClaimedLv + (DataStore.battlePassVip != 0 ? " [VIP]" : "");
            }
            drawWoodWindow(g, 12, 44, 296, 170);
            drawTitleRibbon(g, 160, 48, strQBpTitle);
            PixFont.drawCenter(g, strQBpSub, 160, 78, PixFont.COL_GREEN);
            boolean hasUnclaimed = (DataStore.bpClaimedLv < bpLv);
            drawHudIcon(g, 1, 74, 108);
            PixFont.draw(g, DataStore.battlePassVip != 0 ? "+250 KC/cấp" : "+150 KC/cấp", 90, 108, PixFont.COL_BLUE);
            drawHudIcon(g, 6, 182, 108);
            PixFont.draw(g, "+15 Mảnh", 198, 108, PixFont.COL_GOLD);
            drawBevelButton(g, 116, 152, 88, hasUnclaimed ? "Nhận hết" : "Đã nhận", hasUnclaimed ? 1 : 0);
            drawSoftBar(g, "Nhận", null, "Trở về");
        }
    }

    private static String getNextUnbuiltBuildingHint() {
        for (int i = 4; i < 8; i++) {
            if (DataStore.townBldgBuilt[i] == 0) {
                return "Tiếp theo tại Làng: Xây " + BLDG_HINT_NAMES[i];
            }
        }
        return "Đã hoàn thành 100% Công trình Làng Caerleon!";
    }

    // -------------------------------------------------------------------------
    // 10. MỎ TỰ ĐỘNG & THƯƠNG NHÂN ĐỔI ĐỒ (MiningInfoConfig + WorldNPCExchangeConfig)
    // -------------------------------------------------------------------------
    private static void drawMineAndTraderMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_FORGE);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x24180E); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_MINE, mineTab);

        if (mineTab == 0) {
            drawWoodWindow(g, 8, 41, 304, 178);
            if (DataStore.imgNpcs != null) {
                int nf = (tick >> 3) & 3;
                g.drawRegion(DataStore.imgNpcs, nf * 36, 4 * 36, 36, 36, Sprite.TRANS_NONE, 266, 46, Graphics.TOP | Graphics.LEFT);
            }
            int gCap = DataStore.goldMineLv * 1200;
            int cCap = DataStore.crystalMineLv * 80;
            PixFont.draw(g, "Tháp Khai Khoáng Caerleon", 16, 47, PixFont.COL_GOLD);
            PixFont.draw(g, "Tự động tích lũy mỗi giây khi phiêu lưu", 16, 63, PixFont.COL_GREEN);

            // Ô 0: Mỏ Vàng (Zero-GC cached strings)
            int gWCost = DataStore.goldMineLv * 25;
            int gKey = (DataStore.goldMineLv << 20) | (DataStore.storedMineGold & 0xFFFFF);
            if (gKey != cacheMineGKey) {
                cacheMineGKey = gKey;
                strMineGLv = "Mỏ Vàng Cấp " + DataStore.goldMineLv + "/15";
                strMineGStore = "Chờ thu: " + DataStore.storedMineGold + " / " + gCap;
                strMineGCost = "1: " + gWCost + " Gỗ";
            }
            drawWoodSlot(g, 14, 82, 292, 44, (mineCursor & 1) == 0);
            drawHudIcon(g, 0, 20, 88);
            PixFont.draw(g, strMineGLv, 38, 86, PixFont.COL_GOLD);
            PixFont.draw(g, strMineGStore, 20, 105, PixFont.COL_WHITE);
            if (DataStore.goldMineLv < 15) {
                PixFont.drawRight(g, strMineGCost, 298, 105, DataStore.wood >= gWCost ? PixFont.COL_GREEN : PixFont.COL_RED);
            }

            // Ô 1: Mỏ Đá Lục Bảo
            int cWCost = DataStore.crystalMineLv * 30;
            int cKey = (DataStore.crystalMineLv << 20) | (DataStore.storedMineCrystal & 0xFFFFF);
            if (cKey != cacheMineCKey) {
                cacheMineCKey = cKey;
                strMineCLv = "Mỏ Lục Bảo Cấp " + DataStore.crystalMineLv + "/15";
                strMineCStore = "Chờ thu: " + DataStore.storedMineCrystal + " / " + cCap;
                strMineCCost = "1: " + cWCost + " Gỗ";
            }
            drawWoodSlot(g, 14, 130, 292, 44, (mineCursor & 1) == 1);
            drawHudIcon(g, 4, 20, 136);
            PixFont.draw(g, strMineCLv, 38, 134, PixFont.COL_GREEN);
            PixFont.draw(g, strMineCStore, 20, 153, PixFont.COL_WHITE);
            if (DataStore.crystalMineLv < 15) {
                PixFont.drawRight(g, strMineCCost, 298, 153, DataStore.wood >= cWCost ? PixFont.COL_GREEN : PixFont.COL_RED);
            }

            boolean hasYield = (DataStore.storedMineGold > 0 || DataStore.storedMineCrystal > 0);
            drawBevelButton(g, 116, 180, 88, "Thu hoạch", hasYield ? 1 : 0);
            drawSoftBar(g, "Thu hoạch", "Phím 1: Nâng cấp mỏ", "Trở về");
        } else if (mineTab == 1) {
            // Thương nhân trao đổi tài nguyên chuẩn WorldNPCExchangeConfig (18 gói cuộn mượt, Zero-GC!)
            if (mineCursor < 0 || mineCursor >= TRADER_COUNT) mineCursor = 0;
            int top = mineCursor - 2;
            if (top < 0) top = 0;
            if (top > TRADER_COUNT - 5) top = TRADER_COUNT - 5;
            if (mineCursor != cacheTraderPos) {
                cacheTraderPos = mineCursor;
                strTraderPage = (mineCursor + 1) + "/" + TRADER_COUNT;
            }
            for (int row = 0; row < 5; row++) {
                int i = top + row;
                int ry = 42 + row * 35;
                drawWoodSlot(g, 6, ry, 252, 33, mineCursor == i);
                boolean ok = canAffordTrade(i);
                int dCol = !ok ? PixFont.COL_RED : (mineCursor == i ? PixFont.COL_GOLD : PixFont.COL_GREEN);
                PixFont.drawClipped(g, TRADER_DEALS[i], 14, ry + 9, 238, dCol);
            }
            drawWoodWindow(g, 261, 42, 53, 173);
            if (DataStore.imgNpcs != null) {
                int nf = (tick >> 4) & 3;
                g.drawRegion(DataStore.imgNpcs, nf * 36, 5 * 36, 36, 36, Sprite.TRANS_NONE, 270, 74, Graphics.TOP | Graphics.LEFT);
            }
            PixFont.drawWrappedCenter(g, "Thương Nhân", 287, 118, 48, 2, PixFont.COL_GOLD);
            PixFont.drawCenter(g, strTraderPage, 287, 154, PixFont.COL_WHITE);
            drawSoftBar(g, "Trao đổi", "1: Trang sau", "Trở về");
        } else {
            // 10 Công trình Tiền đồn Thế giới 2 & Thế giới 3 (đủ 18/18 WorldBuildingConfig!)
            if (mineCursor < 0 || mineCursor >= DataStore.OUTPOST_COUNT) mineCursor = 0;
            int okKey = (DataStore.zoneUnlocked[10] << 11) ^ (DataStore.zoneUnlocked[15] << 10);
            for (int i = 0; i < DataStore.OUTPOST_COUNT; i++) if (DataStore.outpostBuilt[i] != 0) okKey |= (1 << i);
            if (okKey != cacheOutpostKey) {
                cacheOutpostKey = okKey;
                for (int i = 0; i < DataStore.OUTPOST_COUNT; i++) {
                    if (DataStore.outpostBuilt[i] != 0) strOutpostCost[i] = "ĐÃ XÂY";
                    else if (DataStore.zoneUnlocked[DataStore.OUTPOST_ZONE_REQ[i] & 0xFF] == 0) {
                        strOutpostCost[i] = "Mở Vùng " + (DataStore.OUTPOST_ZONE_REQ[i] & 0xFF);
                    } else {
                        strOutpostCost[i] = DataStore.OUTPOST_WOOD_REQ[i] + "G+" + DataStore.OUTPOST_EXTRA_REQ[i]
                            + (DataStore.OUTPOST_EXTRA_RES[i] == 0 ? "V" : "LB");
                    }
                }
            }
            int top = mineCursor - 2;
            if (top < 0) top = 0;
            if (top > DataStore.OUTPOST_COUNT - 5) top = DataStore.OUTPOST_COUNT - 5;
            for (int row = 0; row < 5; row++) {
                int i = top + row;
                int ry = 42 + row * 35;
                drawWoodSlot(g, 6, ry, 308, 33, mineCursor == i);
                boolean built = DataStore.outpostBuilt[i] != 0;
                boolean canB = canBuildOutpost(i);
                PixFont.drawClipped(g, DataStore.OUTPOST_NAMES[i], 14, ry + 2, 198, built ? PixFont.COL_GOLD : PixFont.COL_WHITE);
                PixFont.drawClipped(g, DataStore.OUTPOST_BONUS_DESC[i], 14, ry + 17, 210, PixFont.COL_GREEN);
                PixFont.drawRight(g, strOutpostCost[i], 306, ry + 9, built ? PixFont.COL_GOLD : (canB ? PixFont.COL_GREEN : PixFont.COL_RED));
            }
            drawSoftBar(g, "Xây dựng", "1: Trang sau", "Trở về");
        }
    }

    // -------------------------------------------------------------------------
    // 11. SỰ KIỆN 4 TAB (ĐIỂM DANH 7 NGÀY / VÒNG QUAY MAY MẮN / CHẶT RỪNG / GIFTCODE!)
    // -------------------------------------------------------------------------
    private static void drawEventsAndGiftMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_GACHA);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x221624); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_EVENT, eventTab);

        if (eventTab == 0) {
            drawWoodWindow(g, 6, 40, 308, 180);
            if (eventCursor >= 7) eventCursor = 0;
            for (int d = 0; d < 7; d++) {
                int dx = (d < 4) ? (12 + d * 74) : (12 + (d - 4) * 98);
                int dy = (d < 4) ? 48 : 128;
                int dw = (d == 6) ? 98 : ((d < 4) ? 71 : 94);
                boolean clm = ((DataStore.checkInMask & (1 << d)) != 0);
                boolean sel = (eventCursor == d);
                drawWoodSlot(g, dx, dy, dw, 74, sel);
                PixFont.drawCenter(g, DAY_LABELS[d], dx + (dw >> 1), dy + 4, d == 6 ? PixFont.COL_VIP : PixFont.COL_GOLD);
                drawRarityFrame30(g, d == 6 ? 4 : (d >= 4 ? 3 : 1), dx + (dw >> 1) - 15, dy + 20, tick);
                drawHudIcon(g, DAILY_ICONS[d], dx + (dw >> 1) - 7, dy + 28);
                PixFont.drawCenterClipped(g, clm ? "Đã nhận" : DAILY_GIFTS[d], dx + (dw >> 1), dy + 54, dw - 4, clm ? PixFont.COL_WHITE : (d == 6 ? PixFont.COL_VIP : PixFont.COL_GREEN));
            }
            drawSoftBar(g, "Nhận quà", null, "Trở về");

        } else if (eventTab == 1) {
            // Vòng quay may mắn 8 ô chạy 60 FPS (SpinnerEventConfig — Zero-GC)
            drawWoodWindow(g, 8, 40, 304, 180);
            for (int s = 0; s < 8; s++) {
                boolean hi = (wheelSlot == s);
                drawWoodSlot(g, WHEEL_X[s], WHEEL_Y[s], 90, 48, hi);
                if (hi) {
                    g.setColor(0xFFFFFF);
                    g.drawRect(WHEEL_X[s], WHEEL_Y[s], 89, 47);
                }
                drawHudIcon(g, WHEEL_ICONS[s], WHEEL_X[s] + 38, WHEEL_Y[s] + 7);
                PixFont.drawCenterClipped(g, WHEEL_LABELS[s], WHEEL_X[s] + 45, WHEEL_Y[s] + 27, 84, (s == 7) ? PixFont.COL_VIP : (s == 3 ? PixFont.COL_GOLD : PixFont.COL_WHITE));
            }
            // Nút Quay ở tâm vòng quay!
            drawWoodSlot(g, 114, 98, 90, 48, true);
            PixFont.drawCenter(g, "QUAY NGAY", 159, 103, PixFont.COL_GOLD);
            boolean canSpinWheel = (DataStore.luckyTokens > 0 || DataStore.gems >= 50);
            PixFont.drawCenter(g, DataStore.luckyTokens > 0 ? ("Xu: " + PixFont.intStr(DataStore.luckyTokens)) : "50 KC", 159, 124, canSpinWheel ? PixFont.COL_GREEN : PixFont.COL_RED);
            drawSoftBar(g, "Quay thưởng", null, "Trở về");

        } else if (eventTab == 2) {
            drawWoodWindow(g, 8, 40, 304, 180);
            if (DataStore.totalChops != cacheChopsTotal) {
                cacheChopsTotal = DataStore.totalChops;
                strChopsTotal = "Tổng số cây & mỏ đã khai thác: " + cacheChopsTotal;
            }
            PixFont.drawCenter(g, strChopsTotal, 160, 46, PixFont.COL_GOLD);
            for (int i = 0; i < 6; i++) {
                int ry = 66 + i * 25;
                boolean clm = (DataStore.deforestClaimedLv > i);
                boolean ok = (DataStore.totalChops >= DEFOREST_GOALS[i]);
                drawWoodSlot(g, 14, ry, 292, 23, eventCursor == i);
                PixFont.draw(g, DEFOREST_LABELS[i], 22, ry + 3, PixFont.COL_WHITE);
                PixFont.drawCenter(g, DEFOREST_REWS[i], 164, ry + 3, PixFont.COL_GOLD);
                PixFont.drawRight(g, clm ? "Đã nhận" : (ok ? "NHẬN" : "Khóa"), 298, ry + 3, clm ? PixFont.COL_WHITE : (ok ? PixFont.COL_GREEN : PixFont.COL_RED));
            }
            drawSoftBar(g, "Nhận mốc", null, "Trở về");

        } else {
            // 4 Mã Giftcode chính chủ nhận 1 chạm không cần gõ phím cực tiện trên E72!
            if (eventCursor >= 4) eventCursor = 0;
            for (int i = 0; i < 4; i++) {
                int ry = 43 + i * 44;
                boolean used = ((DataStore.giftCodeMask & (1 << i)) != 0);
                drawWoodSlot(g, 8, ry, 304, 41, eventCursor == i);
                PixFont.draw(g, GIFT_CODE_LABELS[i], 16, ry + 4, PixFont.COL_GOLD);
                PixFont.drawRight(g, used ? "[Đã nhập]" : "[Nhận ngay]", 304, ry + 4, used ? PixFont.COL_WHITE : PixFont.COL_GREEN);
                PixFont.drawClipped(g, GIFT_DESC[i], 16, ry + 22, 288, PixFont.COL_BLUE);
            }
            drawSoftBar(g, "Nhập Code", null, "Trở về");
        }
    }

    // -------------------------------------------------------------------------
    // 12. CỬA HÀNG GỐC 3 TAB (MIỄN PHÍ 100% + HOẠT ẢNH HÒM BÁU NỞ QUÀ 4 FRAME!)
    // -------------------------------------------------------------------------
    private static void drawShopMenu(Graphics g, int tick) {
        Image bg = DataStore.getMenuBackdrop(DataStore.BG_FORGE);
        if (bg != null) g.drawImage(bg, 0, 18, Graphics.TOP | Graphics.LEFT);
        else { g.setColor(0x241812); g.fillRect(0, 18, 320, 206); }

        drawTabBar(g, TAB_SHOP, shopTab);

        int len = (shopTab == 0) ? SHOP_PACK_NAMES.length : 5;
        if (shopCursor >= len) shopCursor = 0;
        int start = shopCursor - 2;
        if (start < 0) start = 0;
        if (start > len - 5) start = len - 5;
        if (start < 0) start = 0;

        for (int r = 0; r < 5; r++) {
            int si = start + r;
            if (si >= len) break;
            int ry = 40 + r * 36;
            boolean sel = (si == shopCursor);
            drawWoodSlot(g, 6, ry, 308, 34, sel);

            if (shopTab == 0) {
                int[] ic = SHOP_PACK_ICONS[si];
                int hOrig = ic[4];
                int tx = 14;
                if (hOrig > 0) {
                    int hi = DataStore.findHeroByOrigId(hOrig);
                    if (hi >= 0) { drawHeroPortrait30(g, hi, 10, ry + 2, tick); tx = 44; }
                }
                PixFont.drawClipped(g, SHOP_PACK_NAMES[si], tx, ry + 2, 198, PixFont.COL_GOLD);
                drawHudIcon(g, ic[0], tx, ry + 18);
                PixFont.draw(g, SHOP_PACK_V1[si], tx + 16, ry + 18, PixFont.COL_WHITE);
                drawHudIcon(g, ic[2], tx + 76, ry + 18);
                PixFont.draw(g, SHOP_PACK_V2[si], tx + 92, ry + 18, PixFont.COL_WHITE);
            } else if (shopTab == 1) {
                if (DataStore.imgUiSkin != null) {
                    if (sel && shopBoxAnimTicks > 0) {
                        int bf = ((20 - shopBoxAnimTicks) * 4) / 20;
                        if (bf > 3) bf = 3;
                        g.drawRegion(DataStore.imgUiSkin, 152 + bf * 24, 148, 24, 24, Sprite.TRANS_NONE, 13, ry + 5, Graphics.TOP | Graphics.LEFT);
                    } else {
                        g.drawRegion(DataStore.imgUiSkin, si * 28, 48, 28, 28, Sprite.TRANS_NONE, 11, ry + 3, Graphics.TOP | Graphics.LEFT);
                    }
                }
                PixFont.drawClipped(g, SHOP_CHEST_NAMES[si], 44, ry + 2, 194, PixFont.rarityColor(si));
                PixFont.drawClipped(g, SHOP_CHEST_TAGS[si], 44, ry + 18, 194, PixFont.COL_GREEN);
            } else {
                int[] rc = SHOP_RES_ICONS[si];
                PixFont.drawClipped(g, SHOP_RES_NAMES[si], 14, ry + 2, 214, PixFont.COL_GOLD);
                drawHudIcon(g, rc[0], 14, ry + 18);
                PixFont.draw(g, SHOP_RES_V1[si], 30, ry + 18, PixFont.COL_WHITE);
                if (rc[2] >= 0) {
                    drawHudIcon(g, rc[2], 98, ry + 18);
                    PixFont.draw(g, SHOP_RES_V2[si], 114, ry + 18, PixFont.COL_WHITE);
                }
            }
            drawBevelButton(g, 246, ry + 7, 62, "Miễn phí", 1);
        }
        drawSoftBar(g, "Nhận ngay", null, "Trở về");
    }

    // -------------------------------------------------------------------------
    // 13. CÀI ĐẶT GỐC (NHẠC MP3 + TIẾNG SFX WAV) & MOD MENU ĐỘC LẬP (* / U)
    // -------------------------------------------------------------------------
    private static void drawSettingsMenu(Graphics g) {
        drawWoodWindow(g, 26, 26, 268, 188);
        drawTitleRibbon(g, 160, 29, "Cài Đặt");
        for (int i = 0; i < 6; i++) {
            int ry = 54 + i * 25;
            boolean sel = (setCursor == i);
            drawWoodSlot(g, 36, ry, 248, 23, sel);
            String rowTxt;
            switch (i) {
                case 0: rowTxt = "Lưu dữ liệu Offline"; break;
                case 1: rowTxt = DataStore.bgmEnabled ? "Nhạc nền gốc: Bật" : "Nhạc nền gốc: Tắt"; break;
                case 2: rowTxt = DataStore.sfxEnabled ? "Âm thanh chiêu SFX: Bật" : "Âm thanh chiêu SFX: Tắt"; break;
                case 3: rowTxt = DataStore.vipSkipAds != 0 ? "Đặc quyền VIP: Đang bật" : "Đặc quyền VIP: Bật ngay"; break;
                case 4: rowTxt = "Hướng dẫn phím E72"; break;
                default: rowTxt = "Về màn hình chính"; break;
            }
            PixFont.drawCenter(g, rowTxt, 160, ry + 4, sel ? PixFont.COL_GOLD : PixFont.COL_WHITE);
        }
        drawSoftBar(g, "Chọn", null, "Trở về");
    }

    private static void drawFloatingModOverlay(Graphics g) {
        drawWoodWindow(g, 16, 22, 288, 198);
        drawTitleRibbon(g, 160, 25, "MOD MENU VIP");

        int totalRows = 9;
        int start = modCursor - 3;
        if (start < 0) start = 0;
        if (start > totalRows - 6) start = totalRows - 6;
        for (int r = 0; r < 6; r++) {
            int mi = start + r;
            if (mi >= totalRows) break;
            int ry = 50 + r * 27;
            boolean sel = (mi == modCursor);
            drawWoodSlot(g, 24, ry, 272, 25, sel);
            String rowTxt;
            switch (mi) {
                case 0: rowTxt = MOD_AUTO_ROWS[DataStore.modAutoFarmMode & 3]; break;
                case 1: rowTxt = DataStore.modGodMode ? "Bất tử toàn đội: BẬT" : "Bất tử toàn đội: Tắt"; break;
                case 2:
                    rowTxt = (DataStore.modDmgMult >= 999) ? "Hệ số sát thương: ONE HIT"
                        : ((DataStore.modDmgMult == 20) ? "Hệ số sát thương: x20"
                        : ((DataStore.modDmgMult == 5) ? "Hệ số sát thương: x5" : "Hệ số sát thương: x1"));
                    break;
                case 3: rowTxt = DataStore.modNoCooldown ? "Không hồi chiêu (Skill 1+2): BẬT" : "Không hồi chiêu (Skill 1+2): Tắt"; break;
                case 4: rowTxt = DataStore.modFastSpeed ? "Tốc độ di chuyển x2: BẬT" : "Tốc độ di chuyển x2: Tắt"; break;
                case 5: rowTxt = DataStore.modLuckyGacha ? "Gacha 100% Tím & Vàng: BẬT" : "Gacha 100% Tím & Vàng: Tắt"; break;
                case 6: rowTxt = "+99.999 Đủ 13 Tài nguyên & Vé"; break;
                case 7: rowTxt = "Xây đủ 8 Công trình & Mở 20 Vùng"; break;
                default: rowTxt = "Full 56 Tướng Lv.80 + Bộ Đỏ + Cổ vật"; break;
            }
            boolean act = (mi == 0 && DataStore.modAutoFarmMode > 0)
                || (mi == 1 && DataStore.modGodMode)
                || (mi == 2 && DataStore.modDmgMult > 1)
                || (mi == 3 && DataStore.modNoCooldown)
                || (mi == 4 && DataStore.modFastSpeed)
                || (mi == 5 && DataStore.modLuckyGacha);
            int col = act ? PixFont.COL_GREEN : (mi == 8 ? PixFont.COL_VIP : (mi >= 6 ? PixFont.COL_GOLD : PixFont.COL_WHITE));
            PixFont.drawCenterClipped(g, rowTxt, 160, ry + 4, 262, col);
        }
        drawSoftBar(g, "Kích hoạt", "Phím 7: Auto Farm", "Đóng");
    }

    private static void drawHelpMenu(Graphics g) {
        drawWoodWindow(g, 10, 22, 300, 196);
        drawTitleRibbon(g, 160, 25, "Phím Tắt Nokia E72");
        for (int i = 0; i < HELP_LINES.length; i++) {
            PixFont.drawClipped(g, HELP_LINES[i], 20, 50 + i * 20, 280, (i & 1) == 0 ? PixFont.COL_WHITE : PixFont.COL_GREEN);
        }
        drawSoftBar(g, null, "Đóng", null);
    }
}
