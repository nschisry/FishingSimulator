package model.buff;

/**
 * บัฟจาก Seaweed Snack: ได้ขยะน้อยลงครึ่งหนึ่ง
 */
public class JunkGuardBuff extends Buff {

    public static final String TYPE = "JunkGuard";
    public static final String FOOD_NAME = "Seaweed Snack";

    // โอกาสได้ขยะ x0.5
    private static final double JUNK_MULTIPLIER = 0.5;

    public JunkGuardBuff(double seconds) {
        super(FOOD_NAME, seconds);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getDescription() {
        return "Half as much junk";
    }

    @Override
    public double getJunkMultiplier() {
        return JUNK_MULTIPLIER;
    }
}
