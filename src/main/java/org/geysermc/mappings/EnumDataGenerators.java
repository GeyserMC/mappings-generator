package org.geysermc.mappings;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityEvent;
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
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

/// Holds all generators generating a stub enum to a `.java` file, whether they use {@link EnumDataGenerator} or not.
///
/// Since these type of generators are fairly common, they're kept in this separate class.
public final class EnumDataGenerators {

    private EnumDataGenerators() {}

    // These are all alphabetically ordered after their FileType counterparts, please keep it that way.
    public static ProviderGroup.Builder mcpl(ProviderGroup.Builder builder) {
        return builder.withFactory(mcplRegistry("Block Entity Type", FileType.MCPL_BLOCK_ENTITY_TYPE, BuiltInRegistries.BLOCK_ENTITY_TYPE))
                .withFactory(BuiltinSoundGenerator::new)
                .withFactory(mcplRegistry("Command Parser", FileType.MCPL_COMMAND_PARSER, BuiltInRegistries.COMMAND_ARGUMENT_TYPE))
                .withFactory(mcplRegistry("Container Type", FileType.MCPL_CONTAINER_TYPE, BuiltInRegistries.MENU))
                .withFactory(CustomStatisticGenerator::new)
                .withFactory(mcplRegistry("Effect", FileType.MCPL_EFFECT, BuiltInRegistries.MOB_EFFECT))
                .withFactory(EnumDataGenerator.factory("MCPL/Entity Event Type", FileType.MCPL_ENTITY_EVENT_TYPE,
                        () -> Stream.concat(
                                Stream.of("TIPPED_ARROW_EMIT_PARTICLES(" + ArrowAccessor.getEventPotionPuff() + ")"),
                                MappingsUtil.listPublicConstants(EntityEvent.class)
                                        .filter(field -> field.getType() == byte.class)
                                        .map(field -> field.getName() + "(" + MappingsUtil.getConstant(EntityEvent.class, field, Field::getByte) + ")")),
                        Function.identity()))
                .withFactory(LevelEventTypeGenerator::new)
                .withFactory(mcplRegistry("Map Icon Type", FileType.MCPL_MAP_ICON_TYPE, BuiltInRegistries.MAP_DECORATION_TYPE))
                .withFactory(mcplRegistry("Particle Type", FileType.MCPL_PARTICLE_TYPE, BuiltInRegistries.PARTICLE_TYPE));
    }

    public static ProviderGroup.Builder enums(ProviderGroup.Builder builder) {
        return builder.withRegistryAndSamplesFactory(EnumDataGenerator.protocolBasedRegistry("Bedrock Enchantment", FileType.BEDROCK_ENCHANTMENT,
                        Registries.ENCHANTMENT, FileType.BEDROCK_ENCHANTMENTS, Transformers.ENCHANTMENTS))
                .withSamplesFactory(EnumDataGenerators.interactiveTags())
                .withFactory(MapColorsGenerator::new);
    }

    private static BiFunction<PackOutput, CompletableFuture<BedrockSamples>, EnumDataGenerator> interactiveTags() {
        // Little crazy this one
        return EnumDataGenerator.samplesFactory("Interactive Tags", FileType.INTERACTIVE_TAG,
                FileType.BEDROCK_LANG_EN_US, texts -> texts.stringPropertyNames().stream()
                        .filter(key -> key.startsWith("action.interact."))
                        .map(key -> key.replace("action.interact.", "")
                                .replace(".", "_").toUpperCase(Locale.ROOT) + "(" + MappingsUtil.wrapInQuotes(key) + ")"));
    }

    private static Function<PackOutput, EnumDataGenerator> mcplRegistry(String name, FileType<String> fileType, Registry<?> registry) {
        return EnumDataGenerator.registryFactory("MCPL/" + name, fileType, registry);
    }
}
