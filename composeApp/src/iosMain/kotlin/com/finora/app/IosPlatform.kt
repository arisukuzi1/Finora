package com.finora.app

import com.finora.app.data.CurrencyFormat
import com.finora.app.data.Day
import com.finora.app.data.Stamp
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.*
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosPlatform : PlatformServices {
    private val path: String
        get() = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String +
            "/finora.json"

    override fun loadData(): String? {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return null
        return NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) ?: error("unreadable data file")
    }

    override fun saveData(text: String) {
        val ok = NSString.create(string = text).writeToFile(path, true, NSUTF8StringEncoding, null)
        check(ok) { "write failed" }
    }

    override fun now(): Stamp {
        val formatter = NSDateFormatter().apply {
            locale = NSLocale(localeIdentifier = "en_US_POSIX")
            dateFormat = "yyyy-MM-dd HH:mm:ss"
        }
        val text = formatter.stringFromDate(NSDate())
        return Stamp(
            Day.parse(text)!!,
            text.substring(11, 13).toInt(), text.substring(14, 16).toInt(), text.substring(17, 19).toInt(),
        )
    }

    override fun currency(): CurrencyFormat {
        val locale = NSLocale.currentLocale
        val country = locale.objectForKey(NSLocaleCountryCode) as? String
        if (country == null || country == "ID") return CurrencyFormat()
        val symbol = locale.objectForKey(NSLocaleCurrencySymbol) as? String ?: return CurrencyFormat()
        val separator = (locale.objectForKey(NSLocaleGroupingSeparator) as? String)?.firstOrNull() ?: ','
        return CurrencyFormat(symbol, separator, indonesian = false)
    }

    override fun shareText(subject: String, text: String) {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        sheet.popoverPresentationController?.sourceView = root.view
        root.presentViewController(sheet, animated = true, completion = null)
    }

    override fun reduceMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
}
