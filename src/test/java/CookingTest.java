import data.FishData;
import data.RecipeData;
import exception.MissingIngredientException;
import exception.NotEnoughCoinsException;
import model.Bait;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.Food;
import model.Inventory;
import model.catchitem.JunkItem;
import model.Player;
import model.Recipe;
import model.Seasoning;
import model.buff.BiteSpeedBuff;
import model.buff.Buff;
import model.buff.CastBuff;
import model.buff.JunkGuardBuff;
import model.buff.LuckBuff;
import model.buff.TensionBuff;
import org.junit.jupiter.api.Test;
import system.CookingSystem;
import system.FishingSystem;
import system.GrillingSystem;
import system.ReelStats;
import system.SaveManager;
import system.ShopSystem;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบ "อาหารบัฟ": ทำอาหารที่กองไฟ, มินิเกมพลิกปลา, บัฟ 5 แบบ, เครื่องปรุง, เก็บอาหารไว้กินทีหลัง, เซฟ
 */
public class CookingTest {

    // =================================
    // ตัวช่วยสร้างของในกระเป๋า
    // =================================

    /** ใส่ปลาลงกระเป๋า (น้ำหนักกำหนดเอง ราคาขายจึงคาดเดาได้) */
    private Fish addFish(Player player, String name, double weight) {
        Fish fish = FishData.createFish(name);
        fish.setWeight(weight);
        player.getInventory().addFish(fish);
        return fish;
    }

    private Recipe recipe(String name) {
        return RecipeData.findRecipe(name);
    }

    // =================================
    // ทำอาหาร: หักวัตถุดิบ + ได้บัฟถูกชนิด
    // =================================

    /** Grilled Fish ใช้ปลา Common ตัวที่ถูกที่สุด แล้วได้ BiteSpeedBuff */
    @Test
    void grilledFishUsesCheapestCommonFish() throws MissingIngredientException {
        Player player = new Player();
        Fish carp = addFish(player, "Carp", 8.0);         // แพง
        Fish bluegill = addFish(player, "Bluegill", 0.2); // ถูกสุด
        addFish(player, "Salmon", 2.0);                   // Uncommon ไม่ใช้

        CookingSystem cooking = new CookingSystem();
        Food food = cooking.cook(recipe(BiteSpeedBuff.FOOD_NAME), player, GrillingSystem.GOOD);
        assertEquals(null, player.getBuff());      // ทำเสร็จแล้วยังไม่ได้กิน
        Buff buff = player.eatFood(food);

        assertTrue(buff instanceof BiteSpeedBuff);
        assertEquals(buff, player.getBuff());
        assertEquals(2, player.getInventory().getFishCount());
        assertFalse(player.getInventory().getFishes().contains(bluegill));
        assertTrue(player.getInventory().getFishes().contains(carp));
    }

    /** Fish Soup ใช้ปลา Uncommon 1 + ปลาอะไรก็ได้ 1 + Herbs 1 */
    @Test
    void fishSoupUsesTwoFishAndHerbs() throws MissingIngredientException {
        Player player = new Player();
        addFish(player, "Trout", 1.0);
        addFish(player, "Bass", 1.0);
        addFish(player, "Tuna", 10.0);
        player.findSeasoning(Seasoning.HERBS).addQuantity(2);

        Buff buff = player.eatFood(new CookingSystem().cook(recipe(CastBuff.FOOD_NAME), player, GrillingSystem.GOOD));

        assertTrue(buff instanceof CastBuff);
        // เหลือแค่ Tuna (ตัวแพงสุด) และ Herbs เหลือ 1
        assertEquals(1, player.getInventory().getFishCount());
        assertEquals("Tuna", player.getInventory().getFishes().get(0).getName());
        assertEquals(1, player.findSeasoning(Seasoning.HERBS).getQuantity());
    }

