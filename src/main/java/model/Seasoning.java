package model;

/**
 * เครื่องปรุงสำหรับทำอาหาร (ซื้อจากร้าน) เขียนแบบเดียวกับ Bait
 */
public class Seasoning {

    public static final String HERBS = "Herbs";
    public static final String SALT_PEPPER = "Salt & Pepper";
    public static final String SPICE_BOX = "Spice Box";

    private String name;
    private int price;
    private int quantity;

    public Seasoning(String name, int price) {
        this.name = name;
        this.price = price;
        this.quantity = 0;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int amount) {
        quantity += amount;
    }

    /** ใช้ตอนโหลดเซฟ */
    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, quantity);
    }

    /**
     * ใช้เครื่องปรุง
     *
     * @return true ถ้ามีพอและหักแล้ว, false ถ้ามีไม่พอ (จะไม่หักเลย)
     */
    public boolean use(int amount) {
        if (quantity < amount) {
            return false;
        }
        quantity -= amount;
        return true;
    }

    @Override
    public String toString() {
        return name + " (" + quantity + ")";
    }
}
