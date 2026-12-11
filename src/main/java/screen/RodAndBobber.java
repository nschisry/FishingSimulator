package screen;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import screen.effect.Effect;
import screen.effect.FloatingText;
import screen.effect.Ripple;
import screen.effect.SplashParticle;

import java.util.ArrayList;
import java.util.Random;
import screen.art.SparkleArt;

/**
 * คันเบ็ด สายเบ็ด และทุ่น ที่ตัวละครถืออยู่
 *
 * ดูแลทุกขั้นตอนที่มองเห็นได้ของการตกปลา
 * 1. ชาร์จแรง (ง้างคันเบ็ด + แถบพลัง)
 * 2. เหวี่ยง (ทุ่นลอยเป็นเส้นโค้งแล้วตกน้ำ)
 * 3. รอปลา (ทุ่นลอยขึ้นลง)
 * 4. ปลากินเหยื่อ (ทุ่นจม + ป้าย !)
 * 5. ดึงปลา (ทุ่นถูกดึงเข้าฝั่ง คันเบ็ดโค้ง สายเปลี่ยนสี)
 *
 * ส่วนกติกาการดึงปลาจริง ๆ อยู่ใน ReelingSystem คลาสนี้ทำแค่ภาพ
 */
public class RodAndBobber {

    private static final double MAX_CAST_POWER = 100;
    private static final double CHARGE_SPEED = 60;
    private static final double CASTING_DURATION = 0.5;

    private final PlayerCharacter player;
    private final ArrayList<Effect> effects;
    private final Random random = new Random();

    // ---------- ชาร์จและเหวี่ยง ----------
    private boolean charging = false;
    private double castPower = 0;

    private boolean casting = false;
    private double castingTime = 0;

    // ตำแหน่งปลายเบ็ดตอนเหวี่ยง (จุดเริ่มของทุ่นที่ลอยไป)
    private double castStartX;
    private double castStartY;
    private double castPowerUsed = 0;
    private double distanceRatio = 0;

    // ระยะเหวี่ยงเพิ่มจากคันเบ็ด (พิกเซล)
    private double castBonus = 0;

    // ---------- ทุ่น ----------
    private boolean bobberVisible = false;
    private double bobberX;
    private double bobberY;

    // ---------- ปลากินเหยื่อ / ดึงปลา ----------
    private boolean biting = false;
    private boolean reeling = false;
    private boolean reelPulling = false;
    private double reelDistance = 80;
    private double reelStartDistance = 80;
    private double reelTension = 0;

    // ---------- เวลาและขนาดฉาก (อัปเดตทุกเฟรม) ----------
    private double time = 0;

    // ชื่อปลาที่กำลังดึง (ใช้วาดสายฟ้ารอบเงาปลาไหลไฟฟ้า, null = ไม่รู้)
    private String reelingFishName = null;
    private double waterY = 400;
    private double worldWidth = 800;
    private double worldHeight = 600;

    private double rippleTimer = 0;
    private double splashTimer = 0;

    /**
     * @param player  ตัวละครที่ถือเบ็ด
     * @param effects รายการเอฟเฟกต์ของฉาก (ใช้เพิ่มน้ำกระเซ็นและวงคลื่น)
     */
    public RodAndBobber(PlayerCharacter player, ArrayList<Effect> effects) {
        this.player = player;
        this.effects = effects;
    }

    // =================================
    // สถานะ
    // =================================

    public boolean isCharging() {
        return charging;
    }

    /** กำลังชาร์จ เหวี่ยง ปลากิน หรือดึงปลาอยู่ (กด E / เหวี่ยงใหม่ไม่ได้) */
    public boolean isBusy() {
        return charging || casting || biting || reeling;
    }

    /** ตัวละครเดินไม่ได้: ทุ่นกำลังลอย ปลากิน หรือดึงปลา (ตอนชาร์จพลังเดินได้) */
    public boolean isMovementLocked() {
        return casting || biting || reeling;
    }

    /** ระยะเหวี่ยงล่าสุด 0.0 (ใกล้) ถึง 1.0 (ไกลสุด) */
    public double getDistanceRatio() {
        return distanceRatio;
    }

