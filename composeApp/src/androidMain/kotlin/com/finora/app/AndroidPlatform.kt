package com.finora.app

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.util.AtomicFile
import com.finora.app.data.CurrencyFormat
import com.finora.app.data.Day
import com.finora.app.data.Stamp
import java.io.File
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Currency
import java.util.Locale

class AndroidPlatform(private val activity: Activity) : PlatformServices {
    private val file = AtomicFile(File(activity.filesDir, "finora.json"))

    override fun loadData(): String? =
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) null
        else file.readFully().decodeToString()

    override fun saveData(text: String) {
        val out = file.startWrite()
        try {
            out.write(text.encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    override fun now(): Stamp {
        val c = Calendar.getInstance()
        return Stamp(
            Day.of(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)),
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND),
        )
    }

    override fun currency(): CurrencyFormat {
        val locale = Locale.getDefault()
        if (locale.country.length != 2 || locale.country == "ID") return CurrencyFormat()
        return try {
            CurrencyFormat(
                Currency.getInstance(locale).getSymbol(locale),
                DecimalFormatSymbols.getInstance(locale).groupingSeparator,
                indonesian = false,
            )
        } catch (e: IllegalArgumentException) {
            CurrencyFormat()
        }
    }

    override fun shareText(subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, text)
        activity.startActivity(Intent.createChooser(send, "Bagikan CSV"))
    }

    override fun reduceMotion(): Boolean =
        Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
