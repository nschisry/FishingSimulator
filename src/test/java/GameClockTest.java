import org.junit.jupiter.api.Test;
import system.GameClock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบนาฬิกาในเกม (กลางวัน / กลางคืน)
 */
public class GameClockTest {

    @Test
    void startsInTheMorning() {
        GameClock clock = new GameClock();

        assertEquals(1, clock.getDay());
        assertEquals(8.0, clock.getHour(), 0.001);
        assertFalse(clock.isNight());
        assertEquals("Day 1  08:00", clock.getTimeText());
    }

    @Test
    void twentySecondsIsOneHour() {
        GameClock clock = new GameClock();
        clock.update(20);

        assertEquals(9.0, clock.getHour(), 0.001);
    }

    @Test
    void nightIsFrom19To5() {
        GameClock clock = new GameClock();

        clock.setTime(1, 18.9);
        assertFalse(clock.isNight());

        clock.setTime(1, 19.0);
        assertTrue(clock.isNight());

        clock.setTime(1, 2.0);
        assertTrue(clock.isNight());

        clock.setTime(1, 5.0);
        assertFalse(clock.isNight());
    }

    @Test
    void newDayStartsAfterMidnight() {
        GameClock clock = new GameClock();
        clock.setTime(1, 23.5);

        clock.update(GameClock.SECONDS_PER_HOUR);   // +1 ชั่วโมง

        assertEquals(2, clock.getDay());
        assertEquals(0.5, clock.getHour(), 0.001);
    }

    @Test
    void sceneGetsDarkerInTheEvening() {
        GameClock clock = new GameClock();

        clock.setTime(1, 12);
        assertEquals(0, clock.getDarkness(), 0.001);

        clock.setTime(1, 18);
        double evening = clock.getDarkness();

        clock.setTime(1, 23);
        double night = clock.getDarkness();

        assertTrue(evening > 0);
        assertTrue(night > evening);
    }

    @Test
    void restUntilNightStaysOnSameDay() {
        GameClock clock = new GameClock();   // Day 1 08:00
        clock.skipTo(19.5);

        assertEquals(1, clock.getDay());
        assertEquals(19.5, clock.getHour(), 0.001);
        assertTrue(clock.isNight());
    }

    @Test
    void sleepUntilMorningGoesToNextDay() {
        GameClock clock = new GameClock();
        clock.setTime(1, 22.0);
        clock.skipTo(6.0);

        assertEquals(2, clock.getDay());
        assertEquals(6.0, clock.getHour(), 0.001);
        assertFalse(clock.isNight());
    }
}
