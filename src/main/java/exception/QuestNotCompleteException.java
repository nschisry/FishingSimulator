package exception;

/**
 * กดรับรางวัลเควสที่ยังทำไม่เสร็จ
 */
public class QuestNotCompleteException extends Exception {

    private final String questDescription;

    /**
     * @param questDescription ข้อความของเควสนั้น เช่น "Catch 2 Salmon"
     */
    public QuestNotCompleteException(String questDescription) {
        super("Quest not complete yet: " + questDescription);
        this.questDescription = questDescription;
    }

    public String getQuestDescription() {
        return questDescription;
    }
}
