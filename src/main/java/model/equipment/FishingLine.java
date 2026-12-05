package model.equipment;

import system.ReelStats;

/**
 * สายเบ็ด: ความตึงลดลงเร็วขึ้นตอนปล่อยสาย
 */
public class FishingLine extends Equipment {

    private static final double[] RECOVERY_RATE = {20, 21.5, 23, 27, 32};

    public FishingLine() {
        super("Fishing Line");
    }

    @Override
    public void applyTo(ReelStats stats) {
        stats.setRecoveryRate(valueForLevel(RECOVERY_RATE));
    }

    @Override
    public String getEffectText() {
        return "Tension Recovery: " + (int) valueForLevel(RECOVERY_RATE);
    }
}
