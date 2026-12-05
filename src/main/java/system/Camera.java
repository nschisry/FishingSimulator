package system;

/**
 * กล้องที่เลื่อนตามตัวละคร
 *
 * โลกใหญ่กว่าหน้าจอ จอจึงเห็นได้แค่บางส่วน กล้องเก็บว่า "มุมซ้ายบนของจอ"
 * อยู่ตรงไหนในโลก (cameraX, cameraY) แล้วตอนวาดให้เลื่อนทั้งฉากด้วย
 * gc.translate(-cameraX, -cameraY)
 *
 * กติกา
 * 1. พยายามให้ตัวละครอยู่กลางจอ
 * 2. ไม่ให้กล้องเลยขอบโลก (จะได้ไม่เห็นพื้นที่ว่างนอกแผนที่)
 * 3. ถ้าจอใหญ่กว่าโลกในแกนไหน ให้จัดโลกไว้กลางจอในแกนนั้น (ค่ากล้องติดลบ)
 *
 * คลาสนี้ไม่ใช้ JavaFX จึงเขียน JUnit ได้
 */
public class Camera {

    private final double worldWidth;
    private final double worldHeight;

    // มุมซ้ายบนของจอ อยู่ตรงไหนในโลก
    private double x = 0;
    private double y = 0;

    /**
     * @param worldWidth  ความกว้างของโลก
     * @param worldHeight ความสูงของโลก
     */
    public Camera(double worldWidth, double worldHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    /**
     * เลื่อนกล้องให้ตัวละครอยู่กลางจอ (แต่ไม่เลยขอบโลก)
     *
     * @param targetX    ตำแหน่งตัวละครในโลก แกน x
     * @param targetY    ตำแหน่งตัวละครในโลก แกน y
     * @param viewWidth  ความกว้างของจอ
     * @param viewHeight ความสูงของจอ
     */
    public void follow(double targetX, double targetY, double viewWidth, double viewHeight) {
        x = clampAxis(targetX - viewWidth / 2, viewWidth, worldWidth);
        y = clampAxis(targetY - viewHeight / 2, viewHeight, worldHeight);
    }

    /**
     * จำกัดค่ากล้องในแกนเดียว
     *
     * @param wanted    ค่าที่อยากได้ (ให้ตัวละครอยู่กลางจอ)
     * @param viewSize  ขนาดจอในแกนนี้
     * @param worldSize ขนาดโลกในแกนนี้
     */
    private double clampAxis(double wanted, double viewSize, double worldSize) {
        // จอใหญ่กว่าโลก: จัดโลกไว้กลางจอ (ค่าติดลบ = โลกถูกเลื่อนไปทางขวา/ลง)
        if (viewSize >= worldSize) {
            return -(viewSize - worldSize) / 2;
        }

        // ไม่ให้เลยขอบซ้าย/บน (0) และขอบขวา/ล่าง (worldSize - viewSize)
        return Math.max(0, Math.min(worldSize - viewSize, wanted));
    }

    /** มุมซ้ายบนของจอในโลก แกน x */
    public double getX() {
        return x;
    }

    /** มุมซ้ายบนของจอในโลก แกน y */
    public double getY() {
        return y;
    }

    /** แปลงตำแหน่งในโลกเป็นตำแหน่งบนจอ แกน x */
    public double toScreenX(double worldX) {
        return worldX - x;
    }

    /** แปลงตำแหน่งในโลกเป็นตำแหน่งบนจอ แกน y */
    public double toScreenY(double worldY) {
        return worldY - y;
    }
}