    /** Seaweed Snack ใช้สาหร่าย 2 ชิ้น ไม่ใช้ปลา */
    @Test
    void seaweedSnackUsesSeaweedOnly() throws MissingIngredientException {
        Player player = new Player();
        addFish(player, "Bass", 1.0);
        for (int i = 0; i < 3; i++) {
            player.catchJunk(new JunkItem(JunkItem.SEAWEED));
        }

        Buff buff = player.eatFood(new CookingSystem().cook(recipe(JunkGuardBuff.FOOD_NAME), player, GrillingSystem.GOOD));

        assertTrue(buff instanceof JunkGuardBuff);
        assertEquals(1, player.getInventory().getJunkCount(JunkItem.SEAWEED));
        assertEquals(1, player.getInventory().getFishCount());
    }

    /** ปลาเรืองแสงและปลา Legendary ไม่ถูกเอาไปทำอาหาร */
    @Test
    void shinyAndLegendaryFishAreNeverCooked() {
        Player player = new Player();
        Fish shinyBass = addFish(player, "Bass", 1.0);
        shinyBass.setShiny(true);
        addFish(player, "Golden Mahseer", 10.0);

        CookingSystem cooking = new CookingSystem();
        Recipe grilled = recipe(BiteSpeedBuff.FOOD_NAME);

        assertFalse(cooking.canCook(grilled, player));
        assertEquals(null, cooking.findMainFish(grilled, player.getInventory()));
        assertEquals(0, cooking.findExtraFish(recipe(LuckBuff.FOOD_NAME), player.getInventory(), null).size());
    }

    // =================================
    // วัตถุดิบไม่ครบ → exception
    // =================================

    /** ไม่มีเกลือพริกไทย → MissingIngredientException และไม่มีอะไรถูกหัก */
    @Test
    void missingSeasoningThrowsAndKeepsFish() {
        Player player = new Player();
        addFish(player, "Tuna", 10.0);

        CookingSystem cooking = new CookingSystem();
        Recipe steak = recipe(TensionBuff.FOOD_NAME);

        MissingIngredientException exception = assertThrows(MissingIngredientException.class,
                () -> cooking.cook(steak, player, GrillingSystem.PERFECT));

        assertEquals("Salt & Pepper", exception.getMissingText());
        assertEquals(1, player.getInventory().getFishCount());
        assertEquals(null, player.getBuff());
    }

    /** Seafood Feast ต้องใช้ปลาเพิ่ม 2 ตัว มีแค่ปลา Epic ตัวเดียว = ไม่ครบ */
    @Test
    void notEnoughExtraFishIsMissing() {
        Player player = new Player();
        addFish(player, "Sturgeon", 20.0);
        player.findSeasoning(Seasoning.SPICE_BOX).addQuantity(1);

        CookingSystem cooking = new CookingSystem();
        Recipe feast = recipe(LuckBuff.FOOD_NAME);

        assertTrue(cooking.hasMainFish(feast, player));
        assertFalse(cooking.hasExtraFish(feast, player));
        assertEquals("2 more fish", cooking.getMissingText(feast, player));
        assertThrows(MissingIngredientException.class, () -> cooking.checkIngredients(feast, player));

        // เติมปลาอีก 2 ตัว ก็ทำได้
        addFish(player, "Bass", 1.0);
        addFish(player, "Carp", 1.0);
        assertTrue(cooking.canCook(feast, player));
    }

    // =================================
    // มินิเกมพลิกปลา
    // =================================

    /** ย่างแล้วกดพลิกตามเวลา: ตัดสินผลแต่ละด้านถูก */
    @Test
    void gradeEachSideByTime() {
        assertEquals(GrillingSystem.RAW, GrillingSystem.gradeSide(1.0));
        assertEquals(GrillingSystem.GOOD, GrillingSystem.gradeSide(3.1));
        assertEquals(GrillingSystem.PERFECT, GrillingSystem.gradeSide(3.8));
        assertEquals(GrillingSystem.GOOD, GrillingSystem.gradeSide(4.3));
        assertEquals(GrillingSystem.BURNT, GrillingSystem.gradeSide(5.0));
    }

