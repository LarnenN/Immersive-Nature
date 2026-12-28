package com.immersive_nature.util;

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
 * Changes of blocks that the players are not sent at once but later, many together. On the server nothing is different, and
 * a player who comes nearer gets everything at once.
 * <ul>
 *     <li>Water that flows where nobody can see it. A river that runs into a cave changes thousands of blocks in a second,
 *     hundreds of kilobytes for each player around. Where no daylight comes and no player is within 32 blocks they go out
 *     every two seconds, every second where a torch or lava lights the place, each block only once.</li>
 *     <li>The small changes of nature: ice, snow, frost, moss, fallen leaves, whatever the random ticks of a chunk do. For
 *     each of them the game of every player around draws a piece of the world anew (16x16x16 blocks): in winter hundreds
 *     in a second, more than it can. More than 24 blocks away from every player they go out every five seconds, more than
 *     64 blocks away every half a minute.</li>
 *     <li>The light at the edge of view. Minecraft sends it to the players at whose edge of view the chunk is (nearer chunks
 *     they light themselves), always whole sections of it: where water runs by torches or lava that was most of the
 *     traffic. It goes out once a second.</li>
 * </ul>
 * One object per chunk (ChunkHolderMixin); those in which something waits are in the queue of their world.
 */
public final class Bundles {
    /** Implemented by ServerLevel. */
    public interface World {
        Queue immersiveNature$bundles();
    }

    /** Implemented by ChunkHolder. */
    public interface Sender {
        void immersiveNature$send(List<ServerPlayer> players, Packet<?> packet);
    }

    /** How near a player must come to get a change at once: water, nature. */
    private static final int NEAR_WATER = 32, NEAR_NATURE = 24;
    /** From here on the changes of nature wait longer. */
    private static final int FAR = 64;
    /** Farther than any view reaches. */
    private static final int BEYOND_VIEW = 2048;
    /** Ticks between two bundles; each is a part of the next longer ones. */
    private static final int DARK_WATER = 40, LIT_WATER = 20, NATURE = 100, FAR_NATURE = 600, LIGHT = 20;
    /** Whether something is due, or a player has come nearer, is looked at every so many ticks. */
    private static final int LOOK = 10;
    /** Up to this light of torches, lava... a place counts as dark. */
    private static final int DIM = 3;

    /** The block that changes right now is a fluid that flows (FFFluidUtils.changeLevel). */
    public static boolean flows;

    /** The changes of one section that wait. */
    private static final class Waiting {
        final ShortSet blocks = new ShortOpenHashSet();
        boolean water;
        /** No block of the section gets any daylight, so it is not asked for each of them. */
        boolean dark;
        /** A torch or lava lights the water. */
        boolean lit;
    }

    /** The chunks of a world in which something waits, by the tick in which they have their turn. */
    public static final class Queue {
        private final List<List<Bundles>> turns = new ArrayList<>();

        public Queue() {
            for (int i = 0; i < LOOK; i++) this.turns.add(new ArrayList<>());
        }

        /** In each tick of the world after the flow steps (ServerLevelMixin): sends what has waited long enough. */
        public void tick(long time) {
            this.turns.get(Math.floorMod(time, LOOK)).removeIf(chunk -> !(chunk.queued = chunk.send(Math.floorMod(time + chunk.offset, FAR_NATURE))));
        }
    }

    private final ServerLevel level;
    private final ChunkHolder chunk;
    /** So that not all chunks send their bundles in the same tick. */
    private final int offset;
    private boolean queued;
    private final Waiting[] sections;
    /** The players the waiting light is for, and the sections of it; null = none waits. */
    private List<ServerPlayer> edge;
    private final BitSet skyLight = new BitSet(), blockLight = new BitSet();

    public Bundles(ServerLevel level, ChunkHolder chunk) {
        this.level = level;
        this.chunk = chunk;
        this.offset = Math.floorMod(chunk.getPos().x * 7 + chunk.getPos().z * 13, FAR_NATURE);
        this.sections = new Waiting[level.getSectionsCount()];
    }

    /** Whether changes made right now may wait: those of a fluid that flows, of random ticks, of snow and ice. */
    public static boolean mayWait(ServerLevel level) {
        return flows || ((TickingChunk.Holder) level).immersiveNature$tickingChunk() != null;
    }

    /** Lets this change wait. False if the players must get it at once. */
    public boolean blockWaits(BlockPos pos) {
        return flows ? this.waterWaits(pos) : this.natureWaits(pos);
    }

