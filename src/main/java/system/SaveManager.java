package system;

import data.FishData;
import exception.FishNotDiscoveredException;
import model.Bait;
import model.catchitem.Fish;
import model.AquariumTank;
import model.FishCollection;
import model.catchitem.JunkItem;
import model.Food;
import model.Player;
import model.Seasoning;
import model.buff.Buff;
import model.equipment.Equipment;
import model.map.RiverMap;
import model.map.SeaMap;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;

/**
 * บันทึกและโหลดเกม
 *
 * เก็บข้อมูลเป็นไฟล์ข้อความ บรรทัดละ 1 ค่า ในรูปแบบ ชื่อ=ค่า เช่น
 *   coins=850
 *   bait.Basic Bait=7
 *   equipment.Reel=2
 *   inventory=Carp:3.5;Bass:1.2:shiny
 *   collection=Carp:3:4.8;Bass:1:1.2
 *   shiny=Bass
 *   junk=Old Boot:2;Tin Can:1;Seaweed:5
 *   tank=Golden Koi;;Arapaima   (ช่องว่าง = อัตโนมัติ)
 *   quests=Species:Salmon:2:1;Night::3:0;Junk::1:1   (แบบ:ค่าเพิ่มเติม:เป้าหมาย:ความคืบหน้า)
 *   questsDone=5
 *   seasoning.Herbs=2
 *   buff=Tension:73.5   (บัฟจากอาหาร แบบ:เวลาที่เหลือ, ว่าง = ไม่มีบัฟ)
 *   food=Fish Soup:Perfect;Grilled Fish:Good   (อาหารที่เก็บไว้ ชื่อ:ผลการย่าง)
 *   seaTicket=true      (ซื้อตั๋วเรือไปทะเลแล้ว)
 *   map=SEA             (แผนที่ที่อยู่ตอนออกเกม RIVER / SEA)
 *
 * ปลาที่เปลี่ยนชื่อแล้ว (เช่น Golden Fish → Golden Mahseer) เซฟเก่าจะถูกแปลงเป็นชื่อใหม่ตอนโหลด
 *
 * เขียนไฟล์ด้วย FileWriter และอ่านไฟล์ด้วย BufferedReader
 */
public class SaveManager {

    /** ไฟล์เซฟอยู่ในโฟลเดอร์ผู้ใช้ จึงใช้ได้ไม่ว่าจะรันเกมจากโฟลเดอร์ไหน */
    public static final String DEFAULT_PATH =
            System.getProperty("user.home") + File.separator + "fishing_simulator_save.properties";

    private final File file;

    // ปลาที่เปลี่ยนชื่อ: เซฟเก่าเขียน OLD_FISH_NAMES[i] → โหลดเป็น NEW_FISH_NAMES[i]
    private static final String[] OLD_FISH_NAMES = {"Golden Fish"};
    private static final String[] NEW_FISH_NAMES = {"Golden Mahseer"};

    // ช่วงน้ำหนักเดิมของปลาที่เปลี่ยนชื่อ {ต่ำสุด, สูงสุด} (ใช้เทียบสัดส่วนเป็นน้ำหนักใหม่)
    private static final double[][] OLD_WEIGHT_RANGES = {{0.5, 3.0}};

    public SaveManager() {
        this(new File(DEFAULT_PATH));
    }

    /** กำหนดไฟล์เองได้ (ใช้ใน JUnit) */
    public SaveManager(File file) {
        this.file = file;
    }

    public boolean hasSave() {
        return file.exists();
    }

    // =================================
    // บันทึก
    // =================================

