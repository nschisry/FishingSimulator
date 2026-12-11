import data.FishData;
import model.catchitem.Fish;
import model.FishCollection;
import model.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบสมุดสะสมปลาและรางวัล
 */
public class FishCollectionTest {

    private Fish createFish(String name, double weight) {
        Fish fish = FishData.createFish(name);
        fish.setWeight(weight);
        return fish;
    }

    @Test
    void recordsNewSpeciesOnlyOnce() {
        FishCollection collection = new FishCollection();

        assertTrue(collection.record(createFish("Carp", 2.0)));
        assertFalse(collection.record(createFish("Carp", 5.0)));

        assertEquals(1, collection.getDiscoveredCount());
        assertEquals(2, collection.getCaughtCount("Carp"));
        assertEquals(5.0, collection.getBestWeight("Carp"), 0.001);
    }

    @Test
    void givesRewardWhenFiveSpeciesDiscovered() {
        Player player = new Player();
        int startCoins = player.getCoins();

        String[] names = {"Bluegill", "Bass", "Carp", "Catfish"};
        for (String name : names) {
            assertEquals(0, player.catchFish(createFish(name, 1.0)));
        }

        // ชนิดที่ 5 ได้รางวัล 100 (ปรับสมดุลเงิน เดิม 200)
        assertEquals(100, player.catchFish(createFish("Salmon", 3.0)));
        assertEquals(startCoins + 100, player.getCoins());

        // จับซ้ำไม่ได้รางวัลอีก
        assertEquals(0, player.catchFish(createFish("Salmon", 3.0)));
        assertEquals(10, player.getCollection().getNextMilestone());
    }

    @Test
    void fishDataHasFortySpecies() {
        // แม่น้ำ 20 + ทะเล 20 (เดิม 20 ชนิด ก่อนมีแผนที่ทะเล)
        assertEquals(40, FishData.getTotalSpecies());
        assertEquals("Legendary", FishData.createFish("Sea Dragon").getRarity());
        assertEquals(null, FishData.createFish("Unknown Fish"));
    }

    @Test
    void recordsShinySpecies() {
        FishCollection collection = new FishCollection();

        Fish shiny = createFish("Carp", 2.0);
        shiny.setShiny(true);

        collection.record(createFish("Bass", 1.0));   // ตัวปกติ
        collection.record(shiny);
        collection.record(shiny);                      // ได้ซ้ำ ไม่จดซ้ำ

        assertTrue(collection.hasShiny("Carp"));
        assertFalse(collection.hasShiny("Bass"));
        assertEquals(1, collection.getShinyCount());
    }
}
