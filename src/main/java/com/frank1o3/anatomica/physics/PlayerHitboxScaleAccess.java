package com.frank1o3.anatomica.physics;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;

/** Access to a player's synchronized and persistent vanilla hitbox scale. */
public interface PlayerHitboxScaleAccess {
    EntityDataAccessor<Float> ANATOMICA_HITBOX_WIDTH =
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT);
    EntityDataAccessor<Float> ANATOMICA_HITBOX_HEIGHT =
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT);

    float anatomica$getHitboxWidthScale();

    float anatomica$getHitboxHeightScale();

    void anatomica$setHitboxScale(float width, float height);
}