    public void save(Player player) throws IOException {
        FileWriter writer = new FileWriter(file);

        try {
            writer.write("# Fishing Simulator Save\n");
            writeLine(writer, "coins", String.valueOf(player.getCoins()));

            // เหยื่อ
            for (Bait bait : player.getBaits()) {
                writeLine(writer, "bait." + bait.getName(), String.valueOf(bait.getQuantity()));
            }

            // เครื่องปรุง (แบบเดียวกับเหยื่อ)
            for (Seasoning seasoning : player.getSeasonings()) {
                writeLine(writer, "seasoning." + seasoning.getName(), String.valueOf(seasoning.getQuantity()));
            }

            // อุปกรณ์
            for (Equipment equipment : player.getEquipmentList()) {
                writeLine(writer, "equipment." + equipment.getName(), String.valueOf(equipment.getLevel()));
            }

            // ปลาใน Inventory: ชื่อ:น้ำหนัก;ชื่อ:น้ำหนัก (ตัวเรืองแสงต่อท้าย :shiny)
            String inventory = "";
            for (Fish fish : player.getInventory().getFishes()) {
                if (!inventory.isEmpty()) {
                    inventory += ";";
                }
                inventory += fish.getName() + ":" + fish.getWeight();
                if (fish.isShiny()) {
                    inventory += ":shiny";
                }
            }
            writeLine(writer, "inventory", inventory);

            // ขยะ: ชื่อ:จำนวน;ชื่อ:จำนวน (เก็บแค่จำนวน เพราะขยะชนิดเดียวกันเหมือนกันทุกชิ้น)
            String junkList = "";
            for (String name : JunkItem.ALL_NAMES) {
                int count = player.getInventory().getJunkCount(name);
                if (count == 0) {
                    continue;
                }
                if (!junkList.isEmpty()) {
                    junkList += ";";
                }
                junkList += name + ":" + count;
            }
            writeLine(writer, "junk", junkList);

            // สมุดสะสมปลา: ชื่อ:จำนวนที่จับได้:น้ำหนักมากสุด
            FishCollection collection = player.getCollection();
            String records = "";
            for (String name : collection.getAllCaughtCounts().keySet()) {
                if (!records.isEmpty()) {
                    records += ";";
                }
                records += name
                        + ":" + collection.getCaughtCount(name)
                        + ":" + collection.getBestWeight(name);
            }
            writeLine(writer, "collection", records);
            writeLine(writer, "milestones", String.valueOf(collection.getMilestonesClaimed()));

            // ชนิดที่เคยได้ตัวเรืองแสง: ชื่อ;ชื่อ
            String shinyList = "";
            for (String name : collection.getShinySpecies()) {
                if (!shinyList.isEmpty()) {
                    shinyList += ";";
                }
                shinyList += name;
            }
            writeLine(writer, "shiny", shinyList);

            // ปลาที่เลือกไว้ในตู้ 3 ช่อง: ชื่อ;ชื่อ;ชื่อ (ช่องอัตโนมัติเป็นข้อความว่าง)
            AquariumTank tank = player.getTank();
            String tankList = "";
            for (int i = 0; i < AquariumTank.SLOT_COUNT; i++) {
                if (i > 0) {
                    tankList += ";";
                }
                if (!tank.isAuto(i)) {
                    tankList += tank.getSlot(i);
                }
            }
            writeLine(writer, "tank", tankList);

            // บอร์ดเควส 3 ข้อ และจำนวนเควสที่ทำเสร็จแล้ว
            writeLine(writer, "quests", player.getQuests().toSaveText());
            writeLine(writer, "questsDone", String.valueOf(player.getQuests().getCompletedCount()));

            // บัฟจากอาหารที่ยังเหลือเวลา คั่นด้วย ; เช่น "Tension:73.5;Cast:20.0"
            String buffText = "";
            for (Buff buff : player.getBuffs()) {
                if (!buffText.isEmpty()) {
                    buffText += ";";
                }
                buffText += buff.getSaveCode();
            }
            writeLine(writer, "buff", buffText);

            // อาหารที่เก็บไว้กินทีหลัง
            String foodList = "";
            for (Food food : player.getInventory().getFoods()) {
                if (!foodList.isEmpty()) {
                    foodList += ";";
                }
                foodList += food.getSaveCode();
            }
            writeLine(writer, "food", foodList);

            // แผนที่: ซื้อตั๋วเรือแล้วไหม และอยู่แผนที่ไหน
            writeLine(writer, "seaTicket", String.valueOf(player.isSeaUnlocked()));
            writeLine(writer, "map", player.getMapId());

            // เวลาในเกม
            writeLine(writer, "day", String.valueOf(player.getClock().getDay()));
            writeLine(writer, "hour", String.valueOf(player.getClock().getHour()));

        } finally {
            // ปิดไฟล์เสมอ แม้จะเกิด error ระหว่างเขียน
            writer.close();
        }
    }

    private void writeLine(FileWriter writer, String key, String value) throws IOException {
        writer.write(key + "=" + value + "\n");
    }

    // =================================
    // โหลด
    // =================================