    /** ตำแหน่งที่ทุ่นตก (ใช้ตรวจว่าตกในจุดฟองน้ำไหม) */
    public double getBobberX() {
        return bobberX;
    }

    public double getBobberY() {
        return bobberY;
    }

    public void setCastBonus(double castBonus) {
        this.castBonus = castBonus;
    }

    // =================================
    // ชาร์จและเหวี่ยง
    // =================================

    public void startCharging() {
        charging = true;
        castPower = 0;
        bobberVisible = false;
    }

    /** ยกเลิกการชาร์จ (เช่น ตอนเปิดหน้าร้าน) */
    public void cancelCharging() {
        charging = false;
        castPower = 0;
    }

    /**
     * ปล่อยปุ่ม = เหวี่ยงเบ็ด
     *
     * @return false ถ้าเหวี่ยงไม่ถึงน้ำ
     */
    public boolean cast() {
        charging = false;

        // คันเบ็ดเลเวลสูง เหวี่ยงได้ไกลขึ้น
        double castDistance = 50 + (castPower / MAX_CAST_POWER) * 220 + castBonus;

        // เหวี่ยงไม่ถึงน้ำ = เหวี่ยงไม่สำเร็จ
        if (!canReachWater(castDistance)) {
            castPower = 0;
            effects.add(new FloatingText(
                    player.getX(), player.getY() - 40,
                    "Too far from water!",
                    Color.web("#FF9E7A")
            ));
            SoundManager.play("fail");
            return false;
        }

        SoundManager.play("cast");

        double px = player.getX();
        double py = player.getY();

        switch (player.getDirection()) {
            case "UP" -> {
                bobberX = px;
                bobberY = py - castDistance;
            }
            case "DOWN" -> {
                bobberX = px;
                bobberY = py + castDistance;
            }
            case "LEFT" -> {
                bobberX = px - castDistance;
                bobberY = Math.max(waterY + 50, py + 20);
            }
            case "RIGHT" -> {
                bobberX = px + castDistance;
                bobberY = Math.max(waterY + 50, py + 20);
            }
        }

        bobberX = Math.max(15, Math.min(worldWidth - 15, bobberX));
        bobberY = Math.max(waterY + 20, Math.min(worldHeight - 15, bobberY));

        // จำจุดเริ่มของทุ่น (ปลายเบ็ด) ไว้ใช้ทำแอนิเมชันลอยโค้ง
        double[] tip = getRodTip();
        castStartX = tip[0];
        castStartY = tip[1];
        castPowerUsed = castPower / MAX_CAST_POWER;

        bobberVisible = false;

        // ระยะเหวี่ยงเป็นสัดส่วน 0.0 - 1.0 (รวมโบนัสจากคันเบ็ด แต่ไม่เกิน 1.0)
        distanceRatio = Math.min(1.0, (castDistance - 50) / 220);

        casting = true;
        castingTime = 0;
        castPower = 0;
        return true;
    }

    /**
     * ตรวจว่าเหวี่ยงจากตำแหน่งและทิศนี้แล้วทุ่นจะตกน้ำไหม
     * - หันขึ้น: หันหลังให้แม่น้ำ ไม่ถึงน้ำแน่นอน
     * - หันลง: ระยะเหวี่ยงต้องยาวถึงผิวน้ำ
     * - หันซ้าย/ขวา: ต้องยืนอยู่ริมน้ำหรือบนท่าเรือ
     */
    private boolean canReachWater(double castDistance) {
        switch (player.getDirection()) {
            case "UP":
                return false;
            case "DOWN":
                return player.getY() + castDistance >= waterY + 10;
            default:
                return player.getY() >= waterY - 70;
        }
    }

    // =================================
    // ปลากิน / ดึงปลา / จบรอบ
    // =================================

    /** ปลากำลังกินเหยื่อ: ทุ่นจะจมขึ้นลง และมีป้าย ! เหนือหัวตัวละคร */
    public void setBiting(boolean biting) {
        this.biting = biting;

        if (biting) {
            spawnSplash(bobberX, bobberY, 6, 90);
        }
    }

