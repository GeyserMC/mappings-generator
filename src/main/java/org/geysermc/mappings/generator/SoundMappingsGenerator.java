package org.geysermc.mappings.generator;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.sounds.SoundEvent;
import org.geysermc.mappings.FileType;
import org.geysermc.mappings.definitions.sound.JavaSoundEvents;
import org.geysermc.mappings.definitions.sound.SoundMapping;
import org.geysermc.mappings.resources.BedrockSamples;
import org.geysermc.mappings.transformer.Transformer;
import org.geysermc.mappings.transformer.Transformers;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class SoundMappingsGenerator extends MappingsGenerator<Map<SoundEvent, SoundMapping>> {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final CompletableFuture<BedrockSamples> bedrockSamples;

    public SoundMappingsGenerator(PackOutput output, CompletableFuture<BedrockSamples> bedrockSamples) {
        super(output, FileType.SOUND_MAPPINGS);
        this.bedrockSamples = bedrockSamples;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        CompletableFuture<Set<String>> bedrockSoundsFuture = bedrockSamples.thenCompose(samples -> samples.samples().openRaw(opened ->
                JsonParser.parseString(Files.readString(opened.getPath("resource_pack/sounds/sound_definitions.json")))
                        .getAsJsonObject()
                        .getAsJsonObject("sound_definitions")
                        .keySet()));
        CompletableFuture<JavaSoundEvents> javaEventsFuture = bedrockSamples.thenApplyAsync(samples -> JavaSoundEvents.load(samples.resources()));

        return CompletableFuture.allOf(bedrockSoundsFuture, javaEventsFuture)
                .thenCompose(_ -> {
                    Set<String> validBedrockSounds = bedrockSoundsFuture.join();
                    JavaSoundEvents javaSoundEvents = javaEventsFuture.join();

                    Map<SoundEvent, SoundMapping> mappings = Object2ObjectMaps.synchronize(new Object2ObjectOpenHashMap<>());
                    Transformer.Maybe<String, String> transformer = Transformers.SOUND_EVENTS.create(validBedrockSounds);

                    int missed = 0;
                    for (SoundEvent event : BuiltInRegistries.SOUND_EVENT) {
                        String identifier = Objects.requireNonNull(BuiltInRegistries.SOUND_EVENT.getKey(event)).getPath();
                        if (javaSoundEvents.isEmpty(event)) {
                            LOGGER.info("Skipping {} because it's empty on Java", identifier);
                            continue;
                        }

                        // First try mapping the identifier normally
                        Optional<? extends String> mapping = transformer.apply(identifier);
                        if (mapping.isPresent()) {
                            mappings.put(event, new SoundMapping(mapping.get()));
                        } else {
                            // If no mapping was found, look for aliases
                            Collection<JavaSoundEvents.Alias> aliases = javaSoundEvents.findAlias(event);
                            JavaSoundEvents.Alias usedAlias = null;
                            for (JavaSoundEvents.Alias alias : aliases) {
                                mapping = transformer.apply(alias.key());
                                if (mapping.isPresent()) {
                                    usedAlias = alias;
                                    break;
                                }
                            }

                            // If an alias was found, map it, else error
                            if (mapping.isPresent()) {
                                mappings.put(event, new SoundMapping(mapping.get(), usedAlias.volume(), usedAlias.pitch()));
                            } else {
                                LOGGER.error("No sound mapped for {}", identifier);
                                missed++;
                            }
                        }
                    }

                    if (missed > 0) {
                        int mapped = 100 - (int) Math.ceil(((float) missed / BuiltInRegistries.SOUND_EVENT.size()) * 100.0F);
                        LOGGER.error("Missed required sound mappings: {} out of {} ({}% mapped)", missed, BuiltInRegistries.SOUND_EVENT.size(), mapped);
                    } else {
                        LOGGER.info("All sound events were mapped successfully!");
                    }

                    return saveFile(cache, mappings);
                });
    }

    @Override
    public String getName() {
        return "Sound Mappings Generator";
    }
}
