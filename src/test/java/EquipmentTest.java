import model.Player;
import model.equipment.FishingLine;
import model.equipment.FishingRod;
import model.equipment.Reel;
import org.junit.jupiter.api.Test;
import system.ReelStats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบอุปกรณ์ตกปลาและการอัปเกรด
 */
public class EquipmentTest {

    @Test
    void equipmentStartsAtLevelOne() {
        Reel reel = new Reel();

        assertEquals(1, reel.getLevel());
        assertEquals(5, reel.getMaxLevel());
        assertEquals(250, reel.getUpgradeCost());   // ราคา Lv1 -> Lv2 (ปรับสมดุลเงิน เดิม 100)
    }

    @Test
    void eachEquipmentChangesADifferentStat() {
        FishingRod rod = new FishingRod();
        Reel reel = new Reel();
        FishingLine line = new FishingLine();

        rod.upgrade();
        reel.upgrade();
        line.upgrade();

        ReelStats stats = new ReelStats();
        rod.applyTo(stats);
        reel.applyTo(stats);
        line.applyTo(stats);

        assertEquals(104, stats.getMaxTension(), 0.001);
        assertEquals(20, stats.getCastBonus(), 0.001);
        assertEquals(19, stats.getReelSpeed(), 0.001);
        assertEquals(21.5, stats.getRecoveryRate(), 0.001);
    }

    @Test
    void highLevelsNeedDiscoveredSpecies() {
        Reel reel = new Reel();
        reel.setLevel(3);

        // Lv.3 -> Lv.4 ต้องค้นพบปลา 8 ชนิด
        assertEquals(8, reel.getRequiredSpecies());
        assertFalse(reel.canUpgrade(10000, 7));
        assertTrue(reel.canUpgrade(10000, 8));
    }

    @Test
    void cannotUpgradePastMaxLevel() {
        Reel reel = new Reel();
        reel.setLevel(5);

        assertEquals(-1, reel.getUpgradeCost());
        assertFalse(reel.canUpgrade(99999, 20));

        reel.upgrade();
        assertEquals(5, reel.getLevel());
    }

    @Test
    void playerStatsComeFromAllEquipment() {
        Player player = new Player();
        player.getReel().setLevel(5);

        ReelStats stats = player.getReelStats();

        assertEquals(27, stats.getReelSpeed(), 0.001);
        assertEquals(100, stats.getMaxTension(), 0.001);
        assertEquals(20, stats.getRecoveryRate(), 0.001);
    }
}
