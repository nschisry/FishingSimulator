package model.map;

import data.FishData;
import model.catchitem.OldWhiskers;
import system.WorldLayout;

/**
 * แผนที่แม่น้ำ (แผนที่แรกของเกม มีหมู่บ้าน ร้านค้า ตู้ปลา บอร์ดเควส)
 *
 * ใช้ค่าตำแหน่งชุดเดิมจาก WorldLayout ฉากจึงเหมือนก่อนมีแผนที่ทะเลทุกอย่าง
 * บอสของแม่น้ำคือ Old Whiskers
 */
public class RiverMap extends GameMap {

    public static final String ID = "RIVER";

    public RiverMap() {
        super(WorldLayout.WATER_Y, WorldLayout.SHORE_WATER_DEPTH,
                WorldLayout.DOCK_LEFT, WorldLayout.DOCK_WIDTH, WorldLayout.DOCK_LENGTH);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "River";
    }

    /** ปลาแม่น้ำ = ปลาทุกชนิดที่ไม่ใช่ปลาทะเล */
    @Override
    public boolean canCatch(String fishName) {
        return !FishData.isSeaFish(fishName);
    }

    @Override
    public String getBossName() {
        return OldWhiskers.NAME;
    }
}
