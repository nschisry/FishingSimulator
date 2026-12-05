package screen;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import exception.QuestNotCompleteException;
import model.Player;
import model.quest.Quest;
import system.QuestSystem;

/**
 * หน้าบอร์ดเควส (กด E ที่บอร์ดเควส)
 *
 * แสดงเควส 3 ข้อเป็นการ์ด: ข้อความเควส, แถบความคืบหน้า, รางวัล และปุ่ม CLAIM
 * ปุ่ม CLAIM กดได้เฉพาะข้อที่ทำเสร็จแล้ว → ได้เหยื่อ แล้วมีเควสใหม่มาแทน
 */
public class QuestPanel extends VBox {

    private final Player player;
    private final QuestSystem quests;

    // เมื่อรับรางวัล (GameScreen จะอัปเดต HUD และเซฟเกม)
    private final Runnable onChanged;

    private final HBox cardRow = new HBox(14);
    private final Label countLabel;
    private final Label messageLabel;

    /**
     * @param player    ผู้เล่น (ใช้ระบบเควสและเหยื่อ)
     * @param onClose   เมื่อกดปิด
     * @param onChanged เมื่อรับรางวัลเควส
     */
    public QuestPanel(Player player, Runnable onClose, Runnable onChanged) {
        super(12);
        this.player = player;
        this.quests = player.getQuests();
        this.onChanged = onChanged;

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(18));
        // สูง 500 ให้พอดีกับของข้างใน (ถ้าเตี้ยไป VBox จะหดการ์ดจนข้อความเควสโดนตัด)
        setMaxSize(760, 500);
        setPrefSize(760, 500);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel("QUEST BOARD", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label hint = UIStyle.createLabel("Finish a quest, then CLAIM it for bait. A new quest takes its place.", 13);
        hint.setTextFill(Color.web("#D8C9A3"));

        countLabel = UIStyle.createLabel("", 13);
        messageLabel = UIStyle.createLabel("", 14);

        cardRow.setAlignment(Pos.CENTER);

        Button closeButton = UIStyle.createButton("CLOSE (ESC)");
        closeButton.setFocusTraversable(false);
        closeButton.setOnAction(event -> onClose.run());

        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                onClose.run();
                event.consume();
            }
        });

        getChildren().addAll(title, hint, countLabel, cardRow, messageLabel, closeButton);

        refresh();
    }

    // =================================
    // สร้างหน้าจอใหม่หลังเปลี่ยน
    // =================================

    private void refresh() {
        countLabel.setText("Quests completed: " + quests.getCompletedCount());

        cardRow.getChildren().clear();
        for (int i = 0; i < QuestSystem.QUEST_COUNT; i++) {
            cardRow.getChildren().add(createQuestCard(i));
        }
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        messageLabel.setTextFill(success ? Color.web("#7BE07B") : Color.web("#FF6B6B"));
        SoundManager.play(success ? "click" : "fail");
    }

    // =================================
    // การ์ดเควส 1 ข้อ
    // =================================

    private VBox createQuestCard(int index) {
        Quest quest = quests.getQuest(index);

        Label numberLabel = UIStyle.createLabel("QUEST " + (index + 1), 12);
        numberLabel.setTextFill(Color.web("#D8C9A3"));

        // ข้อความเควส (ยาวได้ 2 บรรทัด)
        Label descriptionLabel = UIStyle.createLabel(quest.getDescription(), 15);
        descriptionLabel.setWrapText(true);
        descriptionLabel.setAlignment(Pos.CENTER);
        descriptionLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        descriptionLabel.setPrefWidth(200);
        // สูงอย่างน้อย 48 (2 บรรทัด) และสูงขึ้นได้ถ้าข้อความยาวกว่านั้น (เช่นฟอนต์บน Mac กว้างกว่า)
        // → ข้อความยาวขึ้นบรรทัดใหม่แทนการโดนตัดเป็น "..."
        descriptionLabel.setMinHeight(48);

        // แถบความคืบหน้า (ทำเสร็จ = สีเขียว)
        ProgressBar progressBar = new ProgressBar((double) quest.getProgress() / quest.getTarget());
        progressBar.setPrefWidth(190);
        progressBar.setStyle(UIStyle.progressBarStyle(quest.isComplete() ? "#3FA34D" : "#4FB3D9"));

        Label progressLabel = UIStyle.createLabel(quest.getProgressText(), 13);

        // รางวัล: รูปเหยื่อ + ข้อความ
        Label rewardLabel = UIStyle.createLabel("Reward: " + quest.getRewardText(), 12);
        rewardLabel.setTextFill(Color.web(UIStyle.GOLD));
        rewardLabel.setWrapText(true);
        rewardLabel.setMaxWidth(150);

        HBox rewardRow = new HBox(6, ItemArt.createCanvas(quest.getRewardBaitName(), 2), rewardLabel);
        rewardRow.setAlignment(Pos.CENTER);

        // ปุ่มรับรางวัล (กดได้เฉพาะข้อที่ทำเสร็จ)
        Button claimButton = UIStyle.createButton(quest.isComplete() ? "CLAIM!" : "IN PROGRESS");
        claimButton.setFocusTraversable(false);
        claimButton.setDisable(!quest.isComplete());
        claimButton.setOnAction(event -> claimQuest(index));

        VBox card = new VBox(8, numberLabel, descriptionLabel, progressBar, progressLabel, rewardRow, claimButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(12));
        card.setPrefSize(226, 260);
        // ห้าม VBox ของหน้าต่างหดการ์ดให้เตี้ยกว่าที่ตั้งไว้
        card.setMinHeight(Region.USE_PREF_SIZE);
        card.setStyle(cardStyle(quest.isComplete()));
        return card;
    }

    /** การ์ดเควสที่ทำเสร็จมีกรอบสีเขียว */
    private String cardStyle(boolean complete) {
        String style = "-fx-background-color: rgba(255, 244, 214, 0.12);"
                + "-fx-background-radius: 8;";

        if (complete) {
            style += "-fx-border-color: #3FA34D;"
                    + "-fx-border-width: 3;"
                    + "-fx-border-radius: 8;";
        }
        return style;
    }

    // =================================
    // รับรางวัล
    // =================================

    private void claimQuest(int index) {
        try {
            Quest quest = quests.claim(index, player);
            showMessage("Quest complete! You got " + quest.getRewardText() + ".", true);
            onChanged.run();
        } catch (QuestNotCompleteException e) {
            showMessage(e.getMessage(), false);
        }

        refresh();
    }
}
