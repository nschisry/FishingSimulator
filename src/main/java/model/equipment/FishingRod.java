package model.equipment;

import system.ReelStats;

/**
 * คันเบ็ด: รับความตึงได้มากขึ้น และเหวี่ยงได้ไกลขึ้น
 */
public class FishingRod extends Equipment {

    private static final double[] MAX_TENSION = {100, 104, 108, 116, 125};
    private static final double[] CAST_BONUS = {0, 20, 40, 60, 80};

    public FishingRod() {
        super("Fishing Rod");
    }

    @Override
    public void applyTo(ReelStats stats) {
        stats.setMaxTension(valueForLevel(MAX_TENSION));
        stats.setCastBonus(valueForLevel(CAST_BONUS));
    }

    @Override
    public String getEffectText() {
        return "Max Tension: " + (int) valueForLevel(MAX_TENSION)
                + "  Cast: +" + (int) valueForLevel(CAST_BONUS);
    }
}
