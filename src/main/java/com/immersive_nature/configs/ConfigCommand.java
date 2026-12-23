package com.immersive_nature.configs;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.immersive_nature.configs.CommonConfigs;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import com.immersive_nature.util.Stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * /immersive_nature config: reads and changes the main options of the Immersive Nature config in game.
 * The config file is the one place where the settings live: the command works on the same options the file has
 * (with their comments, defaults and allowed values), writes the change into the file and applies it at once, so
 * the file, the game and what clients are told always agree.
 * <ul>
 *     <li>{@code /immersive_nature config} lists the sections</li>
 *     <li>{@code /immersive_nature config <section>} lists the options of a section with their values</li>
 *     <li>{@code /immersive_nature config <option>} shows the value, the default, what is allowed and the description</li>
 *     <li>{@code /immersive_nature config <option> <value>} changes it; {@code default} puts the default back.
 *     Lists are written as {@code a,b,c}, an empty list as {@code []}</li>
 * </ul>
 */
public final class ConfigCommand {
    private static final String KEY = "immersive_nature.command.config.";
    private static final Pattern RANGE = Pattern.compile("Range: (.*)$");

    /**
     * The options the command offers: the simple ones that work at once. All the others are only in the file: long lists,
     * fine tuning, options that need /reload or a restart, and those that spoil a world when they are switched by accident.
     */
    private static final Set<String> IN_COMMAND = Set.of(
            "plants.plant_growth_multiplier",
            "leaf_piles.leaf_piles_slow", "leaf_piles.max_pile_height", "leaf_piles.leaf_piles_blacklist",
            "mossy_blocks.enabled", "mossy_blocks.spread_speed",
            "cracked_blocks.enabled", "cracked_blocks.spread_speed", "cracked_blocks.crack_next_to_air_minutes",
            "rusting.rusting", "rusting.rusting_rate",
            "lit_buildings.weathering_multiplier",
            "bark.axe_stripping",
            "fire.charring.fire_chars_wood", "fire.charring.ash_spawn", "fire.soot.soot_multiplier",
            "fire.spreading.leaf_pile_fires", "fire.spreading.torches_campfires_furnaces", "fire.spreading.candles",
            "fire.spreading.fire_arrows", "fire.campfires.campfire_start_fuel", "fire.campfires.campfire_fuel_per_item",
            "fire.campfires.campfire_max_fuel",
            "seasons.cold_plant_growth", "seasons.winter_other_animal_spawn", "seasons.autumn_leaf_fall",
            "seasons.bees_stay_home_in_cold",
            "climate.snow_melt_speed", "climate.snow_meltwater",
            "ice.spawn_rarity",
            "lightning_growths.vitrified_lightning",
            "water_erosion.enabled", "water_erosion.source_break",
            "water_soaking.enabled",
            "rain_water.chance_per_chunk", "rain_water.floods",
            "desire_paths.enabled", "desire_paths.wear_to_change", "desire_paths.mobs_make_paths",
            "snow.never_melt", "snow.snow_cover.place_on_blocks", "snow.accumulation.during_snowfall",
            "snow.accumulation.drift", "snow.accumulation.snowfall_amount", "snow.accumulation.blizzard_multiplier",
            "snow.accumulation.freeze_water_during_snowfall",
            "fluids.general.water_flow_distance", "fluids.general.water_tick_delay", "fluids.general.lava_tick_delay",
            "fluids.general.lava_nether_tick_delay", "fluids.general.time_limit_ms",
            "fluids.refill_and_evaporation.evaporation_chance_per_level",
            "fluids.refill_and_evaporation.lake_evaporation", "fluids.refill_and_evaporation.evaporation_nether_chance",
            "fluids.refill_and_evaporation.farmland_drain_water_chance",
            "fluids.refill_and_evaporation.animal_breeding_drinks_water_chance",
            "fluids.interactions.create_water_wheel_mode", "fluids.interactions.create_infinite_pipes",
            "fluids.visuals_and_sound.flow_sound_chance");

