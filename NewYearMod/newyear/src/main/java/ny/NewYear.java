package ny;

import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NewYear implements ModInitializer {
    /** Лежит ли снег на земле (меняется из меню). */
    public static volatile boolean groundSnow = false;
    private static final Map<BlockPos, ServerLevel> placedSnow = new HashMap<>();
    private static int ticks = 0;

    @Override
    public void onInitialize() {
        // Присесть + ПКМ по блоку, держа 4+ снежка = снеговик
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !player.isShiftKeyDown() || !stack.is(Items.SNOWBALL)) return InteractionResult.PASS;
            if (!player.isCreative() && stack.getCount() < 4) return InteractionResult.PASS;
            if (world instanceof ServerLevel level) {
                BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
                if (spawnSnowman(level, pos) && !player.isCreative()) stack.shrink(4);
            }
            return InteractionResult.SUCCESS;
        });

        ServerTickEvents.END_SERVER_TICK.register(NewYear::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            placedSnow.clear();
            groundSnow = false;
        });
    }

    private static boolean spawnSnowman(ServerLevel level, BlockPos pos) {
        Entity golem = EntityType.SNOW_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
        if (golem == null) return false;
        golem.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(golem);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 60, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, pos, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
        return true;
    }

    private static void tick(MinecraftServer server) {
        if (!groundSnow || ++ticks % 2 != 0) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                RandomSource random = level.getRandom();
                for (int i = 0; i < 40; i++) {
                    BlockPos column = player.blockPosition().offset(random.nextInt(49) - 24, 0, random.nextInt(49) - 24);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
                    if (level.isEmptyBlock(top) && Blocks.SNOW.defaultBlockState().canSurvive(level, top)) {
                        level.setBlockAndUpdate(top, Blocks.SNOW.defaultBlockState());
                        placedSnow.put(top, level);
                    }
                }
            }
        }
    }

    /** Убирает только тот снег, который положил мод (за этот запуск). */
    public static void clearSnow() {
        groundSnow = false;
        placedSnow.forEach((pos, level) -> {
            if (level.getBlockState(pos).is(Blocks.SNOW)) level.removeBlock(pos, false);
        });
        placedSnow.clear();
    }

    public static void snowmanNear(ServerPlayer player, ServerLevel level) {
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
        if (level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.SNOW)) spawnSnowman(level, pos);
        else player.displayClientMessage(Component.literal("Тут нет места для снеговика"), true);
    }

    public static void tree(ServerPlayer player, ServerLevel level) {
        BlockPos base = player.blockPosition().relative(player.getDirection(), 6);
        for (int y = 0; y < 3; y++) put(level, base.above(y), Blocks.SPRUCE_LOG);
        int[] radius = {3, 3, 2, 2, 1, 1};
        Block[] toys = {Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT};
        for (int i = 0; i < radius.length; i++) {
            int r = radius[i];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.abs(x) + Math.abs(z) > r + (r > 1 ? 1 : 0)) continue;
                    BlockPos p = base.offset(x, 2 + i, z);
                    boolean edge = Math.abs(x) == r || Math.abs(z) == r;
                    if (x == 0 && z == 0) put(level, p, Blocks.SPRUCE_LOG);
                    else if (edge && level.getRandom().nextInt(4) == 0) put(level, p, toys[level.getRandom().nextInt(toys.length)]);
                    else if (canPut(level, p)) level.setBlockAndUpdate(p, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
        put(level, base.above(8), Blocks.GLOWSTONE);
    }

    private static boolean canPut(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.SNOW);
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        if (canPut(level, pos)) level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    public static void salute(ServerPlayer player, ServerLevel level) {
        int[] colors = {0xFF3030, 0x30FF60, 0x40A0FF, 0xFFD020, 0xFF60D0, 0xFFFFFF};
        FireworkExplosion.Shape[] shapes = {FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR, FireworkExplosion.Shape.BURST};
        RandomSource random = level.getRandom();
        for (int i = 0; i < 12; i++) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            FireworkExplosion boom = new FireworkExplosion(shapes[random.nextInt(shapes.length)],
                    IntList.of(colors[random.nextInt(colors.length)], colors[random.nextInt(colors.length)]),
                    IntList.of(0xFFFFFF), true, true);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + random.nextInt(3), List.of(boom)));
            level.addFreshEntity(new FireworkRocketEntity(level,
                    player.getX() + random.nextInt(17) - 8, player.getY() + 1, player.getZ() + random.nextInt(17) - 8, rocket));
        }
    }
}
