package net.dialingspoon.respawnrecap.client;

import net.dialingspoon.respawnrecap.RespawnRecap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class RecapSounds {
    private static final float VOLUME = 0.5F;
    private static final long MAIN_START_MILLIS = RecapTimeline.MASK_CROSSING_MILLIS - 6600L;
    private static final long END_CUE_EARLIEST_MILLIS = MAIN_START_MILLIS + 6145L;
    private static final long END_PORTAL_DURATION_MILLIS = 7068L;
    private static final long OUTER_WILDS_END_STINGER_MILLIS = 3500L;
    private static final long OUTER_WILDS_FADE_OUT_MILLIS = 2000L;
    private static final long NETHER_PORTAL_LEAD_MILLIS = 14001L;
    private static final long NETHER_PORTAL_MINIMUM_REPLAY_MILLIS = 17000L;

    private static final Cue MAIN = new Cue("recap.main");
    private static final Cue END_PORTAL = new Cue("recap.end_portal");
    private static final Cue NETHER_PORTAL = new Cue("recap.end_nether");
    private static final Cue OUTER_WILDS_BASE = new Cue("ow.base");
    private static final Cue OUTER_WILDS_OVERLAY = new Cue("ow.overlay");
    private static final Cue OUTER_WILDS_END = new Cue("ow.end");
    private static boolean gameAudioMuted;
    private static boolean minecraftyAudio;
    private static long outerWildsFadeStartMillis = -1L;

    private RecapSounds() {
    }

    static void start(Minecraft minecraft) {
        stop(minecraft);
        minecraftyAudio = isMinecraftyAudioEnabled(minecraft);
        setGameAudioGain(minecraft, 0.0F);
        gameAudioMuted = true;
        MAIN.reset();
        END_PORTAL.reset();
        NETHER_PORTAL.reset();
        OUTER_WILDS_BASE.reset();
        OUTER_WILDS_OVERLAY.reset();
        OUTER_WILDS_END.reset();
        outerWildsFadeStartMillis = -1L;
    }

    static void tick(Minecraft minecraft) {
        long elapsed = RecapTimeline.elapsedMillis();
        long duration = RecapTimeline.durationMillis();
        if (!minecraftyAudio) {
            tickOuterWilds(minecraft, elapsed, duration);
            return;
        }
        MAIN.playWhenDue(minecraft, elapsed, MAIN_START_MILLIS);
        END_PORTAL.playWhenDue(minecraft, elapsed, Math.max(END_CUE_EARLIEST_MILLIS, duration - END_PORTAL_DURATION_MILLIS));
        if (duration > NETHER_PORTAL_MINIMUM_REPLAY_MILLIS) {
            NETHER_PORTAL.playWhenDue(minecraft, elapsed, Math.max(END_CUE_EARLIEST_MILLIS, duration - NETHER_PORTAL_LEAD_MILLIS));
        }
    }

    static void stop(Minecraft minecraft) {
        MAIN.stop(minecraft);
        END_PORTAL.stop(minecraft);
        NETHER_PORTAL.stop(minecraft);
        OUTER_WILDS_BASE.stop(minecraft);
        OUTER_WILDS_OVERLAY.stop(minecraft);
        OUTER_WILDS_END.stop(minecraft);
        if (gameAudioMuted) {
            setGameAudioGain(minecraft, 1.0F);
            gameAudioMuted = false;
        }
    }

    static void playRespawnBreath(Minecraft minecraft) {
        minecraft.getSoundManager().play(createSound("respawn.breath"));
    }

    static boolean isMinecraftyAudioEnabled(Minecraft minecraft) {
        return RecapConfig.isMinecraftyAudioEnabled(minecraft);
    }

    static void setMinecraftyAudio(Minecraft minecraft, boolean enabled) {
        if (RecapConfig.setMinecraftyAudio(minecraft, enabled)) {
            minecraftyAudio = enabled;
        }
    }

    private static void setGameAudioGain(Minecraft minecraft, float gain) {
        for (SoundSource source : SoundSource.values()) {
            if (source != SoundSource.UI) {
                minecraft.getSoundManager().updateCategoryVolume(source, gain);
            }
        }
    }

    private static SoundInstance createSound(String id) {
        return new SimpleSoundInstance(
                RespawnRecap.id(id),
                SoundSource.UI,
                VOLUME,
                1.0F,
                RandomSource.create(),
                false,
                0,
                SoundInstance.Attenuation.NONE,
                0.0D,
                0.0D,
                0.0D,
                true
        );
    }

    private static void tickOuterWilds(Minecraft minecraft, long elapsed, long duration) {
        if (elapsed < RecapTimeline.START_DELAY_MILLIS) {
            return;
        }
        OUTER_WILDS_BASE.playLoopWhenDue(minecraft, elapsed, RecapTimeline.START_DELAY_MILLIS, VOLUME);
        OUTER_WILDS_OVERLAY.playLoopWhenDue(minecraft, elapsed, RecapTimeline.START_DELAY_MILLIS, 0.0F);

        float overlayVolume = 0.0F;
        if (elapsed >= RecapTimeline.PLAYBACK_START_MILLIS) {
            long endStingerAt = duration - OUTER_WILDS_END_STINGER_MILLIS;
            long overlayStart = RecapTimeline.PLAYBACK_START_MILLIS
                    + (endStingerAt - RecapTimeline.PLAYBACK_START_MILLIS) / 2L;
            overlayVolume = inverseLerp(overlayStart, endStingerAt, elapsed);
            OUTER_WILDS_END.playWhenDue(minecraft, elapsed, endStingerAt);
            if (outerWildsFadeStartMillis < 0L && elapsed >= duration - OUTER_WILDS_FADE_OUT_MILLIS) {
                outerWildsFadeStartMillis = elapsed;
            }
        }

        float fade = outerWildsFadeStartMillis < 0L
                ? 1.0F
                : 1.0F - inverseLerp(outerWildsFadeStartMillis, outerWildsFadeStartMillis + OUTER_WILDS_FADE_OUT_MILLIS, elapsed);
        OUTER_WILDS_BASE.setVolume(VOLUME * fade);
        OUTER_WILDS_OVERLAY.setVolume(VOLUME * overlayVolume * fade);
    }

    private static float inverseLerp(long start, long end, long value) {
        if (start == end) {
            return 0.0F;
        }
        return Math.clamp((value - start) / (float) (end - start), 0.0F, 1.0F);
    }

    private static final class Cue {
        private final String id;
        private SoundInstance instance;
        private boolean played;

        private Cue(String id) {
            this.id = id;
        }

        private void playWhenDue(Minecraft minecraft, long elapsed, long startMillis) {
            if (played || elapsed < Math.max(0L, startMillis)) {
                return;
            }
            played = true;
            instance = createSound(id);
            minecraft.getSoundManager().play(instance);
        }

        private void playLoopWhenDue(Minecraft minecraft, long elapsed, long startMillis, float volume) {
            if (played || elapsed < startMillis) {
                return;
            }
            played = true;
            instance = new LoopSound(RespawnRecap.id(id), volume);
            minecraft.getSoundManager().play(instance);
        }

        private void setVolume(float volume) {
            if (instance instanceof LoopSound sound) {
                sound.setVolume(volume);
            }
        }

        private void stop(Minecraft minecraft) {
            if (instance != null) {
                minecraft.getSoundManager().stop(instance);
                instance = null;
            }
        }

        private void reset() {
            played = false;
        }
    }

    private static final class LoopSound extends AbstractTickableSoundInstance {
        private LoopSound(Identifier id, float volume) {
            super(SoundEvent.createVariableRangeEvent(id), SoundSource.UI, RandomSource.create());
            this.looping = true;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = volume;
        }

        private void setVolume(float volume) {
            this.volume = volume;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
        }
    }
}
