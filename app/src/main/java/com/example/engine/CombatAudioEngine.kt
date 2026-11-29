package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R
import com.example.model.TheaterBiome

/**
 * Zero-latency SoundPool + MediaPlayer combat audio engine.
 * Preloads stereo WAV SFX into SoundPool to eliminate per-shot AudioTrack allocation lag,
 * and plays looping theater combat music via MediaPlayer.
 */
class CombatAudioEngine(context: Context? = null) {
    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopMusic()
            } else {
                resumeMusic()
            }
        }

    private val appContext = context?.applicationContext
    private var soundPool: SoundPool? = null
    private var musicPlayer: MediaPlayer? = null
    private var currentMusicRes: Int = 0

    private var sfxCannon = 0
    private var sfxCoax = 0
    private var sfxExplosion = 0
    private var sfxRicochet = 0
    private var sfxPenetration = 0
    private var sfxAps = 0
    private var sfxVictory = 0
    private var sfxDefeat = 0

    init {
        if (appContext != null) {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val sp = SoundPool.Builder()
                    .setMaxStreams(10)
                    .setAudioAttributes(attrs)
                    .build()
                sfxCannon = sp.load(appContext, R.raw.sfx_cannon_fire, 1)
                sfxCoax = sp.load(appContext, R.raw.sfx_coax_shot, 1)
                sfxExplosion = sp.load(appContext, R.raw.sfx_explosion_heavy, 1)
                sfxRicochet = sp.load(appContext, R.raw.sfx_ricochet, 1)
                sfxPenetration = sp.load(appContext, R.raw.sfx_penetration, 1)
                sfxAps = sp.load(appContext, R.raw.sfx_aps_intercept, 1)
                sfxVictory = sp.load(appContext, R.raw.sfx_victory, 1)
                sfxDefeat = sp.load(appContext, R.raw.sfx_defeat, 1)
                soundPool = sp
            } catch (_: Throwable) {
                soundPool = null
            }
        }
    }

    fun startBattleMusic(biome: TheaterBiome) {
        val resId = when (biome) {
            TheaterBiome.DESERT_CANYON, TheaterBiome.ALPINE_PASS -> R.raw.bgm_combat_desert
            TheaterBiome.URBAN_RUINS, TheaterBiome.NIGHT_AIRBASE -> R.raw.bgm_combat_urban
        }
        startMusicRes(resId, volume = 0.36f)
    }

    fun startHangarMusic() {
        startMusicRes(R.raw.bgm_hangar_hq, volume = 0.32f)
    }

    private fun startMusicRes(resId: Int, volume: Float) {
        val ctx = appContext ?: return
        currentMusicRes = resId
        if (!enabled) return
        try {
            musicPlayer?.release()
            musicPlayer = MediaPlayer.create(ctx, resId)?.apply {
                isLooping = true
                setVolume(volume, volume)
                start()
            }
        } catch (_: Throwable) {
        }
    }

    fun pauseMusic() {
        try {
            if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
        } catch (_: Throwable) {
        }
    }

    fun resumeMusic() {
        if (!enabled) return
        try {
            val mp = musicPlayer
            if (mp != null) {
                if (!mp.isPlaying) mp.start()
            } else if (currentMusicRes != 0) {
                startMusicRes(currentMusicRes, 0.36f)
            }
        } catch (_: Throwable) {
        }
    }

    fun stopMusic() {
        try {
            musicPlayer?.stop()
            musicPlayer?.release()
            musicPlayer = null
        } catch (_: Throwable) {
        }
    }

    fun release() {
        stopMusic()
        try {
            soundPool?.release()
            soundPool = null
        } catch (_: Throwable) {
        }
    }

    private fun playSfx(id: Int, vol: Float = 0.9f, rate: Float = 1.0f) {
        if (!enabled || id == 0) return
        try {
            soundPool?.play(id, vol, vol, 1, 0, rate)
        } catch (_: Throwable) {
        }
    }

    fun playCannonFire() = playSfx(sfxCannon, 0.95f, 0.96f + (Math.random().toFloat() * 0.08f))
    fun playCoaxShot() = playSfx(sfxCoax, 0.55f, 0.94f + (Math.random().toFloat() * 0.12f))
    fun playRicochet() = playSfx(sfxRicochet, 0.85f, 0.95f + (Math.random().toFloat() * 0.1f))
    fun playArmorPenetration() = playSfx(sfxPenetration, 0.90f, 1.0f)
    fun playExplosion(heavy: Boolean = true) = playSfx(sfxExplosion, if (heavy) 0.95f else 0.70f, if (heavy) 0.95f else 1.15f)
    fun playApsIntercept() = playSfx(sfxAps, 0.85f, 1.0f)
    fun playVictory() = playSfx(sfxVictory, 0.85f, 1.0f)
    fun playDefeat() = playSfx(sfxDefeat, 0.85f, 1.0f)
}
