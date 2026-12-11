import model.catchitem.CommonFish;
import model.catchitem.Fish;
import model.catchitem.LegendaryFish;
import org.junit.jupiter.api.Test;
import system.ReelState;
import system.ReelStats;
import system.ReelingSystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบกลไกการดึงปลา
 */
public class ReelingSystemTest {

    private static final double FRAME = 1.0 / 60;

    private Fish createCommonFish() {
        CommonFish fish = new CommonFish("Carp", 25, 1.0, 8.0);
        fish.setWeight(1.0);
        return fish;
    }

    @Test
    void startDistanceDependsOnCastDistance() {
        assertEquals(40, ReelingSystem.calculateStartDistance(0.0), 0.001);
        assertEquals(85, ReelingSystem.calculateStartDistance(1.0), 0.001);

        // ค่าเกินช่วงต้องถูกบังคับให้อยู่ใน 0.0 - 1.0
        assertEquals(85, ReelingSystem.calculateStartDistance(5.0), 0.001);
    }

    @Test
    void pullingMovesFishCloserAndRaisesTension() {
        ReelingSystem reeling = new ReelingSystem(createCommonFish(), new ReelStats(), 0.5);
        double startDistance = reeling.getDistance();

        reeling.update(1.0, true);

        assertTrue(reeling.getDistance() < startDistance);
        assertTrue(reeling.getTension() > 0);
    }

    @Test
    void releasingLetsFishSwimAwayAndLowersTension() {
        ReelingSystem reeling = new ReelingSystem(createCommonFish(), new ReelStats(), 0.5);
        reeling.update(1.0, true);

        double distance = reeling.getDistance();
        double tension = reeling.getTension();

        reeling.update(0.5, false);

        assertTrue(reeling.getDistance() > distance);
        assertTrue(reeling.getTension() < tension);
    }

    @Test
    void nearCastCanBeCaughtByHolding() {
        ReelingSystem reeling = new ReelingSystem(createCommonFish(), new ReelStats(), 0.0);

        for (int i = 0; i < 60 * 10 && reeling.getState() == ReelState.REELING; i++) {
            reeling.update(FRAME, true);
        }

        assertEquals(ReelState.CAUGHT, reeling.getState());
    }

    @Test
    void holdingTooLongOnFarCastBreaksTheLine() {
        ReelingSystem reeling = new ReelingSystem(createCommonFish(), new ReelStats(), 1.0);

        for (int i = 0; i < 60 * 10 && reeling.getState() == ReelState.REELING; i++) {
            reeling.update(FRAME, true);
        }

        assertEquals(ReelState.LINE_BROKEN, reeling.getState());
    }

    @Test
    void neverPullingLetsTheFishEscape() {
        ReelingSystem reeling = new ReelingSystem(createCommonFish(), new ReelStats(), 0.5);

        for (int i = 0; i < 60 * 30 && reeling.getState() == ReelState.REELING; i++) {
            reeling.update(FRAME, false);
        }

        assertEquals(ReelState.ESCAPED, reeling.getState());
    }

    @Test
    void legendaryFishBreaksTheLineFasterThanCommonFish() {
        LegendaryFish legendary = new LegendaryFish("Golden Koi", 600, 1.0, 10.0);
        legendary.setWeight(1.0);

        double commonTime = timeUntilLineBreaks(createCommonFish());
        double legendaryTime = timeUntilLineBreaks(legendary);

        assertTrue(legendaryTime < commonTime);
    }

    @Test
    void strongerRodHoldsMoreTension() {
        ReelStats strongRod = new ReelStats();
        strongRod.setMaxTension(125);

        ReelingSystem normal = new ReelingSystem(createCommonFish(), new ReelStats(), 1.0);
        ReelingSystem strong = new ReelingSystem(createCommonFish(), strongRod, 1.0);

        // ดึงค้าง 5 วินาที: ความตึงขึ้นถึง 110
        normal.update(5.0, true);
        strong.update(5.0, true);

        assertEquals(ReelState.LINE_BROKEN, normal.getState());
        assertTrue(strong.getState() != ReelState.LINE_BROKEN);
    }

    @Test
    void legendaryFishRunsFartherAndIsHarderToReel() {
        LegendaryFish legendary = new LegendaryFish("Golden Koi", 600, 1.0, 10.0);
        legendary.setWeight(1.0);

        ReelingSystem common = new ReelingSystem(createCommonFish(), new ReelStats(), 0.0);
        ReelingSystem hard = new ReelingSystem(legendary, new ReelStats(), 0.0);

        // ปลาใหญ่พุ่งหนีตอนติดเบ็ด จึงเริ่มไกลกว่า
        assertTrue(hard.getStartDistance() > common.getStartDistance());

        // ดึง 1 วินาทีเท่ากัน ปลาธรรมดาเข้ามาได้มากกว่า
        common.update(1.0, true);
        hard.update(1.0, true);

        double commonPulled = common.getStartDistance() - common.getDistance();
        double hardPulled = hard.getStartDistance() - hard.getDistance();
        assertTrue(hardPulled < commonPulled);
    }

    private double timeUntilLineBreaks(Fish fish) {
        ReelingSystem reeling = new ReelingSystem(fish, new ReelStats(), 1.0);
        double time = 0;

        while (reeling.getState() == ReelState.REELING && time < 20) {
            reeling.update(FRAME, true);
            time += FRAME;
        }
        return time;
    }
}
