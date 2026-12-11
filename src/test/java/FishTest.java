import model.catchitem.CommonFish;
import model.catchitem.EpicFish;
import model.catchitem.Fish;
import model.catchitem.RareFish;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบคลาสปลาและ Polymorphism
 */
public class FishTest {

    @Test
    void eachRarityHasItsOwnBehaviour() {
        Fish common = new CommonFish("Bass", 20, 0.5, 5.0);
        Fish rare = new RareFish("Tuna", 100, 5.0, 50.0);

        // ตัวแปรชนิด Fish เหมือนกัน แต่เรียกเมธอดแล้วได้ผลต่างกัน
        assertEquals(22, common.getTensionRate(0), 0.001);
        assertEquals(26, rare.getTensionRate(0), 0.001);
        assertTrue(rare.getEscapeSpeed() > common.getEscapeSpeed());
    }

    @Test
    void rareFishSurgesAtTheEndOfEachCycle() {
        Fish rare = new RareFish("Tuna", 100, 5.0, 50.0);

        assertFalse(rare.isStruggling(1.0));
        assertTrue(rare.isStruggling(2.5));
        assertTrue(rare.getTensionRate(2.5) > rare.getTensionRate(1.0));
    }

    @Test
    void epicFishPullChangesLikeAWave() {
        Fish epic = new EpicFish("Sturgeon", 200, 10.0, 100.0);

        double low = epic.getTensionRate(Math.PI * 1.5 / 2.0);
        double high = epic.getTensionRate(Math.PI * 0.5 / 2.0);

        assertEquals(20, low, 0.01);
        assertEquals(40, high, 0.01);
    }

    @Test
    void heavierFishPullsHarderAndSellsForMore() {
        Fish light = new CommonFish("Bass", 20, 0.5, 5.0);
        Fish heavy = new CommonFish("Bass", 20, 0.5, 5.0);
        light.setWeight(0.5);
        heavy.setWeight(5.0);

        assertEquals(1.0, light.getWeightFactor(), 0.001);
        assertEquals(1.2, heavy.getWeightFactor(), 0.001);

        assertEquals(14, light.getSellPrice());   // 20 x 0.7
        assertEquals(26, heavy.getSellPrice());   // 20 x 1.3
    }

    @Test
    void copyCreatesTheSameKindOfFish() {
        Fish original = new RareFish("Tuna", 100, 5.0, 50.0);
        Fish copy = original.copy();

        assertTrue(copy instanceof RareFish);
        assertEquals("Tuna", copy.getName());
        assertEquals("Rare", copy.getRarity());
        assertFalse(copy == original);
    }

    @Test
    void shinyFishSellsForSamePrice() {
        Fish normal = new CommonFish("Bass", 40, 0.5, 5.0);
        Fish shiny = new CommonFish("Bass", 40, 0.5, 5.0);
        normal.setWeight(3.0);
        shiny.setWeight(3.0);
        shiny.setShiny(true);

        // ตัวเรืองแสงมีไว้สะสม ไม่ได้ขายแพงขึ้น
        assertTrue(shiny.isShiny());
        assertEquals(normal.getSellPrice(), shiny.getSellPrice());
    }

    @Test
    void copyIsNeverShiny() {
        Fish shiny = new CommonFish("Bass", 40, 0.5, 5.0);
        shiny.setShiny(true);

        // copy() ใช้สร้างปลาตัวใหม่จากต้นแบบ ต้องเริ่มเป็นตัวปกติ
        assertFalse(shiny.copy().isShiny());
    }
}
