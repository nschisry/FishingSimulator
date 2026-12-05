package screen;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * ฉากหลังเคลื่อนไหวของหน้าเมนูหลัก
 * ท้องฟ้ายามเย็น ภูเขา เมฆลอย น้ำเป็นคลื่น ปลากระโดด และคนตกปลาบนท่าเรือ
 */
public class MenuBackground extends Canvas {

    private final AnimationTimer timer;
    private double time = 0;

    public MenuBackground() {
        super(800, 600);

        timer = new AnimationTimer() {
            private long lastTime = 0;

            @Override
            public void handle(long now) {
                if (lastTime == 0) {
                    lastTime = now;
                    return;
                }

                double deltaTime = Math.min(0.05, (now - lastTime) / 1_000_000_000.0);
                lastTime = now;
                time += deltaTime;

                draw();
            }
        };
    }

    public void start() {
        timer.start();
    }

    /** หยุดแอนิเมชันเมื่อออกจากหน้าเมนู เพื่อไม่ให้เปลืองเครื่อง */
    public void stop() {
        timer.stop();
    }

    private void draw() {
        GraphicsContext gc = getGraphicsContext2D();

        double w = getWidth();
        double h = getHeight();
        double horizon = h * 0.62;

        drawSky(gc, w, horizon);
        drawSun(gc, w, horizon);
        drawClouds(gc, w, h);
        drawHills(gc, w, horizon);
        drawWater(gc, w, h, horizon);
        drawJumpingFish(gc, w, horizon);
        drawDock(gc, w, h, horizon);
        drawBirds(gc, w, h);
    }

    /** ท้องฟ้าไล่สีเป็นแถบ ๆ แบบ Pixel Art */
    private void drawSky(GraphicsContext gc, double w, double horizon) {
        Color top = Color.web("#6EC6F0");
        Color bottom = Color.web("#FFE3A3");

        int bands = 10;
        double bandHeight = horizon / bands;

        for (int i = 0; i < bands; i++) {
            gc.setFill(top.interpolate(bottom, i / (double) (bands - 1)));
            gc.fillRect(0, i * bandHeight, w, bandHeight + 1);
        }
    }

    private void drawSun(GraphicsContext gc, double w, double horizon) {
        double x = w * 0.22;
        double y = horizon * 0.55;
        double glow = 6 + Math.sin(time * 1.5) * 3;

        gc.setFill(Color.rgb(255, 240, 180, 0.35));
        gc.fillOval(x - 60 - glow, y - 60 - glow, 120 + glow * 2, 120 + glow * 2);

        gc.setFill(Color.web("#FFF1B8"));
        gc.fillOval(x - 42, y - 42, 84, 84);
    }

    /** เมฆสี่เหลี่ยมก้อน ๆ ลอยจากซ้ายไปขวา */
    private void drawClouds(GraphicsContext gc, double w, double h) {
        for (int i = 0; i < 5; i++) {
            double speed = 8 + i * 3;
            double span = w + 300;
            double x = (time * speed + i * span / 5) % span - 150;
            double y = 40 + (i * 53) % (h * 0.3);

            gc.setFill(Color.rgb(255, 255, 255, 0.9));
            gc.fillRect(x, y, 110, 18);
            gc.fillRect(x + 18, y - 14, 60, 16);
            gc.fillRect(x + 40, y - 24, 30, 12);

            gc.setFill(Color.rgb(220, 235, 245, 0.9));
            gc.fillRect(x, y + 14, 110, 4);
        }
    }

    /** ภูเขา 2 ชั้น ชั้นหลังสีอ่อนกว่า */
    private void drawHills(GraphicsContext gc, double w, double horizon) {
        drawHillLayer(gc, w, horizon, 70, 0.006, Color.web("#8DBF8B"), 0);
        drawHillLayer(gc, w, horizon, 40, 0.011, Color.web("#5E9E5A"), 2);
    }

    private void drawHillLayer(GraphicsContext gc, double w, double horizon,
                               double amplitude, double frequency, Color color, double phase) {
        int steps = 60;
        double[] xs = new double[steps + 3];
        double[] ys = new double[steps + 3];

        for (int i = 0; i <= steps; i++) {
            double x = w * i / steps;
            xs[i] = x;
            ys[i] = horizon - amplitude * (0.6 + 0.4 * Math.sin(x * frequency + phase));
        }

        xs[steps + 1] = w;
        ys[steps + 1] = horizon;
        xs[steps + 2] = 0;
        ys[steps + 2] = horizon;

        gc.setFill(color);
        gc.fillPolygon(xs, ys, steps + 3);
    }

    private void drawWater(GraphicsContext gc, double w, double h, double horizon) {
        gc.setFill(Color.web("#4FB3D9"));
        gc.fillRect(0, horizon, w, h - horizon);

        gc.setFill(Color.web("#3393C2"));
        gc.fillRect(0, horizon + (h - horizon) * 0.5, w, (h - horizon) * 0.5);

        // ลายคลื่น
        gc.setFill(Color.rgb(170, 225, 245, 0.8));
        int row = 0;
        for (double y = horizon + 12; y < h; y += 22) {
            double direction = (row % 2 == 0) ? 1 : -1;
            double offset = ((time * 22 * direction) % 100 + 100) % 100;

            for (double x = -100; x < w + 100; x += 100) {
                gc.fillRect(x + offset + (row * 41) % 100, y, 24, 3);
            }
            row++;
        }

        // เงาสะท้อนแสงอาทิตย์บนน้ำ
        double sunX = w * 0.22;
        for (int i = 0; i < 8; i++) {
            double y = horizon + 8 + i * 12;
            double width = 60 - i * 5 + Math.sin(time * 3 + i) * 8;
            gc.setFill(Color.rgb(255, 245, 200, 0.55 - i * 0.05));
            gc.fillRect(sunX - width / 2, y, width, 4);
        }
    }

