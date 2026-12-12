package com.immersive_nature;

import com.immersive_nature.blocks.LeafPileBlock;
import com.immersive_nature.client.particles.EmberParticle;
import com.immersive_nature.client.particles.LeafParticle;
import com.immersive_nature.client.particles.NormalGravityParticle;
import com.immersive_nature.dynamicpack.ClientDynamicResourcesHandler;
import com.immersive_nature.items.FlowerCrownItem;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModEntities;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.reg.ModParticles;
import com.immersive_nature.client.FallingBlockRendererGeneric;
import com.immersive_nature.dynamicpack.color.RGBColor;
import com.immersive_nature.lib.LeavesType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.resource.PathPackResources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.GlowParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class ImmersiveNatureClient {

    public static void init() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ImmersiveNatureClient::setup));
        ClientDynamicResourcesHandler.INSTANCE.register(modBus);

        modBus.addListener(ImmersiveNatureClient::addOptionalPacks);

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

    private static void registerRenderType(Block block, RenderType type) {
        ItemBlockRenderTypes.setRenderLayer(block, type);
    }

    /** the resource pack the players can turn on to see waxed iron with its own item icons */
    private static void addOptionalPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        String name = "visual_waxed_iron_items";
        String id = ImmersiveNature.res(name).toString();
        var file = ModList.get().getModFileById(ImmersiveNature.MOD_ID).getFile();
        event.addRepositorySource(consumer -> {
            try (PathPackResources pack = new PathPackResources(id, true, file.findResource("resourcepacks/" + name))) {
                var metadata = java.util.Objects.requireNonNull(pack.getMetadataSection(PackMetadataSection.TYPE), "Missing pack.mcmeta for pack " + id);
                consumer.accept(Pack.create(id, Component.literal("Visual Waxed Iron Items"), false, s -> pack,
                        new Pack.Info(metadata.getDescription(), metadata.getPackFormat(), FeatureFlagSet.of()),
                        PackType.CLIENT_RESOURCES, Pack.Position.TOP, false, PackSource.BUILT_IN));
            } catch (Exception e) {
                ImmersiveNature.LOGGER.error("Failed to add the {} resource pack", id, e);
            }
        });
    }

    public static void setup() {

        registerRenderType(ModBlocks.GRASSY_PERMAFROST.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.GRASSY_SILT.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.GRASSY_EARTHEN_CLAY.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.GRASSY_SANDY_DIRT.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.ROOTED_GRASS_BLOCK.get(), RenderType.cutoutMipped());

        registerRenderType(ModBlocks.VITRIFIED_SAND.get(), RenderType.translucent());

        registerRenderType(ModBlocks.EXPOSED_IRON_DOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WEATHERED_IRON_DOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.RUSTED_IRON_DOOR.get(), RenderType.cutout());

        registerRenderType(ModBlocks.EXPOSED_IRON_TRAPDOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WEATHERED_IRON_TRAPDOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.RUSTED_IRON_TRAPDOOR.get(), RenderType.cutout());

        registerRenderType(ModBlocks.EXPOSED_IRON_BARS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.WEATHERED_IRON_BARS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.RUSTED_IRON_BARS.get(), RenderType.cutoutMipped());

        registerRenderType(ModBlocks.WAXED_IRON_DOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_EXPOSED_IRON_DOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_WEATHERED_IRON_DOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_RUSTED_IRON_DOOR.get(), RenderType.cutout());

        registerRenderType(ModBlocks.WAXED_IRON_TRAPDOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_EXPOSED_IRON_TRAPDOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_WEATHERED_IRON_TRAPDOOR.get(), RenderType.cutout());
        registerRenderType(ModBlocks.WAXED_RUSTED_IRON_TRAPDOOR.get(), RenderType.cutout());

        registerRenderType(ModBlocks.WAXED_IRON_BARS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.WAXED_EXPOSED_IRON_BARS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.WAXED_WEATHERED_IRON_BARS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.WAXED_RUSTED_IRON_BARS.get(), RenderType.cutoutMipped());

        registerRenderType(ModBlocks.ICICLE.get(), RenderType.cutout());
        registerRenderType(ModBlocks.FULGURITE.get(), RenderType.cutout());

        ModBlocks.LEAF_PILES.values().forEach(b -> registerRenderType(b, RenderType.cutoutMipped()));
        registerRenderType(ModBlocks.AZALEA_FLOWER_PILE.get(), RenderType.cutoutMipped());

        registerRenderType(ModBlocks.WEEDS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.IVY.get(), RenderType.cutoutMipped());

        registerRenderType(ModBlocks.MOSS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.DUNE_GRASS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.SOOT.get(), RenderType.translucent());
        registerRenderType(ModBlocks.FROST.get(), RenderType.translucent());
        registerRenderType(ModBlocks.FROSTY_GLASS.get(), RenderType.translucent());
        registerRenderType(ModBlocks.FROSTY_GLASS_PANE.get(), RenderType.translucent());
        registerRenderType(ModBlocks.FROSTY_GRASS.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.FROSTY_FERN.get(), RenderType.cutoutMipped());
        registerRenderType(ModBlocks.THIN_ICE.get(), RenderType.translucent());
        registerRenderType(ModBlocks.TINTED_GLASS_PANE.get(), RenderType.translucent());

        registerRenderType(ModBlocks.HANGING_ROOTS_WALL.get(), RenderType.cutoutMipped());

        ItemProperties.register(ModItems.FLOWER_CROWN.get(), ImmersiveNature.res("supporter"),
            (stack, world, entity, s) -> FlowerCrownItem.getItemTextureIndex(stack));
    }


    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_ICICLE.get(), FallingBlockRendererGeneric::new);
        event.registerEntityRenderer(ModEntities.FALLING_LAYER.get(), FallingBlockRendererGeneric::new);
        event.registerEntityRenderer(ModEntities.FALLING_PROPAGULE.get(), FallingBlockRendererGeneric::new);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.EMBERSPARK.get(), EmberParticle.EmberFactory::new);
        event.registerSpriteSet(ModParticles.SCRAPE_RUST.get(), ScrapeRustFactory::new);
        event.registerSpriteSet(ModParticles.MOSS.get(), NormalGravityParticle.Particle::new);
        event.registerSpriteSet(ModParticles.GRAVITY_AZALEA_FLOWER.get(), NormalGravityParticle.Particle::new);

        event.registerSpriteSet(ModParticles.AZALEA_FLOWER.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_BEE.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_JAR.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_BOB.get(), LeafParticle.SimpleLeafParticle::new);

        event.registerSpriteSet(ModParticles.FLOWER_ACE.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_ARO.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_BI.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_ENBY.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_GAY.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_LESBIAN.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_RAINBOW.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_TRANS.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_GENDERQUEER.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_FLUID.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_INTERSEX.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_PAN.get(), LeafParticle.SimpleLeafParticle::new);

        event.registerSpriteSet(ModParticles.FLOWER_FLAX.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_NEKOMASTER.get(), LeafParticle.SimpleLeafParticle::new);
        event.registerSpriteSet(ModParticles.FLOWER_AKASHII.get(), LeafParticle.SimpleLeafParticle::new);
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
        ModBlocks.LEAF_PILES.forEach((type, leafPile) ->
                event.register((blockState, blockAndTintGetter, blockPos, i) ->
                getLeafTypeColor(colors, type, blockState, blockAndTintGetter, blockPos, i), leafPile));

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

    private static int getLeafTypeColor(BlockColors colors, LeavesType type, BlockState state, BlockAndTintGetter level, BlockPos pos, int i) {
        int original = colors.getColor(type.leaves.defaultBlockState(), level, pos, i);
        int age = state.getValue(LeafPileBlock.AGE);
        // fresh piles have the colour of their leaves: no colour space mixing for them
        if (age == 0) return original;

        //interpolate between color and brown
        float percentage = age / 10f;
        int brown = 0x7D5212;
        return new RGBColor(original).asLAB().mixWith(new RGBColor(brown).asLAB(), percentage).asRGB().toInt();
    }


    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        ItemColors colors = event.getItemColors();

        event.register((itemStack, i) -> colors.getColor(Items.GRASS_BLOCK.getDefaultInstance(), i),
            ModBlocks.ROOTED_GRASS_BLOCK.get(),
            ModBlocks.GRASSY_SILT.get(),
            ModBlocks.GRASSY_PERMAFROST.get(),
            ModBlocks.GRASSY_SANDY_DIRT.get(),
            ModBlocks.GRASSY_EARTHEN_CLAY.get());

        ModItems.LEAF_PILES.forEach((type, leafPile) -> {
            event.register((itemStack, i) -> colors.getColor(type.leaves.asItem().getDefaultInstance(), i), leafPile);
        });

    }

}
