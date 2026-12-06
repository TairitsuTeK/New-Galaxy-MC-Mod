package com.tairitsutek.newgc.item;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.item.material.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

/**
 * 玩家可穿戴装备：氧气面罩、重型太空服和钛合金太空服。
 * <p>
 * 面罩与两套头盔都绑定到现有氧气系统；没有头部供氧装备时，
 * 在非主世界维度无法使用氧气储备。
 */
public final class WearablesItem {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(NewGalaxyMain.MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, NewGalaxyMain.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> OXYGEN_MASK_MATERIAL =
            registerMaterial("oxygen_mask", 0, 0, 0, 0, 0,
                    SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F,
                    () -> Ingredient.of(Items.GLASS));
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HEAVY_DUTY_MATERIAL =
            registerMaterial("heavy_duty", 3, 8, 6, 3, 12,
                    SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.0F,
                    () -> Ingredient.of(Material.HEAVY_ALLOY_PLATE.get()));
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TITANIUM_MATERIAL =
            registerMaterial("titanium", 4, 9, 7, 4, 18,
                    SoundEvents.ARMOR_EQUIP_IRON, 2.0F, 0.0F,
                    () -> Ingredient.of(Material.TITANIUM.plate().get()));

    /** 隔热服：轻量、低护甲，只作为隔热层使用。 */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> THERMAL_MATERIAL =
            registerMaterial("thermal", 1, 3, 2, 1, 5,
                    SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F,
                    () -> Ingredient.of(Items.LEATHER));

    public static final DeferredItem<ArmorItem> OXYGEN_MASK =
            registerHelmet("oxygen_mask", OXYGEN_MASK_MATERIAL);

    public static final DeferredItem<ArmorItem> HEAVY_DUTY_HELMET =
            registerHelmet("heavy_duty_helmet", HEAVY_DUTY_MATERIAL);
    public static final DeferredItem<ArmorItem> HEAVY_DUTY_CHESTPLATE =
            registerArmor("heavy_duty_chestplate", HEAVY_DUTY_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> HEAVY_DUTY_LEGGINGS =
            registerArmor("heavy_duty_leggings", HEAVY_DUTY_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> HEAVY_DUTY_BOOTS =
            registerArmor("heavy_duty_boots", HEAVY_DUTY_MATERIAL, ArmorItem.Type.BOOTS);

    public static final DeferredItem<ArmorItem> TITANIUM_HELMET =
            registerHelmet("titanium_helmet", TITANIUM_MATERIAL);
    public static final DeferredItem<ArmorItem> TITANIUM_CHESTPLATE =
            registerArmor("titanium_chestplate", TITANIUM_MATERIAL, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> TITANIUM_LEGGINGS =
            registerArmor("titanium_leggings", TITANIUM_MATERIAL, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> TITANIUM_BOOTS =
            registerArmor("titanium_boots", TITANIUM_MATERIAL, ArmorItem.Type.BOOTS);

    public static final DeferredItem<ArmorItem> THERMAL_HELMET =
            registerThermal("thermal_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> THERMAL_CHESTPLATE =
            registerThermal("thermal_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> THERMAL_LEGGINGS =
            registerThermal("thermal_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> THERMAL_BOOTS =
            registerThermal("thermal_boots", ArmorItem.Type.BOOTS);

    private WearablesItem() {
    }

    /** 任意可提供氧气的头部装备。 */
    public static boolean isOxygenHelmet(ItemStack stack) {
        return stack.is(OXYGEN_MASK.get())
                || stack.is(HEAVY_DUTY_HELMET.get())
                || stack.is(TITANIUM_HELMET.get());
    }

    /** 是否是对应部位的太空服。 */
    public static boolean isSpacesuitArmor(ItemStack stack, EquipmentSlot slot) {
        if (!(stack.getItem() instanceof ArmorItem armor)
                || armor.getEquipmentSlot() != slot) {
            return false;
        }
        return stack.is(HEAVY_DUTY_HELMET.get())
                || stack.is(HEAVY_DUTY_CHESTPLATE.get())
                || stack.is(HEAVY_DUTY_LEGGINGS.get())
                || stack.is(HEAVY_DUTY_BOOTS.get())
                || stack.is(TITANIUM_HELMET.get())
                || stack.is(TITANIUM_CHESTPLATE.get())
                || stack.is(TITANIUM_LEGGINGS.get())
                || stack.is(TITANIUM_BOOTS.get());
    }

    /** 是否是对应部位的隔热服。 */
    public static boolean isThermalArmor(ItemStack stack, EquipmentSlot slot) {
        return stack.getItem() instanceof ThermalPaddingItem armor
                && armor.getEquipmentSlot() == slot;
    }

    private static DeferredItem<ArmorItem> registerArmor(String name,
                                                          Holder<ArmorMaterial> material,
                                                          ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(material, type,
                new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    }

    private static DeferredItem<ArmorItem> registerHelmet(String name,
                                                           Holder<ArmorMaterial> material) {
        return ITEMS.register(name, () -> new OxygenHelmetItem(material,
                ArmorItem.Type.HELMET,
                new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    }

    private static DeferredItem<ArmorItem> registerThermal(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ThermalPaddingItem(THERMAL_MATERIAL, type,
                new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> registerMaterial(
            String name, int helmet, int chest, int leggings, int boots, int enchantment,
            Holder<net.minecraft.sounds.SoundEvent> equipSound, float toughness,
            float knockbackResistance,
            java.util.function.Supplier<Ingredient> repairIngredient) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, name);
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, helmet);
        defense.put(ArmorItem.Type.CHESTPLATE, chest);
        defense.put(ArmorItem.Type.LEGGINGS, leggings);
        defense.put(ArmorItem.Type.BOOTS, boots);
        defense.put(ArmorItem.Type.BODY, chest);
        return ARMOR_MATERIALS.register(name, () -> new ArmorMaterial(
                defense, enchantment, equipSound, repairIngredient,
                List.of(new ArmorMaterial.Layer(id)), toughness, knockbackResistance));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
    }
}
