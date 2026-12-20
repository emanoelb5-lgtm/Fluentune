package com.b5.fluentune

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Original, quiet instrumental loop for rhythmic spoken practice. No recorded song assets. */
class BeatPlayer {
    private var track: AudioTrack? = null
    fun start(): Boolean {
        stop()
        return try {
            val rate = 22050
            val beat = (rate * 60.0 / 92.0).toInt()
            val length = beat * 8
            val bass = doubleArrayOf(110.0,110.0,130.81,130.81,146.83,146.83,98.0,98.0)
            val rng = Random(194)
            val samples = ShortArray(length) { i ->
                val b = i / beat
                val t = (i % beat).toDouble() / rate
                val h = (i % (beat/2)).toDouble() / rate
                val kick = if (b % 2 == 0) .13 * sin(2*PI*(70*t-22*t*t))*exp(-19*t) else 0.0
                val hat = .025 * (rng.nextDouble() * 2 - 1) * exp(-65*h)
                val snare = if (b % 2 == 1) .035 * (rng.nextDouble()*2-1)*exp(-27*t) else 0.0
                val tone = .045 * (sin(2*PI*bass[b]*t)+.23*sin(4*PI*bass[b]*t)) * exp(-4*t) * (1-exp(-100*t))
                ((kick+hat+snare+tone).coerceIn(-1.0,1.0)*32767).toInt().toShort()
            }
            val player = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(length*2).setTransferMode(AudioTrack.MODE_STATIC).build()
            if(player.state!=AudioTrack.STATE_INITIALIZED || player.write(samples,0,samples.size)!=samples.size) {player.release();false}
            else {
                player.setLoopPoints(0,length,-1)
                player.setVolume(.65f)
                track=player
                player.play()
                true
            }
        } catch (_:Exception) {stop();false}
    }
    fun stop() {
        track?.let { try { it.stop() } catch (_:Exception) {} finally { it.release() } }
        track=null
    }
}
