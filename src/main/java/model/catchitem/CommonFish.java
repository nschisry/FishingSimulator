package model.catchitem;

/**
 * ปลาธรรมดา: ดิ้นเบาและสม่ำเสมอ ดึงง่าย
 */
public class CommonFish extends Fish {

    public CommonFish(String name, int sellPrice, double minWeight, double maxWeight) {
        super(name, "Common", sellPrice, minWeight, maxWeight);
    }

    @Override
    public double getTensionRate(double time) {
        return 22;
    }

    @Override
    public double getEscapeSpeed() {
        return 6;
    }

    @Override
    public double getReelFactor() {
        return 1.0;
    }

    @Override
    public double getRunDistance() {
        return 0;
    }

    @Override
    public Fish copy() {
        return new CommonFish(getName(), getBasePrice(), getMinWeight(), getMaxWeight());
    }
}
