package com.omar.antixray;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * First functional prototype.
 *
 * Forge 1.12.2 fires ChunkWatchEvent.Watch after the original chunk packet is sent.
 * We immediately send per-block correction packets to that player. This protects
 * normal client-side X-ray rendering after the correction packets are processed,
 * but it is NOT packet-level secrecy: the original chunk packet briefly contains
 * the real states. A packet-inspecting client could still read them.
 */
public class AntiXrayHandler {
    private static final List<PendingReveal> PENDING = new ArrayList<PendingReveal>();
    private static final IBlockState FAKE_STATE = Blocks.STONE.getDefaultState();

    @SubscribeEvent
    public void onChunkWatch(ChunkWatchEvent.Watch event) {
        if (!AntiXrayConfig.enabled) return;
        EntityPlayerMP player = event.getPlayer();
        Chunk chunk = event.getChunkInstance();
        if (player == null || chunk == null || player.connection == null) return;
        if (player.world.isRemote) return;

        int sent = 0;
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();

        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            ExtendedBlockStorage section = sections[sectionIndex];
            if (section == null) continue;

            int baseY = sectionIndex << 4;
            if (baseY > AntiXrayConfig.maxY) continue;

            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    int worldY = baseY + y;
                    if (worldY > AntiXrayConfig.maxY) continue;

                    for (int z = 0; z < 16; z++) {
                        IBlockState state = section.get(x, y, z);
                        if (!AntiXrayConfig.isTarget(state.getBlock())) continue;

                        BlockPos pos = new BlockPos((chunk.x << 4) + x, worldY, (chunk.z << 4) + z);
                        if (AntiXrayConfig.hideOnlyBuried && isExposed(player.world, pos)) continue;

                        SPacketBlockChange packet = new SPacketBlockChange(player.world, pos);
                        packet.blockState = FAKE_STATE;
                        player.connection.sendPacket(packet);

                        sent++;
                        if (AntiXrayConfig.maxBlocksPerChunk > 0
                                && sent >= AntiXrayConfig.maxBlocksPerChunk) {
                            return;
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!AntiXrayConfig.enabled || event.getWorld().isRemote) return;
        EntityPlayer entity = event.getPlayer();
        if (!(entity instanceof EntityPlayerMP)) return;

        World world = event.getWorld();
        if (!(world instanceof WorldServer)) return;

        PENDING.add(new PendingReveal((EntityPlayerMP) entity,
                (WorldServer) world, event.getPos()));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;

        Iterator<PendingReveal> it = PENDING.iterator();
        while (it.hasNext()) {
            PendingReveal pending = it.next();
            it.remove();

            EntityPlayerMP player = pending.player;
            WorldServer world = pending.world;
            if (player == null || player.connection == null || player.isDead
                    || player.world != world) continue;

            // The break event fires before the block is removed. At END tick,
            // inspect the six neighboring blocks and reveal newly exposed ores.
            for (EnumFacing face : EnumFacing.values()) {
                BlockPos neighbor = pending.brokenPos.offset(face);
                IBlockState state = world.getBlockState(neighbor);
                if (!AntiXrayConfig.isTarget(state.getBlock())) continue;
                if (!isExposed(world, neighbor)) continue;
                player.connection.sendPacket(new SPacketBlockChange(world, neighbor));
            }
        }
    }

    private static boolean isExposed(World world, BlockPos pos) {
        for (EnumFacing face : EnumFacing.values()) {
            if (world.isAirBlock(pos.offset(face))) return true;
        }
        return false;
    }

    private static final class PendingReveal {
        final EntityPlayerMP player;
        final WorldServer world;
        final BlockPos brokenPos;

        PendingReveal(EntityPlayerMP player, WorldServer world, BlockPos brokenPos) {
            this.player = player;
            this.world = world;
            this.brokenPos = brokenPos;
        }
    }
}
