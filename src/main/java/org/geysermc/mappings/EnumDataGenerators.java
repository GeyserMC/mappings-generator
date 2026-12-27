package org.geysermc.mappings;

import com.google.common.reflect.TypeToken;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.network.codec.EnumStreamCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.scores.TeamColor;
import org.apache.commons.lang3.Strings;
import org.geysermc.mappings.generator.javaclass.EnumDataGenerator;
import org.geysermc.mappings.generator.javaclass.MapColorsGenerator;
import org.geysermc.mappings.generator.mcpl.BuiltinSoundGenerator;
import org.geysermc.mappings.generator.mcpl.CustomStatisticGenerator;
import org.geysermc.mappings.generator.mcpl.LevelEventTypeGenerator;
import org.geysermc.mappings.mixin.accessor.ArrowAccessor;
import org.geysermc.mappings.resources.BedrockSamples;
import org.geysermc.mappings.transformer.Transformers;
import org.geysermc.mappings.util.MappingsUtil;

import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/// Holds all generators generating a stub enum to a `.java` file, whether they use {@link EnumDataGenerator} or not.
///
/// Since these type of generators are fairly common, they're kept in this separate class.
public final class EnumDataGenerators {
    public static final String ARROW_POTION_PUFF_EVENT = "EVENT_POTION_PUFF";

    private EnumDataGenerators() {}

    // These are all alphabetically ordered after their FileType counterparts, please keep it that way.
    public static ProviderGroup.Builder mcpl(ProviderGroup.Builder builder) {
        return builder.withFactory(EnumDataGenerator.factory("MCPL/Attribute Type", FileType.MCPL_ATTRIBUTE_TYPE,
                        BuiltInRegistries.ATTRIBUTE::listElements, EnumDataGenerators::constantName, EnumDataGenerators::attributeArguments))
                .withFactory(mcplRegistry("Block Entity Type", FileType.MCPL_BLOCK_ENTITY_TYPE, BuiltInRegistries.BLOCK_ENTITY_TYPE))
                .withFactory(BuiltinSoundGenerator::new)
                .withFactory(mcplRegistry("Command Parser", FileType.MCPL_COMMAND_PARSER, BuiltInRegistries.COMMAND_ARGUMENT_TYPE))
                .withFactory(mcplRegistry("Container Type", FileType.MCPL_CONTAINER_TYPE, BuiltInRegistries.MENU))
                .withFactory(CustomStatisticGenerator::new)
                .withFactory(mcplRegistry("Effect", FileType.MCPL_EFFECT, BuiltInRegistries.MOB_EFFECT))
                .withFactory(EnumDataGenerator.factory("MCPL/Entity Event Type", FileType.MCPL_ENTITY_EVENT_TYPE,
                        () -> Stream.concat(
                                Stream.of(ARROW_POTION_PUFF_EVENT + "(" + ArrowAccessor.getEventPotionPuff() + ")"),
                                MappingsUtil.listPublicConstants(EntityEvent.class)
                                        .filter(field -> field.getType() == byte.class)
                                        .map(field -> field.getName() + "(" + MappingsUtil.getConstant(EntityEvent.class, field, Field::getByte) + ")")),
                        Function.identity()))
                .withFactory(EnumDataGenerator.factory("MCPL/Entity Type", FileType.MCPL_ENTITY_TYPE,
                        EnumDataGenerators::entityTypes, Function.identity()))
                // Equipment packets use the slot ordinal. The equippable item component uses getId().
                .withFactory(EnumDataGenerator.factory("MCPL/Equipment Slot", FileType.MCPL_EQUIPMENT_SLOT,
                        EquipmentSlot.VALUES::stream, EquipmentSlot::name, slot -> Stream.of(slot.getId())))
                .withFactory(mcplEnumById("Item Use Animation", FileType.MCPL_ITEM_USE_ANIMATION,
                        ItemUseAnimation.class, ItemUseAnimation.STREAM_CODEC))
                .withFactory(LevelEventTypeGenerator::new)
                .withFactory(mcplRegistry("Map Icon Type", FileType.MCPL_MAP_ICON_TYPE, BuiltInRegistries.MAP_DECORATION_TYPE))
                .withFactory(mcplRegistry("Particle Type", FileType.MCPL_PARTICLE_TYPE, BuiltInRegistries.PARTICLE_TYPE))
                .withFactory(mcplEnumById("Path Type", FileType.MCPL_PATH_TYPE, PathType.class, PathType.STREAM_CODEC))
                .withFactory(EnumDataGenerator.rawEnumFactory("MCPL/Player Action", FileType.MCPL_PLAYER_ACTION,
                        ServerboundPlayerActionPacket.Action::values))
                .withFactory(EnumDataGenerator.rawEnumFactory("MCPL/Player List Entry Action", FileType.MCPL_PLAYER_LIST_ENTRY_ACTION,
                        ClientboundPlayerInfoUpdatePacket.Action::values))
                .withFactory(mcplRegistry("Recipe Slot Type", FileType.MCPL_RECIPE_SLOT_TYPE, BuiltInRegistries.SLOT_DISPLAY))
                .withFactory(mcplRegistry("Suggestion Type", FileType.MCPL_SUGGESTION_TYPE, BuiltInRegistries.COMMAND_SUGGESTION_TYPE))
                .withFactory(mcplEnumById("Team Color", FileType.MCPL_TEAM_COLOR, TeamColor.class, TeamColor.STREAM_CODEC));
    }

