package com.immersive_nature.integrations;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.util.WeatheringHelper;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class DynamicTreesCompat {
   private static final boolean LOADED = net.minecraftforge.fml.ModList.get().isLoaded("dynamictrees");
   private static boolean broken = false;
   private static Method getDatabase;
   private static Method getSelector;
   private static Method selectorGet;
   private static Method selectionSpecies;
   private static Method plantSapling;
   private static Object nullSpecies;
   private static Map<?, ?> saplingReplacers;
   private static Method getSeedStack;
   private static Method canBeStripped;
   private static Method getFamily;
   private static Method primitiveLog;
   private static Class<?> leavesClass;
   private static final Map<String, String> TREE_ALIASES = Map.of("magic", "magic_poplar", "origin", "oak", "cypress", "cypress_willow");
   private static Method findSpeciesSloppy;
   private static final Map<String, Object> SPECIES_BY_NAME = new ConcurrentHashMap<>();

   /** Dynamic Trees aerial (mangrove) root blocks. */
   private static final ClassValue<Boolean> AERIAL_ROOTY = new ClassValue<>() {
      @Override
      protected Boolean computeValue(Class<?> type) {
         for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals("com.ferreusveritas.dynamictrees.block.rooty.AerialRootsSoilProperties$RootRootyBlock")) return true;
         }
         return false;
      }
   };

   /**
    * Immersive Nature fix for Dynamic Trees: the aerial root block under a mangrove trunk copies the light
    * blocking of a full mangrove log, even when it is thinner than a full block (radius below 8). No light
    * then reaches its inside, and its sides, which sit inside the block space, are drawn black.
    * A thin root block lets light through like any other non-full block.
    */
   /** A Dynamic Trees aerial root block (mangrove roots), whatever its radius. */
   public static boolean isAerialRootyBlock(net.minecraft.world.level.block.Block block) {
      return LOADED && AERIAL_ROOTY.get(block.getClass());
   }

   public static boolean isThinAerialRoot(BlockState state) {
      if (!LOADED || !AERIAL_ROOTY.get(state.getBlock().getClass())) return false;
      var radius = state.getBlock().getStateDefinition().getProperty("radius");
      return radius != null && state.getValue(radius) instanceof Integer r && r < 8;
   }

   /** Light saved in old chunks was computed with the old, fully blocking value: fix it on a random tick. */
   public static void onRandomTick(ServerLevel level, BlockPos pos, BlockState state) {
      if (isThinAerialRoot(state) && level.getRawBrightness(pos, 0) == 0) {
         level.getChunkSource().getLightEngine().checkBlock(pos);
      }
   }

   /** Dynamic Trees branch blocks (all families, thin and thick). */
   private static final ClassValue<Boolean> BRANCH = new ClassValue<>() {
      @Override
      protected Boolean computeValue(Class<?> type) {
         for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals("com.ferreusveritas.dynamictrees.block.branch.BranchBlock")) return true;
         }
         return false;
      }
   };
   private static final ClassValue<Boolean> TRUNK_SHELL = new ClassValue<>() {
      @Override
      protected Boolean computeValue(Class<?> type) {
         for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals("com.ferreusveritas.dynamictrees.block.branch.TrunkShellBlock")) return true;
         }
         return false;
      }
   };

   /** True for the shell blocks around a thick Dynamic Trees trunk. */
   public static boolean isTrunkShell(BlockState state) {
      return LOADED && TRUNK_SHELL.get(state.getBlock().getClass());
   }

   private static volatile Method getMuse;
   private static volatile java.lang.reflect.Field musePos;
   private static volatile Method museRadius;

   /** The muse (core) of a trunk shell, or null: TrunkShellBlock.getMuse(level, state, pos). */
   @Nullable
   private static Object shellMuse(BlockGetter level, BlockPos pos, BlockState state) {
      if (!isTrunkShell(state)) return null;
      try {
         Method m = getMuse;
         if (m == null) {
            m = state.getBlock().getClass().getMethod("getMuse", BlockGetter.class, BlockState.class, BlockPos.class);
            getMuse = m;
         }
         return m.invoke(state.getBlock(), level, state, pos);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   /** The position of the thick trunk a shell block belongs to, or null. */
   @Nullable
   public static BlockPos trunkCore(BlockGetter level, BlockPos shellPos, BlockState shell) {
      Object muse = shellMuse(level, shellPos, shell);
      if (muse == null) return null;
      try {
         java.lang.reflect.Field f = musePos;
         if (f == null) {
            f = muse.getClass().getField("pos");
            musePos = f;
         }
         return (BlockPos) f.get(muse);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   /** Radius in pixels (9-24) of the thick trunk a shell block belongs to, or 0. */
   public static int trunkRadius(BlockGetter level, BlockPos shellPos, BlockState shell) {
      Object muse = shellMuse(level, shellPos, shell);
      if (muse == null) return 0;
      try {
         Method m = museRadius;
         if (m == null) {
            m = muse.getClass().getMethod("getRadius");
            museRadius = m;
         }
         return (Integer) m.invoke(muse);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return 0;
      }
   }

   /**
    * Fire burns a shell block of a thick trunk: the trunk itself (its core) chars instead and the shell stays, so the
    * trunk keeps its shape. Returns false if the shell has no trunk.
    */
   public static boolean burnShell(ServerLevel level, BlockPos shellPos, BlockState shell) {
      BlockPos core = trunkCore(level, shellPos, shell);
      if (core == null) return false;
      BlockState coreState = level.getBlockState(core);
      BlockState charred = tryCharBranch(level, core, coreState);
      if (charred != null && level.setBlock(core, charred, 3)) {
         com.immersive_nature.events.ModEvents.afterBurn(level, core, coreState, charred);
      }
      return true;
   }

   /** Flammability of a shell block: that of its trunk (0 when the trunk is charred or missing). */
   public static int shellFlammability(BlockGetter level, BlockPos shellPos, BlockState shell, net.minecraft.core.Direction face, boolean spreadSpeed) {
      BlockPos core = trunkCore(level, shellPos, shell);
      if (core == null) return 0;
      BlockState coreState = level.getBlockState(core);
      return spreadSpeed ? coreState.getFireSpreadSpeed(level, core, face) : coreState.getFlammability(level, core, face);
   }

   /** A branch thinner than a full block: falling piles (ash, sand) pass through it. */
   private static boolean isThinBranch(BlockGetter level, BlockPos pos, BlockState state) {
      return BRANCH.get(state.getBlock().getClass())
            && !Block.isFaceFull(state.getCollisionShape(level, pos), net.minecraft.core.Direction.UP);
   }

   private static boolean isFreeForPile(BlockState state) {
      return state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty());
   }

   /**
    * Where a pile (ash, sand) resting at pos should move, or null if it stays.
    * - On a thin Dynamic Trees branch it falls through the branch (and any thin branches under it) to the free
    *   space below, instead of sitting on the branch as a floating square. On the tip of a thin trunk, where
    *   nothing is free below the branch, it rolls off to a free side.
    * - On top of a trunk (or any branch a full block thick) it rolls off to a free side.
    * - On the trunk shell of a thick trunk (the blocks around a trunk wider than one block) it slides off sideways,
    *   away from the middle of the trunk, instead of hanging on the side of the trunk.
    */
   @Nullable
   public static BlockPos pileTarget(Level level, BlockPos pos) {
      if (!LOADED) return null;
      BlockPos belowPos = pos.below();
      BlockState below = level.getBlockState(belowPos);
      if (isThinBranch(level, belowPos, below)) {
         // through the thin branch to the free space below it; on the tip of a thin trunk (nothing free below
         // the branch) it rolls off to a free side instead
         BlockPos through = throughBranches(level, belowPos);
         return through != null ? through : freeSide(level, pos);
      }
      if (TRUNK_SHELL.get(below.getBlock().getClass())) return offShell(level, below, pos);
      // on top of a trunk or a full-block branch: roll off to a free side
      if (BRANCH.get(below.getBlock().getClass())) return freeSide(level, pos);
      return null;
   }

   @Nullable
   private static BlockPos freeSide(Level level, BlockPos pos) {
      java.util.List<BlockPos> free = new java.util.ArrayList<>(4);
      for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
         BlockPos n = pos.relative(dir);
         if (isFreeForPile(level.getBlockState(n))) free.add(n);
      }
      return free.isEmpty() ? null : free.get(level.random.nextInt(free.size()));
   }

   /**
    * A falling pile (entity) that came to rest inside a thin branch or a trunk shell block at pos: where it should
    * carry on falling from, or null if it lands normally.
    */
   @Nullable
   public static BlockPos fallingPileTarget(Level level, BlockPos pos) {
      if (!LOADED) return null;
      BlockState state = level.getBlockState(pos);
      if (isThinBranch(level, pos, state)) {
         BlockPos through = throughBranches(level, pos);
         return through != null ? through : freeSide(level, pos.above());
      }
      if (TRUNK_SHELL.get(state.getBlock().getClass())) return offShell(level, state, pos);
      return null;
   }

   /** The free space under the thin branches starting at pos, or null if there is none. */
   @Nullable
   private static BlockPos throughBranches(Level level, BlockPos pos) {
      BlockPos p = pos;
      BlockState s = level.getBlockState(p);
      while (isThinBranch(level, p, s) && p.getY() > level.getMinBuildHeight()) {
         p = p.below();
         s = level.getBlockState(p);
      }
      return isFreeForPile(s) ? p : null;
   }

   /** A free spot next to pos, away from the middle of the thick trunk the shell block belongs to. */
   @Nullable
   private static BlockPos offShell(Level level, BlockState shell, BlockPos pos) {
      // CORE_DIR points from the shell block to the middle of the trunk; slide the other way
      int awayX = 0, awayZ = 0;
      var coreDir = shell.getBlock().getStateDefinition().getProperty("coredir");
      if (coreDir != null) {
         String d = shell.getValue(coreDir).toString().toLowerCase(java.util.Locale.ROOT);
         if (d.contains("n")) awayZ = 1;
         if (d.contains("s")) awayZ = -1;
         if (d.contains("e")) awayX = -1;
         if (d.contains("w")) awayX = 1;
      }
      java.util.List<BlockPos> away = new java.util.ArrayList<>();
      java.util.List<BlockPos> other = new java.util.ArrayList<>();
      for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
         BlockPos n = pos.relative(dir);
         if (!isFreeForPile(level.getBlockState(n))) continue;
         boolean isAway = (awayX != 0 && dir.getStepX() == awayX) || (awayZ != 0 && dir.getStepZ() == awayZ);
         (isAway ? away : other).add(n);
      }
      java.util.List<BlockPos> pick = !away.isEmpty() ? away : other;
      return pick.isEmpty() ? null : pick.get(level.random.nextInt(pick.size()));
   }

   private static final ResourceLocation CHARRED_BRANCH = new ResourceLocation(ImmersiveNature.MOD_ID, "charred_branch");
   private static final ResourceLocation STRIPPED_CHARRED_BRANCH = new ResourceLocation(ImmersiveNature.MOD_ID, "stripped_charred_branch");
   private static final ResourceLocation SMOLDERING_BRANCH = new ResourceLocation(ImmersiveNature.MOD_ID, "smoldering_charred_branch");
   private static final ResourceLocation STRIPPED_SMOLDERING_BRANCH = new ResourceLocation(ImmersiveNature.MOD_ID, "stripped_smoldering_charred_branch");

   /** True for the branches of Immersive Nature's charred Dynamic Trees family. */
   private static final ResourceLocation CHARRED_FAMILY = new ResourceLocation(ImmersiveNature.MOD_ID, "charred");
   private static final ResourceLocation SMOLDERING_FAMILY = new ResourceLocation(ImmersiveNature.MOD_ID, "smoldering_charred");

   private static boolean isCharredFamily(Object name) {
      return CHARRED_FAMILY.equals(name) || SMOLDERING_FAMILY.equals(name);
   }

   private static Method call(Object target, String name, Class<?>... types) throws ReflectiveOperationException {
      StringBuilder key = new StringBuilder(target.getClass().getName()).append('#').append(name);
      for (Class<?> t : types) key.append(',').append(t.getName());
      // a missing method is remembered too (as an empty Optional), so it is not looked up again on every call
      return METHODS_BY_NAME.computeIfAbsent(key.toString(), k -> {
         try {
            return Optional.of(target.getClass().getMethod(name, types));
         } catch (NoSuchMethodException e) {
            return Optional.empty();
         }
      }).orElse(null);
   }

   private static final Map<String, Optional<Method>> METHODS_BY_NAME = new ConcurrentHashMap<>();

   /**
    * Root overlay color of a Dynamic Trees rooty block whose trunk above was charred. DT takes the root color
    * from the family of the branch above, so charred trunks turned the roots black; this keeps the color of the
    * tree that grew there (the species saved in the rooty block). Null when the trunk above is not charred.
    */
   @Nullable
   public static Integer charredRootColor(Object rooty, BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
      if (!LOADED || broken) return null;
      try {
         Method getFam = call(rooty, "getFamily", BlockState.class, net.minecraft.world.level.BlockGetter.class, BlockPos.class);
         Object family = getFam == null ? null : getFam.invoke(rooty, state, level, pos);
         if (family == null || !isCharredFamily(registryName(family))) return null;
         Object be = level.getBlockEntity(pos);
         if (be != null) {
            Method getSpecies = call(be, "getSpecies");
            Object species = getSpecies == null ? null : getSpecies.invoke(be);
            Method speciesFamily = species == null ? null : call(species, "getFamily");
            Object original = speciesFamily == null ? null : speciesFamily.invoke(species);
            Method valid = original == null ? null : call(original, "isValid");
            if (original != null && valid != null && (Boolean) valid.invoke(original) && !isCharredFamily(registryName(original))) {
               Method fromBark = call(rooty, "getColorFromBark");
               Method rootColor = call(original, "getRootColor", BlockState.class, boolean.class);
               if (fromBark != null && rootColor != null) return (Integer) rootColor.invoke(original, state, fromBark.invoke(rooty));
            }
         }
         return -1; // tree unknown: plain, untinted roots instead of black ones
      } catch (Exception | LinkageError t) {
         com.immersive_nature.util.OnceLog.warn("dt:root-color", "Dynamic Trees: could not work out the color of charred roots, using the default", t);
         return null;
      }
   }

   /**
    * A Dynamic Trees branch burned by fire: with the chance for its size (config fire.charring.dynamic_trees) it becomes a
    * charred branch of the same thickness. Returns that state, or null if it burns away. Fire burns a block in two ways
    * (removes it, or replaces it with fire), so this is used for both.
    */
   @Nullable
   public static BlockState tryCharBranch(ServerLevel level, BlockPos pos, BlockState state) {
      BlockState charred = getCharredBranch(state);
      // every burning branch, thin or thick, chars (it does not burn away)
      if (charred == null) return null;
      rememberTreeUnder(level, pos);
      stopTreeGrowth(level, pos);
      if (level.random.nextFloat() < com.immersive_nature.configs.CommonConfigs.DT_SMOLDERING_CHANCE.get()) {
         BlockState lit = withSmoldering(charred, true);
         if (lit != null) return lit;
      }
      return charred;
   }

   /** How many charred branches a branch must touch (of its 6 sides) to char too. */
   private static final int CHARRED_SIDES_TO_CHAR = 3;

   /**
    * Called after the branch at pos charred: a living branch next to it that now touches charred branches on at
    * least 3 sides chars too (a trunk piece surrounded by charred branches does not stay alive), and so on along
    * the tree. Smoldering spreads with it. The branch at pos counts as charred even if the fire has not put the
    * charred branch there yet (the fire consume event sets it after its listeners).
    */
   public static void charSurroundedBranches(ServerLevel level, BlockPos pos, boolean smoldering) {
      if (!LOADED) return;
      java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
      todo.add(pos);
      int budget = 64;
      while (!todo.isEmpty() && budget > 0) {
         BlockPos from = todo.poll();
         for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
            BlockPos n = from.relative(dir);
            BlockState ns = level.getBlockState(n);
            BlockState charred = getCharredBranch(ns);
            if (charred == null || countCharredSides(level, n, pos) < CHARRED_SIDES_TO_CHAR) continue;
            // same tree as pos, whose growth tryCharBranch already stopped
            rememberTreeUnder(level, n);
            if (smoldering) {
               BlockState lit = withSmoldering(charred, true);
               if (lit != null) charred = lit;
            }
            if (level.setBlock(n, charred, 3)) {
               todo.add(n.immutable());
               if (--budget <= 0) break;
            }
         }
      }
   }

   private static int countCharredSides(Level level, BlockPos pos, BlockPos charredOrigin) {
      int count = 0;
      for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
         BlockPos side = pos.relative(dir);
         if (side.equals(charredOrigin) || isCharredBranch(level.getBlockState(side).getBlock())) count++;
      }
      return count;
   }

   private static final ClassValue<Boolean> ROOTY = new ClassValue<>() {
      @Override
      protected Boolean computeValue(Class<?> type) {
         for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals("com.ferreusveritas.dynamictrees.block.rooty.RootyBlock")) return true;
         }
         return false;
      }
   };

   /**
    * Called right before the trunk piece at branchPos chars. Dynamic Trees only keeps the species in a rooty block
    * when it differs from the family's usual one ("is_variant"); otherwise it reads the tree from the trunk above,
    * which is about to become charred. So the rooty block under it is switched to a variant that stores the species,
    * and its roots keep their color (see {@link #charredRootColor}).
    */
   public static void rememberTreeUnder(ServerLevel level, BlockPos branchPos) {
      if (!LOADED || broken) return;
      BlockPos pos = branchPos.below();
      BlockState rooty = level.getBlockState(pos);
      Block block = rooty.getBlock();
      if (!ROOTY.get(block.getClass())) return;
      try {
         Method getSpecies = call(block, "getSpecies", BlockState.class, LevelAccessor.class, BlockPos.class);
         Method setSpecies = call(block, "setSpecies", Level.class, BlockPos.class, getSpecies == null ? Object.class : getSpecies.getReturnType());
         if (getSpecies == null || setSpecies == null) return;
         Object species = getSpecies.invoke(block, rooty, level, pos);
         Method valid = species == null ? null : call(species, "isValid");
         if (valid == null || !(Boolean) valid.invoke(species)) return;
         var variant = block.getStateDefinition().getProperty("is_variant");
         if (variant instanceof net.minecraft.world.level.block.state.properties.BooleanProperty v && !rooty.getValue(v)) {
            rooty = rooty.setValue(v, true);
            level.setBlock(pos, rooty, 2 | 16);
         }
         setSpecies.invoke(block, level, pos, species);
         var be = level.getBlockEntity(pos);
         if (be != null) be.setChanged();
         level.sendBlockUpdated(pos, rooty, rooty, 2);
      } catch (Exception | LinkageError t) {
         com.immersive_nature.util.OnceLog.warn("dt:remember-tree", "Dynamic Trees: could not mark the roots under a tree, leaving them as they are", t);
         // leave the roots as they are
      }
   }

   private static Method findRootNode;

   /**
    * A tree that has started to char must not keep growing: the rooty block of the tree that owns branchPos gets
    * fertility 0, and Dynamic Trees skips growth for a tree without fertility.
    */
   public static void stopTreeGrowth(ServerLevel level, BlockPos branchPos) {
      if (!LOADED || broken) return;
      try {
         if (findRootNode == null) {
            findRootNode = Class.forName("com.ferreusveritas.dynamictrees.api.TreeHelper").getMethod("findRootNode", Level.class, BlockPos.class);
         }
         Object found = findRootNode.invoke(null, level, branchPos);
         if (!(found instanceof BlockPos root) || root.equals(BlockPos.ZERO)) return;
         BlockState rooty = level.getBlockState(root);
         if (!ROOTY.get(rooty.getBlock().getClass())) return;
         var fertility = rooty.getBlock().getStateDefinition().getProperty("fertility");
         if (fertility instanceof net.minecraft.world.level.block.state.properties.IntegerProperty f && rooty.getValue(f) != 0) {
            level.setBlock(root, rooty.setValue(f, 0), 2 | 16);
         }
      } catch (Exception | LinkageError t) {
         com.immersive_nature.util.OnceLog.warn("dt:stop-growth", "Dynamic Trees: could not stop a tree from growing, it keeps growing", t);
         // growth stays as it is
      }
   }

   private static Object registryName(Object entry) throws ReflectiveOperationException {
      Method m = call(entry, "getRegistryName");
      return m == null ? null : m.invoke(entry);
   }

   /** The charred branch blocks (charred, stripped, smoldering, stripped smoldering), looked up once. */
   private static volatile Block[] charredBranches;

   private static Block[] charredBranches() {
      Block[] b = charredBranches;
      if (b == null) {
         b = new Block[]{BuiltInRegistries.BLOCK.get(CHARRED_BRANCH), BuiltInRegistries.BLOCK.get(STRIPPED_CHARRED_BRANCH),
               BuiltInRegistries.BLOCK.get(SMOLDERING_BRANCH), BuiltInRegistries.BLOCK.get(STRIPPED_SMOLDERING_BRANCH)};
         // kept only once all of them are registered (asked earlier, it looks again next time)
         if (b[0] != Blocks.AIR && b[1] != Blocks.AIR && b[2] != Blocks.AIR && b[3] != Blocks.AIR) charredBranches = b;
      }
      return b;
   }

   public static boolean isCharredBranch(Block block) {
      if (!LOADED || block == Blocks.AIR) return false;
      Block[] b = charredBranches();
      return block == b[0] || block == b[1] || block == b[2] || block == b[3];
   }

   /** True for the glowing (smoldering) charred branches. */
   public static boolean isSmolderingBranch(Block block) {
      if (!LOADED || block == Blocks.AIR) return false;
      Block[] b = charredBranches();
      return block == b[2] || block == b[3];
   }

   /**
    * The same charred branch (same thickness, water, stripped or not), smoldering or put out;
    * null if the block is no charred branch.
    */
   @Nullable
   public static BlockState withSmoldering(BlockState state, boolean lit) {
      if (!isCharredBranch(state.getBlock())) return null;
      ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      boolean stripped = id.equals(STRIPPED_CHARRED_BRANCH) || id.equals(STRIPPED_SMOLDERING_BRANCH);
      ResourceLocation targetId = lit ? (stripped ? STRIPPED_SMOLDERING_BRANCH : SMOLDERING_BRANCH) : (stripped ? STRIPPED_CHARRED_BRANCH : CHARRED_BRANCH);
      if (targetId.equals(id)) return state;
      Block target = BuiltInRegistries.BLOCK.get(targetId);
      if (target == Blocks.AIR) return null;
      return copyBranchProperties(state, target.defaultBlockState());
   }

   private static BlockState copyBranchProperties(BlockState from, BlockState to) {
      for (var prop : from.getProperties()) {
         var targetProp = to.getBlock().getStateDefinition().getProperty(prop.getName());
         if (targetProp != null) to = copyValue(from, prop, to, targetProp);
      }
      return to;
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static BlockState copyValue(BlockState from, net.minecraft.world.level.block.state.properties.Property prop, BlockState to, net.minecraft.world.level.block.state.properties.Property targetProp) {
      Comparable value = from.getValue(prop);
      if (targetProp.getPossibleValues().contains(value)) return to.setValue(targetProp, value);
      if (value instanceof Integer i && targetProp instanceof net.minecraft.world.level.block.state.properties.IntegerProperty ip) {
         int max = ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(8);
         int min = ip.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(1);
         return to.setValue(ip, Math.max(min, Math.min(max, i)));
      }
      return to;
   }

   /** Flint and steel, fire charges and extinguishing items on charred branches (Moonlight's lightable logic). */
   public static final com.immersive_nature.lib.Lightable CHARRED_BRANCH_LIGHT = new com.immersive_nature.lib.Lightable() {
      @Override
      public boolean isLitUp(BlockState state) {
         return isSmolderingBranch(state.getBlock());
      }

      @Override
      public BlockState toggleLitState(BlockState state, boolean lit) {
         BlockState other = withSmoldering(state, lit);
         return other == null ? state : other;
      }
   };

   /** Light level of a smoldering charred branch (the same as a smoldering charred log). */
   public static final int SMOLDERING_LIGHT = 4;

   /**
    * Random tick of a charred branch, like the charred log: rain, a wet biome or water next to it put a smoldering
    * branch out; fire or magma next to it (and nothing wet) lights it again. Without either, a smoldering branch
    * burns out by itself on one random tick in three.
    */
   public static void charredBranchRandomTick(BlockState state, ServerLevel level, BlockPos pos) {
      int temperature = 0;
      boolean wet = state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
      boolean wetBiome = com.immersive_nature.util.TickingChunk.biome(level, pos).is(com.immersive_nature.reg.ModTags.WET);
      for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
         BlockPos p = pos.relative(dir);
         BlockState n = level.getBlockState(p);
         boolean water = n.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
         boolean rain = level.isRainingAt(p);
         if (rain || water) wet = true;
         if (rain || wetBiome || water) temperature--;
         else if (n.is(com.immersive_nature.reg.ModTags.MAGMA_SOURCE) || n.is(BlockTags.FIRE)) temperature++;
      }
      boolean lit = isSmolderingBranch(state.getBlock());
      BlockState next = null;
      if ((temperature < 0 || wet) && lit) next = withSmoldering(state, false);
      // with no fire or magma next to it, a smoldering branch burns out by itself (about 3.5 minutes on average)
      else if (lit && temperature == 0 && level.random.nextInt(3) == 0) next = withSmoldering(state, false);
      else if (temperature > 0 && !lit) next = withSmoldering(state, true);
      if (next != null && next != state) level.setBlock(pos, next, 3);
   }

   /** Embers rising from a smoldering branch (client). */
   public static void smolderingBranchParticles(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (!isSmolderingBranch(state.getBlock()) || random.nextInt(3) != 0) return;
      level.addParticle(com.immersive_nature.reg.ModParticles.EMBERSPARK.get(), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
            pos.getZ() + random.nextDouble(), 0.1D, 3D, 0.1D);
   }

   /**
    * What a burning Dynamic Trees branch turns into: a charred branch of the same thickness (radius),
    * or null if the block is no Dynamic Trees branch (or already charred).
    */
   @Nullable
   public static BlockState getCharredBranch(BlockState state) {
      if (!LOADED || !BRANCH.get(state.getBlock().getClass()) || isCharredBranch(state.getBlock())) return null;
      var radius = state.getBlock().getStateDefinition().getProperty("radius");
      if (radius == null || !(state.getValue(radius) instanceof Integer r)) return null;
      Block charred = BuiltInRegistries.BLOCK.get(CHARRED_BRANCH);
      if (charred == Blocks.AIR) return null;
      BlockState result = charred.defaultBlockState();
      var target = charred.getStateDefinition().getProperty("radius");
      if (target instanceof net.minecraft.world.level.block.state.properties.IntegerProperty ip) {
         int max = ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(8);
         int min = ip.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(1);
         result = result.setValue(ip, Math.max(min, Math.min(max, r)));
      }
      return result;
   }

   /** Radius of a block with a "radius" property (Dynamic Trees branches), or 0. */
   public static boolean isLoaded() {
      return LOADED && !broken;
   }

   private static boolean init() {
      if (getDatabase != null) {
         return true;
      } else {
         try {
            Class<?> dbs = Class.forName("com.ferreusveritas.dynamictrees.worldgen.BiomeDatabases");
            Class<?> db = Class.forName("com.ferreusveritas.dynamictrees.worldgen.BiomeDatabase");
            Class<?> selector = Class.forName("com.ferreusveritas.dynamictrees.api.worldgen.BiomePropertySelectors$SpeciesSelector");
            Class<?> selection = Class.forName("com.ferreusveritas.dynamictrees.api.worldgen.BiomePropertySelectors$SpeciesSelection");
            Class<?> species = Class.forName("com.ferreusveritas.dynamictrees.tree.species.Species");
            Class<?> registry = Class.forName("com.ferreusveritas.dynamictrees.api.TreeRegistry");
            getSelector = db.getMethod("getSpecies", Holder.class);
            selectorGet = selector.getMethod("getSpecies", BlockPos.class, BlockState.class, RandomSource.class);
            selectionSpecies = selection.getMethod("getSpecies");
            plantSapling = species.getMethod("plantSapling", LevelAccessor.class, BlockPos.class, boolean.class);
            nullSpecies = species.getField("NULL_SPECIES").get(null);
            saplingReplacers = (Map<?, ?>)registry.getField("SAPLING_REPLACERS").get(null);
            getDatabase = dbs.getMethod("getDimensionalOrDefault", ResourceLocation.class);
            return true;
         } catch (Exception | LinkageError var6) {
            broken = true;
            ImmersiveNature.LOGGER.error("Failed to set up Dynamic Trees compat, saplings will stay vanilla", var6);
            return false;
         }
      }
   }

   public static void onBlockGrown(ServerLevel level, BlockPos pos, BlockState placed) {
      if (isLoaded() && placed.is(BlockTags.SAPLINGS)) {
         if (!BuiltInRegistries.BLOCK.getKey(placed.getBlock()).getNamespace().startsWith("dynamictrees")) {
            if (init()) {
               try {
                  BlockPos groundPos = pos.below();
                  BlockState ground = level.getBlockState(groundPos);
                  Object species = biomeSpecies(level, pos, ground);
                  if (species == null) {
                     species = saplingReplacers.get(placed.getBlock());
                  }

                  if (species == null || species == nullSpecies) {
                     return;
                  }

                  level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                  boolean ok = (Boolean)plantSapling.invoke(species, level, pos, false);
                  if (!ok && isNonVanillaGrass(ground)) {
                     level.setBlock(groundPos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                     ok = (Boolean)plantSapling.invoke(species, level, pos, false);
                     if (!ok) {
                        level.setBlock(groundPos, ground, 3);
                     }
                  }
               } catch (Exception | LinkageError var7) {
                  broken = true;
                  ImmersiveNature.LOGGER.error("Dynamic Trees compat failed, disabling it", var7);
                  if (level.getBlockState(pos).isAir()) {
                     level.setBlock(pos, placed, 3);
                  }
               }
            }
         }
      }
   }

   @Nullable
   public static Item getBranchBark(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack) {
      if (!isLoaded()) {
         return null;
      } else {
         Block block = state.getBlock();
         if (!isLoaded()) {
            return null;
         } else {
            try {
               if (canBeStripped == null) {
                  Class<?> branch = Class.forName("com.ferreusveritas.dynamictrees.block.branch.BranchBlock");
                  canBeStripped = branch.getMethod("canBeStripped", BlockState.class, Level.class, BlockPos.class, Player.class, ItemStack.class);
                  getFamily = branch.getMethod("getFamily");
                  primitiveLog = Class.forName("com.ferreusveritas.dynamictrees.tree.family.Family").getMethod("getPrimitiveLog");
               }

               if (!canBeStripped.getDeclaringClass().isInstance(block)) {
                  return null;
               }

               if (!(Boolean)canBeStripped.invoke(block, state, level, pos, player, stack)) {
                  return null;
               }

               Object family = getFamily.invoke(block);
               if (family == null) {
                  return null;
               }

               if (primitiveLog.invoke(family) instanceof Optional<?> o && o.isPresent() && o.get() instanceof Block logBlock) {
                  return WeatheringHelper.getBarkToStrip(logBlock.defaultBlockState());
               }
            } catch (Exception | LinkageError var11) {
               broken = true;
               ImmersiveNature.LOGGER.error("Dynamic Trees compat failed, disabling it", var11);
            }

            return null;
         }
      }
   }

   public static boolean isDynamicLeaves(Block block) {
      if (!isLoaded()) {
         return false;
      } else {
         try {
            if (leavesClass == null) {
               leavesClass = Class.forName("com.ferreusveritas.dynamictrees.block.leaves.DynamicLeavesBlock");
            }

            return leavesClass.isInstance(block);
         } catch (Exception | LinkageError var2) {
            com.immersive_nature.util.OnceLog.warn("dt:is-leaves", "Dynamic Trees: could not check whether a block is Dynamic Trees leaves, treating it as plain", var2);
            return false;
         }
      }
   }

   public static ItemStack seedForTree(String treeName) {
      if (isLoaded() && init()) {
         try {
            Object species = SPECIES_BY_NAME.computeIfAbsent(treeName, n -> {
               n = TREE_ALIASES.getOrDefault(n, n);

               try {
                  if (findSpeciesSloppy == null) {
                     findSpeciesSloppy = Class.forName("com.ferreusveritas.dynamictrees.api.TreeRegistry").getMethod("findSpeciesSloppy", String.class);
                  }

                  Object sp = findSpeciesSloppy.invoke(null, n);
                  return sp == null ? nullSpecies : sp;
               } catch (Exception | LinkageError var2x) {
                  com.immersive_nature.util.OnceLog.warn("dt:species", "Dynamic Trees: could not look up a tree species, using none", var2x);
                  return nullSpecies;
               }
            });
            if (species == nullSpecies) {
               return ItemStack.EMPTY;
            }

            if (getSeedStack == null) {
               getSeedStack = Class.forName("com.ferreusveritas.dynamictrees.tree.species.Species").getMethod("getSeedStack", int.class);
            }

            Object seed = getSeedStack.invoke(species, 1);
            if (seed instanceof ItemStack) {
               return (ItemStack)seed;
            }
         } catch (Exception | LinkageError var4) {
            broken = true;
            ImmersiveNature.LOGGER.error("Dynamic Trees compat failed, disabling it", var4);
         }

         return ItemStack.EMPTY;
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static Object biomeSpecies(ServerLevel level, BlockPos pos, BlockState ground) throws Exception {
      Holder<Biome> biome = level.getBiome(pos);
      Object db = getDatabase.invoke(null, level.dimension().location());
      if (db == null) {
         return null;
      } else {
         Object selector = getSelector.invoke(db, biome);
         if (selector == null) {
            return null;
         } else {
            Object selection = selectorGet.invoke(selector, pos, ground, level.random);
            if (selection == null) {
               return null;
            } else {
               Object species = selectionSpecies.invoke(selection);
               return species == nullSpecies ? null : species;
            }
         }
      }
   }

   private static boolean isNonVanillaGrass(BlockState ground) {
      Block b = ground.getBlock();
      ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
      return id.getNamespace().equals(ImmersiveNature.MOD_ID) && id.getPath().contains("grass");
   }
}
