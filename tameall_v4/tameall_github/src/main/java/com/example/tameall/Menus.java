package com.example.tameall;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Меню в виде сундука: предметы из него забрать нельзя, клики работают как кнопки. */
final class Menus {
    private static final Map<String, String[]> RECIPES = new LinkedHashMap<>();
    private static final Map<String, String> NAMES = new HashMap<>();
    static {
        RECIPES.put("powder_cookie", new String[]{"gunpowder", "wheat"});
        RECIPES.put("golden_bell", new String[]{"gold_ingot", "wheat"});
        RECIPES.put("void_shard", new String[]{"ender_pearl", "amethyst_shard"});
        RECIPES.put("pet_bed", new String[]{"white_wool", "oak_planks"});
        RECIPES.put("pet_ball", new String[]{"leather", "string"});
        RECIPES.put("growth_treat", new String[]{"golden_carrot", "bone_meal"});
        RECIPES.put("guide_book", new String[]{"book", "apple"});
        RECIPES.put("special_saddle", new String[]{"leather", "iron_ingot"});
        NAMES.put("powder_cookie", "Пороховое печенье");
        NAMES.put("golden_bell", "Золотой колокольчик");
        NAMES.put("void_shard", "Осколок пустоты");
        NAMES.put("pet_bed", "Лежанка");
        NAMES.put("pet_ball", "Мячик");
        NAMES.put("growth_treat", "Лакомство роста");
        NAMES.put("guide_book", "Гайд-бук");
        NAMES.put("special_saddle", "Особое седло");
    }

    private static final class View extends ChestMenu {
        final SimpleContainer box;
        final Map<Integer, Runnable> buttons = new HashMap<>();

        View(int id, Inventory inventory, SimpleContainer box) {
            super(MenuType.GENERIC_9x6, id, inventory, box, 6);
            this.box = box;
        }

        @Override
        public void clicked(int slot, int button, ContainerInput input, Player player) {
            Runnable action = buttons.get(slot);
            if (action != null && input == ContainerInput.PICKUP) action.run();
            sendAllDataToRemote();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }
    }

    private interface Filler {
        void fill(View view);
    }

