package org.geysermc.mappings.mixin.accessor;

import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.world.level.gamerules.GameRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRule.class)
public interface GameRuleAccessor {

    @Accessor
    SerializableArgument.ContextFree<?> getArgument();
}
