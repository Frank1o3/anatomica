package com.frank1o3.anatomica.client.mixin;

import com.frank1o3.anatomica.AnatomicaSounds;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.config.FemaleHurtSound;
import com.frank1o3.anatomica.config.Gender;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;
import java.util.EnumMap;
import java.util.WeakHashMap;

/** Replaces or overlays the vanilla player hurt sound from the local synced profile. */
@Mixin(LivingEntity.class)
abstract class PlayerHurtSoundMixin {
    /** Lava damage is frequent, so play the user's requested first/third/second/fourth chain. */
    private static final FemaleHurtSound[] FIRE_SEQUENCE = {
            FemaleHurtSound.HIT_GRUNT,
            FemaleHurtSound.HEAVY_BODY_GRUNT,
            FemaleHurtSound.HARD_IMPACT,
            FemaleHurtSound.SHARP_HIT
    };
    private static final FemaleHurtSound[] ENTITY_HIT_SEQUENCE = {
            FemaleHurtSound.HIT_GRUNT,
            FemaleHurtSound.SHARP_HIT,
            FemaleHurtSound.HIT_GRUNT,
            FemaleHurtSound.HEAVY_BODY_GRUNT
    };
    private static final FemaleHurtSound[] SWORD_SEQUENCE = {
            FemaleHurtSound.SHARP_HIT,
            FemaleHurtSound.HIT_GRUNT
    };
    private static final FemaleHurtSound[] MACE_SEQUENCE = {
            FemaleHurtSound.HEAVY_BODY_GRUNT,
            FemaleHurtSound.HARD_IMPACT
    };
    private static final FemaleHurtSound[] PROJECTILE_SEQUENCE = {
            FemaleHurtSound.SHARP_HIT,
            FemaleHurtSound.HIT_GRUNT
    };
    private static final FemaleHurtSound[] OTHER_SEQUENCE = {
            FemaleHurtSound.HIT_GRUNT,
            FemaleHurtSound.HEAVY_BODY_GRUNT,
            FemaleHurtSound.HARD_IMPACT,
            FemaleHurtSound.SHARP_HIT
    };
    private static final FemaleHurtSound[] RANDOM_VARIANTS = {
            FemaleHurtSound.HIT_GRUNT,
            FemaleHurtSound.SHARP_HIT,
            FemaleHurtSound.HARD_IMPACT,
            FemaleHurtSound.HEAVY_BODY_GRUNT
    };
    private static final Map<Player, EnumMap<DamageContext, Integer>> CONTEXTUAL_INDICES = new WeakHashMap<>();

    @Redirect(
            method = "handleDamageEvent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private void anatomica$playGenderHurtSound(LivingEntity entity, SoundEvent vanillaSound, float vanillaVolume,
            float vanillaPitch, @Local(argsOnly = true) DamageSource damageSource) {
        if (!(entity instanceof Player player)) {
            entity.playSound(vanillaSound, vanillaVolume, vanillaPitch);
            return;
        }

        var config = EntityBodyData.INSTANCE.get(player.getUUID());
        if (!player.level().isClientSide() || config.gender() != Gender.FEMALE || !config.femaleHurtSoundsEnabled()) {
            entity.playSound(vanillaSound, vanillaVolume, vanillaPitch);
            return;
        }

        if (config.overlayFemaleHurtSound()) {
            entity.playSound(vanillaSound, vanillaVolume, vanillaPitch);
        }
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                AnatomicaSounds.forVariant(anatomica$selectSound(player, damageSource, config.femaleHurtSound())), SoundSource.PLAYERS,
                config.femaleHurtSoundVolume(), config.femaleHurtSoundPitch(), false);
    }

    private static FemaleHurtSound anatomica$selectSound(Player player, DamageSource source, FemaleHurtSound setting) {
        if (setting == FemaleHurtSound.RANDOM) {
            return RANDOM_VARIANTS[player.getRandom().nextInt(RANDOM_VARIANTS.length)];
        }
        if (setting != FemaleHurtSound.CONTEXTUAL) {
            return setting;
        }

        if (source.is(DamageTypeTags.IS_FALL)) {
            return random(player, FemaleHurtSound.HARD_IMPACT, FemaleHurtSound.HEAVY_BODY_GRUNT);
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return next(player, DamageContext.FIRE, FIRE_SEQUENCE);
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return random(player, FemaleHurtSound.HARD_IMPACT, FemaleHurtSound.HEAVY_BODY_GRUNT);
        }
        var weapon = source.getWeaponItem();
        if (source.is(DamageTypeTags.IS_MACE_SMASH) || (weapon != null && weapon.is(ItemTags.MACE_ENCHANTABLE))) {
            return next(player, DamageContext.MACE, MACE_SEQUENCE);
        }
        if (weapon != null && weapon.is(ItemTags.SWORDS)) {
            return next(player, DamageContext.SWORD, SWORD_SEQUENCE);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return next(player, DamageContext.PROJECTILE, PROJECTILE_SEQUENCE);
        }
        if (source.getEntity() != null || source.is(DamageTypeTags.IS_PLAYER_ATTACK)) {
            return next(player, DamageContext.ENTITY_HIT, ENTITY_HIT_SEQUENCE);
        }
        return next(player, DamageContext.OTHER, OTHER_SEQUENCE);
    }

    private static FemaleHurtSound random(Player player, FemaleHurtSound first, FemaleHurtSound second) {
        return player.getRandom().nextBoolean() ? first : second;
    }

    private static FemaleHurtSound next(Player player, DamageContext context, FemaleHurtSound[] sequence) {
        synchronized (CONTEXTUAL_INDICES) {
            EnumMap<DamageContext, Integer> indices = CONTEXTUAL_INDICES.computeIfAbsent(
                    player, ignored -> new EnumMap<>(DamageContext.class));
            int index = indices.getOrDefault(context, 0);
            indices.put(context, (index + 1) % sequence.length);
            return sequence[index];
        }
    }

    private enum DamageContext {
        FIRE,
        ENTITY_HIT,
        SWORD,
        MACE,
        PROJECTILE,
        OTHER
    }
}
