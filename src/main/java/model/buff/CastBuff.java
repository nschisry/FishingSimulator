package model.buff;

import system.ReelStats;

/**
 * บัฟจาก Fish Soup: เหวี่ยงเบ็ดได้ไกลขึ้น
 * ปรับค่าผ่าน applyTo แบบเดียวกับคันเบ็ด (FishingRod)
 */
public class CastBuff extends Buff {

    public static final String TYPE = "Cast";
    public static final String FOOD_NAME = "Fish Soup";

    // ระยะเหวี่ยงเพิ่ม (พิกเซล)
    public static final double CAST_BONUS = 40;

    public CastBuff(double seconds) {
        super(FOOD_NAME, seconds);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getDescription() {
        return "Cast distance +40";
    }

    @Override
    public void applyTo(ReelStats stats) {
        stats.setCastBonus(stats.getCastBonus() + CAST_BONUS);
    }
}
