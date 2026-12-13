package model.catchitem;

/**
 * ปลาระดับ Epic: แรงดิ้นขึ้นลงเป็นคลื่น ระหว่าง 20 ถึง 40
 * ใช้ฟังก์ชัน sin ทำให้แรงค่อย ๆ เพิ่มแล้วค่อย ๆ ลด
 */
public class EpicFish extends Fish {

    private static final double BASE_TENSION = 30;
    private static final double WAVE_SIZE = 10;
    private static final double WAVE_SPEED = 2.0;

    public EpicFish(String name, int sellPrice, double minWeight, double maxWeight) {
        super(name, "Epic", sellPrice, minWeight, maxWeight);
    }

    @Override
    public double getTensionRate(double time) {
        return BASE_TENSION + WAVE_SIZE * Math.sin(time * WAVE_SPEED);
    }

    @Override
    public double getEscapeSpeed() {
        return 7;
    }

    /** ช่วงที่คลื่นแรงใกล้จุดสูงสุด */
    @Override
    public boolean isStruggling(double time) {
        return Math.sin(time * WAVE_SPEED) > 0.7;
    }

    @Override
    public double getReelFactor() {
        return 0.85;
    }

    @Override
    public double getRunDistance() {
        return 10;
    }

    @Override
    public Fish copy() {
        return new EpicFish(getName(), getBasePrice(), getMinWeight(), getMaxWeight());
    }
}
