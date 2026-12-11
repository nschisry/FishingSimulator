import model.Bait;
import model.catchitem.Kraken;
import model.map.RiverMap;
import model.map.SeaMap;
import org.junit.jupiter.api.Test;
import system.BossSpawner;
import system.FishingSystem;
import system.GameClock;
import system.Weather;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบสภาพอากาศ: ฝน / พายุ / หมอกยามเช้า
 */
public class WeatherTest {

    @Test
    void startsWithoutRain() {
        Weather weather = new Weather(new Random(1));

        assertFalse(weather.isRaining());
        assertEquals(0, weather.getRainStrength(), 0.001);
    }

    @Test
    void rainStopsAfterItsDuration() {
        Weather weather = new Weather(new Random(1));
        weather.startRain(10);

        assertTrue(weather.isRaining());

        weather.update(5);
        assertTrue(weather.isRaining());

        weather.update(6);
        assertFalse(weather.isRaining());
    }

    @Test
    void rainFadesInSlowly() {
        Weather weather = new Weather(new Random(1));
        weather.startRain(30);

        weather.update(1);
        double afterOneSecond = weather.getRainStrength();

        weather.update(2);
        double afterThreeSeconds = weather.getRainStrength();

        assertTrue(afterOneSecond > 0 && afterOneSecond < 1);
        assertEquals(1.0, afterThreeSeconds, 0.001);
    }

    @Test
    void itRainsSometimes() {
        Weather weather = new Weather(new Random(42));
        boolean rained = false;

        // จำลอง 30 นาที
        for (int i = 0; i < 30 * 60; i++) {
            weather.update(1);
            if (weather.isRaining()) {
                rained = true;
            }
        }

        assertTrue(rained);
    }

    // =================================
    // พายุ
    // =================================

    /** สุ่มอากาศหลายพันครั้ง: พายุ 10% ฝน 25% (พายุ : ฝน ≈ 2 : 5) */
    @Test
    void stormAndRainFollowTheirChances() {
        Weather weather = new Weather(new Random(42));
        int storms = 0;
        int rains = 0;
        String last = Weather.CLEAR;

        // จำลอง 200 ชั่วโมง ทีละ 1 วินาที
        for (int i = 0; i < 200 * 3600; i++) {
            weather.update(1);
            String type = weather.getType();
            if (!type.equals(last)) {
                if (type.equals(Weather.STORM)) {
                    storms++;
                } else if (type.equals(Weather.RAIN)) {
                    rains++;
                }
                last = type;
            }
        }

        double stormShare = storms / (double) (storms + rains);
        assertTrue(stormShare > 0.24 && stormShare < 0.33, "storm share " + stormShare);   // 10 / 35 = 0.286
    }

    @Test
    void stormCountsAsRain() {
        Weather weather = new Weather(new Random(1));
        weather.startStorm(30);

        assertTrue(weather.isStorm());
        assertTrue(weather.isRaining());          // พายุ = ฝนด้วย (Old Whiskers โผล่ได้, เสียงฝนดัง)
        assertTrue(Weather.isRainType(Weather.STORM));
        assertFalse(Weather.isRainType(Weather.FOG));

        weather.update(31);
        assertEquals(Weather.CLEAR, weather.getType());
    }

    /** เวลารอปลา: พายุ (×0.5) เร็วกว่าฝน (×0.6) เร็วกว่าปกติ */
    @Test
    void fishBiteFasterInStorm() {
        FishingSystem fishing = new FishingSystem(new Random(5));
        Bait bait = new Bait("Bare Hook", 0, 0);
        int clear = 0;
        int rain = 0;
        int storm = 0;

        for (int i = 0; i < 2000; i++) {
            clear += fishing.getWaitTime(bait, Weather.CLEAR);
            rain += fishing.getWaitTime(bait, Weather.RAIN);
            storm += fishing.getWaitTime(bait, Weather.STORM);
        }
        assertTrue(storm < rain && rain < clear);
        assertEquals(0.5, storm / (double) clear, 0.05);
    }

    // =================================
    // หมอกยามเช้า
    // =================================

    /** นาฬิกาเดินผ่าน 05:00 เองทีละนิด: เช้าที่มีหมอก ~35% และหมอกจางตอน 08:00-09:00 */
    @Test
    void fogComesOnAboutOneMorningInThree() {
        int foggyMornings = 0;

        for (int seed = 0; seed < 1000; seed++) {
            Weather weather = new Weather(new Random(seed));
            GameClock clock = new GameClock();
            clock.setTime(1, 4.5);

            boolean sawFog = false;
            // เดินจาก 04:30 ถึง 09:30 (5 ชม.เกม = 100 วิจริง)
            for (int i = 0; i < 1000; i++) {
                clock.update(0.1);
                weather.update(0.1, clock.getHour());
                if (weather.isFoggy()) {
                    sawFog = true;
                    assertTrue(clock.getHour() >= 5.0 && clock.getHour() < 9.0);
                }
            }
            if (sawFog) {
                foggyMornings++;
            }
            assertFalse(weather.isFoggy());    // 09:30 หมอกจางแล้ว
        }
        assertTrue(foggyMornings > 300 && foggyMornings < 400, "foggy " + foggyMornings);
    }