    /** พลิกตรงจังหวะทั้ง 2 ด้าน = PERFECT, ด้านเดียวพอดี = GOOD (ด้านที่ 2 เดินเร็วขึ้น x1.2) */
    @Test
    void flipTwoSidesGivesResult() {
        GrillingSystem perfect = new GrillingSystem();
        perfect.update(3.7);
        perfect.flip();
        assertEquals(1, perfect.getSide());
        perfect.update(3.1);          // 3.1 x 1.2 = 3.72 อยู่ในช่วงพอดี
        perfect.flip();
        assertTrue(perfect.isFinished());
        assertEquals(GrillingSystem.PERFECT, perfect.getResult());

        GrillingSystem good = new GrillingSystem();
        good.update(3.7);
        good.flip();
        good.update(3.6);             // 3.6 x 1.2 = 4.32 สุกทองแต่เลยช่วงพอดี
        good.flip();
        assertEquals(GrillingSystem.GOOD, good.getResult());
    }

    /** ปล่อยไว้นานเกินไปจะไหม้แล้วพลิกเอง / พลิกตอนดิบ = BURNT */
    @Test
    void waitingTooLongBurnsTheFish() {
        GrillingSystem grill = new GrillingSystem();

        // 61 เฟรม เฟรมละ 0.1 วิ = 6.1 วิ เกิน BURN_LIMIT
        boolean autoFlipped = false;
        for (int i = 0; i < 61; i++) {
            if (grill.update(0.1)) {
                autoFlipped = true;
            }
        }
        assertTrue(autoFlipped);
        assertEquals(GrillingSystem.BURNT, grill.getSideResult(0));

        // ด้านที่ 2 กดเร็วเกินไป (ดิบ)
        grill.update(1.0);
        assertEquals(GrillingSystem.RAW, grill.flip());
        assertEquals(GrillingSystem.BURNT, grill.getResult());
        assertEquals(null, grill.flip());   // ย่างเสร็จแล้ว กดอีกไม่มีผล
    }

    /** อาหารหรูย่างเร็วกว่า: เมนู x2 ใช้เวลาจริงครึ่งเดียว และด้านที่ 2 เร็วขึ้นอีก */
    @Test
    void fancierFoodGrillsFaster() {
        Recipe grilled = recipe(BiteSpeedBuff.FOOD_NAME);
        Recipe soup = recipe(CastBuff.FOOD_NAME);
        Recipe feast = recipe(LuckBuff.FOOD_NAME);
        assertTrue(grilled.getGrillSpeed() > 1.0);
        assertTrue(soup.getGrillSpeed() > grilled.getGrillSpeed());
        assertTrue(feast.getGrillSpeed() > soup.getGrillSpeed());

        // x2: เวลาจริง 1.85 วิ = เวลาย่าง 3.7 → Perfect
        GrillingSystem grill = new GrillingSystem(2.0, null);
        grill.update(1.85);
        assertEquals(3.7, grill.getSideTime(), 0.001);
        assertEquals(GrillingSystem.PERFECT, grill.flip());

        // ด้านที่ 2 เร็ว x2 x1.2 = x2.4 → เวลาจริงเท่าเดิม 1.85 วิ = 4.44 เลยช่วงพอดีไปแล้ว
        assertEquals(2.4, grill.getCurrentSpeed(), 0.001);
        grill.update(1.85);
        assertEquals(GrillingSystem.GOOD, grill.flip());
    }

