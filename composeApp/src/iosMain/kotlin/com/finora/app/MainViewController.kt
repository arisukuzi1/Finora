package com.finora.app

import androidx.compose.ui.window.ComposeUIViewController

/** Entry point for the iOS app: host this view controller from an Xcode project. */
fun MainViewController() = ComposeUIViewController {
    App(IosPlatform())
}