    public Player load() throws IOException {
        HashMap<String, String> data = readFile();

        Player player = new Player();

        player.setCoins(readInt(data, "coins", player.getCoins()));

        for (Bait bait : player.getBaits()) {
            bait.setQuantity(readInt(data, "bait." + bait.getName(), bait.getQuantity()));
        }

        // เครื่องปรุง (เซฟเก่าไม่มีค่านี้ = 0 ชิ้น)
        for (Seasoning seasoning : player.getSeasonings()) {
            seasoning.setQuantity(readInt(data, "seasoning." + seasoning.getName(), 0));
        }

        for (Equipment equipment : player.getEquipmentList()) {
            equipment.setLevel(readInt(data, "equipment." + equipment.getName(), 1));
        }

        // ปลาใน Inventory
        String inventory = readText(data, "inventory");
        if (!inventory.isEmpty()) {
            for (String entry : inventory.split(";")) {
                String[] parts = entry.split(":");

                // 2 ส่วน = ปลาปกติ (เซฟเก่า), 3 ส่วน = มี :shiny ต่อท้าย
                if (parts.length != 2 && parts.length != 3) {
                    continue;
                }

                Fish fish = FishData.createFish(updateFishName(parts[0]));
                if (fish != null) {
                    fish.setWeight(updateFishWeight(parts[0], Double.parseDouble(parts[1])));
                    if (parts.length == 3 && parts[2].equals("shiny")) {
                        fish.setShiny(true);
                    }
                    player.getInventory().addFish(fish);
                }
            }
        }

        // ขยะ (เซฟเก่าไม่มีค่านี้ = ไม่มีขยะ)
        String junkList = readText(data, "junk");
        if (!junkList.isEmpty()) {
            for (String entry : junkList.split(";")) {
                String[] parts = entry.split(":");
                if (parts.length != 2) {
                    continue;
                }

                int count = 0;
                try {
                    count = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    count = 0;
                }

                for (int i = 0; i < count; i++) {
                    player.getInventory().addJunk(new JunkItem(parts[0]));
                }
            }
        }

        // สมุดสะสมปลา
        FishCollection collection = player.getCollection();
        String records = readText(data, "collection");
        if (!records.isEmpty()) {
            for (String entry : records.split(";")) {
                String[] parts = entry.split(":");
                if (parts.length != 3) {
                    continue;
                }
                collection.setRecord(
                        updateFishName(parts[0]),
                        Integer.parseInt(parts[1]),
                        updateFishWeight(parts[0], Double.parseDouble(parts[2])));
            }
        }
        collection.setMilestonesClaimed(readInt(data, "milestones", 0));

        // ชนิดที่เคยได้ตัวเรืองแสง (เซฟเก่าไม่มีค่านี้ = ยังไม่เคยได้)
        String shinyList = readText(data, "shiny");
        if (!shinyList.isEmpty()) {
            for (String name : shinyList.split(";")) {
                collection.addShiny(updateFishName(name));
            }
        }

        // ปลาในตู้ (เซฟเก่าไม่มีค่านี้ = อัตโนมัติทุกช่อง)
        // ต้องโหลดหลังสมุดสะสมปลา เพราะ setSlot ตรวจว่าค้นพบแล้วหรือยัง
        String tankList = readText(data, "tank");
        if (!tankList.isEmpty()) {
            // ใส่ -1 เพื่อเก็บช่องว่างท้ายข้อความไว้ด้วย เช่น "Carp;;" ได้ 3 ช่อง
            String[] names = tankList.split(";", -1);

            for (int i = 0; i < names.length && i < AquariumTank.SLOT_COUNT; i++) {
                if (names[i].isEmpty()) {
                    continue;
                }
                try {
                    player.getTank().setSlot(i, updateFishName(names[i]), collection);
                } catch (FishNotDiscoveredException e) {
                    // เซฟผิดพลาด (ปลายังไม่ค้นพบ) ปล่อยช่องนั้นเป็นอัตโนมัติ
                }
            }
        }

        // ตั๋วเรือ (เซฟเก่าไม่มีค่านี้ = ยังไม่มีตั๋ว)
        // อ่านก่อนเควส เพราะเควสจับปลาทะเลใช้ได้เฉพาะคนที่มีตั๋ว
        player.setSeaUnlocked(readText(data, "seaTicket").equals("true"));

        // บอร์ดเควส (เซฟเก่าไม่มีค่านี้ = ใช้เควสที่สุ่มไว้ตอนสร้าง Player)
        String questList = readText(data, "quests");
        if (!questList.isEmpty()) {
            player.getQuests().loadSaveText(questList);
        }
        player.getQuests().setCompletedCount(readInt(data, "questsDone", 0));

        // บัฟจากอาหาร (เซฟเก่ามีบัฟเดียวก็อ่านได้ / ข้อความผิดรูปแบบ = ข้ามตัวนั้น)
        String buffText = readText(data, "buff");
        if (!buffText.isEmpty()) {
            for (String code : buffText.split(";")) {
                player.addBuff(Buff.createFromCode(code));
            }
        }

        // อาหารที่เก็บไว้ (เซฟเก่าไม่มีค่านี้ = ไม่มีอาหาร, จานที่อ่านไม่ออกข้ามไป)
        String foodList = readText(data, "food");
        if (!foodList.isEmpty()) {
            for (String code : foodList.split(";")) {
                Food food = Food.createFromCode(code);
                if (food != null) {
                    player.getInventory().addFood(food);
                }
            }
        }

        // แผนที่ (เซฟเก่าไม่มีค่านี้ = อยู่แม่น้ำ)
        // อยู่ทะเลได้เฉพาะคนที่มีตั๋ว (เซฟเสีย/แก้ไฟล์เอง = กลับแม่น้ำ)
        if (readText(data, "map").equals(SeaMap.ID) && player.isSeaUnlocked()) {
            player.setMapId(SeaMap.ID);
        } else {
            player.setMapId(RiverMap.ID);
        }

        // เวลาในเกม (เซฟเก่าไม่มีค่านี้ ใช้วันที่ 1 เวลา 08:00)
        int day = readInt(data, "day", 1);
        double hour = 8.0;
        String hourText = readText(data, "hour");
        if (!hourText.isEmpty()) {
            try {
                hour = Double.parseDouble(hourText);
            } catch (NumberFormatException e) {
                hour = 8.0;
            }
        }
        player.getClock().setTime(day, hour);

        return player;
    }

