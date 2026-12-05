package system;

/**
 * กติกาการฉลองตอนตกปลาได้ (ตัวละครชูปลาโชว์ช่วงรอ 3 วินาทีก่อนเหวี่ยงใหม่)
 *
 * เก็บแค่ "ตัวเลขและเงื่อนไข" ไว้ที่นี่ ส่วนการวาดอยู่ใน FishingWorld
 * (ไม่มีส่วนหน้าจอ จึงเขียน JUnit ทดสอบได้)
 */
public class CatchCelebration {

    /** เวลาชูปลา (วินาที) เท่ากับช่วงรอก่อนเหวี่ยงใหม่ */
    public static final double SHOW_SECONDS = 3.0;

    /** จำนวนประกายของปลาระดับปกติ (Common, Uncommon, Rare) */
    public static final int NORMAL_SPARKLES = 14;

    /** จำนวนประกายของปลา Epic */
    public static final int EPIC_SPARKLES = 24;

    /** จำนวนประกายของปลา Legendary */
    public static final int LEGENDARY_SPARKLES = 36;

    /** ปลาบอส (Mythic): ประกายเยอะที่สุด */
    public static final int MYTHIC_SPARKLES = 48;

    /** ขยะ: ไม่มีประกาย (ชูขึ้นมาเฉย ๆ ให้ขำ ๆ) */
    public static final int JUNK_SPARKLES = 0;

    /** หีบสมบัติ: ประกายสีทองเท่าปลา Epic */
    public static final int TREASURE_SPARKLES = 24;

    /** ประกายที่เพิ่มให้ปลาตัวเรืองแสง */
    public static final int SHINY_BONUS_SPARKLES = 20;

    /**
     * ตัดสินว่าควรชูปลาไหม
     *
     * @param caught true = ดึงปลาขึ้นมาได้
     * @return true ถ้าตกได้ (ปลาหลุด/สายขาด/ยกเลิก = ไม่ชู)
     */
    public static boolean shouldShowFish(boolean caught) {
        return caught;
    }

    /**
     * จำนวนประกายรอบปลาที่ชู ยิ่งหายากยิ่งเยอะ
     *
     * @param rarity ระดับความหายาก เช่น "Epic" (ของแปลกใช้ "Junk" / "Treasure")
     * @return จำนวนประกายที่จะสร้าง
     */
    public static int getSparkleCount(String rarity) {
        if (rarity.equals("Junk")) {
            return JUNK_SPARKLES;
        } else if (rarity.equals("Treasure")) {
            return TREASURE_SPARKLES;
        } else if (rarity.equals("Mythic")) {
            return MYTHIC_SPARKLES;
        } else if (rarity.equals("Legendary")) {
            return LEGENDARY_SPARKLES;
        } else if (rarity.equals("Epic")) {
            return EPIC_SPARKLES;
        } else {
            return NORMAL_SPARKLES;
        }
    }

    /**
     * จำนวนประกาย โดยนับรวมโบนัสของปลาตัวเรืองแสง
     *
     * @param rarity ระดับความหายาก
     * @param shiny  เป็นตัวเรืองแสงหรือไม่
     * @return จำนวนประกายที่จะสร้าง
     */
    public static int getSparkleCount(String rarity, boolean shiny) {
        int count = getSparkleCount(rarity);

        if (shiny) {
            count += SHINY_BONUS_SPARKLES;
        }
        return count;
    }
}
