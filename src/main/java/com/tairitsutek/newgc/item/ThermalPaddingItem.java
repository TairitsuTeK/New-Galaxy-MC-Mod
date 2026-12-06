package com.tairitsutek.newgc.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;

/**
 * 隔热服部件。只用于银河装备栏左侧的四个隔热槽。
 */
public class ThermalPaddingItem extends ArmorItem {

    public ThermalPaddingItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }
}
