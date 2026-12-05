package system;

/**
 * นาฬิกาในเกม
 *
 * 1 ชั่วโมงในเกม = 20 วินาทีจริง (1 วันในเกม = 8 นาทีจริง)
 * กลางคืน คือ 19:00 - 05:00
 */
public class GameClock {

    public static final double SECONDS_PER_HOUR = 20;

    private static final int NIGHT_START = 19;
    private static final int NIGHT_END = 5;
    private static final double MAX_DARKNESS = 0.55;

    private int day = 1;
    private double hour = 8.0;   // เริ่มเกม 08:00

    /** เดินเวลาไปตามเวลาจริงที่ผ่านไป (วินาที) */
    public void update(double deltaTime) {
        hour += deltaTime / SECONDS_PER_HOUR;

        while (hour >= 24) {
            hour -= 24;
            day++;
        }
    }

    public int getDay() {
        return day;
    }

    public double getHour() {
        return hour;
    }

    /** ตั้งเวลา (ใช้ตอนโหลดเซฟ และ Demo Mode) */
    public void setTime(int day, double hour) {
        this.day = Math.max(1, day);
        this.hour = Math.max(0, Math.min(23.99, hour));
    }

    /**
     * ข้ามเวลาไปถึงชั่วโมงที่กำหนด (ใช้ตอนนอนที่กองไฟ)
     * ถ้าชั่วโมงนั้นผ่านไปแล้วในวันนี้ จะข้ามไปวันถัดไป
     */
    public void skipTo(double targetHour) {
        if (targetHour <= hour) {
            day++;
        }
        hour = Math.max(0, Math.min(23.99, targetHour));
    }

    public boolean isNight() {
        return hour >= NIGHT_START || hour < NIGHT_END;
    }

    /**
     * ความมืดของฉาก 0.0 (สว่าง) ถึง 0.55 (มืดสุด)
     * ค่อย ๆ มืดลงช่วง 17:00-19:00 และค่อย ๆ สว่างช่วง 05:00-07:00
     */
    public double getDarkness() {
        if (hour >= 7 && hour < 17) {
            return 0;
        }
        if (hour >= 17 && hour < NIGHT_START) {
            return MAX_DARKNESS * (hour - 17) / 2.0;
        }
        if (hour >= NIGHT_END && hour < 7) {
            return MAX_DARKNESS * (1 - (hour - NIGHT_END) / 2.0);
        }
        return MAX_DARKNESS;
    }

    /** ข้อความเวลา เช่น "Day 2  21:40" */
    public String getTimeText() {
        int h = (int) hour;
        int m = (int) ((hour - h) * 60);
        return String.format("Day %d  %02d:%02d", day, h, m);
    }
}
