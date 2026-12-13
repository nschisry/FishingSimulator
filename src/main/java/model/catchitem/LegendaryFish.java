package model.catchitem;

import java.util.Random;

/**
 * ปลาในตำนาน: กระชากแบบสุ่ม เดาจังหวะไม่ได้
 * ทุก ๆ 1 วินาที มีโอกาส 20% ที่ปลาจะกระชากแรงขึ้น 1.8 เท่า นาน 1 วินาที
 */
public class LegendaryFish extends Fish {

    private static final double BASE_TENSION = 28;
    private static final double SURGE_CHANCE = 0.2;
    private static final double SURGE_DURATION = 1.0;
    private static final double SURGE_MULTIPLIER = 1.8;

    private final Random random;
    private double nextCheckTime = 1.0;
    private double surgeEndTime = 0;

    public LegendaryFish(String name, int sellPrice, double minWeight, double maxWeight) {
        super(name, "Legendary", sellPrice, minWeight, maxWeight);
        this.random = new Random();
    }

    @Override
    public double getTensionRate(double time) {
        // ทุก ๆ 1 วินาที สุ่มว่าจะกระชากไหม
        while (time >= nextCheckTime) {
            if (random.nextDouble() < SURGE_CHANCE) {
                surgeEndTime = nextCheckTime + SURGE_DURATION;
            }
            nextCheckTime += 1.0;
        }

        if (isStruggling(time)) {
            return BASE_TENSION * SURGE_MULTIPLIER;
        }
        return BASE_TENSION;
    }

    @Override
    public double getEscapeSpeed() {
        return 8;
    }

    @Override
    public boolean isStruggling(double time) {
        return time < surgeEndTime;
    }

    @Override
    public double getReelFactor() {
        return 0.8;
    }

    @Override
    public double getRunDistance() {
        return 12;
    }

    @Override
    public Fish copy() {
        return new LegendaryFish(getName(), getBasePrice(), getMinWeight(), getMaxWeight());
    }
}
