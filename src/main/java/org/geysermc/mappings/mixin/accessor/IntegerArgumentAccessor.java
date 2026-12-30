package org.geysermc.mappings.mixin.accessor;

import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.arguments.IntegerArgument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(IntegerArgument.class)
public interface IntegerArgumentAccessor {

    @Accessor
    MinMaxBounds.Bounds<Integer> getBounds();
}