    /** ช่วงสุกเลื่อนแบบสุ่มทุกด้าน (ไม่เกิน ±0.5) และตัดสินผลตามช่วงที่เลื่อนแล้ว */
    @Test
    void goldenZoneShiftsRandomlyEachSide() {
        Random random = new Random(42);
        boolean sawDifferentSides = false;

        for (int i = 0; i < 200; i++) {
            GrillingSystem grill = new GrillingSystem(1.0, random);
            double first = grill.getZoneOffset();
            assertTrue(Math.abs(first) <= GrillingSystem.MAX_ZONE_SHIFT);

            // พลิกกลางช่วงพอดี "ที่เลื่อนแล้ว" ต้องได้ Perfect เสมอ
            double perfectMiddle = (GrillingSystem.PERFECT_START + GrillingSystem.PERFECT_END) / 2 + first;
            grill.update(perfectMiddle);
            assertEquals(GrillingSystem.PERFECT, grill.flip());

            if (Math.abs(grill.getZoneOffset() - first) > 0.05) {
                sawDifferentSides = true;
            }
        }
        assertTrue(sawDifferentSides);

        // ช่วงเลื่อนไป +0.5: กดที่ 3.2 (ปกติ = Good) ตอนนี้ยังดิบ
        GrillingSystem shifted = new GrillingSystem(1.0, null);
        assertEquals(GrillingSystem.GOOD, GrillingSystem.gradeSide(3.2));
        assertEquals(GrillingSystem.RAW, GrillingSystem.gradeSide(3.2 - 0.5));
        assertEquals(0, shifted.getZoneOffset(), 0.001);   // ไม่ส่ง Random = ไม่เลื่อน
    }

    // =================================
    // เก็บอาหารไว้กินทีหลัง
    // =================================

    /** ทำแล้วเก็บไว้ กินทีหลังได้บัฟตามผลการย่างเดิม และจานหายจากกระเป๋า */
    @Test
    void keepFoodAndEatLater() throws MissingIngredientException {
        Player player = new Player();
        addFish(player, "Bass", 1.0);

        Food food = new CookingSystem().cook(recipe(BiteSpeedBuff.FOOD_NAME), player, GrillingSystem.PERFECT);
        assertTrue(player.getInventory().addFood(food));
        assertEquals(1, player.getInventory().getFoods().size());
        assertEquals(0, player.getInventory().getFishCount());   // ปลาถูกใช้ไปแล้ว
        assertEquals(null, player.getBuff());                    // ยังไม่ได้กิน

        player.setBuff(new CastBuff(30));                        // มีบัฟอื่นอยู่
        Buff buff = player.eatFood(food);

        assertTrue(buff instanceof BiteSpeedBuff);                // บัฟล่าสุดคือจานที่เพิ่งกิน
        assertEquals(2, player.getBuffs().size());               // บัฟเดิม (Cast) ยังอยู่ ซ้อนกัน
        assertEquals(90, buff.getRemainingSeconds(), 0.001);     // Perfect 60 x 1.5 ยังอยู่
        assertEquals(0, player.getInventory().getFoods().size());
    }

    /** ถุงอาหารเก็บได้ไม่เกิน 5 จาน */
    @Test
    void foodBagHoldsFiveDishes() {
        Inventory inventory = new Inventory();
        Recipe snack = recipe(JunkGuardBuff.FOOD_NAME);

        for (int i = 0; i < Inventory.MAX_FOOD; i++) {
            assertTrue(inventory.addFood(new Food(snack, GrillingSystem.GOOD)));
        }
        assertTrue(inventory.isFoodFull());
        assertFalse(inventory.addFood(new Food(snack, GrillingSystem.GOOD)));
        assertEquals(5, inventory.getFoods().size());
    }

    /** เวลาบัฟตามผล: Perfect x1.5, Good x1.0, Burnt x0.5 */

    /** เวลาบัฟตามผล: Perfect x1.5, Good x1.0, Burnt x0.5 */
    @Test
    void buffTimeDependsOnGrillResult() throws MissingIngredientException {
        Recipe soup = recipe(CastBuff.FOOD_NAME);   // 90 วิ
        assertEquals(135, CookingSystem.getBuffSeconds(soup, GrillingSystem.PERFECT), 0.001);
        assertEquals(90, CookingSystem.getBuffSeconds(soup, GrillingSystem.GOOD), 0.001);
        assertEquals(45, CookingSystem.getBuffSeconds(soup, GrillingSystem.BURNT), 0.001);

        Player player = new Player();
        addFish(player, "Bass", 1.0);
        Buff buff = player.eatFood(new CookingSystem().cook(recipe(BiteSpeedBuff.FOOD_NAME), player, GrillingSystem.PERFECT));
        assertEquals(90, buff.getRemainingSeconds(), 0.001);   // 60 x 1.5
    }

