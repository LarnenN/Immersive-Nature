package com.immersive_nature.fluids;

import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

/**
 * Water that flows where nobody can see it. A river that runs into a cave changes thousands of blocks in a second, and all
 * of them were sent to every player around at once: hundreds of kilobytes in a second for each. Where no daylight comes and
 * no player is within 32 blocks the changes wait and go out together, those of each block only once: every two seconds in
 * the dark, every second where a torch or lava lights the place. On the server nothing is different, and a player who
 * comes nearer gets everything at once.
 * <p>
 * The light of torches and lava such water runs by waits too: Minecraft sends it to the players at whose edge of view the
 * chunk is (nearer chunks they light themselves), always whole sections of it, and that was most of the traffic.
 * <p>
 * One object per chunk (ChunkHolderMixin); those in which something waits are in a list of their world.
 */
public final class UnseenWater {
    /** Implemented by ServerLevel: the chunks in which something waits. */
    public interface World {
        List<UnseenWater> immersiveNature$unseen();
    }

    /** Implemented by ChunkHolder. */
    public interface Sender {
        void immersiveNature$send(List<ServerPlayer> players, Packet<?> packet);
    }

    private static final int NEAR = 32, FAR = 2048;
    /** Ticks between two bundles. */
    private static final int IN_THE_DARK = 40, BY_TORCHLIGHT = 20, LIGHT = 20;
    /** Up to this light of torches, lava... a place counts as dark. */
    private static final int DIM = 3;

    /** The block that changes right now is a fluid that flows (FFFluidUtils.changeLevel). */
    public static boolean flows;

    private final ServerLevel level;
    private final ChunkHolder chunk;
    private boolean listed;
    /** The changes that wait, per section of the chunk. */
    private final ShortSet[] water;
    /** No block of the section gets any daylight, so it is not asked for each of them (worked out when the first change comes). */
    private final boolean[] dark;
    private final boolean[] lit;
    /** The players the waiting light is for, and the sections of it; null = none waits. */
    private List<ServerPlayer> edge;
    private final BitSet skyLight = new BitSet(), blockLight = new BitSet();

    public UnseenWater(ServerLevel level, ChunkHolder chunk) {
        this.level = level;
        this.chunk = chunk;
        this.water = new ShortSet[level.getSectionsCount()];
        this.dark = new boolean[this.water.length];
        this.lit = new boolean[this.water.length];
    }

    /** Lets the change of this block wait. False if somebody may see it: it gets daylight. */
    public boolean waterWaits(BlockPos pos) {
        int section = this.level.getSectionIndex(pos.getY());
        boolean dark = this.water[section] != null ? this.dark[section] : hasNoDaylight(pos);
        if (!dark && this.level.getBrightness(LightLayer.SKY, pos) > 0) return false;
        if (this.water[section] == null) {
            this.water[section] = new ShortOpenHashSet();
            this.dark[section] = dark;
            this.lit[section] = false;
            this.list();
        }
        this.water[section].add(SectionPos.sectionRelativePos(pos));
        if (!this.lit[section]) this.lit[section] = this.level.getBrightness(LightLayer.BLOCK, pos) > DIM;
        return true;
    }

    private boolean hasNoDaylight(BlockPos pos) {
        DataLayer section = this.level.getLightEngine().getLayerListener(LightLayer.SKY).getDataLayerData(SectionPos.of(pos));
        return section != null && section.isEmpty();
    }

    /** Lets the new light of these sections wait. It is sent to these players also if they have come nearer in the meantime. */
    public void lightWaits(List<ServerPlayer> players, BitSet sky, BitSet block) {
        if (this.edge == null) {
            this.edge = new ArrayList<>(players);
            this.list();
        } else {
            for (ServerPlayer player : players) {
                if (!this.edge.contains(player)) this.edge.add(player);
            }
        }
        this.skyLight.or(sky);
        this.blockLight.or(block);
    }

    private void list() {
        if (!this.listed) ((World) this.level).immersiveNature$unseen().add(this);
        this.listed = true;
    }

    /** In each tick of a world after the flow steps (ServerLevelMixin): sends what has waited long enough. */
    public static void levelTick(ServerLevel level) {
        List<UnseenWater> chunks = ((World) level).immersiveNature$unseen();
        if (!chunks.isEmpty()) chunks.removeIf(chunk -> !(chunk.listed = chunk.send()));
    }

    /** False if nothing waits any more. */
    private boolean send() {
        if (this.chunk.getTickingChunk() == null) { // no player has this chunk now. Who gets it later gets all of it
            Arrays.fill(this.water, null);
            this.edge = null;
            this.skyLight.clear();
            this.blockLight.clear();
            return false;
        }
        ChunkPos at = this.chunk.getPos();
        // (not all chunks in the same tick)
        long time = this.level.getGameTime() + at.x * 7L + at.z * 13L;
        boolean waits = false;
        for (int i = 0; i < this.water.length; i++) {
            ShortSet water = this.water[i];
            if (water == null) continue;
            SectionPos section = SectionPos.of(at, this.level.getSectionYFromSectionIndex(i));
            if (Math.floorMod(time, this.lit[i] ? BY_TORCHLIGHT : IN_THE_DARK) == 0 || this.isNear(section)) {
                this.water[i] = null;
                for (short block : water) this.chunk.blockChanged(section.relativeToBlockPos(block));
            } else {
                waits = true;
            }
        }
        if (this.edge != null && Math.floorMod(time, LIGHT) == 0) {
            List<ServerPlayer> players = new ArrayList<>(this.level.getChunkSource().chunkMap.getPlayers(at, false));
            players.retainAll(this.edge);
            if (!players.isEmpty()) {
                ((Sender) this.chunk).immersiveNature$send(players, new ClientboundLightUpdatePacket(at, this.level.getLightEngine(), this.skyLight, this.blockLight));
            }
            this.edge = null;
            this.skyLight.clear();
            this.blockLight.clear();
        }
        return waits || this.edge != null;
    }

    private boolean isNear(SectionPos section) {
        boolean inView = false;
        for (ServerPlayer player : this.level.players()) {
            double x = distance(player.getX(), section.minBlockX()), y = distance(player.getEyeY(), section.minBlockY()), z = distance(player.getZ(), section.minBlockZ());
            double squared = x * x + y * y + z * z;
            if (squared < NEAR * NEAR) return true;
            inView |= squared < FAR * FAR;
        }
        // no view reaches as far as here: who sees it all the same (a ship or a portal of another mod) sees it from close by
        return !inView;
    }

    /** From a coordinate to the 16 blocks of a section on that axis. */
    private static double distance(double at, int from) {
        return at < from ? from - at : Math.max(0, at - from - 16);
    }
}
