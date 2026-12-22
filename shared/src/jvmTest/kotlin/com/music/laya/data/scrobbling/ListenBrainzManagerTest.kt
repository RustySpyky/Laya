package com.music.laya.data.scrobbling

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class ListenBrainzManagerTest {

    @Test
    fun clientLabelSetsMediaPlayerAndSubmissionClient() {
        val info = buildJsonObject {
            with(ListenBrainzManager) { putListenBrainzClientLabel("Youtube Music") }
        }
        assertEquals("Youtube Music", info["media_player"]?.jsonPrimitive?.content)
        assertEquals("Youtube Music", info["submission_client"]?.jsonPrimitive?.content)
    }
}