    /** บอกชื่อปลาที่ติดเบ็ด (เรียกตอนเริ่มดึง) */
    public void setReelingFish(String fishName) {
        reelingFishName = fishName;
    }

    /** อัปเดตภาพระหว่างดึงปลา */
    public void setReelState(double distance, double startDistance,
                             double tension, boolean pulling) {
        reeling = true;
        biting = false;
        reelDistance = distance;
        reelStartDistance = startDistance;
        reelTension = tension;
        reelPulling = pulling;
    }

    /**
     * จบการตกปลา: เอฟเฟกต์น้ำกระเซ็นตามผล แล้วเก็บเบ็ด
     * (ข้อความ "+ ชื่อปลา" ย้ายไปลอยเหนือปลาที่ชูใน FishingWorld.celebrateCatch แล้ว)
     *
     * @param caught จับได้หรือไม่
     */
    public void finish(boolean caught) {
        if (bobberVisible) {
            double[] pos = getBobberDrawPosition();

            if (caught) {
                spawnSplash(pos[0], pos[1], 18, 170);
                effects.add(new Ripple(pos[0], pos[1], 30, 1.2));
            } else {
                effects.add(new Ripple(pos[0], pos[1], 18, 0.8));
            }
        }

        reset();
    }

    /** เก็บเบ็ด กลับสู่สถานะเริ่มต้น */
    public void reset() {
        charging = false;
        casting = false;
        castingTime = 0;
        castPower = 0;

        bobberVisible = false;
        biting = false;
        reeling = false;
        reelingFishName = null;
        distanceRatio = 0;
    }

    // =================================
    // อัปเดตทุกเฟรม
    // =================================

    /**
     * @return true ถ้าทุ่นเพิ่งตกน้ำในเฟรมนี้ (ให้เริ่มรอปลา)
     */
    public boolean update(double deltaTime, double time,
                          double waterY, double worldWidth, double worldHeight) {
        this.time = time;
        this.waterY = waterY;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;

        if (charging) {
            castPower = Math.min(MAX_CAST_POWER, castPower + CHARGE_SPEED * deltaTime);
        }

        boolean landed = false;

        if (casting) {
            castingTime += deltaTime;

            if (castingTime >= CASTING_DURATION) {
                casting = false;
                bobberVisible = true;
                landed = true;

                // ทุ่นตกน้ำ: น้ำกระเซ็น + วงคลื่น
                spawnSplash(bobberX, bobberY, 10, 120);
                SoundManager.play("splash");
                effects.add(new Ripple(bobberX, bobberY, 22, 1.0));
            }
        }

        updateWaterEffects(deltaTime);
        return landed;
    }

    /** วงคลื่นรอบทุ่น และน้ำกระเซ็นตอนดึงปลา */
    private void updateWaterEffects(double deltaTime) {
        if (!bobberVisible) {
            return;
        }

        double[] pos = getBobberDrawPosition();

        rippleTimer += deltaTime;
        double rippleInterval = biting ? 0.35 : (reeling ? 0.5 : 1.4);

        if (rippleTimer >= rippleInterval) {
            rippleTimer = 0;
            effects.add(new Ripple(pos[0], pos[1], biting ? 18 : 14, 1.0));
        }

        if (reeling) {
            splashTimer += deltaTime;
            double splashInterval = reelPulling ? 0.12 : 0.3;

            if (splashTimer >= splashInterval) {
                splashTimer = 0;
                spawnSplash(pos[0], pos[1], 2, 90);
            }
        }
    }

    private void spawnSplash(double x, double y, int count, double power) {
        for (int i = 0; i < count; i++) {
            double angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * 2.2;
            double velocity = power * (0.5 + random.nextDouble() * 0.5);

            effects.add(new SplashParticle(
                    x, y,
                    Math.cos(angle) * velocity,
                    Math.sin(angle) * velocity,
                    2 + random.nextInt(3),
                    0.5 + random.nextDouble() * 0.3
            ));
        }
    }

