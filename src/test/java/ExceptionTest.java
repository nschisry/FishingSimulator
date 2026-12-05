import exception.NotEnoughCoinsException;
import exception.OutOfBaitException;
import model.Bait;
import model.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * ทดสอบ Exception ของเกม
 */
public class ExceptionTest {

    @Test
    void spendingMoreThanYouHaveThrows() {
        Player player = new Player();   // เริ่มมี 500

        NotEnoughCoinsException e = assertThrows(NotEnoughCoinsException.class, () -> {
            player.spendCoins(800);
        });

        assertEquals(800, e.getNeeded());
        assertEquals(500, e.getHave());
        assertEquals("Not enough coins! Need 800, you have 500.", e.getMessage());

        // เงินต้องไม่ถูกหัก
        assertEquals(500, player.getCoins());
    }

    @Test
    void spendingCoinsReducesMoney() throws NotEnoughCoinsException {
        Player player = new Player();
        player.spendCoins(120);

        assertEquals(380, player.getCoins());
    }

    @Test
    void usingBaitWhenEmptyThrows() {
        Bait bait = new Bait("Quality Bait", 20, 2);   // เริ่มมี 0 ชิ้น

        OutOfBaitException e = assertThrows(OutOfBaitException.class, () -> {
            bait.useBait();
        });

        assertEquals("Quality Bait", e.getBaitName());
    }

    @Test
    void usingBaitReducesQuantity() throws OutOfBaitException {
        Bait bait = new Bait("Basic Bait", 5, 1);
        bait.addQuantity(2);

        bait.useBait();
        bait.useBait();

        assertEquals(0, bait.getQuantity());
        assertThrows(OutOfBaitException.class, () -> {
            bait.useBait();
        });
    }

    @Test
    void bareHookNeverRunsOut() throws OutOfBaitException {
        Bait bareHook = new Bait("Bare Hook", 0, 0);

        for (int i = 0; i < 10; i++) {
            bareHook.useBait();
        }

        assertEquals(0, bareHook.getQuantity());
    }
}
