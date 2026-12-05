package model.buff;

/**
 * บัฟจาก Grilled Fish: ปลากินเหยื่อเร็วขึ้น 30%
 */
public class BiteSpeedBuff extends Buff {

    public static final String TYPE = "BiteSpeed";
    public static final String FOOD_NAME = "Grilled Fish";

    // รอปลาเหลือ 70% ของเวลาปกติ
    private static final double WAIT_MULTIPLIER = 0.7;

    public BiteSpeedBuff(double seconds) {
        super(FOOD_NAME, seconds);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getDescription() {
        return "Fish bite 30% faster";
    }

    @Override
    public double getWaitMultiplier() {
        return WAIT_MULTIPLIER;
    }
}
