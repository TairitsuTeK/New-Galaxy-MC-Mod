package com.tairitsutek.newgc.menu;

/**
 * 银河装备栏的槽位编号和界面坐标。
 * <p>
 * 左列 4 格为隔热服，右列 4 格为太空服；中间一排从左到右依次是
 * 氧气面罩、频率模块、两个氧气罐。
 */
public final class GearLayout {

    public static final int THERMAL_HEAD = 0;
    public static final int THERMAL_CHEST = 1;
    public static final int THERMAL_LEGS = 2;
    public static final int THERMAL_FEET = 3;

    public static final int OXYGEN_MASK = 4;
    public static final int FREQUENCY_MODULE = 5;
    public static final int OXYGEN_TANK_1 = 6;
    public static final int OXYGEN_TANK_2 = 7;

    public static final int SPACESUIT_HEAD = 8;
    public static final int SPACESUIT_CHEST = 9;
    public static final int SPACESUIT_LEGS = 10;
    public static final int SPACESUIT_FEET = 11;

    public static final int COLUMN_THERMAL_X = 8;
    public static final int COLUMN_SPACESUIT_X = 152;
    public static final int MIDDLE_ROW_START_X = 80;
    public static final int TOP_ROW_Y = 8;

    private GearLayout() {
    }

    public static int slotX(int index) {
        if (index <= THERMAL_FEET) {
            return COLUMN_THERMAL_X;
        }
        if (index <= OXYGEN_TANK_2) {
            return MIDDLE_ROW_START_X + (index - OXYGEN_MASK) * 18;
        }
        return COLUMN_SPACESUIT_X;
    }

    public static int slotY(int index) {
        if (index <= THERMAL_FEET) {
            return TOP_ROW_Y + index * 18;
        }
        if (index <= OXYGEN_TANK_2) {
            return TOP_ROW_Y;
        }
        return TOP_ROW_Y + (index - SPACESUIT_HEAD) * 18;
    }
}
