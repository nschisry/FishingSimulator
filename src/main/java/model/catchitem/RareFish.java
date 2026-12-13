package model.catchitem;

/**
 * ปลาหายาก: กระชากแรงเป็นจังหวะ ทุก 3 วินาที จะกระชากแรงขึ้น 1.6 เท่า นาน 0.8 วินาที
 * ผู้เล่นจับจังหวะได้ ถ้าเห็นปลากระชากให้ปล่อยสายก่อน
 */
public class RareFish extends Fish {

    private static final double BASE_TENSION = 26;
    private static final double SURGE_INTERVAL = 3.0;
    private static final double SURGE_DURATION = 0.8;
    private static final double SURGE_MULTIPLIER = 1.6;

    public RareFish(String name, int sellPrice, double minWeight, double maxWeight) {
        super(name, "Rare", sellPrice, minWeight, maxWeight);
    }

    @Override
    public double getTensionRate(double time) {
        if (isStruggling(time)) {
            return BASE_TENSION * SURGE_MULTIPLIER;
        }
        return BASE_TENSION;
    }

    @Override
    public double getEscapeSpeed() {
        return 7;
    }

    /** ช่วงท้ายของทุก ๆ 3 วินาที คือช่วงที่ปลากระชาก */
    @Override
    public boolean isStruggling(double time) {
        double timeInCycle = time % SURGE_INTERVAL;
        return timeInCycle >= SURGE_INTERVAL - SURGE_DURATION;
    }

    @Override
    public double getReelFactor() {
        return 0.9;
    }

    @Override
    public double getRunDistance() {
        return 8;
    }

    @Override
    public Fish copy() {
        return new RareFish(getName(), getBasePrice(), getMinWeight(), getMaxWeight());
    }
}
