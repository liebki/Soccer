package de.liebki.soccer.tools;

import de.liebki.soccer.Config;
import org.bukkit.*;
import org.bukkit.Particle.DustOptions;

import java.util.Locale;

public final class EffectUtils {
    private EffectUtils() {}

    public static Particle resolveParticle(final String name, final String fallbackName) {
        try {
            return Particle.valueOf(name);
        }
        catch (final Exception ignored) {
            try {
                return Particle.valueOf(fallbackName);
            }
            catch (final Exception ignored2) {
                return null;
            }
        }
    }

    public static Sound resolveSound(final String name, final String fallbackName) {
        Sound sound = resolveSoundKey(name);
        if (sound != null) {
            return sound;
        }

        sound = resolveSoundKey(fallbackName);
        if (sound != null) {
            return sound;
        }

        return resolveSoundEnum(name, fallbackName);
    }

    public static void spawnParticle(final World world, final Location location, final String particleName, final String fallbackParticleName,
                                     final int count, final double offsetX, final double offsetY, final double offsetZ,
                                     final double extra, final Color color) {
        final Particle particle = resolveParticle(particleName, fallbackParticleName);
        if (particle == null) {
            return;
        }
        
        try {
            if (!Config.EFFECTS_COMPATIBILITY_MODE && color != null && isColorParticle(particle)) {
                world.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ, extra, new DustOptions(color, 1.0f));
            }
            else {
                world.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ, extra);
            }
        }
        catch (final Exception ignored) {
            try {
                final Particle fallback = resolveParticle(fallbackParticleName, fallbackParticleName);
                if (fallback != null) {
                    world.spawnParticle(fallback, location, count, offsetX, offsetY, offsetZ, extra);
                }
            }
            catch (final Exception ignored2) {}
        }
    }

    public static void playSound(final World world, final Location location, final String soundName, final String fallbackSoundName,
                                 final float volume, final float pitch) {
        final Sound sound = resolveSound(soundName, fallbackSoundName);
        if (sound == null) {
            return;
        }
        try {
            world.playSound(location, sound, volume, pitch);
        }
        catch (final Exception ignored) {}
    }

    private static boolean isColorParticle(final Particle particle) {
        final Class<?> dataType = particle.getDataType();
        return dataType != null && dataType.isAssignableFrom(DustOptions.class);
    }

    private static Sound resolveSoundKey(final String soundName) {
        try {
            final String keyName = soundName.toLowerCase(Locale.ROOT).replace('_', '.');
            return Registry.SOUNDS.get(NamespacedKey.minecraft(keyName));
        }
        catch (final Exception ignored) {
            return null;
        }
    }

    private static Sound resolveSoundEnum(final String primary, final String fallback) {
        final Sound sound = resolveSoundEnumExact(primary);
        if (sound != null) {
            return sound;
        }

        return resolveSoundEnumExact(fallback);
    }

    private static Sound resolveSoundEnumExact(final String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }

        for (final Sound sound : Sound.values()) {
            if (sound.name().equals(name)) {
                return sound;
            }
        }

        return null;
    }
}


