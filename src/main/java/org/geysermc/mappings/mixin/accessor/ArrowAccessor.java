package org.geysermc.mappings.mixin.accessor;

import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.geysermc.mappings.EnumDataGenerators;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Arrow.class)
public interface ArrowAccessor {

    @Accessor(EnumDataGenerators.ARROW_POTION_PUFF_EVENT)
    static byte getEventPotionPuff() {
        throw new AssertionError();
    }
}