    // =================================
    // ตำแหน่งคันเบ็ดและทุ่น
    // =================================

    /** มุมของคันเบ็ด (องศา) ตามทิศที่หัน */
    private double getBaseRodAngle() {
        String direction = player.getDirection();

        if (direction.equals("UP")) {
            return -90;
        } else if (direction.equals("LEFT")) {
            return 180;
        } else if (direction.equals("RIGHT")) {
            return 0;
        } else {
            return 90;   // DOWN
        }
    }

    /** มุมที่บวกเพิ่ม ตอนง้างเบ็ด / เหวี่ยง / ดึงปลา */
    private double getRodSwingAngle() {
        double sideSign = player.getDirection().equals("LEFT") ? 1 : -1;

        if (charging) {
            // ยิ่งชาร์จแรง ยิ่งง้างเบ็ดไปด้านหลังมาก
            return sideSign * 110 * (castPower / MAX_CAST_POWER);
        }

        if (casting) {
            // เหวี่ยงจากด้านหลังกลับมาข้างหน้าอย่างรวดเร็ว
            double p = Math.min(1, castingTime / (CASTING_DURATION * 0.4));
            double startAngle = 110 * castPowerUsed;
            return sideSign * startAngle * (1 - p);
        }

        if (reeling) {
            return sideSign * (15 + reelTension * 0.25);
        }

        return 0;
    }

    private double[] getRodTip() {
        double[] hand = player.getHandPosition();
        double angle = Math.toRadians(getBaseRodAngle() + getRodSwingAngle());

        return new double[]{
                hand[0] + Math.cos(angle) * 38,
                hand[1] + Math.sin(angle) * 38
        };
    }

    /** ตำแหน่งที่จะวาดทุ่น (รวมการลอยขึ้นลงและการถูกดึงเข้าฝั่ง) */
    private double[] getBobberDrawPosition() {
        double x = bobberX;
        double y = bobberY;

        if (reeling) {
            // ระยะตอนเริ่ม = ทุ่นอยู่ตรงจุดที่เหวี่ยง, 0% = ทุ่นถึงปลายเบ็ด
            double ratio = Math.max(0, Math.min(1.5, reelDistance / reelStartDistance));
            double[] tip = getRodTip();

            x = tip[0] + (bobberX - tip[0]) * ratio;
            y = tip[1] + (bobberY - tip[1]) * ratio;
            y = Math.max(waterY + 10, Math.min(worldHeight - 10, y));

            // ปลาดิ้น ทำให้ทุ่นสั่น
            double shake = reelPulling ? 2.5 : 1.2;
            x += Math.sin(time * 27) * shake;
            y += Math.cos(time * 23) * shake * 0.6;

        } else if (biting) {
            y += Math.abs(Math.sin(time * 18)) * 4;
        } else {
            y += Math.sin(time * 3) * 1.5;
        }

        return new double[]{x, y};
    }

    // =================================
    // วาดภาพ
    // =================================

    /** ทุ่นและเงาปลา (วาดก่อนตัวละคร เพราะอยู่บนผิวน้ำ) */
    public void drawBobber(GraphicsContext gc) {
        drawReelingFish(gc);

        if (casting) {
            drawFlyingBobber(gc);
            return;
        }

        if (!bobberVisible) {
            return;
        }

        double[] pos = getBobberDrawPosition();
        double x = pos[0];
        double y = pos[1];

        gc.setFill(Color.rgb(0, 0, 0, 0.25));
        gc.fillOval(x - 7, y + 4, 14, 6);

        gc.setFill(Color.WHITE);
        gc.fillOval(x - 6, y - 6, 12, 12);

        gc.setFill(Color.web("#E53935"));
        gc.fillRect(x - 6, y - 6, 12, 5);

        gc.setFill(Color.web("#B71C1C"));
        gc.fillRect(x - 1, y - 10, 2, 5);
    }

