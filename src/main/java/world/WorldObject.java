package world;

import javafx.scene.canvas.GraphicsContext;

/**
 * คลาสแม่ของสิ่งก่อสร้างในโลกเกม (ร้านค้า บอร์ด กองไฟ ตู้ปลา กองดิน)
 *
 * ทุกชิ้นมีตำแหน่ง ขนาดฐาน และเดินทะลุไม่ได้
 * ตำแหน่งเป็นพิกัดในโลก (โลกขนาดคงที่ 2400 x 1500 ดู system/WorldLayout)
 * จึงอยู่ที่เดิมเสมอ ไม่ว่าหน้าต่างจะใหญ่หรือเล็ก (กล้องเป็นคนเลื่อนภาพ)
 */
public abstract class WorldObject {

    protected final double x;      // กึ่งกลางด้านล่าง (ตรงพื้น) พิกัดในโลก
    protected final double y;
    protected final double width;  // ความกว้างฐาน
    protected final double depth;  // ความลึกฐาน (ส่วนที่เดินชน)

    /**
     * @param x     ตำแหน่งในโลก แกน x (กึ่งกลางฐาน)
     * @param y     ตำแหน่งในโลก แกน y (ขอบล่างของฐาน ตรงพื้น)
     * @param width ความกว้างฐาน
     * @param depth ความลึกฐาน (ส่วนที่เดินชน)
     */
    public WorldObject(double x, double y, double width, double depth) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.depth = depth;
    }

    /** เท้าของผู้เล่นที่ (px, py) ชนฐานของสิ่งนี้หรือไม่ */
    public boolean blocks(double px, double py) {
        return px > x - width / 2 - 8
                && px < x + width / 2 + 8
                && py > y - depth
                && py < y + 4;
    }

    /**
     * ผู้เล่นยืนอยู่ในวงกลมรัศมีนี้รอบสิ่งก่อสร้างไหม
     * ใช้ร่วมกันในคลาสลูกที่เช็กระยะกด E เป็นวงกลม (ต่างกันแค่รัศมี)
     *
     * @param px     ตำแหน่งผู้เล่น แกน x
     * @param py     ตำแหน่งเท้าผู้เล่น แกน y
     * @param radius รัศมี (พิกเซล)
     */
    protected boolean isWithin(double px, double py, double radius) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) < radius;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /**
     * อัปเดตทุกเฟรม (เช่น นับเวลาคูลดาวน์)
     * ค่าเริ่มต้นคือไม่ทำอะไร ชิ้นที่ต้องนับเวลาให้ override เอง
     */
    public void update(double deltaTime) {
        // ไม่มีอะไรต้องอัปเดต
    }

    /**
     * แสงไฟตอนกลางคืน (วาดทับความมืด)
     * ค่าเริ่มต้นคือไม่มีไฟ สิ่งก่อสร้างที่มีไฟให้ override เอง
     *
     * @param darkness ความมืดของฉาก 0.0 - 0.55
     */
    public void drawNightLight(GraphicsContext gc, double darkness) {
        // ไม่มีไฟ
    }

    /** แต่ละสิ่งก่อสร้างวาดหน้าตาของตัวเอง */
    public abstract void draw(GraphicsContext gc, double time);
}
