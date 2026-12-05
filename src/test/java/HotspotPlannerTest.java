import org.junit.jupiter.api.Test;
import system.HotspotPlanner;
import system.WorldLayout;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบว่าจุดฟองน้ำผุดเฉพาะที่เหวี่ยงเบ็ดถึง
 *
 * ในเทสต์จำลองการเหวี่ยงด้วยกติกาเดียวกับ RodAndBobber.cast()
 * - ระยะเหวี่ยง = 50 + พลัง × 220 (ใช้เบ็ดที่ยังไม่อัปเกรด castBonus = 0)
 * - หันลง: ทุ่นตกที่ (ผู้เล่น x, ผู้เล่น y + ระยะ)
 * - หันซ้าย/ขวา: ทุ่นตกที่ (ผู้เล่น x ± ระยะ, max(ผิวน้ำ + 50, ผู้เล่น y + 20)) ต้องยืนริมน้ำ/บนท่าเรือ
 */
public class HotspotPlannerTest {

    private static final int SPOT_COUNT = 1000;

    // ทุ่นต้องตกห่างกลางฟองไม่เกินนี้ (ครึ่งหนึ่งของรัศมีฟอง 40 เผื่อให้เล็งง่าย)
    private static final double HIT_DISTANCE = 20;

    private static final double WATER_Y = WorldLayout.WATER_Y;

    @Test
    void everySpotCanBeReachedWithoutRodUpgrade() {
        HotspotPlanner planner = new HotspotPlanner(new Random(42));

        for (int i = 0; i < SPOT_COUNT; i++) {
            double[] spot = planner.randomSpot();
            assertTrue(canCastTo(spot[0], spot[1]),
                    "เหวี่ยงไม่ถึงจุด (" + spot[0] + ", " + spot[1] + ")");
        }
    }

    @Test
    void spotsAreInWaterAndNotOnDock() {
        HotspotPlanner planner = new HotspotPlanner(new Random(7));
        double radius = 40;

        for (int i = 0; i < SPOT_COUNT; i++) {
            double[] spot = planner.randomSpot();
            double x = spot[0];
            double y = spot[1];

            // อยู่ในน้ำ ไม่ติดขอบโลก
            assertTrue(y - radius > WATER_Y);
            assertTrue(y + radius < WorldLayout.WORLD_HEIGHT);
            assertTrue(x - radius > 0 && x + radius < WorldLayout.WORLD_WIDTH);

            // วงฟองไม่ทับท่าเรือ (ท่าเรืออยู่ระหว่างผิวน้ำถึงปลายท่า)
            boolean besideDock = x + radius < WorldLayout.DOCK_LEFT || x - radius > WorldLayout.getDockRight();
            boolean belowDock = y - radius > WorldLayout.getDockEnd();
            assertTrue(besideDock || belowDock);
        }
    }

    @Test
    void spotsAppearInBothShoreWaterAndDeepWater() {
        HotspotPlanner planner = new HotspotPlanner(new Random(123));
        int deepCount = 0;

        for (int i = 0; i < SPOT_COUNT; i++) {
            double[] spot = planner.randomSpot();
            if (HotspotPlanner.isDeepWater(spot[1])) {
                deepCount++;
            }
        }

        // ริมฝั่ง 60% น้ำลึก 40% (ยอมให้คลาดเคลื่อนได้นิดหน่อย)
        assertTrue(deepCount > SPOT_COUNT * 0.33 && deepCount < SPOT_COUNT * 0.47);
    }

    @Test
    void deepWaterSpotsAreNearDock() {
        HotspotPlanner planner = new HotspotPlanner(new Random(99));

        for (int i = 0; i < SPOT_COUNT; i++) {
            double[] spot = planner.randomSpot();

            if (HotspotPlanner.isDeepWater(spot[1])) {
                double fromDock = Math.abs(spot[0] - WorldLayout.getDockCenterX());
                assertTrue(fromDock <= 260);
            }
        }
    }

    // =================================
    // จำลองการเหวี่ยง (กติกาเดียวกับ RodAndBobber)
    // =================================

    /** มีตำแหน่งยืน + ทิศ + พลัง สักแบบไหมที่ทุ่นตกใกล้จุดนี้ */
    private boolean canCastTo(double spotX, double spotY) {
        // 1. ยืนริมหาด (ขอบที่เดินได้ = ผิวน้ำ - 55) ตรงกับจุด แล้วหันลง
        if (castHits(spotX, WATER_Y - 55, "DOWN", spotX, spotY)) {
            return true;
        }

        // 2. ยืนบนท่าเรือ (เดินได้ช่วง DOCK_LEFT + 14 ถึง dockRight - 14, ลึกสุด = ปลายท่า - 20)
        double dockMinX = WorldLayout.DOCK_LEFT + 14;
        double dockMaxX = WorldLayout.getDockRight() - 14;
        double dockMaxY = WorldLayout.getDockEnd() - 20;
        String[] directions = {"DOWN", "LEFT", "RIGHT"};

        for (double px = dockMinX; px <= dockMaxX; px += 4) {
            for (double py = WATER_Y - 50; py <= dockMaxY; py += 5) {
                for (String direction : directions) {
                    if (castHits(px, py, direction, spotX, spotY)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean castHits(double px, double py, String direction, double spotX, double spotY) {
        for (int step = 0; step <= 100; step++) {
            double castDistance = 50 + (step / 100.0) * 220;

            double bobberX;
            double bobberY;

            if (direction.equals("DOWN")) {
                if (py + castDistance < WATER_Y + 10) {
                    continue;   // เหวี่ยงไม่ถึงน้ำ
                }
                bobberX = px;
                bobberY = py + castDistance;
            } else {
                if (py < WATER_Y - 70) {
                    continue;   // ไม่ได้ยืนริมน้ำ
                }
                bobberX = direction.equals("LEFT") ? px - castDistance : px + castDistance;
                bobberY = Math.max(WATER_Y + 50, py + 20);
            }

            // ทุ่นถูกจำกัดให้อยู่ในน้ำและในโลก (เหมือนใน RodAndBobber)
            bobberX = Math.max(15, Math.min(WorldLayout.WORLD_WIDTH - 15, bobberX));
            bobberY = Math.max(WATER_Y + 20, Math.min(WorldLayout.WORLD_HEIGHT - 15, bobberY));

            double dx = bobberX - spotX;
            double dy = bobberY - spotY;
            if (Math.sqrt(dx * dx + dy * dy) <= HIT_DISTANCE) {
                return true;
            }
        }
        return false;
    }
}