    /** ปลากระโดดขึ้นจากน้ำทุก ๆ 3 วินาที */
    private void drawJumpingFish(GraphicsContext gc, double w, double horizon) {
        double cycle = 3.0;
        double t = time % cycle;
        double jumpDuration = 1.0;

        if (t > jumpDuration) {
            return;
        }

        int jumpIndex = (int) (time / cycle);
        double startX = w * (0.35 + 0.1 * (jumpIndex % 4));
        double p = t / jumpDuration;

        double x = startX + p * 70;
        double baseY = horizon + 50;
        double y = baseY - Math.sin(Math.PI * p) * 70;

        // หมุนตัวปลาตามทิศทางที่กระโดด
        double angle = Math.toDegrees(Math.atan2(-Math.cos(Math.PI * p) * 70 * Math.PI, 70));

        gc.save();
        gc.translate(x, y);
        gc.rotate(angle);

        gc.setFill(Color.web("#FF9F43"));
        gc.fillOval(-14, -6, 28, 12);
        gc.fillPolygon(new double[]{-12, -22, -22}, new double[]{0, -7, 7}, 3);

        gc.setFill(Color.BLACK);
        gc.fillRect(7, -3, 3, 3);

        gc.restore();

        // น้ำกระเซ็นตอนขึ้นและตอนลง
        if (p < 0.15 || p > 0.85) {
            double splashX = p < 0.15 ? startX : startX + 70;
            gc.setFill(Color.rgb(230, 248, 255, 0.9));
            for (int i = -2; i <= 2; i++) {
                gc.fillRect(splashX + i * 6, baseY - 12 + Math.abs(i) * 2, 4, 4);
            }
        }
    }

    /** ท่าเรือและคนตกปลาด้านขวา */
    private void drawDock(GraphicsContext gc, double w, double h, double horizon) {
        double dockY = horizon + 70;
        double dockX = w * 0.68;

        gc.setFill(Color.web("#5C3D1E"));
        for (int i = 0; i < 4; i++) {
            gc.fillRect(dockX + 20 + i * 70, dockY, 8, h - dockY);
        }

        gc.setFill(Color.web("#A0703C"));
        gc.fillRect(dockX, dockY - 10, w - dockX, 14);
        gc.setFill(Color.web("#7A5230"));
        gc.fillRect(dockX, dockY + 2, w - dockX, 4);

        // คนตกปลา (นั่งอยู่ที่ขอบท่าเรือ)
        double px = dockX + 40;
        double py = dockY - 10;

        gc.setFill(Color.web("#3978C6"));
        gc.fillRect(px - 8, py - 22, 16, 16);

        gc.setFill(Color.web("#49352D"));
        gc.fillRect(px - 14, py - 8, 14, 6);
        gc.fillRect(px - 14, py - 2, 5, 12);

        gc.setFill(Color.web("#F0BD91"));
        gc.fillRect(px - 6, py - 34, 12, 12);

        gc.setFill(Color.web("#E2C275"));
        gc.fillRect(px - 11, py - 36, 22, 4);
        gc.fillRect(px - 6, py - 42, 12, 6);

        // เบ็ด สาย และทุ่น
        double tipX = px - 70;
        double tipY = py - 60;
        gc.setStroke(Color.web("#3B2414"));
        gc.setLineWidth(3);
        gc.strokeLine(px - 4, py - 16, tipX, tipY);

        double bobberX = tipX - 30;
        double bobberY = h * 0.62 + 95 + Math.sin(time * 3) * 2;

        gc.setStroke(Color.rgb(255, 255, 255, 0.85));
        gc.setLineWidth(1);
        gc.beginPath();
        gc.moveTo(tipX, tipY);
        gc.quadraticCurveTo(tipX - 10, (tipY + bobberY) / 2 + 20, bobberX, bobberY);
        gc.stroke();

        gc.setFill(Color.WHITE);
        gc.fillOval(bobberX - 5, bobberY - 5, 10, 10);
        gc.setFill(Color.web("#E53935"));
        gc.fillRect(bobberX - 5, bobberY - 5, 10, 4);
    }

    /** นกบินเป็นรูปตัว V */
    private void drawBirds(GraphicsContext gc, double w, double h) {
        gc.setStroke(Color.web("#3B2414"));
        gc.setLineWidth(2);

        for (int i = 0; i < 3; i++) {
            double span = w + 200;
            double x = (time * 40 + i * 60) % span - 100;
            double y = h * 0.15 + i * 18 + Math.sin(time * 2 + i) * 6;
            double flap = Math.sin(time * 10 + i) * 4;

            gc.strokeLine(x - 7, y - flap, x, y);
            gc.strokeLine(x, y, x + 7, y - flap);
        }
    }
}
