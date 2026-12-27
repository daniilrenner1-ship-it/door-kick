package com.legkick;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = LegKick.ID)
public class ServerKick {
    private static final Map<UUID, Integer> PENDING = new HashMap<>();
    private static final Map<UUID, Integer> LAST = new HashMap<>();
    private static final Map<GlobalPos, Damage> DAMAGED = new HashMap<>();
    private static int nextId = -1000;

    private static class Damage {
        int hits, lastHit, id;
        BlockPos other; // вторая створка двойной двери
    }

    /** можно ли сейчас бить (проверяют и клиент, и сервер) */
    public static boolean allowed(Player p) {
        if (p.isSpectator() || !p.isAlive() || p.isSleeping()) return false;
        if (!Config.CROUCH.get() && p.isCrouching()) return false;
        if (p.isInWater()) return Config.IN_WATER.get();
        return Config.IN_AIR.get() || p.onGround() || p.onClimbable();
    }

    public static void start(ServerPlayer p) {
        if (!allowed(p)) return;
        int now = p.server.getTickCount();
        Integer last = LAST.get(p.getUUID());
        // запас в 2 тика на задержку сети
        if (last != null && now - last < Config.COOLDOWN.get() - 2) return;
        LAST.put(p.getUUID(), now);
        PENDING.put(p.getUUID(), Config.HIT_DELAY.get()); // пока нога долетает
        Net.showKick(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        Iterator<Map.Entry<UUID, Integer>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left > 0) {
                entry.setValue(left);
                continue;
            }
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            if (p != null && p.isAlive()) impact(p);
        }
        if (server.getTickCount() % 100 == 0) refreshCracks(server);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        PENDING.clear();
        LAST.clear();
        DAMAGED.clear();
    }

    private static void impact(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = Config.RANGE.get();
        Vec3 end = eye.add(look.scale(range));

        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        double best = block.getType() == HitResult.Type.MISS ? range * range : eye.distanceToSqr(block.getLocation());

        List<LivingEntity> found = new ArrayList<>();
        AABB area = p.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0);
        for (Entity en : level.getEntities(p, area, x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator())) {
            AABB box = en.getBoundingBox().inflate(Config.HIT_WIDTH.get());
            Optional<Vec3> hit = box.clip(eye, end);
            if (box.contains(eye)) hit = Optional.of(eye);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) <= best) found.add((LivingEntity) en);
        }
        found.sort(Comparator.comparingDouble(en -> en.distanceToSqr(p)));
        p.causeFoodExhaustion(Config.HUNGER.get().floatValue());

        if (!found.isEmpty()) {
            // по умолчанию только одна, самая ближняя цель
            for (int i = 0; i < Math.min(found.size(), Config.TARGETS.get()); i++) hitEntity(p, found.get(i), look);
            wearBoots(p);
        } else if (block.getType() != HitResult.Type.MISS && hitBlock(p, level, block.getBlockPos())) {
            wearBoots(p);
        } else {
            play(level, p.position(), Snd.MISS);
        }
    }

    private static void wearBoots(ServerPlayer p) {
        int wear = Config.BOOT_WEAR.get();
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        if (wear > 0 && !boots.isEmpty()) boots.hurtAndBreak(wear, p, e -> e.broadcastBreakEvent(EquipmentSlot.FEET));
    }

    private static void particles(ServerLevel level, Vec3 at, ParticleOptions type, int count) {
        if (Config.PARTICLES.get()) level.sendParticles(type, at.x, at.y, at.z, count, 0.25, 0.3, 0.25, 0.1);
    }

    private static void hitEntity(ServerPlayer p, LivingEntity t, Vec3 look) {
        if (t instanceof Player other && (!Config.KICK_PLAYERS.get() || !p.canHarmPlayer(other))) return;
        double damage = Config.DAMAGE.get() * (p.onGround() ? 1.0 : Config.AIR_MULT.get());
        if (p.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem boots) {
            damage += boots.getDefense() * Config.BOOT_BONUS.get();
        }
        if (!t.hurt(p.damageSources().playerAttack(p), (float) damage)) return;
        if (Config.STUN_SECONDS.get() > 0) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Config.STUN_SECONDS.get() * 20, 3));
        }
        particles(p.serverLevel(), t.position().add(0, t.getBbHeight() * 0.5, 0), ParticleTypes.CRIT, 10);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = Vec3.directionFromRotation(0, p.getYRot());
        flat = flat.normalize();
        double resist = Math.max(0, 1.0 - t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        double k = Config.KNOCKBACK.get() * resist * (p.isSprinting() ? Config.SPRINT_MULT.get() : 1.0);
        t.setDeltaMovement(flat.x * k, Config.LIFT.get() * resist, flat.z * k);
        t.hasImpulse = true;
        t.hurtMarked = true; // отправить новую скорость клиентам
        play(p.serverLevel(), t.position(), Snd.HIT);
    }

    private static boolean isMetal(BlockState s) {
        if (s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.WOODEN_TRAPDOORS) || s.getBlock() instanceof FenceGateBlock) return false;
        return s.is(Blocks.IRON_DOOR) || s.is(Blocks.IRON_TRAPDOOR)
                || s.getSoundType() == SoundType.METAL || s.getSoundType() == SoundType.NETHERITE_BLOCK;
    }

    private static boolean hitBlock(ServerPlayer p, ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        Block b = s.getBlock();
        if (!p.mayBuild() || !level.mayInteract(p, pos)) return false;
        if (Config.GLASS.get() && s.getSoundType() == SoundType.GLASS) {
            level.destroyBlock(pos, false, p);
            return true;
        }
        boolean door = b instanceof DoorBlock, trap = b instanceof TrapDoorBlock, gate = b instanceof FenceGateBlock;
        if (!(door && Config.DOORS.get() || trap && Config.TRAPDOORS.get() || gate && Config.GATES.get())) return false;
        if (door && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            s = level.getBlockState(pos);
            if (!(s.getBlock() instanceof DoorBlock)) return false;
        }
        boolean open = s.getValue(BlockStateProperties.OPEN);
        if (open && !Config.CLOSE_DOORS.get()) return false;
        boolean metal = isMetal(s);
        BlockPos other = null;
        if (door && Config.DOUBLE_DOORS.get() && (!metal || Config.DOUBLE_IRON.get())) other = partner(p, level, pos, s);
        particles(level, Vec3.atCenterOf(pos), new BlockParticleOption(ParticleTypes.BLOCK, s), 14);

        if (metal && !open) {
            if (!Config.IRON.get()) return false;
            if (other != null && level.getBlockState(other).getValue(BlockStateProperties.OPEN)) other = null;
            // у двойной двери счёт общий, считаем по левой створке
            if (other != null && s.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT) {
                BlockPos left = other;
                other = pos;
                pos = left;
            }
            damageMetal(p, level, pos, other);
            return true;
        }

        if (gate && !open) {
            Direction dir = p.getDirection();
            if (s.getValue(FenceGateBlock.FACING) == dir.getOpposite()) s = s.setValue(FenceGateBlock.FACING, dir);
        }
        setOpen(p, level, pos, s, !open);
        if (other != null) setOpen(p, level, other, level.getBlockState(other), !open);
        Snd sound;
        if (door) sound = metal ? Snd.IRON_CLOSE : open ? Snd.DOOR_CLOSE : Snd.DOOR_OPEN;
        else if (trap) sound = metal ? Snd.ITRAP_CLOSE : open ? Snd.TRAP_CLOSE : Snd.TRAP_OPEN;
        else sound = open ? Snd.GATE_CLOSE : Snd.GATE_OPEN;
        play(level, Vec3.atCenterOf(pos), sound);
        return true;
    }

    /** вторая створка двойной двери или null */
    private static BlockPos partner(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState s) {
        Direction facing = s.getValue(DoorBlock.FACING);
        DoorHingeSide hinge = s.getValue(DoorBlock.HINGE);
        BlockPos other = pos.relative(hinge == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        BlockState o = level.getBlockState(other);
        boolean match = o.getBlock() instanceof DoorBlock && isMetal(o) == isMetal(s) && o.getValue(DoorBlock.FACING) == facing
                && o.getValue(DoorBlock.HINGE) != hinge && o.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        return match && level.mayInteract(p, other) ? other : null;
    }

    private static void setOpen(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState s, boolean open) {
        level.setBlock(pos, s.setValue(BlockStateProperties.OPEN, open), 10);
        level.gameEvent(p, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    }

    private static int needed(Damage d) {
        return d.other != null ? Config.DOUBLE_IRON_HITS.get() : Config.IRON_HITS.get();
    }

    private static void damageMetal(ServerPlayer p, ServerLevel level, BlockPos pos, BlockPos other) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        Damage d = DAMAGED.computeIfAbsent(key, k -> {
            Damage n = new Damage();
            n.id = nextId;
            nextId -= 4;
            return n;
        });
        if (d.other != null && other == null) cracks(level, d.other, d.id - 2, -1);
        d.other = other == null ? null : other.immutable();
        d.hits++;
        d.lastHit = p.server.getTickCount();
        boolean trap = level.getBlockState(pos).getBlock() instanceof TrapDoorBlock;
        if (d.hits >= needed(d)) {
            DAMAGED.remove(key);
            showCracks(level, pos, d, -1);
            play(level, Vec3.atCenterOf(pos), trap ? Snd.ITRAP_OPEN : Snd.IRON_OPEN);
            breakOpen(p, level, pos);
            if (other != null) breakOpen(p, level, other);
        } else {
            showCracks(level, pos, d, stage(d.hits, needed(d)));
            play(level, Vec3.atCenterOf(pos), trap ? Snd.ITRAP_HIT : Snd.IRON_HIT);
        }
    }

    private static void breakOpen(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (Config.IRON_DESTROY.get()) level.destroyBlock(pos, !p.isCreative(), p);
        else setOpen(p, level, pos, level.getBlockState(pos), true);
    }

    private static int stage(int hits, int need) {
        return Math.min(9, hits * 10 / need);
    }

    private static void showCracks(ServerLevel level, BlockPos pos, Damage d, int stage) {
        cracks(level, pos, d.id, stage);
        if (d.other != null) cracks(level, d.other, d.id - 2, stage);
    }

    private static void cracks(ServerLevel level, BlockPos pos, int id, int stage) {
        BlockState s = level.getBlockState(pos);
        if (stage < 0) {
            level.destroyBlockProgress(id, pos, -1);
            level.destroyBlockProgress(id - 1, pos.above(), -1);
        } else if (s.getBlock() instanceof DoorBlock) {
            level.destroyBlockProgress(id - 1, pos.above(), stage);
            level.destroyBlockProgress(id, pos, Config.CRACK_TOP.get() ? -1 : stage);
        } else {
            level.destroyBlockProgress(id, pos, stage);
        }
    }

    /** игра сама стирает трещины через 20 секунд, поэтому присылаем их повторно */
    private static void refreshCracks(MinecraftServer server) {
        int now = server.getTickCount();
        int repair = Config.REPAIR_SECONDS.get() * 20;
        Iterator<Map.Entry<GlobalPos, Damage>> it = DAMAGED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<GlobalPos, Damage> entry = it.next();
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            BlockPos pos = entry.getKey().pos();
            Damage d = entry.getValue();
            if (level == null) { it.remove(); continue; }
            if (!level.isLoaded(pos)) continue;
            BlockState s = level.getBlockState(pos);
            boolean gone = !(s.getBlock() instanceof DoorBlock || s.getBlock() instanceof TrapDoorBlock)
                    || s.getValue(BlockStateProperties.OPEN);
            if (gone || (repair > 0 && now - d.lastHit > repair)) {
                showCracks(level, pos, d, -1);
                it.remove();
            } else {
                if (d.other != null && !(level.getBlockState(d.other).getBlock() instanceof DoorBlock)) {
                    cracks(level, d.other, d.id - 2, -1);
                    d.other = null;
                }
                showCracks(level, pos, d, stage(d.hits, needed(d)));
            }
        }
    }

    private static void play(ServerLevel level, Vec3 at, Snd snd) {
        Config.Sound c = Config.SOUNDS.get(snd);
        ResourceLocation rl = ResourceLocation.tryParse(c.id().get());
        float volume = c.volume().get().floatValue();
        if (rl == null || volume <= 0) return;
        float pitch = c.pitch().get().floatValue() * (0.95F + level.random.nextFloat() * 0.1F);
        level.playSound(null, at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(rl), SoundSource.PLAYERS, volume, pitch);
    }
}
