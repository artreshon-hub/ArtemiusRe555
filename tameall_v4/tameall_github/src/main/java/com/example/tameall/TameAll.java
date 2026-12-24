package com.example.tameall;

import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
    private static final RegistryObject<Item> GUIDE = ITEMS.register("guide_book",
            () -> new GuideItem(new Item.Properties().stacksTo(1).setId(ITEMS.key("guide_book"))));
    private static final RegistryObject<Item> SADDLE = item("special_saddle");
    static {
        item("icon_heart");
        item("icon_energy");
        item("icon_food");
    }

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
                e.accept(GUIDE.get());
                e.accept(SADDLE.get());
            }
        });
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(TameAll::interact);
        LivingEvent.LivingTickEvent.BUS.addListener(TameAll::tick);
        LivingChangeTargetEvent.BUS.addListener(TameAll::target);
        RegisterCommandsEvent.BUS.addListener(e -> e.getDispatcher().register(
                Commands.literal("tameall").executes(c -> {
                    Menus.pets(c.getSource().getPlayerOrException());
                    return 1;
                })));
        if (FMLEnvironment.dist == Dist.CLIENT) ClientKeys.init();
    }

    static final String[][] MOBS = {
        new String[]{"creeper", "Крипер", "@powder_cookie", "gunpowder"},
        new String[]{"cow", "Корова", "@golden_bell", "wheat"},
        new String[]{"enderman", "Эндермен", "chorus_fruit", "ender_pearl"},
        new String[]{"zombie", "Зомби", "rotten_flesh", "beef"},
        new String[]{"husk", "Кадавр", "rabbit_foot", "rotten_flesh"},
        new String[]{"drowned", "Утопленник", "nautilus_shell", "cod"},
        new String[]{"zombie_villager", "Зомби-житель", "golden_apple", "bread"},
        new String[]{"skeleton", "Скелет", "bone", "bone_meal"},
        new String[]{"stray", "Зимогор", "snowball", "bone"},
        new String[]{"bogged", "Болотник", "red_mushroom", "bone_meal"},
        new String[]{"parched", "Иссохший", "cactus", "bone"},
        new String[]{"wither_skeleton", "Визер-скелет", "wither_rose", "coal"},
        new String[]{"spider", "Паук", "spider_eye", "string"},
        new String[]{"cave_spider", "Пещерный паук", "fermented_spider_eye", "string"},
        new String[]{"silverfish", "Чешуйница", "cobblestone", "stone"},
        new String[]{"endermite", "Эндермит", "end_stone", "chorus_fruit"},
        new String[]{"slime", "Слизень", "slime_ball", "slime_ball"},
        new String[]{"magma_cube", "Магмовый куб", "magma_cream", "magma_cream"},
        new String[]{"sulfur_cube", "Серный куб", "redstone", "slime_ball"},
        new String[]{"witch", "Ведьма", "glowstone_dust", "sugar"},
        new String[]{"pillager", "Разбойник", "emerald", "bread"},
        new String[]{"vindicator", "Поборник", "iron_axe", "bread"},
        new String[]{"evoker", "Заклинатель", "totem_of_undying", "emerald"},
        new String[]{"vex", "Вредина", "iron_sword", "lapis_lazuli"},
        new String[]{"illusioner", "Иллюзор", "lapis_lazuli", "bread"},
        new String[]{"ravager", "Разоритель", "saddle", "hay_block"},
        new String[]{"phantom", "Фантом", "phantom_membrane", "rotten_flesh"},
        new String[]{"blaze", "Ифрит", "blaze_rod", "coal"},
        new String[]{"breeze", "Вихрь", "breeze_rod", "wind_charge"},
        new String[]{"ghast", "Гаст", "ghast_tear", "gunpowder"},
        new String[]{"happy_ghast", "Счастливый гаст", "cake", "snowball"},
        new String[]{"guardian", "Страж", "prismarine_shard", "cod"},
        new String[]{"elder_guardian", "Древний страж", "prismarine_crystals", "salmon"},
        new String[]{"shulker", "Шалкер", "shulker_shell", "chorus_fruit"},
        new String[]{"piglin", "Пиглин", "gold_ingot", "porkchop"},
        new String[]{"piglin_brute", "Брутальный пиглин", "gold_block", "cooked_porkchop"},
        new String[]{"zombified_piglin", "Зомби-пиглин", "gold_nugget", "rotten_flesh"},
        new String[]{"hoglin", "Хоглин", "crimson_fungus", "crimson_roots"},
        new String[]{"zoglin", "Зоглин", "warped_fungus", "rotten_flesh"},
        new String[]{"strider", "Лавомерка", "warped_fungus_on_a_stick", "warped_fungus"},
        new String[]{"warden", "Хранитель", "echo_shard", "sculk"},
        new String[]{"creaking", "Скрипун", "resin_clump", "pale_oak_sapling"},
        new String[]{"wither", "Иссушитель", "nether_star", "coal"},
        new String[]{"pig", "Свинья", "golden_carrot", "carrot"},
        new String[]{"sheep", "Овца", "shears", "wheat"},
        new String[]{"chicken", "Курица", "egg", "wheat_seeds"},
        new String[]{"mooshroom", "Грибная корова", "mushroom_stew", "red_mushroom"},
        new String[]{"rabbit", "Кролик", "dandelion", "carrot"},
        new String[]{"horse", "Лошадь", "golden_apple", "apple"},
        new String[]{"donkey", "Осёл", "golden_carrot", "apple"},
        new String[]{"mule", "Мул", "apple", "wheat"},
        new String[]{"skeleton_horse", "Лошадь-скелет", "bone_block", "bone"},
        new String[]{"zombie_horse", "Лошадь-зомби", "red_mushroom", "rotten_flesh"},
        new String[]{"camel", "Верблюд", "dead_bush", "cactus"},
        new String[]{"llama", "Лама", "white_carpet", "hay_block"},
        new String[]{"trader_llama", "Лама торговца", "lead", "wheat"},
        new String[]{"goat", "Коза", "goat_horn", "wheat"},
        new String[]{"wolf", "Волк", "cooked_beef", "bone"},
        new String[]{"cat", "Кошка", "cooked_cod", "salmon"},
        new String[]{"ocelot", "Оцелот", "cooked_salmon", "cod"},
        new String[]{"fox", "Лиса", "sweet_berries", "glow_berries"},
        new String[]{"panda", "Панда", "sugar_cane", "bamboo"},
        new String[]{"polar_bear", "Белый медведь", "salmon", "cod"},
        new String[]{"bee", "Пчела", "honeycomb", "poppy"},
        new String[]{"parrot", "Попугай", "cookie", "wheat_seeds"},
        new String[]{"bat", "Летучая мышь", "glow_berries", "apple"},
        new String[]{"frog", "Лягушка", "lily_pad", "slime_ball"},
        new String[]{"tadpole", "Головастик", "seagrass", "kelp"},
        new String[]{"turtle", "Черепаха", "turtle_scute", "seagrass"},
        new String[]{"axolotl", "Аксолотль", "tropical_fish_bucket", "tropical_fish"},
        new String[]{"dolphin", "Дельфин", "heart_of_the_sea", "cod"},
        new String[]{"squid", "Спрут", "ink_sac", "kelp"},
        new String[]{"glow_squid", "Светящийся спрут", "glow_ink_sac", "glow_berries"},
        new String[]{"cod", "Треска", "kelp", "seagrass"},
        new String[]{"salmon", "Лосось", "sea_pickle", "seagrass"},
        new String[]{"tropical_fish", "Тропическая рыба", "brain_coral", "seagrass"},
        new String[]{"pufferfish", "Иглобрюх", "tube_coral", "seagrass"},
        new String[]{"sniffer", "Нюхач", "torchflower_seeds", "torchflower"},
        new String[]{"armadillo", "Броненосец", "brush", "spider_eye"},
        new String[]{"allay", "Тихоня", "amethyst_shard", "cookie"},
        new String[]{"nautilus", "Наутилус", "pufferfish", "tropical_fish"},
        new String[]{"villager", "Житель", "emerald_block", "bread"},
        new String[]{"wandering_trader", "Странствующий торговец", "diamond", "milk_bucket"},
        new String[]{"iron_golem", "Железный голем", "poppy", "iron_ingot"},
        new String[]{"snow_golem", "Снежный голем", "carved_pumpkin", "snowball"},
        new String[]{"copper_golem", "Медный голем", "copper_ingot", "honeycomb"}
    };

    static String[] info(Mob mob) {
        String id = mob.getType().getDescriptionId();
        for (String[] m : MOBS) if (id.equals("entity.minecraft." + m[0])) return m;
        return null;
    }

    static Item find(String name) {
        String full = name.startsWith("@") ? MODID + ":" + name.substring(1) : "minecraft:" + name;
        return ForgeRegistries.ITEMS.getValue(Identifier.parse(full));
    }

    private static Item tamingItem(Mob mob) {
        String[] m = info(mob);
        return m == null ? null : find(m[2]);
    }

    // мод -> {пассивная, активная}
    private static final java.util.Map<String, String[]> SKILLS = new java.util.HashMap<>();
    static {
        SKILLS.put("zombie", new String[]{"strength", "hit"});
        SKILLS.put("husk", new String[]{"food", "weak"});
        SKILLS.put("drowned", new String[]{"dolphin", "pull"});
        SKILLS.put("zombie_villager", new String[]{"hero", "cure"});
        SKILLS.put("skeleton", new String[]{"night", "smash"});
        SKILLS.put("stray", new String[]{"resist", "freeze"});
        SKILLS.put("bogged", new String[]{"water", "poison"});
        SKILLS.put("parched", new String[]{"fire", "blind"});
        SKILLS.put("wither_skeleton", new String[]{"strength", "wither"});
        SKILLS.put("spider", new String[]{"jump", "slow"});
        SKILLS.put("cave_spider", new String[]{"night", "poison"});
        SKILLS.put("silverfish", new String[]{"haste", "hit"});
        SKILLS.put("endermite", new String[]{"invis", "levit"});
        SKILLS.put("slime", new String[]{"jump", "knock"});
        SKILLS.put("magma_cube", new String[]{"fire", "fire"});
        SKILLS.put("sulfur_cube", new String[]{"fire", "launch"});
        SKILLS.put("witch", new String[]{"luck", "cure"});
        SKILLS.put("pillager", new String[]{"night", "glow"});
        SKILLS.put("vindicator", new String[]{"strength", "smash"});
        SKILLS.put("evoker", new String[]{"regen", "shield"});
        SKILLS.put("vex", new String[]{"speed", "dash"});
        SKILLS.put("illusioner", new String[]{"invis", "hide"});
        SKILLS.put("ravager", new String[]{"resist", "knock"});
        SKILLS.put("phantom", new String[]{"fall", "levit"});
        SKILLS.put("blaze", new String[]{"fire", "shield"});
        SKILLS.put("breeze", new String[]{"jump", "leap"});
        SKILLS.put("ghast", new String[]{"fall", "fire"});
        SKILLS.put("happy_ghast", new String[]{"fall", "heal"});
        SKILLS.put("guardian", new String[]{"conduit", "glow"});
        SKILLS.put("elder_guardian", new String[]{"water", "weak"});
        SKILLS.put("shulker", new String[]{"resist", "levit"});
        SKILLS.put("piglin", new String[]{"luck", "hit"});
        SKILLS.put("piglin_brute", new String[]{"resist", "smash"});
        SKILLS.put("zombified_piglin", new String[]{"fire", "weak"});
        SKILLS.put("hoglin", new String[]{"strength", "launch"});
        SKILLS.put("zoglin", new String[]{"speed", "knock"});
        SKILLS.put("strider", new String[]{"fire", "dash"});
        SKILLS.put("warden", new String[]{"night", "blind"});
        SKILLS.put("creaking", new String[]{"resist", "pull"});
        SKILLS.put("wither", new String[]{"absorb", "wither"});
        SKILLS.put("pig", new String[]{"food", "heal"});
        SKILLS.put("sheep", new String[]{"resist", "shield"});
        SKILLS.put("chicken", new String[]{"fall", "leap"});
        SKILLS.put("mooshroom", new String[]{"food", "cure"});
        SKILLS.put("rabbit", new String[]{"luck", "leap"});
        SKILLS.put("horse", new String[]{"speed", "heal"});
        SKILLS.put("donkey", new String[]{"haste", "shield"});
        SKILLS.put("mule", new String[]{"haste", "dash"});
        SKILLS.put("skeleton_horse", new String[]{"night", "dash"});
        SKILLS.put("zombie_horse", new String[]{"regen", "weak"});
        SKILLS.put("camel", new String[]{"food", "dash"});
        SKILLS.put("llama", new String[]{"absorb", "slow"});
        SKILLS.put("trader_llama", new String[]{"hero", "knock"});
        SKILLS.put("goat", new String[]{"jump", "launch"});
        SKILLS.put("wolf", new String[]{"strength", "glow"});
        SKILLS.put("cat", new String[]{"luck", "hide"});
        SKILLS.put("ocelot", new String[]{"speed", "hide"});
        SKILLS.put("fox", new String[]{"night", "leap"});
        SKILLS.put("panda", new String[]{"regen", "knock"});
        SKILLS.put("polar_bear", new String[]{"water", "freeze"});
        SKILLS.put("bee", new String[]{"regen", "poison"});
        SKILLS.put("parrot", new String[]{"luck", "glow"});
        SKILLS.put("bat", new String[]{"night", "hide"});
        SKILLS.put("frog", new String[]{"jump", "pull"});
        SKILLS.put("tadpole", new String[]{"water", "leap"});
        SKILLS.put("turtle", new String[]{"water", "shield"});
        SKILLS.put("axolotl", new String[]{"regen", "heal"});
        SKILLS.put("dolphin", new String[]{"dolphin", "dash"});
        SKILLS.put("squid", new String[]{"water", "blind"});
        SKILLS.put("glow_squid", new String[]{"water", "glow"});
        SKILLS.put("cod", new String[]{"dolphin", "heal"});
        SKILLS.put("salmon", new String[]{"conduit", "leap"});
        SKILLS.put("tropical_fish", new String[]{"conduit", "cure"});
        SKILLS.put("pufferfish", new String[]{"water", "knock"});
        SKILLS.put("sniffer", new String[]{"absorb", "cure"});
        SKILLS.put("armadillo", new String[]{"resist", "hide"});
        SKILLS.put("allay", new String[]{"haste", "heal"});
        SKILLS.put("nautilus", new String[]{"conduit", "shield"});
        SKILLS.put("villager", new String[]{"hero", "heal"});
        SKILLS.put("wandering_trader", new String[]{"hero", "hide"});
        SKILLS.put("iron_golem", new String[]{"absorb", "launch"});
        SKILLS.put("snow_golem", new String[]{"fire", "freeze"});
        SKILLS.put("copper_golem", new String[]{"haste", "glow"});
    }

    static String[] describe(String id) {
        String[] k = SKILLS.get(id);
        if (k == null) return null;
        String passive = switch (k[0]) {
            case "speed" -> "скорость";
            case "jump" -> "прыгучесть";
            case "regen" -> "регенерацию";
            case "resist" -> "сопротивление урону";
            case "fire" -> "огнестойкость";
            case "water" -> "дыхание под водой";
            case "night" -> "ночное зрение";
            case "haste" -> "быстрое копание";
            case "strength" -> "силу";
            case "luck" -> "удачу";
            case "fall" -> "мягкое падение";
            case "dolphin" -> "быстрое плавание";
            case "conduit" -> "силу проводника";
            case "absorb" -> "щит из жёлтых сердец";
            case "food" -> "насыщение";
            case "hero" -> "скидки у жителей";
            case "invis" -> "невидимость";
            default -> "";
        };
        String active = switch (k[1]) {
            case "slow" -> "замедляет врагов";
            case "freeze" -> "замораживает врагов на месте";
            case "weak" -> "ослабляет врагов";
            case "poison" -> "отравляет врагов";
            case "wither" -> "накладывает иссушение";
            case "glow" -> "подсвечивает врагов сквозь стены";
            case "levit" -> "поднимает врагов в воздух";
            case "blind" -> "ослепляет врагов";
            case "fire" -> "поджигает врагов";
            case "knock" -> "отбрасывает врагов";
            case "pull" -> "притягивает врагов к себе";
            case "hit" -> "кусает всех врагов рядом";
            case "smash" -> "наносит мощный удар по врагам";
            case "launch" -> "подбрасывает врагов";
            case "heal" -> "лечит вас";
            case "shield" -> "даёт вам щит";
            case "dash" -> "даёт вам рывок скорости";
            case "leap" -> "даёт вам огромный прыжок";
            case "hide" -> "прячет вас (невидимость)";
            case "cure" -> "снимает с вас все эффекты";
            default -> "";
        };
        return new String[]{"Пассивная: даёт вам " + passive, "Активная: " + active};
    }

    private static void effect(LivingEntity target, Holder<MobEffect> type, int level) {
        target.addEffect(new MobEffectInstance(type, 200, level));
    }

    private static Item food(Mob mob) {
        return find(info(mob)[3]);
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
            data.putInt("tameall_food", Math.min(100, data.getIntOr("tameall_food", 100) + 30));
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
        } else if (owner.equals(me) && stack.is(SHARD.get())) {
            stack.shrink(1);
            data.putInt("tameall_energy", 100);
        } else if (owner.equals(me) && stack.isEmpty() && player.isShiftKeyDown()) {
            Menus.stats(player, mob);
        } else if (owner.equals(me) && stack.is(SADDLE.get()) && !data.getBooleanOr("tameall_saddle", false)) {
            if (mob.getBbHeight() / mob.getScale() < 0.9F) {
                player.sendSystemMessage(Component.literal("Этот моб слишком маленький для седла"));
            } else {
                stack.shrink(1);
                data.putBoolean("tameall_saddle", true);
                player.sendSystemMessage(Component.literal("Седло надето. Нажмите пустой рукой, чтобы сесть"));
            }
        } else if (owner.equals(me) && stack.isEmpty() && data.getBooleanOr("tameall_saddle", false)) {
            if (mob.getBbHeight() >= 0.9F) player.startRiding(mob);
            else player.sendSystemMessage(Component.literal("Питомец ещё не подрос"));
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

    // верхом: W везёт туда, куда смотрит игрок, пробел — прыжок
    private static void ride(Mob mob) {
        if (!(mob.getFirstPassenger() instanceof ServerPlayer rider)) return;
        if (!mob.getPersistentData().getStringOr(OWNER, "").equals(rider.getUUID().toString())) return;
        var input = rider.getLastClientInput();
        if (input.forward()) {
            if (mob.tickCount % 4 == 0) {
                var look = rider.getLookAngle();
                mob.getNavigation().moveTo(mob.getX() + look.x * 5, mob.getY() + look.y * 3, mob.getZ() + look.z * 5, 1.6);
            }
        } else {
            mob.getNavigation().stop();
        }
        if (input.jump() && mob.onGround()) mob.push(0, 0.6, 0);
    }

    private static boolean tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Mob ridden && !ridden.level().isClientSide()) ride(ridden);
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || mob.tickCount % 20 != 0) return false;
        CompoundTag data = mob.getPersistentData();
        String owner = data.getStringOr(OWNER, "");
        if (owner.isEmpty()) return false;
        int joy = data.getIntOr("tameall_joy", 0);
        if (joy > 0) data.putInt("tameall_joy", joy - 1);
        int age = Math.min(ADULT, data.getIntOr(AGE, 0) + (data.getIntOr("tameall_food", 100) == 0 ? 0 : joy > 0 ? 40 : 20));
        data.putInt(AGE, age);
        grow(mob, age);
        if (mob.tickCount % 200 == 0) data.putInt("tameall_food", Math.max(0, data.getIntOr("tameall_food", 100) - 1));
        // сон: ночью или без сил питомец стоит на месте и восстанавливается
        int energy = data.getIntOr("tameall_energy", 100);
        boolean sleeping = energy < 20 || (mob.level().isDarkOutside() && energy < 100);
        int gain = sleeping ? (data.getBooleanOr("tameall_bed", false) ? 5 : 2) : (mob.tickCount % 100 == 0 ? 1 : 0);
        data.putInt("tameall_energy", Math.min(100, energy + gain));
        for (Player p : mob.level().players()) {
            if (p.getUUID().toString().equals(owner) && !mob.isVehicle() && mob.distanceTo(p) > 12) {
                mob.teleportTo(p.getX(), p.getY(), p.getZ());
            }
        }
        if (sleeping && !mob.isVehicle()) {
            mob.getNavigation().stop();
            return false;
        }
        for (Player p : mob.level().players()) {
            if (!p.getUUID().toString().equals(owner)) continue;
            if (!mob.isVehicle() && mob.distanceTo(p) > 12) mob.teleportTo(p.getX(), p.getY(), p.getZ());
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
            case "entity.minecraft.enderman" -> {
                for (ItemEntity drop : mob.level().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(8))) {
                    if (drop.tickCount > 100) drop.setPos(owner.getX(), owner.getY(), owner.getZ());
                }
            }
            default -> {
                String[] skill = SKILLS.get(info(mob)[0]);
                if (skill == null) return;
                Holder<MobEffect> type = switch (skill[0]) {
                    case "speed" -> MobEffects.SPEED;
                    case "jump" -> MobEffects.JUMP_BOOST;
                    case "regen" -> MobEffects.REGENERATION;
                    case "resist" -> MobEffects.RESISTANCE;
                    case "fire" -> MobEffects.FIRE_RESISTANCE;
                    case "water" -> MobEffects.WATER_BREATHING;
                    case "night" -> MobEffects.NIGHT_VISION;
                    case "haste" -> MobEffects.HASTE;
                    case "strength" -> MobEffects.STRENGTH;
                    case "luck" -> MobEffects.LUCK;
                    case "fall" -> MobEffects.SLOW_FALLING;
                    case "dolphin" -> MobEffects.DOLPHINS_GRACE;
                    case "conduit" -> MobEffects.CONDUIT_POWER;
                    case "absorb" -> MobEffects.ABSORPTION;
                    case "food" -> MobEffects.SATURATION;
                    case "hero" -> MobEffects.HERO_OF_THE_VILLAGE;
                    case "invis" -> MobEffects.INVISIBILITY;
                    default -> MobEffects.LUCK;
                };
                // насыщение и щит даются реже, чтобы не были бесконечными
                boolean rare = skill[0].equals("food") || skill[0].equals("absorb") || skill[0].equals("regen");
                if (!rare) owner.addEffect(new MobEffectInstance(type, 300, 0, true, false));
                else if (mob.tickCount % 600 == 0) owner.addEffect(new MobEffectInstance(type, skill[0].equals("food") ? 1 : 100, 0));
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
            case "entity.minecraft.enderman" -> {
                if (enemies.isEmpty()) return;
                Mob enemy = enemies.get(0);
                double x = owner.getX(), y = owner.getY(), z = owner.getZ();
                owner.teleportTo(enemy.getX(), enemy.getY(), enemy.getZ());
                enemy.teleportTo(x, y, z);
            }
            default -> {
                String[] skill = SKILLS.get(info(mob)[0]);
                if (skill == null) return;
                switch (skill[1]) {
                    case "heal" -> owner.heal(10);
                    case "shield" -> effect(owner, MobEffects.ABSORPTION, 2);
                    case "dash" -> effect(owner, MobEffects.SPEED, 3);
                    case "leap" -> effect(owner, MobEffects.JUMP_BOOST, 4);
                    case "hide" -> effect(owner, MobEffects.INVISIBILITY, 0);
                    case "cure" -> owner.removeAllEffects();
                    default -> {
                        for (Mob m : enemies) {
                            switch (skill[1]) {
                                case "slow" -> effect(m, MobEffects.SLOWNESS, 2);
                                case "freeze" -> effect(m, MobEffects.SLOWNESS, 9);
                                case "weak" -> effect(m, MobEffects.WEAKNESS, 1);
                                case "poison" -> effect(m, MobEffects.POISON, 1);
                                case "wither" -> effect(m, MobEffects.WITHER, 1);
                                case "glow" -> effect(m, MobEffects.GLOWING, 0);
                                case "levit" -> effect(m, MobEffects.LEVITATION, 1);
                                case "blind" -> effect(m, MobEffects.BLINDNESS, 0);
                                case "fire" -> m.igniteForSeconds(6);
                                case "knock" -> m.push((m.getX() - mob.getX()) * 0.5, 0.6, (m.getZ() - mob.getZ()) * 0.5);
                                case "pull" -> m.push((mob.getX() - m.getX()) * 0.25, 0.3, (mob.getZ() - m.getZ()) * 0.25);
                                case "hit" -> m.hurt(mob.damageSources().mobAttack(mob), 6);
                                case "smash" -> m.hurt(mob.damageSources().mobAttack(mob), 12);
                                case "launch" -> m.push(0, 1.2, 0);
                                default -> {}
                            }
                        }
                    }
                }
            }
        }
    }

    // прирученный моб не нападает на хозяина
    private static boolean target(LivingChangeTargetEvent event) {
        return event.getNewTarget() instanceof Player p
                && event.getEntity().getPersistentData().getStringOr(OWNER, "").equals(p.getUUID().toString());
    }
}
