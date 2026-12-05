package model.buff;

import system.ReelStats;

/**
 * บัฟจาก Fish Steak: สายเบ็ดรับแรงตึงได้มากขึ้น 25% (สายขาดยากขึ้น ช่วยสู้บอส)
 * ปรับค่าผ่าน applyTo แบบเดียวกับสายเบ็ด (FishingLine)
 */
public class TensionBuff extends Buff {

    public static final String TYPE = "Tension";
    public static final String FOOD_NAME = "Fish Steak";

    // ความตึงสูงสุดก่อนสายขาด x1.25
    public static final double MAX_TENSION_MULTIPLIER = 1.25;

    public TensionBuff(double seconds) {
        super(FOOD_NAME, seconds);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getDescription() {
        return "Line holds 25% more tension";
    }

    @Override
    public void applyTo(ReelStats stats) {
        stats.setMaxTension(stats.getMaxTension() * MAX_TENSION_MULTIPLIER);
    }
}
