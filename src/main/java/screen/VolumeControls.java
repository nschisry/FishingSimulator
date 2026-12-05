package screen;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/**
 * ตัวปรับเสียง: ปุ่มเปิด/ปิดเสียง + แถบเลื่อนความดังเพลง และเสียงประกอบ
 * ใช้ได้ทั้งในหน้าเมนูและในเกม
 */
public class VolumeControls extends HBox {

    /**
     * @param afterChange สิ่งที่ทำหลังปรับเสียงเสร็จ (เช่น คืนโฟกัสให้ฉากเกม) ใส่ null ได้
     */
    public VolumeControls(Runnable afterChange) {
        super(10);
        setAlignment(Pos.CENTER);

        Button muteButton = UIStyle.createButton(SoundManager.isEnabled() ? "SOUND: ON" : "SOUND: OFF");
        muteButton.setFocusTraversable(false);

        Slider musicSlider = createSlider(SoundManager.getMusicVolume(), afterChange);
        Slider effectSlider = createSlider(SoundManager.getEffectVolume(), afterChange);

        // เลื่อนแล้วเปลี่ยนความดังทันที
        musicSlider.valueProperty().addListener((obs, oldValue, newValue) ->
                SoundManager.setMusicVolume(newValue.doubleValue() / 100)
        );

        effectSlider.valueProperty().addListener((obs, oldValue, newValue) ->
                SoundManager.setEffectVolume(newValue.doubleValue() / 100)
        );

        // ปล่อยแถบเสียงประกอบแล้วเล่นเสียงตัวอย่างให้ฟัง
        effectSlider.setOnMouseReleased(event -> {
            SoundManager.play("coin");
            if (afterChange != null) {
                afterChange.run();
            }
        });

        muteButton.setOnAction(event -> {
            SoundManager.setEnabled(!SoundManager.isEnabled());
            muteButton.setText(SoundManager.isEnabled() ? "SOUND: ON" : "SOUND: OFF");

            if (afterChange != null) {
                afterChange.run();
            }
        });

        // จัดแถบเลื่อน 2 แถว: Music / SFX
        GridPane sliders = new GridPane();
        sliders.setHgap(6);
        sliders.setVgap(2);
        Label musicLabel = UIStyle.createLabel("Music", 11);
        Label effectLabel = UIStyle.createLabel("SFX", 11);

        // คำสั้น ๆ ห้ามถูกบีบจนเหลือ "M..." (เคยเกิดบนจอเล็ก)
        musicLabel.setMinWidth(Region.USE_PREF_SIZE);
        effectLabel.setMinWidth(Region.USE_PREF_SIZE);

        sliders.add(musicLabel, 0, 0);
        sliders.add(musicSlider, 1, 0);
        sliders.add(effectLabel, 0, 1);
        sliders.add(effectSlider, 1, 1);

        getChildren().addAll(muteButton, sliders);

        // ทั้งชุดห้ามถูกบีบ (ถ้าแถบด้านบนแคบ จะย้ายไปแถวใหม่ทั้งชุด)
        setMinWidth(Region.USE_PREF_SIZE);
    }

    private Slider createSlider(double volume, Runnable afterChange) {
        Slider slider = new Slider(0, 100, volume * 100);
        slider.setPrefWidth(110);

        // ไม่รับโฟกัส ไม่งั้นกดลูกศรเดินตัวละครแล้วแถบเสียงจะเลื่อนแทน
        slider.setFocusTraversable(false);

        slider.setOnMouseReleased(event -> {
            if (afterChange != null) {
                afterChange.run();
            }
        });

        return slider;
    }
}
