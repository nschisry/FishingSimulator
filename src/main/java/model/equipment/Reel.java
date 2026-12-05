package model.equipment;

import system.ReelStats;

/**
 * รอก: ดึงปลาเข้าฝั่งได้เร็วขึ้น
 */
public class Reel extends Equipment {

    private static final double[] REEL_SPEED = {18, 19, 20.5, 23, 27};

    public Reel() {
        super("Reel");
    }

    @Override
    public void applyTo(ReelStats stats) {
        stats.setReelSpeed(valueForLevel(REEL_SPEED));
    }

    @Override
    public String getEffectText() {
        return "Reel Speed: " + (int) valueForLevel(REEL_SPEED);
    }
}