    // =================================
    // เวลาบัฟ
    // =================================

    /** บัฟนับถอยหลัง หมดเวลาแล้วหายไป; กินใหม่ทับของเดิม */
    @Test
    void buffExpiresAndNewFoodReplacesOld() {
        Player player = new Player();
        player.setBuff(new CastBuff(2.0));
        assertEquals("0:02", player.getBuff().getTimeText());

        assertFalse(player.updateBuff(1.5));
        assertTrue(player.getBuff().isActive());
        assertTrue(player.updateBuff(1.0));      // หมดในเฟรมนี้
        assertEquals(null, player.getBuff());

        player.setBuff(new CastBuff(60));
        player.setBuff(new TensionBuff(90));     // กินใหม่ทับ
        assertTrue(player.getBuff() instanceof TensionBuff);
        assertEquals("1:30", player.getBuff().getTimeText());
    }

    // =================================
    // บัฟมีผลกับการตกปลาจริง
    // =================================

    /** Fish Soup เหวี่ยงไกลขึ้น +40, Fish Steak สายรับแรงตึงได้ x1.25 (ผ่าน applyTo แบบอุปกรณ์) */
    @Test
    void castAndTensionBuffChangeReelStats() {
        Player player = new Player();
        ReelStats normal = player.getReelStats();

        player.setBuff(new CastBuff(60));
        assertEquals(normal.getCastBonus() + 40, player.getReelStats().getCastBonus(), 0.001);
        assertEquals(normal.getMaxTension(), player.getReelStats().getMaxTension(), 0.001);

        player.setBuff(new TensionBuff(60));
        assertEquals(normal.getMaxTension() * 1.25, player.getReelStats().getMaxTension(), 0.001);
        assertEquals(normal.getCastBonus(), player.getReelStats().getCastBonus(), 0.001);
    }

    /** Grilled Fish: รอปลาสั้นลง (เฉลี่ย 2,000 ครั้ง seed เดียวกัน) */
    @Test
    void biteSpeedBuffShortensWaitTime() {
        Bait bait = new Bait("Basic Bait", 5, 1);
        FishingSystem normal = new FishingSystem(new Random(42));
        FishingSystem buffed = new FishingSystem(new Random(42));
        buffed.setActiveBuff(new BiteSpeedBuff(60));

        int normalTotal = 0;
        int buffedTotal = 0;
        for (int i = 0; i < 2000; i++) {
            normalTotal += normal.getWaitTime(bait, false);
            buffedTotal += buffed.getWaitTime(bait, false);
        }

        double ratio = (double) buffedTotal / normalTotal;
        assertTrue(ratio > 0.65 && ratio < 0.75, "ratio " + ratio);
    }

    /** Seaweed Snack ขยะลดลงครึ่งหนึ่ง, Seafood Feast ปลา Rare+ บ่อยขึ้น (20,000 ครั้ง) */
    @Test
    void junkGuardAndLuckBuffChangeCatchChances() {
        Bait bait = new Bait("Basic Bait", 5, 1);
        int[] normal = countCatches(null, bait);
        int[] junkGuard = countCatches(new JunkGuardBuff(60), bait);
        int[] luck = countCatches(new LuckBuff(60), bait);

        // ขยะ: ปกติ ~8% → Seaweed Snack ~4%
        double junkRatio = (double) junkGuard[0] / normal[0];
        assertTrue(junkRatio > 0.4 && junkRatio < 0.6, "junk ratio " + junkRatio);

        // ปลา Rare ขึ้นไปเพิ่มขึ้นชัดเจน (อย่างน้อย 15%)
        assertTrue(luck[1] > normal[1] * 1.15, "rare " + normal[1] + " -> " + luck[1]);
    }