    public static ProviderGroup.Builder enums(ProviderGroup.Builder builder) {
        return builder.withRegistryAndSamplesFactory(EnumDataGenerator.protocolBasedRegistry("Bedrock Enchantment", FileType.BEDROCK_ENCHANTMENT,
                        Registries.ENCHANTMENT, FileType.BEDROCK_ENCHANTMENTS, Transformers.ENCHANTMENTS))
                .withSamplesFactory(EnumDataGenerators.interactiveTags())
                .withFactory(MapColorsGenerator::new);
    }

    private static String constantName(Holder.Reference<?> holder) {
        return holder.key().identifier().getPath().toUpperCase(Locale.ROOT);
    }

    private static Stream<Object> attributeArguments(Holder.Reference<Attribute> holder) {
        if (!(holder.value() instanceof RangedAttribute attribute)) {
            throw new IllegalStateException("Expected a ranged attribute for " + holder.key().identifier());
        }
        return Stream.of(MappingsUtil.wrapInQuotes(holder.key().identifier().toString()),
                attributeValue(attribute.getDefaultValue()), attributeValue(attribute.getMinValue()), attributeValue(attribute.getMaxValue()));
    }

    private static String attributeValue(double value) {
        return Strings.CS.removeEnd(Double.toString(value), ".0");
    }

    private static Stream<String> entityTypes() {
        // EntityType.getBaseClass() always returns Entity.class. The fields on EntityTypes retain the concrete classes.
        TypeToken<EntityType<? extends Projectile>> projectileType = new TypeToken<>() {};
        Set<EntityType<?>> projectiles = MappingsUtil.listPublicConstants(EntityTypes.class)
                .filter(field -> projectileType.isSupertypeOf(field.getGenericType()))
                .map(field -> MappingsUtil.<EntityType<?>>getConstant(EntityTypes.class, field))
                .collect(Collectors.toSet());

        return BuiltInRegistries.ENTITY_TYPE.listElements()
                .map(holder -> constantName(holder) + (projectiles.contains(holder.value()) ? "(true)" : ""));
    }

    private static BiFunction<PackOutput, CompletableFuture<BedrockSamples>, EnumDataGenerator> interactiveTags() {
        // Little crazy this one
        return EnumDataGenerator.samplesFactory("Interactive Tags", FileType.INTERACTIVE_TAG,
                FileType.BEDROCK_LANG_EN_US, texts -> texts.stringPropertyNames().stream()
                        .filter(key -> key.startsWith("action.interact."))
                        .map(key -> key.replace("action.interact.", "")
                                .replace(".", "_").toUpperCase(Locale.ROOT) + "(" + MappingsUtil.wrapInQuotes(key) + ")"));
    }

    private static <E extends Enum<E>> Function<PackOutput, EnumDataGenerator> mcplEnumById(String name, FileType<String> fileType,
                                                                                            Class<E> type, StreamCodec<ByteBuf, E> codec) {
        if (!(codec instanceof EnumStreamCodec<E> enumCodec)) {
            throw new IllegalStateException("Expected an enum codec for " + type.getName());
        }
        return EnumDataGenerator.factory("MCPL/" + name, fileType,
                () -> IntStream.range(0, type.getEnumConstants().length).mapToObj(enumCodec::byId), Enum::name);
    }

    private static Function<PackOutput, EnumDataGenerator> mcplRegistry(String name, FileType<String> fileType, Registry<?> registry) {
        return EnumDataGenerator.registryFactory("MCPL/" + name, fileType, registry);
    }
}
