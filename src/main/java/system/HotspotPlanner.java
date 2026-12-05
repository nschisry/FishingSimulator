package system;

import model.map.GameMap;
import model.map.RiverMap;

import java.util.Random;

/**
 * เลือกตำแหน่งที่จุดฟองน้ำ (Hot spot) จะผุด
 *
 * โลกกว้างกว่าที่เหวี่ยงเบ็ดถึง จึงให้ฟองผุดเฉพาะที่ "เหวี่ยงถึงได้จริง" 2 โซน
 * 1. น้ำริมฝั่ง (ไม่ลึกเกิน SHORE_WATER_DEPTH): ยืนริมหาดแล้วเหวี่ยงลงก็ถึง
 * 2. น้ำลึกใกล้ท่าเรือ: เดินไปบนท่าเรือแล้วเหวี่ยงซ้าย/ขวา หรือเหวี่ยงลงจากปลายท่าเรือ
 *
 * ระยะทั้งหมดคิดจากเบ็ดที่ยังไม่อัปเกรด (ระยะเหวี่ยง 50 - 270 พิกเซล)
 * ตำแหน่งผิวน้ำและท่าเรืออ่านจากแผนที่ (GameMap) จึงใช้ได้ทั้งแม่น้ำและทะเล
 * คลาสนี้ไม่ใช้ JavaFX จึงเขียน JUnit ได้ (ใส่ Random แบบกำหนด seed ได้)
 */
public class HotspotPlanner {

    /** โอกาสที่ฟองจะผุดที่น้ำริมฝั่ง (ที่เหลือผุดที่น้ำลึกใกล้ท่าเรือ) */
    public static final double SHORE_CHANCE = 0.6;

    private final Random random;
    private final GameMap map;

    /** ใช้กับแผนที่แม่น้ำ (แบบเดิม) */
    public HotspotPlanner(Random random) {
        this(random, new RiverMap());
    }

    /**
     * @param random ตัวสุ่ม (กำหนด seed ได้ตอนทดสอบ)
     * @param map    แผนที่ที่ฟองน้ำจะผุด
     */
    public HotspotPlanner(Random random, GameMap map) {
        this.random = random;
        this.map = map;
    }

    /**
     * สุ่มตำแหน่งฟองน้ำจุดใหม่
     *
     * @return {x, y} ตำแหน่งในโลก
     */
    public double[] randomSpot() {
        if (random.nextDouble() < SHORE_CHANCE) {
            return randomShoreSpot();
        } else {
            return randomDeepSpot();
        }
    }

    /** ตำแหน่งนี้อยู่ในน้ำลึกไหม บนแผนที่แม่น้ำ (แผนที่อื่นใช้ GameMap.isDeepWater) */
    public static boolean isDeepWater(double y) {
        return y > WorldLayout.WATER_Y + WorldLayout.SHORE_WATER_DEPTH;
    }

    // =================================
    // โซน 1: น้ำริมฝั่ง
    // =================================

    private double[] randomShoreSpot() {
        double dockLeft = map.getDockLeft();
        double dockRight = map.getDockRight();

        // สุ่มแนวนอนทั้งแผนที่ แต่เว้นช่วงท่าเรือ (ถ้าโดนท่าเรือให้สุ่มใหม่)
        double x;
        do {
            x = 80 + random.nextDouble() * (map.getWorldWidth() - 160);
        } while (x > dockLeft - 60 && x < dockRight + 60);

        // ห่างผิวน้ำ 60 - 200 พิกเซล (ยืนริมหาดเหวี่ยงลงถึงแน่นอน)
        double y = map.getWaterY() + 60
                + random.nextDouble() * (map.getShoreWaterDepth() - 60);

        return new double[]{x, y};
    }

    // =================================
    // โซน 2: น้ำลึกใกล้ท่าเรือ
    // =================================

    /**
     * สุ่มจุดในน้ำลึกใกล้ท่าเรือเท่านั้น (ข้างท่า หรือใต้ปลายท่า)
     * ใช้กับฟองน้ำ 40% และเงา Kraken ที่โผล่ใกล้ปลายสะพาน
     *
     * @return {x, y} ตำแหน่งในโลก
     */
    public double[] randomDeepSpot() {
        double centerX = map.getDockCenterX();
        double dockEnd = map.getDockEnd();
        double deepTop = map.getWaterY() + map.getShoreWaterDepth();

        if (random.nextBoolean()) {
            // ข้างท่าเรือ: ยืนบนท่าเรือแล้วเหวี่ยงซ้ายหรือขวา
            // ทุ่นตกลึกได้ไม่เกินปลายท่าเรือ จึงสุ่ม y ระหว่างขอบน้ำลึกถึงปลายท่าเรือ
            double side = random.nextBoolean() ? 1 : -1;
            double x = centerX + side * (90 + random.nextDouble() * 150);
            double y = deepTop + random.nextDouble() * (dockEnd - deepTop);
            return new double[]{x, y};
        } else {
            // ใต้ปลายท่าเรือ: ยืนปลายท่าเรือแล้วเหวี่ยงลง
            double y = dockEnd + 50 + random.nextDouble() * 180;
            return new double[]{centerX, y};
        }
    }
}
