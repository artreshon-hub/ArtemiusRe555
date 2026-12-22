package com.example.tameall;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(TameAll.MODID)
public final class TameAll {
    public static final String MODID = "tameall";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final RegistryObject<Item> COOKIE = item("powder_cookie");
    private static final RegistryObject<Item> BELL = item("golden_bell");
    private static final RegistryObject<Item> SHARD = item("void_shard");

    private static final RegistryObject<Item> BED = item("pet_bed");
    private static final RegistryObject<Item> TOY = item("pet_ball");
    private static final RegistryObject<Item> TREAT = item("growth_treat");

    private static final String OWNER = "tameall_owner";
    private static final String AGE = "tameall_age";
    private static final int ADULT = 72000; // 3 игровых дня в тиках

    private static RegistryObject<Item> item(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().setId(ITEMS.key(name))));
    }

    public TameAll(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModBusGroup());
        BuildCreativeModeTabContentsEvent.BUS.addListener(e -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(COOKIE.get());
                e.accept(BELL.get());
                e.accept(SHARD.get());
                e.accept(BED.get());
                e.accept(TOY.get());
                e.accept(TREAT.get());
            }
        });
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(TameAll::interact);
        LivingEvent.LivingTickEvent.BUS.addListener(TameAll::tick);
        LivingChangeTargetEvent.BUS.addListener(TameAll::target);
    }

    // предмет приручения и еда для каждого вида
    private static Item tamingItem(Mob mob) {
        return switch (mob.getType().getDescriptionId()) {
            case "entity.minecraft.creeper" -> COOKIE.get();
            case "entity.minecraft.cow" -> BELL.get();
            case "entity.minecraft.enderman" -> SHARD.get();
            default -> null;
        };
    }

    private static Item food(Mob mob) {
        return switch (mob.getType().getDescriptionId()) {
            case "entity.minecraft.creeper" -> Items.GUNPOWDER;
            case "entity.minecraft.cow" -> Items.WHEAT;
            default -> Items.CHORUS_FRUIT;
        };
    }

    private static boolean interact(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return false;
        if (!(event.getTarget() instanceof Mob mob) || tamingItem(mob) == null) return false;
        Player player = event.getEntity();
        ItemStack stack = player.getItemInHand(event.getHand());

        if (player.level().isClientSide()) {
            if (!stack.is(tamingItem(mob))) return false;
            event.setCancellationResult(InteractionResult.SUCCESS);
            return true;
        }

        CompoundTag data = mob.getPersistentData();
        String owner = data.getStringOr(OWNER, "");
        String me = player.getUUID().toString();

        if (owner.isEmpty() && stack.is(tamingItem(mob))) {
            stack.shrink(1);
            data.putString(OWNER, me);
            data.putInt(AGE, 0);
            mob.setPersistenceRequired();
            mob.setTarget(null);
            grow(mob, 0);
            mob.setHealth(mob.getMaxHealth());
            player.sendSystemMessage(Component.translatable("msg.tameall.tamed", mob.getDisplayName()));
        } else if (owner.equals(me) && stack.is(food(mob))) {
            stack.shrink(1);
            mob.heal(4);
            data.putInt(AGE, Math.min(ADULT, data.getIntOr(AGE, 0) + 2400));
            grow(mob, data.getIntOr(AGE, 0));
        } else if (owner.equals(me) && stack.is(BED.get()) && !data.getBooleanOr("tameall_bed", false)) {
            stack.shrink(1);
            data.putBoolean("tameall_bed", true);
        } else if (owner.equals(me) && stack.is(TOY.get())) {
            stack.shrink(1);
            data.putInt("tameall_joy", 300); // 5 минут быстрого роста
        } else if (owner.equals(me) && stack.is(TREAT.get())) {
            stack.shrink(1);
            data.putInt(AGE, Math.min(ADULT, data.getIntOr(AGE, 0) + 24000));
            grow(mob, data.getIntOr(AGE, 0));
        } else if (owner.equals(me) && stack.is(Items.STICK)) {
            int energy = data.getIntOr("tameall_energy", 100);
            if (energy >= 40) {
                data.putInt("tameall_energy", energy - 40);
                ability(mob, player);
            } else {
                player.sendSystemMessage(Component.translatable("msg.tameall.tired", mob.getDisplayName()));
            }
        } else if (owner.equals(me) && stack.isEmpty() && player.isShiftKeyDown()) {
            player.sendSystemMessage(Component.translatable("msg.tameall.stats", mob.getDisplayName(),
                    (int) mob.getHealth(), (int) mob.getMaxHealth(), data.getIntOr(AGE, 0) * 100 / ADULT, data.getIntOr("tameall_energy", 100)));
        } else if (owner.equals(me) && stack.isEmpty() && data.getIntOr(AGE, 0) >= ADULT) {
            player.startRiding(mob); // пока без управления
        } else {
            return false;
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }

    private static void grow(Mob mob, int age) {
        double progress = (double) age / ADULT;
        AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(0.5 + 0.5 * progress);
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            double base = health.getBaseValue();
            CompoundTag data = mob.getPersistentData();
            if (!data.contains("tameall_hp")) data.putDouble("tameall_hp", base);
            health.setBaseValue(data.getDoubleOr("tameall_hp", base) * (0.6 + 0.9 * progress));
        }
    }

    private static boolean tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || mob.tickCount % 20 != 0) return false;
        CompoundTag data = mob.getPersistentData();
        String owner = data.getStringOr(OWNER, "");
        if (owner.isEmpty()) return false;
        int joy = data.getIntOr("tameall_joy", 0);
        if (joy > 0) data.putInt("tameall_joy", joy - 1);
        int age = Math.min(ADULT, data.getIntOr(AGE, 0) + (joy > 0 ? 40 : 20));
        data.putInt(AGE, age);
        grow(mob, age);
        // сон: ночью или без сил питомец стоит на месте и восстанавливается
        int energy = data.getIntOr("tameall_energy", 100);
        boolean sleeping = energy < 20 || (mob.level().isDarkOutside() && energy < 100);
        int gain = sleeping ? (data.getBooleanOr("tameall_bed", false) ? 5 : 2) : (mob.tickCount % 100 == 0 ? 1 : 0);
        data.putInt("tameall_energy", Math.min(100, energy + gain));
        if (sleeping) {
            mob.getNavigation().stop();
            return false;
        }
        for (Player p : mob.level().players()) {
            if (!p.getUUID().toString().equals(owner)) continue;
            if (!mob.isVehicle() && mob.distanceTo(p) > 4) mob.getNavigation().moveTo(p, 1.2);
            passive(mob, p);
        }
        return false;
    }

    private static void passive(Mob mob, Player owner) {
        if (mob.distanceTo(owner) > 8) return;
        switch (mob.getType().getDescriptionId()) {
            case "entity.minecraft.creeper" -> {
                for (Mob other : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(16))) {
                    if (other.getType().getDescriptionId().equals("entity.minecraft.phantom")) {
                        other.setTarget(null);
                        other.push(0, 1, 0);
                    }
                }
            }
            case "entity.minecraft.cow" -> {
                owner.removeEffect(MobEffects.POISON);
                owner.removeEffect(MobEffects.WITHER);
            }
            default -> {
                for (ItemEntity drop : mob.level().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(8))) {
                    if (drop.tickCount > 100) drop.setPos(owner.getX(), owner.getY(), owner.getZ());
                }
            }
        }
    }

    private static void ability(Mob mob, Player owner) {
        var enemies = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8),
                m -> m != mob && m instanceof Enemy && m.getPersistentData().getStringOr(OWNER, "").isEmpty());
        switch (mob.getType().getDescriptionId()) {
            case "entity.minecraft.creeper" -> enemies.forEach(m -> m.hurt(mob.damageSources().mobAttack(mob), 10));
            case "entity.minecraft.cow" -> {
                owner.heal(8);
                for (Mob pet : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8))) {
                    if (!pet.getPersistentData().getStringOr(OWNER, "").isEmpty()) pet.heal(8);
                }
            }
            default -> {
                if (enemies.isEmpty()) return;
                Mob enemy = enemies.get(0);
                double x = owner.getX(), y = owner.getY(), z = owner.getZ();
                owner.teleportTo(enemy.getX(), enemy.getY(), enemy.getZ());
                enemy.teleportTo(x, y, z);
            }
        }
    }

    // прирученный моб не нападает на хозяина
    private static boolean target(LivingChangeTargetEvent event) {
        return event.getNewTarget() instanceof Player p
                && event.getEntity().getPersistentData().getStringOr(OWNER, "").equals(p.getUUID().toString());
    }
}
