import org.junit.jupiter.api.Test;
import system.CatchCelebration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบกติกาการชูปลาตอนตกได้
 */
public class CatchCelebrationTest {

    @Test
    void showFishWhenCaught() {
        assertTrue(CatchCelebration.shouldShowFish(true));
    }

    @Test
    void doNotShowFishWhenEscaped() {
        assertFalse(CatchCelebration.shouldShowFish(false));
    }

    @Test
    void showTimeMatchesNextCastDelay() {
        // GameScreen รอ 3 วินาทีก่อนเหวี่ยงใหม่ ท่าชูปลาต้องนานเท่ากัน
        assertEquals(3.0, CatchCelebration.SHOW_SECONDS);
    }

    @Test
    void normalRaritiesHaveSameSparkles() {
        int common = CatchCelebration.getSparkleCount("Common");

        assertEquals(CatchCelebration.NORMAL_SPARKLES, common);
        assertEquals(common, CatchCelebration.getSparkleCount("Uncommon"));
        assertEquals(common, CatchCelebration.getSparkleCount("Rare"));
    }

    @Test
    void epicAndLegendaryHaveMoreSparkles() {
        int rare = CatchCelebration.getSparkleCount("Rare");
        int epic = CatchCelebration.getSparkleCount("Epic");
        int legendary = CatchCelebration.getSparkleCount("Legendary");

        assertTrue(epic > rare);
        assertTrue(legendary > epic);
    }

    @Test
    void shinyFishHasExtraSparkles() {
        int normal = CatchCelebration.getSparkleCount("Common", false);
        int shiny = CatchCelebration.getSparkleCount("Common", true);

        assertEquals(CatchCelebration.getSparkleCount("Common"), normal);
        assertEquals(normal + CatchCelebration.SHINY_BONUS_SPARKLES, shiny);
    }
}
