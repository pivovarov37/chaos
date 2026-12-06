package ru.chaos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Всё считает сервер (создатель мира); клиенты получают обычные пакеты игры. */
public final class Chaos {
    private static final int PERIOD = 600; // 30 секунд
    private static final Random R = new Random();

    private record Delayed(long at, String cmd) {}
    private record Event(String name, Consumer<Ctx> run) {}

    private static MinecraftServer current;
    private static long ticks;
    private static final List<Delayed> delayed = new ArrayList<>();
    private static final List<Event> EVENTS = new ArrayList<>();

    /** Контекст: один игрок, на которого действует событие. */
    private static final class Ctx {
        final String uuid, base;
        Ctx(ServerPlayer p) {
            uuid = p.getStringUUID();
            String key = ((ServerLevel) p.level()).dimension().toString();
            String dim = key.substring(key.indexOf(" / ") + 3, key.length() - 1);
            base = "execute in " + dim + " positioned " + p.getBlockX() + " " + p.getBlockY() + " "
                    + p.getBlockZ() + " run ";
        }
        /** Команда от лица игрока, на его месте. */
        void me(String c) { run("execute as " + uuid + " at @s run " + c); }
        /** Команда в точке, где игрок стоял в момент события (для отката). */
        String here(String c) { return base + c; }
        void at(String c) { run(here(c)); }
        void later(int sec, String fullCmd) { delayed.add(new Delayed(ticks + sec * 20L, fullCmd)); }
        void many(int n, String c) {
            for (int i = 0; i < n; i++) {
                me(c.replace("%x", String.valueOf(R.nextInt(15) - 7)).replace("%z", String.valueOf(R.nextInt(15) - 7)));
            }
        }
    }

    private static void run(String cmd) {
        try {
            current.getCommands().performPrefixedCommand(current.createCommandSourceStack().withSuppressedOutput(), cmd);
        } catch (RuntimeException e) {
            System.err.println("chaos: команда не сработала: " + cmd + " -> " + e);
        }
    }

    private static void add(String name, Consumer<Ctx> run) { EVENTS.add(new Event(name, run)); }

    static {
        add("Цунами!", c -> {
            c.at("fill ~-10 ~ ~-10 ~10 ~8 ~10 water replace air");
            c.later(15, c.here("fill ~-10 ~ ~-10 ~10 ~8 ~10 air replace water"));
        });
        add("100 зомби!", c -> c.many(100, "summon zombie ~%x ~ ~%z"));
        add("Появился Варден!", c -> c.me("summon warden ~6 ~ ~"));
        add("Дождь из TNT", c -> c.many(25, "summon tnt ~%x ~20 ~%z {fuse:60}"));
        add("Армия заряженных криперов", c -> c.many(15, "summon creeper ~%x ~ ~%z {powered:1b}"));
        add("Гигант!", c -> c.me("summon giant ~10 ~ ~"));
        add("Гигантский слайм", c -> c.me("summon slime ~6 ~ ~ {Size:12}"));
        add("Иссушитель!", c -> c.me("summon wither ~8 ~ ~"));
        add("Рейд: пиллагеры и рейвджер", c -> {
            c.many(10, "summon pillager ~%x ~ ~%z");
            c.me("summon ravager ~8 ~ ~");
        });
        add("Фантомы", c -> c.many(12, "summon phantom ~%x ~10 ~%z"));
        add("Железные големы", c -> c.many(10, "summon iron_golem ~%x ~ ~%z"));
        add("Куриный потоп", c -> c.many(60, "summon chicken ~%x ~5 ~%z"));
        add("Радужные овцы", c -> c.many(15, "summon sheep ~%x ~ ~%z {CustomName:\"jeb_\"}"));
        add("Рой пчёл", c -> c.many(20, "summon bee ~%x ~3 ~%z"));
        add("Дождь из наковален", c -> c.many(20,
                "summon falling_block ~%x ~25 ~%z {BlockState:{Name:\"minecraft:anvil\"},HurtEntities:1b,Time:1}"));
        add("Полёт в небо", c -> c.me("effect give @s levitation 8 30 true"));
        add("Суперпрыжок", c -> c.me("effect give @s jump_boost 25 40 true"));
        add("Сверхскорость", c -> c.me("effect give @s speed 25 30 true"));
        add("Ослепление", c -> c.me("effect give @s blindness 15 1 true"));
        add("Тошнота", c -> c.me("effect give @s nausea 20 1 true"));
        add("Замедление", c -> c.me("effect give @s slowness 20 4 true"));
        add("Голод", c -> c.me("effect give @s hunger 30 30 true"));
        add("Все светятся", c -> c.me("effect give @s glowing 60 1 true"));
        add("Невидимость", c -> c.me("effect give @s invisibility 40 1 true"));
        add("Лечение и сытость", c -> {
            c.me("effect give @s instant_health 1 10 true");
            c.me("effect give @s saturation 1 10 true");
        });
        add("Гроза!", c -> {
            c.at("weather thunder 60");
            c.many(10, "summon lightning_bolt ~%x ~ ~%z");
        });
        add("Ясная погода", c -> c.at("weather clear"));
        add("Полночь", c -> c.at("time set midnight"));
        add("Полдень", c -> c.at("time set noon"));
        add("Паутина вокруг", c -> c.at("fill ~-3 ~ ~-3 ~3 ~3 ~3 cobweb replace air"));
        add("Лавовая лужа", c -> {
            c.at("fill ~-2 ~-1 ~-2 ~2 ~-1 ~2 lava");
            c.later(10, c.here("fill ~-2 ~-1 ~-2 ~2 ~-1 ~2 stone replace lava"));
        });
        add("Телепорт в случайное место", c -> c.me("spreadplayers ~ ~ 100 600 false @s"));
        add("Подарок: алмазы", c -> c.me("give @s diamond 16"));
        add("Подарок: золотые яблоки", c -> c.me("give @s golden_apple 8"));
        add("Подарок: 32 TNT", c -> c.me("give @s tnt 32"));
        add("Удар молнии", c -> c.me("summon lightning_bolt ~ ~ ~"));
        add("Взрыв под ногами", c -> c.me("summon tnt ~ ~ ~ {fuse:20}"));
        add("Скелеты-лучники", c -> c.many(15, "summon skeleton ~%x ~ ~%z"));
        add("Ведьмы", c -> c.many(8, "summon witch ~%x ~ ~%z"));
        add("Эндермены", c -> c.many(10, "summon enderman ~%x ~ ~%z"));
        add("Лёгкая гравитация", c -> c.me("effect give @s slow_falling 40 1 true"));
    }

    private Chaos() {}

    private static void say(String text) {
        current.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
    }

    public static void tick(MinecraftServer server) {
        if (server != current) {
            current = server;
            ticks = 0;
            delayed.clear();
        }
        ticks++;

        // Отложенные команды: убрать воду, лаву и т.п.
        for (int i = delayed.size() - 1; i >= 0; i--) {
            if (delayed.get(i).at() <= ticks) run(delayed.remove(i).cmd());
        }

        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        long phase = ticks % PERIOD;
        if (phase == PERIOD - 100) say("Следующее событие через 5 секунд...");
        if (phase != 0) return;

        Event event = EVENTS.get(R.nextInt(EVENTS.size()));
        say("СОБЫТИЕ: " + event.name());
        for (ServerPlayer player : new ArrayList<>(players)) {
            event.run().accept(new Ctx(player));
        }
    }
}
