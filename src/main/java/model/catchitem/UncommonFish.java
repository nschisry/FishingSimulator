package model.catchitem;

/**
 * ปลาไม่ธรรมดา: ดิ้นสม่ำเสมอ แต่แรงกว่าและว่ายเร็วกว่าปลาธรรมดา
 */
public class UncommonFish extends Fish {

    public UncommonFish(String name, int sellPrice, double minWeight, double maxWeight) {
        super(name, "Uncommon", sellPrice, minWeight, maxWeight);
    }

    @Override
    public double getTensionRate(double time) {
        return 24;
    }

    @Override
    public double getEscapeSpeed() {
        return 7;
    }

    @Override
    public double getReelFactor() {
        return 0.95;
    }

    @Override
    public double getRunDistance() {
        return 5;
    }

    @Override
    public Fish copy() {
        return new UncommonFish(getName(), getBasePrice(), getMinWeight(), getMaxWeight());
    }
}
