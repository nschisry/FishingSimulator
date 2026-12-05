package model.buff;

/**
 * บัฟจาก Seafood Feast: ได้ปลาระดับ Rare ขึ้นไปบ่อยขึ้นเล็กน้อย
 */
public class LuckBuff extends Buff {

    public static final String TYPE = "Luck";
    public static final String FOOD_NAME = "Seafood Feast";

    // น้ำหนักโอกาสของ Rare, Epic, Legendary x1.3
    private static final double RARE_MULTIPLIER = 1.3;

    public LuckBuff(double seconds) {
        super(FOOD_NAME, seconds);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getDescription() {
        return "Rare fish appear more often";
    }

    @Override
    public double getRareMultiplier() {
        return RARE_MULTIPLIER;
    }
}
