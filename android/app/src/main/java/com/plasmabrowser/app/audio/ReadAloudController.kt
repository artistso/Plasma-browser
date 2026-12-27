package com.plasmabrowser.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class ReadAloudController(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false
    var speed: Float = 1f
    var pitch: Float = 1f
    var onSentence: ((Int) -> Unit)? = null
    var onDone: (() -> Unit)? = null
    private var sentences: List<String> = emptyList()
    private var index = 0

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            tts.language = Locale.getDefault()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSentence?.invoke(index)
                }

                override fun onDone(utteranceId: String?) {
                    index += 1
                    if (index < sentences.size) {
                        speakCurrent()
                    } else {
                        onDone?.invoke()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onDone?.invoke()
                }
            })
        }
    }

    fun speak(text: String) {
        sentences = text.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        index = 0
        if (sentences.isEmpty()) {
            onDone?.invoke()
            return
        }
        speakCurrent()
    }

    fun stop() {
        tts.stop()
        sentences = emptyList()
        onDone?.invoke()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }

    private fun speakCurrent() {
        if (!ready || index !in sentences.indices) return
        tts.setSpeechRate(speed)
        tts.setPitch(pitch)
        tts.speak(sentences[index], TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }
}
