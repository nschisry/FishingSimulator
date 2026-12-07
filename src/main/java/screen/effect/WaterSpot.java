package screen.effect;

/**
 * คลาสแม่ของ "จุดในน้ำที่ทุ่นตกลงไปได้" (abstract)
 * - BubbleSpot   จุดฟองน้ำ: ได้ปลาหายากขึ้น
 * - GlowSpot     จุดแสงเรืองตอนหมอก: ได้ปลาเรืองแสงแน่นอน
 * - BossShadow   เงาบอส: ได้สู้กับบอส (KrakenShadow สืบทอดต่ออีกชั้น)
 *
 * ทั้ง 3 แบบเหมือนกันตรงที่ วาดบนผิวน้ำ / เช็กว่าทุ่นตกในวงกลมไหม / ใช้แล้วหายไป
 * จึงเขียนไว้ที่นี่ที่เดียว (เดิมเขียนซ้ำ 3 คลาส) ส่วนหน้าตาแต่ละแบบ คลาสลูก override draw() เอง
 */
public abstract class WaterSpot extends Effect {

    // รัศมีที่นับว่าทุ่นตกในจุดนี้
    private final double radius;

    /**
     * @param x        จุดกลาง (พิกัดโลก)
     * @param y        จุดกลาง แกน y
     * @param lifetime อยู่นานกี่วินาที
     * @param radius   รัศมีที่นับว่าทุ่นตกในจุดนี้
     */
    public WaterSpot(double x, double y, double lifetime, double radius) {
        super(x, y, lifetime);
        this.radius = radius;
    }

    /** วาดบนผิวน้ำ (ใต้ตัวละครและทุ่น) */
    @Override
    public boolean isGroundLayer() {
        return true;
    }

    /** จุดกลางตอนนี้ แกน x (จุดที่ขยับได้ เช่น เงาบอสที่ว่ายวน ให้ override) */
    protected double getCenterX() {
        return x;
    }

    /** จุดกลางตอนนี้ แกน y */
    protected double getCenterY() {
        return y;
    }

    /** จุด (px, py) เช่น ตำแหน่งทุ่น อยู่ในวงนี้หรือไม่ */
    public boolean contains(double px, double py) {
        double dx = px - getCenterX();
        double dy = py - getCenterY();
        return Math.sqrt(dx * dx + dy * dy) <= radius;
    }

    /** ใช้จุดนี้ไปแล้ว (ทุ่นตกลงไป) ให้หายไปทันที */
    public void consume() {
        age = lifetime;
    }
}