    /** ทุ่นลอยเป็นเส้นโค้งระหว่างเหวี่ยง */
    private void drawFlyingBobber(GraphicsContext gc) {
        double p = Math.min(1, castingTime / CASTING_DURATION);

        double groundX = castStartX + (bobberX - castStartX) * p;
        double groundY = castStartY + (bobberY - castStartY) * p;

        double arcHeight = (40 + 60 * castPowerUsed) * Math.sin(Math.PI * p);
        double airY = groundY - arcHeight;

        // เงาบนพื้น
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(groundX - 5, groundY - 2, 10, 4);

        gc.setFill(Color.WHITE);
        gc.fillOval(groundX - 5, airY - 5, 10, 10);
        gc.setFill(Color.web("#E53935"));
        gc.fillRect(groundX - 5, airY - 5, 10, 4);
    }

    /** เงาปลาที่ดิ้นอยู่ใต้ทุ่นตอนดึง */
    private void drawReelingFish(GraphicsContext gc) {
        if (!reeling || !bobberVisible) {
            return;
        }

        double[] pos = getBobberDrawPosition();
        double wiggle = Math.sin(time * 20) * 4;

        gc.setFill(Color.rgb(15, 45, 70, 0.4));
        gc.fillOval(pos[0] - 14 + wiggle, pos[1] + 6, 28, 11);
        gc.fillPolygon(
                new double[]{pos[0] + 12 + wiggle, pos[0] + 22 + wiggle, pos[0] + 22 + wiggle},
                new double[]{pos[1] + 11, pos[1] + 5 - wiggle, pos[1] + 17 + wiggle},
                3
        );

        // ปลาไหลไฟฟ้าดิ้นอยู่ใต้น้ำ: สายฟ้าแลบรอบเงา
        if (SparkleArt.isElectric(reelingFishName)) {
            SparkleArt.drawLightning(gc, pos[0] - 20 + wiggle, pos[1] + 2, 44, 20, time);
        }
    }

    /** คันเบ็ดและสายเบ็ด (วาดหลังหรือหน้าตัวละคร แล้วแต่ทิศที่หัน) */
    public void drawRod(GraphicsContext gc) {
        boolean showRod = charging || casting || bobberVisible;

        if (!showRod) {
            return;
        }

        double[] hand = player.getHandPosition();
        double[] tip = getRodTip();

        // คันเบ็ดโค้งตามความตึงของสาย
        double bend = reeling ? reelTension * 0.14 : (biting ? 4 : 0);
        double midX = (hand[0] + tip[0]) / 2;
        double midY = (hand[1] + tip[1]) / 2;

        double dx = tip[0] - hand[0];
        double dy = tip[1] - hand[1];
        double len = Math.max(1, Math.sqrt(dx * dx + dy * dy));

        // ดัดไปทางทุ่น (ตั้งฉากกับคันเบ็ด)
        double controlX = midX + (-dy / len) * bend;
        double controlY = midY + (dx / len) * bend + bend * 0.5;

        gc.setLineWidth(5);
        gc.setStroke(Color.web("#3B2414"));
        drawCurve(gc, hand[0], hand[1], controlX, controlY, tip[0], tip[1]);

        gc.setLineWidth(3);
        gc.setStroke(Color.web("#9C6B3C"));
        drawCurve(gc, hand[0], hand[1], controlX, controlY, tip[0], tip[1]);

        // รอกเบ็ด
        gc.setFill(Color.web("#9EA7B3"));
        gc.fillOval(hand[0] - 3, hand[1] - 3, 7, 7);

        drawLine(gc, tip);
    }

