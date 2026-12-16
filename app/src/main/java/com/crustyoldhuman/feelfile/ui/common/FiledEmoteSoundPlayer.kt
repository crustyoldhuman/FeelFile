// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.common

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.tanh
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val SOUND_ASSET_FILE_NAME = "FileTone.wav"

// Fallback minimum clip duration in milliseconds; updated from decoded FileTone.wav.
private const val SOUND_DURATION_MS = 650
private const val MAX_POLYPHONIC_VOICES = 16
private const val SOUND_BASE_VOLUME = 0.95f
private const val AUDIO_BUFFER_MS = 50
private const val WARMUP_SILENCE_MS = 140L
private const val EDGE_FADE_IN_MS = 3f
private const val EDGE_FADE_OUT_MS = 5f
private const val SOFT_CLIP_THRESHOLD = 0.80f

private const val WAV_FORMAT_PCM = 1
private const val WAV_FORMAT_IEEE_FLOAT = 3
private const val WAV_FORMAT_EXTENSIBLE = 0xFFFE

internal class FiledEmoteSoundPlayer private constructor(
    private val audioManager: AudioManager?,
    private val clip: DecodedWavClip,
    private val audioTrack: AudioTrack
) {
    private class ActiveVoice(
        var frameIndex: Int,
        val gain: Float
    )

    private val voiceLock = Any()
    private val activeVoices = ArrayList<ActiveVoice>(MAX_POLYPHONIC_VOICES)
    private val chunkFrames = (clip.sampleRate / 100).coerceAtLeast(128)

    @Volatile
    private var isReleased: Boolean = false

    private val writerThread = Thread({ runAudioLoop() }, "FiledEmoteAudio").apply {
        isDaemon = true
    }

    init {
        audioTrack.play()
        writerThread.start()
    }

    fun play(volumeScale: Float = 1f) {
        if (isReleased) return
        if (audioManager?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0) return

        val gain = (SOUND_BASE_VOLUME * volumeScale).coerceIn(0f, 1f)
        if (gain <= 0f) return

        synchronized(voiceLock) {
            if (isReleased) return
            if (activeVoices.size >= MAX_POLYPHONIC_VOICES) {
                activeVoices.removeAt(0)
            }
            activeVoices.add(ActiveVoice(frameIndex = 0, gain = gain))
        }
    }

    fun release() {
        isReleased = true
    }

    private fun runAudioLoop() {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }

        val channels = clip.channelCount
        val mixBuffer = FloatArray(chunkFrames * channels)
        val pcmBuffer = ShortArray(chunkFrames * channels)
        var hadAudioInLastChunk = false

        try {
            while (!isReleased) {
                hadAudioInLastChunk = mixNextChunk(mixBuffer, applyFadeOut = false)
                encodePcm16(mixBuffer, pcmBuffer)
                val written = audioTrack.write(
                    pcmBuffer,
                    0,
                    pcmBuffer.size,
                    AudioTrack.WRITE_BLOCKING
                )
                if (written < 0) break
            }

            if (hadAudioInLastChunk) {
                mixNextChunk(mixBuffer, applyFadeOut = true)
                encodePcm16(mixBuffer, pcmBuffer)
                audioTrack.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
            }

            pcmBuffer.fill(0)
            audioTrack.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
        } catch (_: Throwable) {
            // AudioTrack may reject writes during audio route teardown.
        } finally {
            synchronized(voiceLock) { activeVoices.clear() }
            runCatching { audioTrack.pause() }
            runCatching { audioTrack.flush() }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
    }

    private fun mixNextChunk(mixBuffer: FloatArray, applyFadeOut: Boolean): Boolean {
        mixBuffer.fill(0f)

        val clipSamples = clip.samples
        val clipFrames = clip.frameCount
        val channels = clip.channelCount
        var hasAudio = false

        synchronized(voiceLock) {
            var voiceIndex = activeVoices.size - 1
            while (voiceIndex >= 0) {
                val voice = activeVoices[voiceIndex]
                val remainingFrames = clipFrames - voice.frameIndex
                if (remainingFrames <= 0) {
                    activeVoices.removeAt(voiceIndex)
                    voiceIndex--
                    continue
                }

                hasAudio = true
                val framesToMix = minOf(chunkFrames, remainingFrames)
                val gain = voice.gain
                var srcSample = voice.frameIndex * channels
                var dstSample = 0

                for (frame in 0 until framesToMix) {
                    val frameGain = if (applyFadeOut) {
                        gain * (1f - (frame.toFloat() / chunkFrames.toFloat()))
                    } else {
                        gain
                    }
                    repeat(channels) {
                        mixBuffer[dstSample] += clipSamples[srcSample] * frameGain
                        srcSample++
                        dstSample++
                    }
                }

                voice.frameIndex += framesToMix
                if (voice.frameIndex >= clipFrames) {
                    activeVoices.removeAt(voiceIndex)
                }
                voiceIndex--
            }
        }

        return hasAudio
    }

    private fun encodePcm16(mixBuffer: FloatArray, pcmBuffer: ShortArray) {
        val headroom = 1f - SOFT_CLIP_THRESHOLD
        for (i in mixBuffer.indices) {
            val sample = mixBuffer[i]
            val absSample = abs(sample)
            val limited = if (absSample <= SOFT_CLIP_THRESHOLD) {
                sample
            } else {
                sign(sample) * (SOFT_CLIP_THRESHOLD + headroom * tanh((absSample - SOFT_CLIP_THRESHOLD) / headroom))
            }
            pcmBuffer[i] = (limited * 32767f)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private class DecodedWavClip(
        val sampleRate: Int,
        val channelCount: Int,
        val samples: FloatArray
    ) {
        val frameCount: Int = samples.size / channelCount
        val durationMs: Float = (frameCount * 1000f) / sampleRate
    }

    companion object {
        @Volatile
        private var cachedClip: DecodedWavClip? = null

        @Volatile
        private var cachedClipDurationMs: Float = SOUND_DURATION_MS.toFloat()

        val CLIP_DURATION_MS: Float
            get() = cachedClipDurationMs

        suspend fun create(context: Context): FiledEmoteSoundPlayer? {
            val appContext = context.applicationContext
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager?.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                return null
            }
            if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0) {
                return null
            }

            val clip = cachedClip ?: withContext(Dispatchers.IO) {
                loadAndDecodeWav(appContext)
            }?.also { decoded ->
                cachedClip = decoded
                cachedClipDurationMs = maxOf(SOUND_DURATION_MS.toFloat(), decoded.durationMs)
            } ?: return null

            val audioTrack = buildAudioTrack(clip) ?: return null
            val player = try {
                FiledEmoteSoundPlayer(
                    audioManager = audioManager,
                    clip = clip,
                    audioTrack = audioTrack
                )
            } catch (_: Throwable) {
                runCatching { audioTrack.release() }
                return null
            }

            try {
                delay(WARMUP_SILENCE_MS.milliseconds)
            } catch (cancelled: CancellationException) {
                player.release()
                throw cancelled
            }

            return player
        }

        private fun buildAudioTrack(clip: DecodedWavClip): AudioTrack? {
            val channelMask = if (clip.channelCount == 1) {
                AudioFormat.CHANNEL_OUT_MONO
            } else {
                AudioFormat.CHANNEL_OUT_STEREO
            }
            val minBufferBytes = AudioTrack.getMinBufferSize(
                clip.sampleRate,
                channelMask,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufferBytes <= 0) return null

            val bytesPerFrame = clip.channelCount * Short.SIZE_BYTES
            val targetBufferBytes = bytesPerFrame * ((clip.sampleRate * AUDIO_BUFFER_MS) / 1000)
            val rawBufferBytes = maxOf(minBufferBytes, targetBufferBytes)
            val alignedBufferBytes = ((rawBufferBytes + bytesPerFrame - 1) / bytesPerFrame) * bytesPerFrame

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(clip.sampleRate)
                .setChannelMask(channelMask)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(alignedBufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_NONE)
                    .build()
            }.getOrNull() ?: return null

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                return null
            }

            return track
        }

        private fun loadAndDecodeWav(context: Context): DecodedWavClip? {
            val bytes = runCatching {
                context.assets.open(SOUND_ASSET_FILE_NAME).use { it.readBytes() }
            }.getOrNull() ?: return null
            return parseWav(bytes)
        }

        private fun parseWav(bytes: ByteArray): DecodedWavClip? {
            if (bytes.size < 44) return null
            if (!matchesFourCc(bytes, 0, "RIFF") || !matchesFourCc(bytes, 8, "WAVE")) {
                return null
            }

            var audioFormat = 0
            var channels = 0
            var sampleRate = 0
            var bitsPerSample = 0
            var pcmDataOffset = -1
            var pcmDataSize = 0

            var offset = 12
            while (offset + 8 <= bytes.size) {
                val chunkSize = readInt32Le(bytes, offset + 4)
                val dataOffset = offset + 8
                if (chunkSize < 0 || dataOffset.toLong() + chunkSize.toLong() > bytes.size.toLong()) {
                    break
                }

                when {
                    matchesFourCc(bytes, offset, "fmt ") && chunkSize >= 16 -> {
                        audioFormat = readUInt16Le(bytes, dataOffset)
                        channels = readUInt16Le(bytes, dataOffset + 2)
                        sampleRate = readInt32Le(bytes, dataOffset + 4)
                        bitsPerSample = readUInt16Le(bytes, dataOffset + 14)
                        if (audioFormat == WAV_FORMAT_EXTENSIBLE && chunkSize >= 40) {
                            audioFormat = readUInt16Le(bytes, dataOffset + 24)
                        }
                    }
                    matchesFourCc(bytes, offset, "data") -> {
                        pcmDataOffset = dataOffset
                        pcmDataSize = chunkSize
                    }
                }

                offset = dataOffset + chunkSize + (chunkSize and 1)
            }

            if (sampleRate !in 8_000..192_000 || channels <= 0 || pcmDataOffset < 0 || pcmDataSize <= 0) {
                return null
            }

            val bytesPerSample = bitsPerSample / 8
            if (bytesPerSample <= 0) return null
            val bytesPerSourceFrame = bytesPerSample * channels
            val frameCount = pcmDataSize / bytesPerSourceFrame
            if (frameCount <= 0) return null

            val outChannels = channels.coerceAtMost(2)
            val samples = FloatArray(frameCount * outChannels)
            val isPcm = audioFormat == WAV_FORMAT_PCM
            val isFloat = audioFormat == WAV_FORMAT_IEEE_FLOAT && bitsPerSample == 32
            if (!isPcm && !isFloat) return null
            if (isPcm && bitsPerSample !in setOf(8, 16, 24, 32)) return null

            var dst = 0
            for (frame in 0 until frameCount) {
                val frameOffset = pcmDataOffset + frame * bytesPerSourceFrame
                for (ch in 0 until outChannels) {
                    val sampleOffset = frameOffset + ch * bytesPerSample
                    samples[dst++] = decodeSample(
                        bytes = bytes,
                        offset = sampleOffset,
                        isFloat = isFloat,
                        bitsPerSample = bitsPerSample
                    )
                }
            }

            removeDcOffsetAndApplyEdgeFades(
                samples = samples,
                frameCount = frameCount,
                channels = outChannels,
                sampleRate = sampleRate
            )

            return DecodedWavClip(
                sampleRate = sampleRate,
                channelCount = outChannels,
                samples = samples
            )
        }

        private fun decodeSample(
            bytes: ByteArray,
            offset: Int,
            isFloat: Boolean,
            bitsPerSample: Int
        ): Float {
            if (isFloat) {
                val value = Float.fromBits(readInt32Le(bytes, offset))
                return if (value.isFinite()) value.coerceIn(-1f, 1f) else 0f
            }
            return when (bitsPerSample) {
                8 -> ((bytes[offset].toInt() and 0xFF) - 128) / 128f
                16 -> readInt16Le(bytes, offset) / 32768f
                24 -> {
                    val b0 = bytes[offset].toInt() and 0xFF
                    val b1 = bytes[offset + 1].toInt() and 0xFF
                    val b2 = bytes[offset + 2].toInt()
                    ((b2 shl 16) or (b1 shl 8) or b0) / 8_388_608f
                }
                32 -> (readInt32Le(bytes, offset) / 2_147_483_648.0).toFloat()
                else -> 0f
            }
        }

        private fun removeDcOffsetAndApplyEdgeFades(
            samples: FloatArray,
            frameCount: Int,
            channels: Int,
            sampleRate: Int
        ) {
            for (ch in 0 until channels) {
                var sum = 0.0
                var idx = ch
                while (idx < samples.size) {
                    sum += samples[idx]
                    idx += channels
                }
                val mean = (sum / frameCount).toFloat()
                idx = ch
                while (idx < samples.size) {
                    samples[idx] = (samples[idx] - mean).coerceIn(-1f, 1f)
                    idx += channels
                }
            }

            val fadeInFrames = ((sampleRate * EDGE_FADE_IN_MS) / 1000f)
                .roundToInt()
                .coerceIn(1, frameCount / 2)
            for (frame in 0 until fadeInFrames) {
                val scale = frame.toFloat() / fadeInFrames.toFloat()
                val base = frame * channels
                for (ch in 0 until channels) {
                    samples[base + ch] *= scale
                }
            }

            val fadeOutFrames = ((sampleRate * EDGE_FADE_OUT_MS) / 1000f)
                .roundToInt()
                .coerceIn(1, frameCount / 2)
            val fadeOutStart = frameCount - fadeOutFrames
            for (frame in 0 until fadeOutFrames) {
                val scale = (fadeOutFrames - 1 - frame).toFloat() / fadeOutFrames.toFloat()
                val base = (fadeOutStart + frame) * channels
                for (ch in 0 until channels) {
                    samples[base + ch] *= scale
                }
            }
        }

        private fun matchesFourCc(bytes: ByteArray, offset: Int, tag: String): Boolean {
            return bytes[offset].toInt().toChar() == tag[0] &&
                    bytes[offset + 1].toInt().toChar() == tag[1] &&
                    bytes[offset + 2].toInt().toChar() == tag[2] &&
                    bytes[offset + 3].toInt().toChar() == tag[3]
        }

        private fun readUInt16Le(bytes: ByteArray, offset: Int): Int {
            return (bytes[offset].toInt() and 0xFF) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        }

        private fun readInt16Le(bytes: ByteArray, offset: Int): Int {
            return (bytes[offset].toInt() and 0xFF) or
                    (bytes[offset + 1].toInt() shl 8)
        }

        private fun readInt32Le(bytes: ByteArray, offset: Int): Int {
            return (bytes[offset].toInt() and 0xFF) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
                    (bytes[offset + 3].toInt() shl 24)
        }
    }
}