    private ConfigCommand() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> register(e.getDispatcher()));
    }

    // ---------------------------------------------------------------- /immersive_nature stats

    private static CommandSourceStack statsSource;
    private static int statsTicksLeft;
    private static int statsTicks;
    private static long statsStartNanos;
    private static long statsTickStart;
    private static long statsTickNanos;

    private static int startStats(CommandSourceStack source, int seconds) {
        if (Stats.running()) {
            source.sendFailure(Component.literal("[IN stats] already measuring"));
            return 0;
        }
        statsSource = source;
        statsTicksLeft = seconds * 20;
        statsTicks = 0;
        statsTickNanos = 0;
        statsTickStart = 0;
        statsStartNanos = System.nanoTime();
        Stats.begin();
        com.immersive_nature.fluids.FluidTimeLimit.fullTicks = 0;
        source.sendSuccess(() -> Component.literal("[IN stats] measuring " + seconds + " s..."), true);
        return 1;
    }

    /** Short English names of the measured parts. */
    private static String statsName(Stats.Part part) {
        return switch (part) {
            case CHUNK_RANDOM_TICKS -> "random ticks (all)";
            case BLOCK_RANDOM_TICKS -> "block random ticks";
            case FLUID_RANDOM_TICKS -> "fluid random ticks";
            case FLUID_FLOW -> "fluid flow";
            case FLUID_INTERACTIONS -> "fluid interactions";
            case EROSION -> "erosion";
            case GROWTHS -> "growths";
            case SKY_GROWTHS -> "sky growths";
            case SNOW_WEATHER -> "snow weather";
            case RAIN_WATER -> "rain water";
            case SNOW_MEMORY -> "snow memory";
            case SEASON_CLOCK -> "season clock";
            case DESIRE_PATHS -> "desire paths";
        };
    }

    private static String count(double perSecond) {
        if (perSecond >= 1_000_000) return String.format("%.1fM", perSecond / 1_000_000);
        if (perSecond >= 1_000) return String.format("%.1fk", perSecond / 1_000);
        return String.format("%.0f", perSecond);
    }

    /** At the start and the end of each server tick (NatureTick): /immersive_nature stats measures the whole tick. */
    public static void serverTick(boolean start) {
        if (!Stats.running()) return;
        if (start) {
            statsTickStart = System.nanoTime();
            return;
        }
        if (statsTickStart != 0) {
            statsTickNanos += System.nanoTime() - statsTickStart;
            statsTicks++;
        }
        if (--statsTicksLeft > 0) return;
        Stats.finish();
        double seconds = (System.nanoTime() - statsStartNanos) / 1e9;
        double mspt = statsTicks == 0 ? 0 : statsTickNanos / 1e6 / statsTicks;
        StringBuilder out = new StringBuilder(String.format("[IN stats] %.0f s, tick %.1f ms avg", seconds, mspt));
        out.append(" | ms/s, % of tick, calls/s, us/call");
        for (Stats.Part part : Stats.Part.values()) {
            long calls = Stats.calls(part);
            if (calls == 0) continue;
            double nanos = Stats.nanos(part);
            out.append(String.format("%n%s: %.2f ms/s, %.1f%%, %s/s, %.1f us", statsName(part), nanos / 1e6 / seconds,
                    statsTickNanos == 0 ? 0 : nanos * 100.0 / statsTickNanos, count(calls / seconds), nanos / 1e3 / calls));
            if (part == Stats.Part.FLUID_FLOW && com.immersive_nature.fluids.FluidTimeLimit.fullTicks > 0) {
                out.append(String.format(", time limit reached in %.0f%% of ticks", com.immersive_nature.fluids.FluidTimeLimit.fullTicks * 100.0 / Math.max(1, statsTicks)));
            }
        }
        String text = out.toString();
        com.immersive_nature.ImmersiveNature.LOGGER.info(text);
        CommandSourceStack source = statsSource;
        statsSource = null;
        if (source != null) source.sendSuccess(() -> Component.literal(text), false);
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("immersive_nature")
                .requires(ConfigCommand::allowed)
                .then(com.immersive_nature.seasons.SeasonCommands.build())
                .then(com.immersive_nature.snow.memory.SnowCommands.build())
                .then(Commands.literal("stats")
                        .executes(ctx -> startStats(ctx.getSource(), 30))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 600))
                                .executes(ctx -> startStats(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("config")
                        .executes(ctx -> listSections(ctx.getSource()))
                        .then(Commands.argument("option", StringArgumentType.word())
                                .suggests(ConfigCommand::suggestOptions)
                                .executes(ctx -> show(ctx.getSource(), StringArgumentType.getString(ctx, "option")))
                                .then(Commands.argument("value", StringArgumentType.greedyString())
                                        .suggests(ConfigCommand::suggestValues)
                                        .executes(ctx -> set(ctx.getSource(), StringArgumentType.getString(ctx, "option"),
                                                StringArgumentType.getString(ctx, "value")))))));
    }

    /** Operators, and the owner of a single player world (also without cheats). */
    private static boolean allowed(CommandSourceStack source) {
        if (source.hasPermission(2)) return true;
        var server = source.getServer();
        var player = source.getPlayer();
        return server.isSingleplayer() && player != null && server.isSingleplayerOwner(player.getGameProfile());
    }

    // ---------------------------------------------------------------- the options of the config file

    private record Option(String path, ForgeConfigSpec.ConfigValue<Object> value, ForgeConfigSpec.ValueSpec spec) {
    }

    private static ForgeConfigSpec spec() {
        return CommonConfigs.SERVER_SPEC.getSpec();
    }

    /** The options of the command, by their path ("fluids.general.water_tick_delay"), in file order. */
    private static Map<String, Option> options() {
        Map<String, Option> out = all();
        out.keySet().retainAll(IN_COMMAND);
        return out;
    }

    /** Every option of the file. */
    private static Map<String, Option> all() {
        Map<String, Option> out = new LinkedHashMap<>();
        ForgeConfigSpec spec = spec();
        collect(spec.getValues(), spec.getSpec(), "", out);
        return out;
    }

    /** No such option or section for the command: it is only in the file, or not there at all. */
    private static int notHere(CommandSourceStack source, String path) {
        boolean inFile = all().keySet().stream().anyMatch(p -> p.equals(path) || p.startsWith(path + "."));
        source.sendFailure(inFile ? Component.translatable(KEY + "only_in_file", path, CommonConfigs.SERVER_SPEC.getFileName())
                : Component.translatable(KEY + "unknown", path));
        return 0;
    }

    @SuppressWarnings("unchecked")
    private static void collect(UnmodifiableConfig values, UnmodifiableConfig specs, String prefix, Map<String, Option> out) {
        for (Map.Entry<String, Object> e : values.valueMap().entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            if (path.equals("config_version")) continue; // bookkeeping of the file, not an option
            Object spec = specs.valueMap().get(e.getKey());
            if (e.getValue() instanceof ForgeConfigSpec.ConfigValue<?> v && spec instanceof ForgeConfigSpec.ValueSpec vs) {
                out.put(path, new Option(path, (ForgeConfigSpec.ConfigValue<Object>) v, vs));
            } else if (e.getValue() instanceof UnmodifiableConfig sub && spec instanceof UnmodifiableConfig subSpec) {
                collect(sub, subSpec, path, out);
            }
        }
    }

    private static TreeSet<String> sections(Map<String, Option> options) {
        TreeSet<String> out = new TreeSet<>();
        for (String path : options.keySet()) {
            for (int i = path.indexOf('.'); i > 0; i = path.indexOf('.', i + 1)) out.add(path.substring(0, i));
        }
        return out;
    }

    // ---------------------------------------------------------------- commands

    private static int listSections(CommandSourceStack source) {
        TreeSet<String> top = new TreeSet<>();
        for (String s : sections(options())) if (!s.contains(".")) top.add(s);
        source.sendSuccess(() -> Component.translatable(KEY + "sections", String.join(", ", top)).append("\n")
                .append(Component.translatable(KEY + "more", CommonConfigs.SERVER_SPEC.getFileName())), false);
        return top.size();
    }

    private static int show(CommandSourceStack source, String path) {
        Map<String, Option> options = options();
        Option option = options.get(path);
        if (option == null) {
            // a section: its options with their values
            List<Option> inside = new ArrayList<>();
            for (Option o : options.values()) if (o.path.startsWith(path + ".")) inside.add(o);
            if (inside.isEmpty()) return notHere(source, path);
            MutableComponent text = Component.translatable(KEY + "section", path);
            for (Option o : inside) {
                text.append("\n").append(Component.literal(o.path.substring(path.length() + 1)).withStyle(ChatFormatting.GRAY))
                        .append(" = ").append(Component.literal(format(o.value.get())).withStyle(ChatFormatting.AQUA));
            }
            source.sendSuccess(() -> text, false);
            return inside.size();
        }
        MutableComponent text = Component.literal(path).withStyle(ChatFormatting.YELLOW)
                .append(" = ").append(Component.literal(format(option.value.get())).withStyle(ChatFormatting.AQUA))
                .append("\n").append(Component.translatable(KEY + "default", format(option.spec.getDefault())));
        String allowed = allowed(option);
        if (allowed != null) text.append("\n").append(Component.translatable(KEY + "allowed", allowed));
        String comment = option.spec.getComment();
        if (comment != null && !comment.isBlank()) {
            text.append("\n").append(Component.literal(RANGE.matcher(comment).replaceAll("").trim()).withStyle(ChatFormatting.GRAY));
        }
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static int set(CommandSourceStack source, String path, String input) {
        Option option = options().get(path);
        if (option == null) return notHere(source, path);
        Object value = input.trim().equalsIgnoreCase("default") ? option.spec.getDefault() : parse(option, input.trim());
        if (value == null || !option.spec.test(value)) {
            source.sendFailure(Component.translatable(KEY + "invalid", input, path, allowedOrType(option)));
            return 0;
        }
        // snow and fluids take the new value now, and the players get the changed config
        CommonConfigs.SERVER_SPEC.change(option.value, value);
        CommonConfigs.SERVER_SPEC.sendToAllPlayers();
        source.sendSuccess(() -> Component.translatable(KEY + "set", path, format(option.value.get())), true);
        return 1;
    }

    // ---------------------------------------------------------------- values

    /** The text the player typed as a value of the option's type, or null if it isn't one. */
    private static Object parse(Option option, String text) {
        Object current = option.value.get();
        Object def = option.spec.getDefault();
        Object sample = def != null ? def : current;
        try {
            if (sample instanceof Boolean) {
                if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) return Boolean.parseBoolean(text);
                return null;
            }
            if (sample instanceof Integer) return Integer.parseInt(text);
            if (sample instanceof Long) return Long.parseLong(text);
            if (sample instanceof Double) return Double.parseDouble(text);
            if (sample instanceof Float) return Float.parseFloat(text);
            if (sample instanceof Enum<?> e) {
                for (Object c : e.getDeclaringClass().getEnumConstants()) {
                    if (((Enum<?>) c).name().equalsIgnoreCase(text)) return c;
                }
                return null;
            }
            if (sample instanceof List<?>) {
                String inner = text.startsWith("[") && text.endsWith("]") ? text.substring(1, text.length() - 1) : text;
                List<String> list = new ArrayList<>();
                for (String part : inner.split(",")) {
                    String p = part.trim();
                    if (p.startsWith("\"") && p.endsWith("\"") && p.length() >= 2) p = p.substring(1, p.length() - 1);
                    if (!p.isEmpty()) list.add(p);
                }
                return list;
            }
            if (sample instanceof String) return text;
        } catch (NumberFormatException e) {
            return null;
        }
        return null;
    }

    private static String format(Object value) {
        if (value instanceof List<?> list) return list.isEmpty() ? "[]" : String.join(", ", list.stream().map(String::valueOf).toList());
        if (value instanceof Enum<?> e) return e.name();
        return String.valueOf(value);
    }

    /** What values the option takes ("1 ~ 64", "true, false", the enum values), or null if anything of its type goes. */
    private static String allowed(Option option) {
        Object def = option.spec.getDefault();
        if (def instanceof Boolean) return "true, false";
        if (def instanceof Enum<?> e) {
            return String.join(", ", Arrays.stream(e.getDeclaringClass().getEnumConstants()).map(c -> ((Enum<?>) c).name()).toList());
        }
        // Forge writes the range of a number option at the end of its comment ("Range: 1 ~ 64")
        String comment = option.spec.getComment();
        if (comment != null) {
            Matcher m = RANGE.matcher(comment);
            if (m.find()) return m.group(1).trim();
        }
        return null;
    }

    private static String allowedOrType(Option option) {
        String allowed = allowed(option);
        if (allowed != null) return allowed;
        return option.spec.getDefault() instanceof List<?> ? "a,b,c / []" : "text";
    }

    // ---------------------------------------------------------------- suggestions

    private static CompletableFuture<Suggestions> suggestOptions(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        Map<String, Option> options = options();
        List<String> all = new ArrayList<>(sections(options));
        all.addAll(options.keySet());
        return SharedSuggestionProvider.suggest(all, builder);
    }

    private static CompletableFuture<Suggestions> suggestValues(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        Option option = options().get(StringArgumentType.getString(ctx, "option"));
        if (option == null) return builder.buildFuture();
        List<String> values = new ArrayList<>();
        Object def = option.spec.getDefault();
        if (def instanceof Boolean) values.addAll(List.of("true", "false"));
        else if (def instanceof Enum<?> e) {
            for (Object c : e.getDeclaringClass().getEnumConstants()) values.add(((Enum<?>) c).name());
        } else {
            values.add(format(option.value.get()).replace(", ", ","));
        }
        values.add("default");
        return SharedSuggestionProvider.suggest(values, builder);
    }
}
