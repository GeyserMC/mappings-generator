package org.geysermc.mappings.mixin.accessor;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundGameEventPacket.Type.class)
public interface GameEventTypeAccessor {

    @Accessor
    int getId();
}
