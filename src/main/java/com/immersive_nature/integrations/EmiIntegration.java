package com.immersive_nature.integrations;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.blocks.cracked.Crackable;
import com.immersive_nature.blocks.frosted.Frosty;
import com.immersive_nature.blocks.mossy.Mossable;
import com.immersive_nature.blocks.rusty.Rustable;
import com.immersive_nature.blocks.sandy.Sandy;
import com.immersive_nature.blocks.snowy.Snowy;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.Flowering;
import com.immersive_nature.util.WeatheringHelper;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiWorldInteractionRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import java.util.Locale;

import static dev.emi.emi.api.stack.EmiStack.of;

/** Shows in EMI what blocks become when something is used on them, and what lava makes of itself and of blocks next to it. */
@EmiEntrypoint
public class EmiIntegration implements EmiPlugin {

    private EmiRegistry registry;

    @Override
    public void register(EmiRegistry registry) {
        this.registry = registry;
        EmiIngredient pickaxes = EmiIngredient.of(ItemTags.PICKAXES), axes = EmiIngredient.of(ItemTags.AXES);
        EmiIngredient shovels = EmiIngredient.of(ItemTags.SHOVELS), hoes = EmiIngredient.of(ItemTags.HOES);
        EmiIngredient shears = of(Items.SHEARS), flintAndSteel = of(Items.FLINT_AND_STEEL), mossClump = of(ModItems.MOSS_CLUMP.get());

        use("/rooted_grass_uprooting", of(ModBlocks.ROOTED_GRASS_BLOCK.get()), hoes, true, Items.HANGING_ROOTS, Items.GRASS_BLOCK);
        use("/clay_tilling", either(ModBlocks.EARTHEN_CLAY.get(), ModBlocks.GRASSY_EARTHEN_CLAY.get()), hoes, true, ModBlocks.EARTHEN_CLAY_FARMLAND.get());
        use("/sandy_tilling", either(ModBlocks.SANDY_DIRT.get(), ModBlocks.GRASSY_SANDY_DIRT.get()), hoes, true, ModBlocks.SANDY_FARMLAND.get());
        use("/silt_tilling", either(ModBlocks.SILT.get(), ModBlocks.GRASSY_SILT.get()), hoes, true, ModBlocks.SILTY_FARMLAND.get());
        use("/loam_tilling", of(ModBlocks.LOAM.get()), hoes, true, ModBlocks.LOAMY_FARMLAND.get());

        for (Flowering kind : Flowering.values()) {
            String prefix = kind == Flowering.AZALEA ? "" : kind.name().toLowerCase(Locale.ROOT) + "_flowers/";
            kind.blocks().forEach((flowering, plain) -> {
                use(prefix + flowering.getDescriptionId(), of(plain), of(kind.flowers()), false, flowering);
                use(prefix + plain.getDescriptionId(), of(flowering), shears, true, kind.flowers(), plain);
            });
        }
        Frosty.UNFROSTY_TO_FROSTY.get().forEach((plain, frosty) -> {
            if (plain == Blocks.AIR) return; // frost itself
            use("/block_frosting/" + name(plain), of(frosty), flintAndSteel, true, plain);
            use("/block_frosting/" + name(frosty), of(plain), of(ModItems.FROST_ITEM.get()), false, frosty);
        });
        WeatheringHelper.WOOD_TO_CHARRED.get().forEach((wood, charred) ->
            use("/block_charring/" + wood.location().toString().replace(':', '/'), EmiIngredient.of(wood), of(ModItems.FIRE.get()), true, charred));
        Crackable.CRACK_LEVEL_INCREASES.get().forEach((whole, cracked) -> {
            if (cracked instanceof Crackable c)
                use("/brick_cracking/" + name(whole), of(whole), pickaxes, true, cracked, c.getRepairItem(cracked.defaultBlockState()));
            if (whole instanceof Crackable c)
                use("/brick_repair/" + name(whole), of(cracked), either(c.getRepairItem(whole.defaultBlockState()), ModItems.MORTAR.get()), false, whole);
        });
        // an item of the addon Immersive Nature: Ethereal (deco), empty without it
        EmiStack goldenMoss = of(BuiltInRegistries.ITEM.get(new ResourceLocation("immersive_nature_ethereal", "enchanted_golden_moss_clump")));
        Mossable.MOSS_LEVEL_INCREASES.get().forEach((clean, mossy) -> {
            use("/moss_shear/" + name(clean), of(mossy), shears, true, clean, ModItems.MOSS_CLUMP.get());
            use("/moss_burn/" + name(clean), of(mossy), flintAndSteel, true, clean);
            use("/mossing/" + name(clean), of(clean), mossClump, false, mossy);
            if (!goldenMoss.isEmpty()) use("/gold_mossing/" + name(clean), of(clean), goldenMoss, true, mossy);
        });
        Sandy.NORMAL_TO_SANDY.get().forEach((clean, sandy) -> {
            use("/unsanding/" + name(clean), of(sandy), shovels, true, clean, ModBlocks.SAND_LAYER_BLOCK.get());
            use("/block_sanding/" + name(clean), of(clean), of(ModBlocks.SAND_LAYER_BLOCK.get()), false, sandy);
        });
        Snowy.NORMAL_TO_SNOWY.get().forEach((clean, snowy) -> {
            use("/unsnowing/" + name(clean), of(snowy), shovels, true, clean, Items.SNOWBALL);
            use("/block_snowing/" + name(clean), of(clean), of(Items.SNOWBALL), false, snowy);
        });
        Rustable.RUST_LEVEL_INCREASES.get().forEach((iron, rustier) ->
            use("/sponge_rusting/" + name(iron), of(iron), of(Items.WET_SPONGE), true, rustier));
        ModItems.BARK.forEach((wood, bark) -> {
            stripping(wood.log(), wood.strippedLog(), bark, axes);
            stripping(wood.wood(), wood.strippedWood(), bark, axes);
        });

        EmiStack water = of(Fluids.WATER), lava = of(Fluids.LAVA);
        water.setRemainder(of(Fluids.WATER));
        lava.setRemainder(of(Fluids.LAVA));
        use("/terracotta", of(Blocks.CLAY), lava, true, Blocks.TERRACOTTA);
        use("/vitrified_sand", EmiIngredient.of(ItemTags.SAND), lava, true, ModBlocks.VITRIFIED_SAND.get());
        Near quartz = new Near(EmiIngredient.of(ModTags.QUARTZ_BLOCKS), "adjacent"), diorite = new Near(of(Blocks.DIORITE), "adjacent");
        Near magma = new Near(of(Blocks.MAGMA_BLOCK), "adjacent"), blueIce = new Near(of(Blocks.BLUE_ICE), "adjacent"), wet = new Near(water, "adjacent");
        stone(lava, Blocks.ANDESITE, wet, diorite);
        stone(lava, Blocks.DIORITE, wet, quartz);
        stone(lava, Blocks.GRANITE, wet, diorite, quartz);
        stone(lava, Blocks.BASALT, new Near(of(Blocks.BASALT), "below"));
        stone(lava, Blocks.BLACKSTONE, magma, blueIce);
        stone(lava, Blocks.CALCITE, magma, blueIce, new Near(of(Blocks.BONE_BLOCK), "below"));
        stone(lava, Blocks.CRYING_OBSIDIAN, wet, new Near(of(Blocks.SOUL_FIRE), "adjacent"));
        stone(lava, Blocks.MAGMA_BLOCK, new Near(water, "below", "rising"));
        stone(lava, Blocks.TUFF, new Near(water, "below", "sinking"));
        stone(lava, Blocks.SMOOTH_BASALT, wet, blueIce, new Near(of(Blocks.SOUL_SOIL), "below"));
    }

