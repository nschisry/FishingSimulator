package system;

import model.catchitem.CatchItem;

/**
 * กลไกการดึงปลา (Java ล้วน ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้)
 *
 * - กดค้าง: ปลาเข้าใกล้ตามความเร็วรอก แต่สายตึงขึ้นตามแรงดิ้นของปลา
 * - ปล่อย:  สายหายตึงตามคุณภาพสายเบ็ด แต่ปลาว่ายหนีออกไป
 *
 * ระยะ 0% = ปลาถึงฝั่ง (จับได้)
 * ระยะ 100% = ปลาหนี
 * ความตึงถึงค่าสูงสุดของคันเบ็ด = สายขาด
 */
public class ReelingSystem {

    private static final double MIN_START_DISTANCE = 40;
    private static final double MAX_START_DISTANCE = 85;

    // ของที่ติดเบ็ด: ปลา ขยะ หรือหีบสมบัติ (ทุกแบบเป็น CatchItem จึงใช้สูตรเดียวกันได้)
    private final CatchItem fish;
    private final ReelStats stats;

    private final double startDistance;
    private double distance;
    private double tension;
    private double time;
    private ReelState state;

    /**
     * @param fish      ของที่ติดเบ็ด (ปลา ขยะ หรือหีบ)
     * @param stats     ค่าสถานะจากอุปกรณ์ของผู้เล่น
     * @param castRatio ระยะเหวี่ยง 0.0 (ใกล้) ถึง 1.0 (ไกลสุด)
     */
    public ReelingSystem(CatchItem fish, ReelStats stats, double castRatio) {
        this.fish = fish;
        this.stats = stats;
        // ระยะเริ่ม = ระยะที่เหวี่ยง + ระยะที่ปลาพุ่งหนีตอนติดเบ็ด (ไม่เกิน 90%)
        this.startDistance = Math.min(90, calculateStartDistance(castRatio) + fish.getRunDistance());
        this.distance = startDistance;
        this.tension = 0;
        this.time = 0;
        this.state = ReelState.REELING;
    }

    /** เหวี่ยงใกล้ = ปลาเริ่มที่ 40%, เหวี่ยงไกลสุด = ปลาเริ่มที่ 85% */
    public static double calculateStartDistance(double castRatio) {
        castRatio = Math.max(0.0, Math.min(1.0, castRatio));
        return MIN_START_DISTANCE + castRatio * (MAX_START_DISTANCE - MIN_START_DISTANCE);
    }

    /**
     * อัปเดตทุกเฟรม
     *
     * @param deltaTime เวลาที่ผ่านไปจากเฟรมก่อน (วินาที)
     * @param pulling   ผู้เล่นกำลังกดดึงอยู่หรือไม่
     */
    public void update(double deltaTime, boolean pulling) {
        if (state != ReelState.REELING) {
            return;
        }

        time += deltaTime;

        if (pulling) {
            // ปลาแรง ต้านรอก ทำให้ดึงเข้าได้ช้าลง
            distance -= stats.getReelSpeed() * fish.getReelFactor() * deltaTime;

            // แรงดิ้นขึ้นกับชนิดปลา (Polymorphism) และน้ำหนักของปลา
            double fishPull = fish.getTensionRate(time) * fish.getWeightFactor();
            tension += fishPull * deltaTime;
        } else {
            distance += fish.getEscapeSpeed() * deltaTime;
            tension -= stats.getRecoveryRate() * deltaTime;
        }

        // ปลาบอสพุ่งหนีลากทุ่นกลับออกไป ไม่ว่าจะดึงอยู่หรือไม่ (ของอื่นคืนค่า 0 = ไม่มีผล)
        distance += fish.getPullBackSpeed(time) * deltaTime;

        distance = Math.max(0, Math.min(100, distance));
        tension = Math.max(0, Math.min(stats.getMaxTension(), tension));

        // ตรวจผลลัพธ์
        if (tension >= stats.getMaxTension()) {
            state = ReelState.LINE_BROKEN;
        } else if (distance >= 100) {
            state = ReelState.ESCAPED;
        } else if (distance <= 0) {
            state = ReelState.CAUGHT;
        }
    }

    public ReelState getState() {
        return state;
    }

    public double getDistance() {
        return distance;
    }

    public double getStartDistance() {
        return startDistance;
    }

    public double getTension() {
        return tension;
    }

    public double getMaxTension() {
        return stats.getMaxTension();
    }

    /** ความตึงเป็นเปอร์เซ็นต์ของค่าสูงสุด (ใช้กับแถบบนหน้าจอ) */
    public double getTensionPercent() {
        return tension / stats.getMaxTension() * 100;
    }

    public boolean isFishStruggling() {
        return fish.isStruggling(time);
    }
}