    private boolean waterWaits(BlockPos pos) {
        Waiting waiting = this.sections[this.level.getSectionIndex(pos.getY())];
        boolean dark = waiting != null ? waiting.dark : this.hasNoDaylight(pos);
        if (!dark && this.level.getBrightness(LightLayer.SKY, pos) > 0) return false;
        if (waiting == null) {
            if (this.distance(SectionPos.of(pos)) < NEAR_WATER) return false;
            waiting = this.begin(pos);
            waiting.dark = dark;
        }
        waiting.water = true;
        if (!waiting.lit) waiting.lit = this.level.getBrightness(LightLayer.BLOCK, pos) > DIM;
        waiting.blocks.add(SectionPos.sectionRelativePos(pos));
        return true;
    }

    private boolean natureWaits(BlockPos pos) {
        Waiting waiting = this.sections[this.level.getSectionIndex(pos.getY())];
        if (waiting == null) {
            if (this.distance(SectionPos.of(pos)) < NEAR_NATURE) return false;
            waiting = this.begin(pos);
        }
        waiting.blocks.add(SectionPos.sectionRelativePos(pos));
        return true;
    }

    private boolean hasNoDaylight(BlockPos pos) {
        DataLayer section = this.level.getLightEngine().getLayerListener(LightLayer.SKY).getDataLayerData(SectionPos.of(pos));
        return section != null && section.isEmpty();
    }

    private Waiting begin(BlockPos pos) {
        this.queue();
        return this.sections[this.level.getSectionIndex(pos.getY())] = new Waiting();
    }

    /** Lets the new light of these sections wait. It is sent to these players also if they have come nearer in the meantime. */
    public void lightWaits(List<ServerPlayer> players, BitSet sky, BitSet block) {
        if (this.edge == null) {
            this.edge = new ArrayList<>(players);
            this.queue();
        } else {
            for (ServerPlayer player : players) {
                if (!this.edge.contains(player)) this.edge.add(player);
            }
        }
        this.skyLight.or(sky);
        this.blockLight.or(block);
    }

    private void queue() {
        if (!this.queued) ((World) this.level).immersiveNature$bundles().turns.get(Math.floorMod(-this.offset, LOOK)).add(this);
        this.queued = true;
    }

    /** False if nothing waits any more. time: of this chunk, from 0 (everything is due) to FAR_NATURE. */
    private boolean send(int time) {
        if (this.chunk.getTickingChunk() == null) { // no player has this chunk now. Who gets it later gets all of it
            Arrays.fill(this.sections, null);
            this.edge = null;
            this.skyLight.clear();
            this.blockLight.clear();
            return false;
        }
        ChunkPos at = this.chunk.getPos();
        boolean waits = false;
        for (int i = 0; i < this.sections.length; i++) {
            Waiting waiting = this.sections[i];
            if (waiting == null) continue;
            SectionPos section = SectionPos.of(at, this.level.getSectionYFromSectionIndex(i));
            if (this.isDue(waiting, section, time)) {
                this.sections[i] = null;
                for (short block : waiting.blocks) this.chunk.blockChanged(section.relativeToBlockPos(block));
            } else {
                waits = true;
            }
        }
        if (this.edge != null && time % LIGHT == 0) {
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

    private boolean isDue(Waiting waiting, SectionPos section, int time) {
        if (time == 0 || waiting.water && time % (waiting.lit ? LIT_WATER : DARK_WATER) == 0) return true;
        double distance = this.distance(section);
        return distance < (waiting.water ? NEAR_WATER : NEAR_NATURE) || time % NATURE == 0 && distance < FAR;
    }

    /** How far the nearest player is from a section. */
    private double distance(SectionPos section) {
        double nearest = BEYOND_VIEW * BEYOND_VIEW;
        for (ServerPlayer player : this.level.players()) {
            double x = distance(player.getX(), section.minBlockX()), y = distance(player.getEyeY(), section.minBlockY()), z = distance(player.getZ(), section.minBlockZ());
            nearest = Math.min(nearest, x * x + y * y + z * z);
        }
        // no view reaches as far as here: who sees it all the same (a ship or a portal of another mod) sees it from close by
        return nearest == BEYOND_VIEW * BEYOND_VIEW ? 0 : Math.sqrt(nearest);
    }

    /** From a coordinate to the 16 blocks of a section on that axis. */
    private static double distance(double at, int from) {
        return at < from ? from - at : Math.max(0, at - from - 16);
    }
}
