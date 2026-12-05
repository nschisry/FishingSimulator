import model.Player;
import org.junit.jupiter.api.Test;
import system.WormDigging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบการขุดไส้เดือนที่กองดิน
 */
public class WormDiggingTest {

    @Test
    void digGivesOneToThreeBasicBait() {
        Player player = new Player();
        WormDigging digging = new WormDigging();
        int before = player.findBait("Basic Bait").getQuantity();

        int amount = digging.dig(player);

        assertTrue(amount >= 1 && amount <= 3);
        assertEquals(before + amount, player.findBait("Basic Bait").getQuantity());
    }

    @Test
    void cannotDigAgainDuringCooldown() {
        Player player = new Player();
        WormDigging digging = new WormDigging();

        digging.dig(player);
        int before = player.findBait("Basic Bait").getQuantity();

        assertFalse(digging.canDig());
        assertEquals(0, digging.dig(player));
        assertEquals(before, player.findBait("Basic Bait").getQuantity());
    }

    @Test
    void canDigAgainAfterCooldown() {
        Player player = new Player();
        WormDigging digging = new WormDigging();

        digging.dig(player);
        digging.update(WormDigging.COOLDOWN);

        assertTrue(digging.canDig());
        assertTrue(digging.dig(player) > 0);
    }
}
