package com.github.zly2006.zhihu.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopUserMessageSinkTest {
    @Test
    fun shortAndLongMessagesCarryDurationIntoBus() {
        val bus = DesktopUserMessageBus()
        val sink = desktopUserMessageSink(bus)

        sink.showShortMessage("短提示")
        sink.showLongMessage("长提示")

        assertEquals(DesktopUserMessage("短提示", UserMessageDuration.Short), bus.events.tryReceive().getOrNull())
        assertEquals(DesktopUserMessage("长提示", UserMessageDuration.Long), bus.events.tryReceive().getOrNull())
    }

    @Test
    fun explicitDurationIsPreservedAndBufferedBeforeCollection() {
        val bus = DesktopUserMessageBus()
        val sink = desktopUserMessageSink(bus)

        sink.showMessage("第一条", UserMessageDuration.Long)
        sink.showMessage("第二条", UserMessageDuration.Short)

        assertEquals(DesktopUserMessage("第一条", UserMessageDuration.Long), bus.events.tryReceive().getOrNull())
        assertEquals(DesktopUserMessage("第二条", UserMessageDuration.Short), bus.events.tryReceive().getOrNull())
    }
}
