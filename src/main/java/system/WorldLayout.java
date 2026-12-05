package system;

/**
 * ขนาดของโลกเกมและตำแหน่งท่าเรือ (เก็บไว้ที่เดียว ทุกคลาสใช้ค่าชุดเดียวกัน)
 *
 * โลกมีขนาดคงที่ ใหญ่กว่าหน้าจอ กล้อง (Camera) จะเลื่อนตามตัวละครเพื่อให้เห็นทีละส่วน
 *
 *   y = 0      ┌────────────────────────────┐
 *              │  ป่า │   หมู่บ้าน    │  ป่า  │  พื้นหญ้า
 *   y = 860    │ ~~~~~~~~ หาดทราย ~~~~~~~~~ │
 *   y = 900    │ ======= ผิวน้ำ ===║ท่าเรือ  │  น้ำริมฝั่ง (ตื้น)
 *   y = 1100   │ ...... น้ำลึก ........║    │
 *   y = 1500   └────────────────────────────┘
 *             x = 0                      x = 2400
 *
 * คลาสนี้ไม่ใช้ JavaFX จึงใช้ในเทสต์ได้
 */
public class WorldLayout {

    /** ความกว้างของโลก (พิกเซล) */
    public static final double WORLD_WIDTH = 2400;

    /** ความสูงของโลก (พิกเซล) */
    public static final double WORLD_HEIGHT = 1500;

    /** ผิวน้ำ (ใต้เส้นนี้เป็นน้ำทั้งหมด ลึก 600 พิกเซล) */
    public static final double WATER_Y = 900;

    /** น้ำริมฝั่งกว้างเท่านี้ ถัดลงไปเป็นน้ำลึก (ต้องเดินไปปลายท่าเรือถึงจะเหวี่ยงถึง) */
    public static final double SHORE_WATER_DEPTH = 200;

    /** ขอบซ้ายของท่าเรือ */
    public static final double DOCK_LEFT = 1680;

    /** ความกว้างของท่าเรือ */
    public static final double DOCK_WIDTH = 64;

    /** ท่าเรือยื่นลงไปในน้ำยาวเท่านี้ (วัดจากผิวน้ำ) */
    public static final double DOCK_LENGTH = 260;

    public static double getDockRight() {
        return DOCK_LEFT + DOCK_WIDTH;
    }

    /** ปลายท่าเรือ (ขอบล่าง) */
    public static double getDockEnd() {
        return WATER_Y + DOCK_LENGTH;
    }

    /** กึ่งกลางท่าเรือแนวนอน */
    public static double getDockCenterX() {
        return DOCK_LEFT + DOCK_WIDTH / 2;
    }
}