    /** What comes of a block when an item is used on it: a tool is kept, anything else is used up. */
    private void use(String id, EmiIngredient block, EmiIngredient item, boolean tool, ItemLike... results) {
        var recipe = EmiWorldInteractionRecipe.builder().id(ImmersiveNature.res(id)).leftInput(block).rightInput(item, tool);
        for (ItemLike result : results) recipe.output(of(result));
        registry.addRecipe(recipe.build());
    }

    /** An axe takes the bark off a log, the bark goes back on (instead of EMI's own recipe, which knows no bark). */
    private void stripping(Block log, Block stripped, Item bark, EmiIngredient axes) {
        if (log == null || stripped == null) return;
        registry.removeRecipes(new ResourceLocation("emi", "/world/stripping/" + name(log)));
        use("/block_stripping/" + name(log), of(log), axes, true, bark, stripped);
        use("/block_unstripping/" + name(log), of(stripped), of(bark), false, log);
    }

    private record Near(EmiIngredient what, String... where) {
    }

    /** What lava becomes when all of this is near it (the tooltips say where). */
    private void stone(EmiStack lava, Block stone, Near... around) {
        var recipe = EmiWorldInteractionRecipe.builder().id(ImmersiveNature.res("/" + name(stone).replace("minecraft/", ""))).leftInput(lava);
        for (Near near : around) recipe.rightInput(near.what, true, slot -> {
            for (String where : near.where) slot.appendTooltip(Component.translatable("tooltip.immersive_nature." + where).withStyle(ChatFormatting.GREEN));
            return slot;
        });
        registry.addRecipe(recipe.output(of(stone)).build());
    }

    private static EmiIngredient either(ItemLike... items) {
        return EmiIngredient.of(Ingredient.of(items));
    }

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString().replace(':', '/');
    }
}
