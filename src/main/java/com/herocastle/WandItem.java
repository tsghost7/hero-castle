package com.herocastle;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Power Wand.
 * Right-click: use the selected power.
 * Sneak + right-click: switch to the next power.
 */
public class WandItem extends Item {
    static final String[] NAMES = {
        "Fireball",
        "Lightning Strike",
        "Teleport Dash",
        "Flight (toggle)",
        "Super Speed & Jump",
        "Healing Light",
        "Shockwave"
    };

    public WandItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient || !(player instanceof ServerPlayerEntity sp)) {
            return TypedActionResult.success(stack);
        }
        ServerWorld sw = (ServerWorld) world;
        int mode = Math.floorMod(stack.getOrCreateNbt().getInt("mode"), NAMES.length);

        if (sp.isSneaking()) {
            mode = (mode + 1) % NAMES.length;
            stack.getOrCreateNbt().putInt("mode", mode);
            sp.sendMessage(Text.literal("Power: " + NAMES[mode]).formatted(Formatting.AQUA), true);
            return TypedActionResult.success(stack);
        }

        switch (mode) {
            case 0 -> fireball(sw, sp);
            case 1 -> lightning(sw, sp);
            case 2 -> teleportDash(sw, sp);
            case 3 -> toggleFlight(sw, sp);
            case 4 -> speedAndJump(sw, sp);
            case 5 -> heal(sw, sp);
            default -> shockwave(sw, sp);
        }
        sp.getItemCooldownManager().set(this, 12);
        return TypedActionResult.success(stack);
    }

    private static void sound(ServerWorld sw, ServerPlayerEntity sp, SoundEvent s) {
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), s, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private static void fireball(ServerWorld sw, ServerPlayerEntity sp) {
        Vec3d look = sp.getRotationVec(1.0f);
        FireballEntity fb = new FireballEntity(sw, sp, look.x, look.y, look.z, 1);
        fb.setPosition(sp.getX() + look.x * 1.5, sp.getEyeY() + look.y * 1.5, sp.getZ() + look.z * 1.5);
        sw.spawnEntity(fb);
        sound(sw, sp, SoundEvents.ENTITY_BLAZE_SHOOT);
    }

    private static void lightning(ServerWorld sw, ServerPlayerEntity sp) {
        HitResult hit = sp.raycast(80.0, 0.0f, false);
        Vec3d p = hit.getPos();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(p.x, p.y, p.z);
            bolt.setChanneler(sp);
            sw.spawnEntity(bolt);
        }
    }

    private static void teleportDash(ServerWorld sw, ServerPlayerEntity sp) {
        Vec3d look = sp.getRotationVec(1.0f);
        HitResult hit = sp.raycast(25.0, 0.0f, false);
        Vec3d target = hit.getPos();
        if (hit.getType() == HitResult.Type.BLOCK) {
            target = target.subtract(look.multiply(0.8));
            if (Math.abs(look.y) < 0.5) {
                target = target.add(0, -1.0, 0);
            }
        }
        sound(sw, sp, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
        sp.requestTeleport(target.x, target.y, target.z);
        sp.fallDistance = 0;
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
        sound(sw, sp, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
    }

    private static void toggleFlight(ServerWorld sw, ServerPlayerEntity sp) {
        boolean on = !sp.getAbilities().allowFlying;
        sp.getAbilities().allowFlying = on;
        if (!on) {
            sp.getAbilities().flying = false;
        }
        sp.sendAbilitiesUpdate();
        sp.sendMessage(Text.literal(on ? "Flight ON (double-tap jump)" : "Flight OFF").formatted(Formatting.AQUA), true);
        sound(sw, sp, SoundEvents.ENTITY_PHANTOM_FLAP);
    }

    private static void speedAndJump(ServerWorld sw, ServerPlayerEntity sp) {
        int ticks = 20 * 60;
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, ticks, 3));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, ticks, 4));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, ticks, 0));
        sp.sendMessage(Text.literal("Super speed & jump for 60 seconds!").formatted(Formatting.AQUA), true);
        sound(sw, sp, SoundEvents.ENTITY_ENDER_DRAGON_FLAP);
    }

    private static void heal(ServerWorld sw, ServerPlayerEntity sp) {
        sp.setHealth(sp.getMaxHealth());
        sp.getHungerManager().setFoodLevel(20);
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 2));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 30, 2));
        sound(sw, sp, SoundEvents.BLOCK_BEACON_POWER_SELECT);
    }

    private static void shockwave(ServerWorld sw, ServerPlayerEntity sp) {
        for (Entity e : sw.getOtherEntities(sp, sp.getBoundingBox().expand(8.0))) {
            if (e instanceof LivingEntity le) {
                Vec3d d = le.getPos().subtract(sp.getPos()).normalize();
                le.setVelocity(d.x * 1.5, 0.7, d.z * 1.5);
                le.velocityModified = true;
                le.damage(sw.getDamageSources().playerAttack(sp), 6.0f);
            }
        }
        sound(sw, sp, SoundEvents.ENTITY_GENERIC_EXPLODE);
    }
}
