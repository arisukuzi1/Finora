package com.finora.app

import com.finora.app.data.CurrencyFormat
import com.finora.app.data.Stamp

/** Everything that differs per platform. Implemented in androidMain and iosMain. */
interface PlatformServices {
    fun loadData(): String?
    fun saveData(text: String)
    fun now(): Stamp
    fun currency(): CurrencyFormat
    fun shareText(subject: String, text: String)
    fun reduceMotion(): Boolean
}
