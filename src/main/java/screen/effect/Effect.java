package screen.effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * คลาสแม่ของเอฟเฟกต์ภาพทั้งหมดในเกม (น้ำกระเซ็น วงคลื่น ข้อความลอย)
 * ทุกเอฟเฟกต์มีตำแหน่ง อายุ และเวลาที่จะหายไป
 * คลาสลูกต้องกำหนดวิธีวาดตัวเองผ่านเมธอด draw()
 */
public abstract class Effect {

    protected double x;
    protected double y;
    protected double age = 0;
    protected final double lifetime;

    public Effect(double x, double y, double lifetime) {
        this.x = x;
        this.y = y;
        this.lifetime = lifetime;
    }

    /** อัปเดตอายุของเอฟเฟกต์ คลาสลูก override onUpdate() เพื่อเพิ่มการเคลื่อนที่ */
    public void update(double deltaTime) {
        age += deltaTime;
        onUpdate(deltaTime);
    }

    protected void onUpdate(double deltaTime) {
        // ค่าเริ่มต้น: ไม่เคลื่อนที่
    }

    public boolean isAlive() {
        return age < lifetime;
    }

    /** ความคืบหน้า 0.0 (เพิ่งเกิด) ถึง 1.0 (กำลังจะหายไป) */
    protected double getProgress() {
        return Math.min(1.0, age / lifetime);
    }

    /** true = วาดบนผิวน้ำ (ใต้ตัวละครและทุ่น) */
    public boolean isGroundLayer() {
        return false;
    }

    public abstract void draw(GraphicsContext gc);
}