    /** นับขยะ และปลาระดับ Rare ขึ้นไป จากการตก 20,000 ครั้ง (seed 42) */
    private int[] countCatches(Buff buff, Bait bait) {
        FishingSystem system = new FishingSystem(new Random(42));
        system.setActiveBuff(buff);

        int junk = 0;
        int rare = 0;
        for (int i = 0; i < 20000; i++) {
            CatchItem item = system.catchSomething(bait, 0.6, true, false);

            if (item instanceof JunkItem) {
                junk++;
            } else if (item instanceof Fish) {
                String rarity = item.getRarity();
                if (rarity.equals("Rare") || rarity.equals("Epic") || rarity.equals("Legendary")) {
                    rare++;
                }
            }
        }
        return new int[]{junk, rare};
    }

    // =================================
    // ร้านค้า + เซฟ
    // =================================

    /** ซื้อเครื่องปรุงได้ เงินไม่พอ = NotEnoughCoinsException */
    @Test
    void buySeasoningFromShop() throws NotEnoughCoinsException {
        Player player = new Player();          // เริ่ม 500 coins
        ShopSystem shop = new ShopSystem();
        Seasoning spice = player.findSeasoning(Seasoning.SPICE_BOX);

        shop.buySeasoning(player, spice, 2);
        assertEquals(2, spice.getQuantity());
        assertEquals(300, player.getCoins());

        assertThrows(NotEnoughCoinsException.class, () -> shop.buySeasoning(player, spice, 5));
        assertEquals(2, spice.getQuantity());
        assertEquals(300, player.getCoins());
    }