    private static void open(Player player, String title, Filler filler) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> {
            View view = new View(id, inventory, new SimpleContainer(54));
            filler.fill(view);
            return view;
        }, Component.literal(title)));
    }

    private static Component text(String value) {
        return Component.literal(value).withStyle(style -> style.withItalic(false));
    }

    private static ItemStack icon(Item item, String name, String... lines) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, text(name));
        List<Component> lore = new ArrayList<>();
        for (String line : lines) lore.add(text(line));
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    private static Item egg(String mob) {
        Item item = TameAll.find(mob + "_spawn_egg");
        return item == Items.AIR ? Items.NAME_TAG : item;
    }

    private static String itemName(String key) {
        if (key.startsWith("@")) return NAMES.get(key.substring(1));
        return new ItemStack(TameAll.find(key)).getHoverName().getString();
    }

    // названия ванильных предметов переводит клиент, поэтому имя не заменяем
    private static ItemStack plain(String key, String... lines) {
        ItemStack stack = new ItemStack(TameAll.find(key));
        List<Component> lore = new ArrayList<>();
        for (String line : lines) lore.add(text(line));
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    private static String[] abilities(String mob) {
        return switch (mob) {
            case "creeper" -> new String[]{"Пассивная: отгоняет фантомов", "Активная: взрывная волна по врагам"};
            case "cow" -> new String[]{"Пассивная: снимает яд и иссушение", "Активная: лечит вас и питомцев"};
            case "enderman" -> new String[]{"Пассивная: приносит предметы", "Активная: меняет вас местами с врагом"};
            default -> TameAll.describe(mob);
        };
    }

    static void list(Player player, int page) {
        open(player, "Гайд: мобы, страница " + (page + 1), view -> {
            for (int i = 0; i < 45 && page * 45 + i < TameAll.MOBS.length; i++) {
                String[] m = TameAll.MOBS[page * 45 + i];
                view.box.setItem(i, icon(egg(m[0]), m[1], "Нажмите, чтобы узнать больше"));
                view.buttons.put(i, () -> mobPage(player, m, page));
            }
            if (page > 0) {
                view.box.setItem(45, icon(Items.ARROW, "Назад"));
                view.buttons.put(45, () -> list(player, page - 1));
            }
            if ((page + 1) * 45 < TameAll.MOBS.length) {
                view.box.setItem(53, icon(Items.ARROW, "Дальше"));
                view.buttons.put(53, () -> list(player, page + 1));
            }
            view.box.setItem(49, icon(Items.CRAFTING_TABLE, "Предметы мода и их крафт"));
            view.buttons.put(49, () -> items(player));
            view.box.setItem(47, icon(Items.PAPER, "Как играть",
                    "Приручить: нажмите нужным предметом на моба",
                    "Характеристики: клавиша H или Shift + правая кнопка",
                    "Верхом: дайте особое седло, затем W и пробел",
                    "Способность: нажмите палкой по питомцу",
                    "Кормить: нажмите едой по питомцу"));
        });
    }

    private static void mobPage(Player player, String[] m, int page) {
        open(player, m[1], view -> {
            view.box.setItem(4, icon(egg(m[0]), m[1], abilities(m[0])));
            boolean custom = m[2].startsWith("@");
            view.box.setItem(11, custom ? icon(TameAll.find(m[2]), itemName(m[2]), "Этим приручают") : plain(m[2], "Этим приручают"));
            view.box.setItem(15, plain(m[3], "Этим кормят"));
            if (custom) grid(view, m[2].substring(1));
            view.box.setItem(45, icon(Items.ARROW, "Назад"));
            view.buttons.put(45, () -> list(player, page));
        });
    }

    private static void items(Player player) {
        open(player, "Предметы мода", view -> {
            int slot = 10;
            for (String key : RECIPES.keySet()) {
                view.box.setItem(slot, icon(TameAll.find("@" + key), NAMES.get(key), "Нажмите, чтобы увидеть крафт"));
                view.buttons.put(slot, () -> recipe(player, key));
                slot++;
            }
            view.box.setItem(45, icon(Items.ARROW, "Назад"));
            view.buttons.put(45, () -> list(player, 0));
        });
    }

    private static void recipe(Player player, String key) {
        open(player, "Крафт: " + NAMES.get(key), view -> {
            grid(view, key);
            view.box.setItem(45, icon(Items.ARROW, "Назад"));
            view.buttons.put(45, () -> items(player));
        });
    }

    // сетка верстака 3x3 (порядок предметов любой) и результат
    private static void grid(View view, String key) {
        for (int row = 2; row < 5; row++) {
            for (int col = 1; col < 4; col++) view.box.setItem(row * 9 + col, icon(Items.LIGHT_GRAY_STAINED_GLASS_PANE, "Пусто"));
        }
        String[] parts = RECIPES.get(key);
        view.box.setItem(28, plain(parts[0]));
        view.box.setItem(29, plain(parts[1]));
        view.box.setItem(32, icon(Items.ARROW, "Получится"));
        view.box.setItem(34, icon(TameAll.find("@" + key), NAMES.get(key)));
    }

    // все загруженные питомцы игрока в этом измерении
    static void pets(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        List<Mob> pets = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob mob && TameAll.info(mob) != null
                    && mob.getPersistentData().getStringOr("tameall_owner", "").equals(player.getUUID().toString())) {
                pets.add(mob);
            }
        }
        if (pets.isEmpty()) {
            player.sendSystemMessage(Component.literal("Рядом нет ваших питомцев"));
            return;
        }
        open(player, "Мои питомцы", view -> {
            for (int i = 0; i < 54 && i < pets.size(); i++) {
                Mob mob = pets.get(i);
                view.box.setItem(i, icon(egg(TameAll.info(mob)[0]), TameAll.info(mob)[1],
                        "Здоровье: " + (int) mob.getHealth(), "Расстояние: " + (int) mob.distanceTo(player)));
                view.buttons.put(i, () -> stats(player, mob));
            }
        });
    }

    private static void bar(View view, int row, String key, String name, int value, int max) {
        String label = name + ": " + value + " из " + max;
        view.box.setItem(row * 9, icon(TameAll.find(key), label));
        int filled = max <= 0 ? 0 : (int) Math.ceil(7.0 * value / max);
        for (int i = 0; i < 7; i++) {
            view.box.setItem(row * 9 + 2 + i, icon(i < filled ? TameAll.find(key) : Items.GRAY_STAINED_GLASS_PANE, label));
        }
    }

    static void stats(Player player, Mob mob) {
        String[] m = TameAll.info(mob);
        CompoundTag data = mob.getPersistentData();
        open(player, "Питомец: " + m[1], view -> {
            view.box.setItem(4, icon(egg(m[0]), m[1], abilities(m[0])));
            bar(view, 1, "@icon_heart", "Здоровье", (int) mob.getHealth(), (int) mob.getMaxHealth());
            bar(view, 2, "@icon_energy", "Энергия", data.getIntOr("tameall_energy", 100), 100);
            bar(view, 3, "@icon_food", "Сытость", data.getIntOr("tameall_food", 100), 100);
            bar(view, 4, "@growth_treat", "Рост", data.getIntOr("tameall_age", 0) * 100 / 72000, 100);
            view.box.setItem(47, icon(TameAll.find("@pet_bed"), data.getBooleanOr("tameall_bed", false) ? "Лежанка: есть" : "Лежанка: нет"));
            view.box.setItem(51, icon(TameAll.find("@pet_ball"), data.getIntOr("tameall_joy", 0) > 0 ? "Настроение: радуется" : "Настроение: обычное"));
        });
    }
}
