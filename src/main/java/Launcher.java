/**
 * จุดเริ่มโปรแกรมสำหรับไฟล์ JAR
 *
 * ถ้าใช้ Main (ที่ extends Application) เป็น Main-Class ของ JAR โดยตรง
 * Java จะขึ้น error "JavaFX runtime components are missing"
 * จึงต้องมีคลาสธรรมดาคลาสนี้มาเรียก Main อีกที
 */
public class Launcher {

    public static void main(String[] args) {
        Main.main(args);
    }
}