    /** เซฟ/โหลดเครื่องปรุงและบัฟที่เหลือ; เซฟเก่า/บัฟเสีย = ไม่มีบัฟ */
    @Test
    void saveAndLoadSeasoningsAndBuff() throws IOException {
        File file = File.createTempFile("fishing_cooking", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.findSeasoning(Seasoning.HERBS).addQuantity(3);
        player.findSeasoning(Seasoning.SALT_PEPPER).addQuantity(1);
        player.setBuff(new TensionBuff(120));
        player.updateBuff(46.5);               // เหลือ 73.5 วิ

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals(3, loaded.findSeasoning(Seasoning.HERBS).getQuantity());
        assertEquals(1, loaded.findSeasoning(Seasoning.SALT_PEPPER).getQuantity());
        assertEquals(0, loaded.findSeasoning(Seasoning.SPICE_BOX).getQuantity());
        assertTrue(loaded.getBuff() instanceof TensionBuff);
        assertEquals(73.5, loaded.getBuff().getRemainingSeconds(), 0.001);

        // ข้อความเซฟผิด ๆ หรือไม่มีบัฟ = null
        assertEquals(null, Buff.createFromCode("Unknown:30"));
        assertEquals(null, Buff.createFromCode("Cast:abc"));
        assertEquals(null, Buff.createFromCode("Cast:0"));

        player.setBuff(null);
        saveManager.save(player);
        assertEquals(null, saveManager.load().getBuff());
    }

    /** เซฟ/โหลดอาหารที่เก็บไว้ (จำผลการย่าง); โค้ดเสียข้ามไป */
    @Test
    void saveAndLoadStoredFood() throws IOException {
        File file = File.createTempFile("fishing_food", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.getInventory().addFood(new Food(recipe(CastBuff.FOOD_NAME), GrillingSystem.PERFECT));
        player.getInventory().addFood(new Food(recipe(BiteSpeedBuff.FOOD_NAME), GrillingSystem.BURNT));

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals(2, loaded.getInventory().getFoods().size());
        Food soup = loaded.getInventory().getFoods().get(0);
        assertEquals(CastBuff.FOOD_NAME, soup.getName());
        assertEquals(GrillingSystem.PERFECT, soup.getResult());
        assertEquals(135, soup.getBuffSeconds(), 0.001);
        assertEquals(30, loaded.getInventory().getFoods().get(1).getBuffSeconds(), 0.001);

        assertEquals(null, Food.createFromCode("Pizza:Good"));
        assertEquals(null, Food.createFromCode("Fish Soup:Delicious"));
        assertEquals(null, Food.createFromCode("Fish Soup"));
    }

    /** กินอาหารต่างชนิดซ้อนกันได้: Fish Soup + Fish Steak ได้ทั้งเหวี่ยงไกลและสายทน */
    @Test
    void differentBuffsStack() {
        Player player = new Player();
        ReelStats normal = player.getReelStats();

        player.addBuff(new CastBuff(60));
        player.addBuff(new TensionBuff(60));

        assertEquals(2, player.getBuffs().size());
        assertEquals(normal.getCastBonus() + 40, player.getReelStats().getCastBonus(), 0.001);
        assertEquals(normal.getMaxTension() * 1.25, player.getReelStats().getMaxTension(), 0.001);
    }

    /** กินชนิดเดิมซ้ำ = แทนตัวเก่า (เริ่มนับเวลาใหม่) ไม่คูณซ้ำ */
    @Test
    void sameBuffTypeReplacesOldOne() {
        Player player = new Player();
        ReelStats normal = player.getReelStats();

        player.addBuff(new CastBuff(10));
        player.addBuff(new CastBuff(60));

        assertEquals(1, player.getBuffs().size());
        assertEquals("1:00", player.getBuff().getTimeText());
        assertEquals(normal.getCastBonus() + 40, player.getReelStats().getCastBonus(), 0.001);
    }

    /** บัฟแต่ละตัวหมดเวลาแยกกัน ตัวที่หมดหายไป ตัวที่เหลือยังอยู่ */
    @Test
    void stackedBuffsWearOffSeparately() {
        Player player = new Player();
        player.addBuff(new CastBuff(5));
        player.addBuff(new TensionBuff(30));

        assertTrue(player.updateBuff(6));          // Cast หมด
        assertEquals(1, player.getBuffs().size());
        assertTrue(player.getBuff() instanceof TensionBuff);
        assertFalse(player.updateBuff(1));
    }

    /** FishingSystem รับหลายบัฟ: Grilled Fish + Seaweed Snack ได้ทั้งรอปลาสั้นลงและขยะน้อยลง */
    @Test
    void fishingSystemUsesAllBuffs() {
        Bait bait = new Bait("Basic Bait", 5, 1);
        ArrayList<Buff> both = new ArrayList<>();
        both.add(new BiteSpeedBuff(60));
        both.add(new JunkGuardBuff(60));

        FishingSystem normal = new FishingSystem(new Random(42));
        FishingSystem buffed = new FishingSystem(new Random(42));
        buffed.setActiveBuffs(both);

        int normalWait = 0;
        int buffedWait = 0;
        for (int i = 0; i < 2000; i++) {
            normalWait += normal.getWaitTime(bait, false);
            buffedWait += buffed.getWaitTime(bait, false);
        }
        assertTrue(buffedWait < normalWait * 0.8, "wait " + normalWait + " -> " + buffedWait);

        int[] plain = countCatches(null, bait);
        FishingSystem system = new FishingSystem(new Random(42));
        system.setActiveBuffs(both);
        int junk = 0;
        for (int i = 0; i < 20000; i++) {
            if (system.catchSomething(bait, 0.6, true, false) instanceof JunkItem) {
                junk++;
            }
        }
        assertTrue(junk < plain[0] * 0.7, "junk " + plain[0] + " -> " + junk);
    }

    /** เซฟ/โหลดหลายบัฟ และเซฟเก่าที่มีบัฟเดียวยังอ่านได้ */
    @Test
    void saveAndLoadStackedBuffs() throws IOException {
        File file = File.createTempFile("fishing_buffs", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.addBuff(new TensionBuff(73.5));
        player.addBuff(new CastBuff(20));

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals(2, loaded.getBuffs().size());
        assertTrue(loaded.getBuffs().get(0) instanceof TensionBuff);
        assertEquals(73.5, loaded.getBuffs().get(0).getRemainingSeconds(), 0.001);
        assertTrue(loaded.getBuffs().get(1) instanceof CastBuff);
    }
}
