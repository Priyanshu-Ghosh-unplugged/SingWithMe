package com.example.singwithme

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

/**
 * Browser entry point (JS and WasmJS) mounting the shared SingWithMe Compose UI into a ComposeViewport.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        App()
    }
}