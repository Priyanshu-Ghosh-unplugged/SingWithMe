package com.example.singwithme

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

/**
 * JVM Desktop entry point launching the Compose Multiplatform SingWithMe DAW window.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "SingWithMe - Pro Vocal DSP & Live Monitoring Console",
        icon = painterResource("icon.png"),
    ) {
        App()
    }
}