    /**
     * อ่านไฟล์ทีละบรรทัด แยกเป็น ชื่อ กับ ค่า แล้วเก็บไว้ใน HashMap
     * บรรทัดที่ขึ้นต้นด้วย # เป็นคอมเมนต์ ข้ามไป
     */
    private HashMap<String, String> readFile() throws IOException {
        HashMap<String, String> data = new HashMap<>();
        BufferedReader reader = new BufferedReader(new FileReader(file));

        try {
            String line = reader.readLine();

            while (line != null) {
                // เซฟรุ่นเก่ามีเครื่องหมาย \ หน้าช่องว่างและ : ให้ลบออก
                line = line.replace("\\", "");

                int equalsIndex = line.indexOf('=');

                if (!line.startsWith("#") && equalsIndex > 0) {
                    String key = line.substring(0, equalsIndex);
                    String value = line.substring(equalsIndex + 1);
                    data.put(key, value);
                }

                line = reader.readLine();
            }
        } finally {
            reader.close();
        }

        return data;
    }

    public void deleteSave() {
        if (file.exists()) {
            file.delete();
        }
    }

    // =================================
    // แปลงชื่อปลาจากเซฟเก่า
    // =================================

    /** ตำแหน่งของชื่อนี้ใน OLD_FISH_NAMES (-1 = ไม่ใช่ชื่อเก่า) */
    private int findOldName(String name) {
        for (int i = 0; i < OLD_FISH_NAMES.length; i++) {
            if (OLD_FISH_NAMES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** ชื่อเก่า → ชื่อใหม่ (ชื่อที่ไม่ได้เปลี่ยนคืนค่าเดิม) */
    private String updateFishName(String name) {
        int index = findOldName(name);
        return (index < 0) ? name : NEW_FISH_NAMES[index];
    }

    /**
     * น้ำหนักของปลาที่เปลี่ยนชื่อ: เทียบสัดส่วนจากช่วงน้ำหนักเดิมไปช่วงใหม่
     * เช่น Golden Fish 3.0 kg (หนักสุดของเดิม) → Golden Mahseer 40.0 kg (หนักสุดของใหม่)
     * ราคาขายจึงเท่าเดิม (ราคาคิดจากสัดส่วนน้ำหนัก)
     */
    private double updateFishWeight(String oldName, double weight) {
        int index = findOldName(oldName);
        if (index < 0) {
            return weight;
        }

        Fish template = FishData.createFish(NEW_FISH_NAMES[index]);
        double oldMin = OLD_WEIGHT_RANGES[index][0];
        double oldMax = OLD_WEIGHT_RANGES[index][1];
        double ratio = (weight - oldMin) / (oldMax - oldMin);
        double newWeight = template.getMinWeight() + ratio * (template.getMaxWeight() - template.getMinWeight());

        return Math.round(newWeight * 100.0) / 100.0;
    }

    /** อ่านข้อความ ถ้าไม่มีให้เป็นข้อความว่าง */
    private String readText(HashMap<String, String> data, String key) {
        String value = data.get(key);
        return (value == null) ? "" : value;
    }

    /** อ่านตัวเลข ถ้าไม่มีหรือผิดรูปแบบ ใช้ค่าเริ่มต้น */
    private int readInt(HashMap<String, String> data, String key, int defaultValue) {
        String value = data.get(key);

        if (value == null) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
