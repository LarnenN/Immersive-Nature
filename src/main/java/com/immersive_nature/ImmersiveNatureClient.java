package com.immersive_nature;

import com.immersive_nature.blocks.LeafPileBlock;
import com.immersive_nature.client.particles.EmberParticle;
import com.immersive_nature.client.particles.NormalGravityParticle;
import com.immersive_nature.dynamicpack.ClientDynamicResourcesHandler;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModEntities;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.reg.ModParticles;
import com.immersive_nature.client.FallingNatureRenderer;
import com.immersive_nature.dynamicpack.Shade;
import com.immersive_nature.trees.Leaves;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.GlowParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public class ImmersiveNatureClient {

    public static void init() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ImmersiveNatureClient::setup));
        ClientDynamicResourcesHandler.register(modBus);


        modBus.addListener(ImmersiveNatureClient::registerEntityRenderers);
        modBus.addListener(ImmersiveNatureClient::registerBlockColors);
        modBus.addListener(ImmersiveNatureClient::registerItemColors);
        modBus.addListener(ImmersiveNatureClient::registerParticles);
        // fire on thick Dynamic Trees trunks sits on the bark
        modBus.addListener(com.immersive_nature.client.TrunkFireModel::register);
        // snow: falling snow renderer, snow models and variants
        com.immersive_nature.client.snow.SnowClientHooks.init();
        // after leaving a server, the player's own config is used again
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> com.immersive_nature.configs.ConfigFile.restoreLocal());
    }

    /** Which blocks have holes (cutout, or cutoutMipped where they get smaller far away) and which can be seen through. */
    public static void setup() {
        drawn(RenderType.cutout(),
                ModBlocks.EXPOSED_IRON_DOOR, ModBlocks.WEATHERED_IRON_DOOR, ModBlocks.RUSTED_IRON_DOOR, ModBlocks.EXPOSED_IRON_TRAPDOOR,
                ModBlocks.WEATHERED_IRON_TRAPDOOR, ModBlocks.RUSTED_IRON_TRAPDOOR, ModBlocks.WAXED_IRON_DOOR,
                ModBlocks.WAXED_EXPOSED_IRON_DOOR, ModBlocks.WAXED_WEATHERED_IRON_DOOR, ModBlocks.WAXED_RUSTED_IRON_DOOR,
                ModBlocks.WAXED_IRON_TRAPDOOR, ModBlocks.WAXED_EXPOSED_IRON_TRAPDOOR, ModBlocks.WAXED_WEATHERED_IRON_TRAPDOOR,
                ModBlocks.WAXED_RUSTED_IRON_TRAPDOOR, ModBlocks.ICICLE, ModBlocks.FULGURITE);
        drawn(RenderType.cutoutMipped(),
                ModBlocks.GRASSY_PERMAFROST, ModBlocks.GRASSY_SILT, ModBlocks.GRASSY_EARTHEN_CLAY, ModBlocks.GRASSY_SANDY_DIRT,
                ModBlocks.ROOTED_GRASS_BLOCK, ModBlocks.EXPOSED_IRON_BARS, ModBlocks.WEATHERED_IRON_BARS, ModBlocks.RUSTED_IRON_BARS,
                ModBlocks.WAXED_IRON_BARS, ModBlocks.WAXED_EXPOSED_IRON_BARS, ModBlocks.WAXED_WEATHERED_IRON_BARS,
                ModBlocks.WAXED_RUSTED_IRON_BARS, ModBlocks.AZALEA_FLOWER_PILE, ModBlocks.OAK_FLOWER_PILE, ModBlocks.WEEDS, ModBlocks.IVY,
                ModBlocks.MOSS, ModBlocks.DUNE_GRASS, ModBlocks.FROSTY_GRASS, ModBlocks.FROSTY_FERN, ModBlocks.HANGING_ROOTS_WALL);
        drawn(RenderType.translucent(),
                ModBlocks.VITRIFIED_SAND, ModBlocks.SOOT, ModBlocks.FROST, ModBlocks.FROSTY_GLASS, ModBlocks.FROSTY_GLASS_PANE,
                ModBlocks.THIN_ICE, ModBlocks.TINTED_GLASS_PANE);
        ModBlocks.LEAF_PILES.values().forEach(pile -> ItemBlockRenderTypes.setRenderLayer(pile, RenderType.cutoutMipped()));
    }

    @SafeVarargs
    private static void drawn(RenderType type, Supplier<? extends Block>... blocks) {
        for (var block : blocks) ItemBlockRenderTypes.setRenderLayer(block.get(), type);
    }

    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_ICICLE.get(), FallingNatureRenderer::new);
        event.registerEntityRenderer(ModEntities.FALLING_LAYER.get(), FallingNatureRenderer::new);
        event.registerEntityRenderer(ModEntities.FALLING_PROPAGULE.get(), FallingNatureRenderer::new);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.EMBERSPARK.get(), EmberParticle.EmberFactory::new);
        event.registerSpriteSet(ModParticles.SCRAPE_RUST.get(), ScrapeRustFactory::new);
        event.registerSpriteSet(ModParticles.MOSS.get(), NormalGravityParticle.Particle::new);
        event.registerSpriteSet(ModParticles.GRAVITY_AZALEA_FLOWER.get(), NormalGravityParticle.Particle::new);
        event.registerSpriteSet(ModParticles.GRAVITY_OAK_FLOWER.get(), NormalGravityParticle.Particle::new);
    }

    private static class ScrapeRustFactory extends GlowParticle.ScrapeProvider {

        public ScrapeRustFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(SimpleParticleType particleType, ClientLevel level, double p_172207_, double p_172208_, double p_172209_, double p_172210_, double p_172211_, double p_172212_) {
            Particle p = super.createParticle(particleType, level, p_172207_, p_172208_, p_172209_, p_172210_, p_172211_, p_172212_);
            if (p != null) {
                if (level.random.nextBoolean()) {
                    p.setColor(196 / 255f, 118 / 255f, 73 / 255f);
                } else {
                    p.setColor(176 / 255f, 63 / 255f, 40 / 255f);
                }
            }
            return p;
        }
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        BlockColors colors = event.getBlockColors();
        ModBlocks.LEAF_PILES.forEach((leaves, pile) ->
                event.register((state, level, pos, i) -> leafPileColor(colors, leaves, state, level, pos, i), pile));

        event.register((blockState, level, blockPos, i) -> {
                if (i == 0) return -1;
                return colors.getColor(Blocks.GRASS_BLOCK.defaultBlockState(), level, blockPos, i);
            },

            ModBlocks.GRASSY_PERMAFROST.get(),
            ModBlocks.GRASSY_SILT.get(),
            ModBlocks.GRASSY_EARTHEN_CLAY.get(),
            ModBlocks.GRASSY_SANDY_DIRT.get(),
            ModBlocks.ROOTED_GRASS_BLOCK.get(),
            ModBlocks.FROSTY_GRASS.get(),
            ModBlocks.FROSTY_FERN.get());
    }

    private static final Shade BROWN = Shade.of(0x7D5212);

    /** The older a pile gets, the browner it is: at age 10 all brown. */
    private static int leafPileColor(BlockColors colors, Leaves leaves, BlockState state, BlockAndTintGetter level, BlockPos pos, int i) {
        int fresh = colors.getColor(leaves.block().defaultBlockState(), level, pos, i);
        int age = state.getValue(LeafPileBlock.AGE);
        return age == 0 ? fresh : Shade.of(fresh).mix(BROWN, age / 10f).toInt();
    }


    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        ItemColors colors = event.getItemColors();

        event.register((itemStack, i) -> colors.getColor(Items.GRASS_BLOCK.getDefaultInstance(), i),
            ModBlocks.ROOTED_GRASS_BLOCK.get(),
            ModBlocks.GRASSY_SILT.get(),
            ModBlocks.GRASSY_PERMAFROST.get(),
            ModBlocks.GRASSY_SANDY_DIRT.get(),
            ModBlocks.GRASSY_EARTHEN_CLAY.get());

        ModItems.LEAF_PILES.forEach((leaves, pile) ->
                event.register((stack, i) -> colors.getColor(leaves.block().asItem().getDefaultInstance(), i), pile));
    }

}