    private void drawLine(GraphicsContext gc, double[] tip) {
        double endX;
        double endY;

        if (casting) {
            double p = Math.min(1, castingTime / CASTING_DURATION);
            endX = castStartX + (bobberX - castStartX) * p;
            endY = castStartY + (bobberY - castStartY) * p
                    - (40 + 60 * castPowerUsed) * Math.sin(Math.PI * p);
        } else if (bobberVisible) {
            double[] pos = getBobberDrawPosition();
            endX = pos[0];
            endY = pos[1] - 4;
        } else {
            return;
        }

        // สายเปลี่ยนจากสีขาวเป็นสีแดงเมื่อตึงมาก
        Color lineColor = Color.rgb(255, 255, 255, 0.9);
        if (reeling) {
            lineColor = Color.WHITE.interpolate(Color.web("#FF3B3B"), reelTension / 100.0);
        }

        gc.setStroke(lineColor);
        gc.setLineWidth(reeling && reelPulling ? 2 : 1.5);

        // สายหย่อนเมื่อไม่ได้ดึง สายตึงเป็นเส้นตรงเมื่อดึง
        double sag = (reeling && reelPulling) ? 0 : 14;
        double controlX = (tip[0] + endX) / 2;
        double controlY = (tip[1] + endY) / 2 + sag;

        drawCurve(gc, tip[0], tip[1], controlX, controlY, endX, endY);
    }

    private void drawCurve(GraphicsContext gc,
                           double x1, double y1,
                           double cx, double cy,
                           double x2, double y2) {
        gc.beginPath();
        gc.moveTo(x1, y1);
        gc.quadraticCurveTo(cx, cy, x2, y2);
        gc.stroke();
    }

    /** แถบพลังเหวี่ยง และป้าย ! (วาดบนสุด) */
    public void drawIndicators(GraphicsContext gc) {
        drawCastPower(gc);
        drawBiteAlert(gc);
    }

    /** แถบพลังเหวี่ยง มีขีดแบ่งระยะ 4 โซน */
    private void drawCastPower(GraphicsContext gc) {
        if (!charging) {
            return;
        }

        double ratio = castPower / MAX_CAST_POWER;

        double barWidth = 120;
        double barHeight = 12;

        double x = player.getX() - barWidth / 2;
        double y = player.getY() - 58;

        // กรอบ
        gc.setFill(Color.web("#3B2414"));
        gc.fillRect(x - 3, y - 3, barWidth + 6, barHeight + 6);

        gc.setFill(Color.web("#F4E3B5"));
        gc.fillRect(x, y, barWidth, barHeight);

        // สีเปลี่ยนจากเขียว -> เหลือง -> แดง ตามแรง
        Color fill = ratio < 0.5
                ? Color.web("#6CC24A").interpolate(Color.web("#F2C14E"), ratio * 2)
                : Color.web("#F2C14E").interpolate(Color.web("#E4572E"), (ratio - 0.5) * 2);

        gc.setFill(fill);
        gc.fillRect(x, y, barWidth * ratio, barHeight);

        // ขีดแบ่งโซนระยะ (ใกล้ / กลาง / ไกล / ไกลมาก)
        gc.setFill(Color.web("#3B2414"));
        for (int i = 1; i < 4; i++) {
            gc.fillRect(x + barWidth * i / 4.0 - 1, y, 2, barHeight);
        }

        gc.setFont(UIStyle.font(11));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.WHITE);
        gc.fillText("POWER " + (int) (ratio * 100) + "%", player.getX(), y - 6);

        // บอกวิธียกเลิกใต้แถบพลัง
        gc.setFont(UIStyle.font(10));
        gc.setFill(Color.rgb(255, 255, 255, 0.85));
        gc.fillText("ESC / Right-click: cancel", player.getX(), y + barHeight + 14);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    /** ป้าย ! เด้งเหนือหัวตอนปลากินเหยื่อ */
    private void drawBiteAlert(GraphicsContext gc) {
        if (!biting) {
            return;
        }

        double bounce = Math.abs(Math.sin(time * 9)) * 6;
        double x = player.getX();
        double y = player.getY() - 62 - bounce;

        gc.setFill(Color.web("#3B2414"));
        gc.fillRect(x - 12, y - 14, 24, 28);

        gc.setFill(Color.WHITE);
        gc.fillRect(x - 10, y - 12, 20, 24);

        // หางของป้าย
        gc.setFill(Color.web("#3B2414"));
        gc.fillRect(x - 3, y + 14, 6, 4);

        gc.setFill(Color.web("#E53935"));
        gc.fillRect(x - 2, y - 9, 4, 12);
        gc.fillRect(x - 2, y + 5, 4, 4);
    }
}