    /** นอนที่กองไฟข้ามรุ่งเช้า (เวลากระโดดจาก 02:00 ไป 06:00) = ไม่มีหมอก ฟาร์มหมอกด้วยการนอนไม่ได้ */
    @Test
    void sleepingPastDawnNeverBringsFog() {
        for (int seed = 0; seed < 300; seed++) {
            Weather weather = new Weather(new Random(seed));
            GameClock clock = new GameClock();
            clock.setTime(1, 2.0);
            weather.update(0.1, clock.getHour());

            clock.skipTo(6.0);
            for (int i = 0; i < 100; i++) {
                clock.update(0.1);
                weather.update(0.1, clock.getHour());
                assertFalse(weather.isFoggy());
            }
        }
    }

    @Test
    void sleepClearsFogAndStorm() {
        Weather weather = new Weather(new Random(1));
        weather.startFog(8.5);
        assertTrue(weather.isFoggy());
        assertFalse(weather.isRaining());

        weather.stopRain();
        assertEquals(Weather.CLEAR, weather.getType());

        weather.startStorm(40);
        weather.stopRain();
        assertEquals(Weather.CLEAR, weather.getType());
    }

    /** Kraken: พายุกลางคืนแล้วสุ่มไปแล้ว → หมอกเช้าวันถัดไปนับเป็นคืนเดียวกัน ไม่สุ่มซ้ำ */
    @Test
    void krakenRollsOnlyOnceForNightAndNextMorning() {
        BossSpawner spawner = new BossSpawner(new Kraken(), new Random(3));

        int night = BossSpawner.getNightNumber(1, 23.0);
        for (int i = 0; i < 200; i++) {
            spawner.update(0.1, true, Weather.STORM, night);
        }
        assertEquals(1, spawner.getRollCount());

        // เช้าวันที่ 2 ตอนหมอก (เลยเวลา cooldown แล้ว) = คืนที่ 1 เหมือนเดิม
        int morning = BossSpawner.getNightNumber(2, 6.0);
        assertEquals(night, morning);
        for (int i = 0; i < 3000; i++) {
            spawner.update(0.1, false, Weather.FOG, morning);
        }
        assertEquals(1, spawner.getRollCount());

        // ไม่เคยสุ่มคืนนั้น: หมอกตอนกลางวันก็สุ่มได้
        BossSpawner fresh = new BossSpawner(new Kraken(), new Random(3));
        for (int i = 0; i < 200; i++) {
            fresh.update(0.1, false, Weather.FOG, morning);
        }
        assertEquals(1, fresh.getRollCount());
    }

    // =================================
    // พายุเฉพาะทะเล
    // =================================

    @Test
    void onlyTheSeaHasStorms() {
        assertFalse(new RiverMap().hasStorms());
        assertTrue(new SeaMap().hasStorms());
    }

    /** แม่น้ำ: ไม่มีพายุเลย และฝนเกิดบ่อยเท่าฝน+พายุของทะเล (35% เท่าระบบเดิม) */
    @Test
    void riverGetsRainInsteadOfStorms() {
        Weather river = new Weather(new Random(42));
        river.setStormsAllowed(false);
        Weather sea = new Weather(new Random(42));

        int riverRains = 0;
        int seaRainsAndStorms = 0;
        String riverLast = Weather.CLEAR;
        String seaLast = Weather.CLEAR;

        // จำลอง 100 ชั่วโมง
        for (int i = 0; i < 100 * 3600; i++) {
            river.update(1);
            sea.update(1);

            assertFalse(river.isStorm());

            if (!river.getType().equals(riverLast)) {
                if (river.isRaining()) {
                    riverRains++;
                }
                riverLast = river.getType();
            }
            if (!sea.getType().equals(seaLast)) {
                if (sea.isRaining()) {
                    seaRainsAndStorms++;
                }
                seaLast = sea.getType();
            }
        }

        double ratio = riverRains / (double) seaRainsAndStorms;
        assertTrue(ratio > 0.9 && ratio < 1.1, "ratio " + ratio);
    }

    /** ล่องเรือจากทะเลตอนพายุมาแม่น้ำ: พายุกลายเป็นฝนธรรมดา */
    @Test
    void stormTurnsIntoRainAtTheRiver() {
        Weather weather = new Weather(new Random(1));
        weather.startStorm(40);

        weather.setStormsAllowed(false);
        assertEquals(Weather.RAIN, weather.getType());
        assertTrue(weather.isRaining());

        // ฝนยังตกต่อจนครบเวลาเดิม
        weather.update(30);
        assertTrue(weather.isRaining());
        weather.update(15);
        assertFalse(weather.isRaining());
    }
}
