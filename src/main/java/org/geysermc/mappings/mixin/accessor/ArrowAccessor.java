package org.geysermc.mappings.mixin.accessor;

import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Arrow.class)
public interface ArrowAccessor {

    @Accessor("EVENT_POTION_PUFF")
    static byte getEventPotionPuff() {
        throw new AssertionError();
    }
}
