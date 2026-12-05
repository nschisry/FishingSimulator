import org.junit.jupiter.api.Test;
import system.Camera;
import system.WorldLayout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบกล้องที่เลื่อนตามตัวละคร (โลก 2400 x 1500)
 */
public class CameraTest {

    private Camera createCamera() {
        return new Camera(WorldLayout.WORLD_WIDTH, WorldLayout.WORLD_HEIGHT);
    }

    @Test
    void playerIsInCenterOfScreenInMiddleOfWorld() {
        Camera camera = createCamera();

        // จอ 1280 x 720 ตัวละครยืนกลางแผนที่
        camera.follow(1200, 750, 1280, 720);

        assertEquals(1200 - 640, camera.getX(), 0.001);
        assertEquals(750 - 360, camera.getY(), 0.001);

        // บนจอ ตัวละครอยู่กลางจอพอดี
        assertEquals(640, camera.toScreenX(1200), 0.001);
        assertEquals(360, camera.toScreenY(750), 0.001);
    }

    @Test
    void cameraStopsAtTopLeftEdgeOfWorld() {
        Camera camera = createCamera();

        camera.follow(100, 50, 1280, 720);

        // ไม่เลื่อนออกไปนอกโลก (ค่าติดลบ)
        assertEquals(0, camera.getX(), 0.001);
        assertEquals(0, camera.getY(), 0.001);
    }

    @Test
    void cameraStopsAtBottomRightEdgeOfWorld() {
        Camera camera = createCamera();

        camera.follow(2390, 1490, 1920, 1080);

        // มุมขวาล่างของจอ = มุมขวาล่างของโลกพอดี
        assertEquals(2400 - 1920, camera.getX(), 0.001);
        assertEquals(1500 - 1080, camera.getY(), 0.001);
    }

    @Test
    void worldIsCenteredWhenScreenIsBiggerThanWorld() {
        Camera camera = createCamera();

        // จอ 3000 x 1800 ใหญ่กว่าโลกทั้งสองแกน
        camera.follow(1200, 750, 3000, 1800);

        assertEquals(-300, camera.getX(), 0.001);
        assertEquals(-150, camera.getY(), 0.001);
    }

    @Test
    void playerIsAlwaysOnScreenAt720pAnd1080p() {
        double[][] screens = {{1280, 720}, {1920, 1080}};

        for (double[] screen : screens) {
            Camera camera = createCamera();

            // เดินไปทั่วแผนที่ทุก ๆ 50 พิกเซล
            for (double x = 30; x <= 2370; x += 50) {
                for (double y = 40; y <= 1160; y += 50) {
                    camera.follow(x, y, screen[0], screen[1]);

                    double screenX = camera.toScreenX(x);
                    double screenY = camera.toScreenY(y);

                    assertTrue(screenX >= 0 && screenX <= screen[0]);
                    assertTrue(screenY >= 0 && screenY <= screen[1]);

                    // กล้องไม่เคยเห็นนอกโลก
                    assertTrue(camera.getX() >= 0);
                    assertTrue(camera.getX() + screen[0] <= WorldLayout.WORLD_WIDTH);
                    assertTrue(camera.getY() >= 0);
                    assertTrue(camera.getY() + screen[1] <= WorldLayout.WORLD_HEIGHT);
                }
            }
        }
    }
}
