package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SignaturePoint(val x: Float, val y: Float)

object SignatureCodec {
    fun encode(strokes: List<List<SignaturePoint>>): String {
        val nonEmpty = strokes.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return ""
        return nonEmpty.joinToString("|") { stroke ->
            stroke.joinToString(";") { pt ->
                "${"%.4f".format(Locale.US, pt.x)},${"%.4f".format(Locale.US, pt.y)}"
            }
        }
    }

    fun decode(raw: String): List<List<SignaturePoint>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return try {
                val root = JSONArray(trimmed)
                buildList {
                    for (i in 0 until root.length()) {
                        val strokeArr = root.getJSONArray(i)
                        val pts = buildList {
                            for (j in 0 until strokeArr.length()) {
                                val obj = strokeArr.getJSONObject(j)
                                add(SignaturePoint(obj.getDouble("x").toFloat(), obj.getDouble("y").toFloat()))
                            }
                        }
                        if (pts.isNotEmpty()) add(pts)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        return trimmed.split("|").mapNotNull { strokeStr ->
            val pts = strokeStr.split(";").mapNotNull { pair ->
                val parts = pair.split(",")
                if (parts.size == 2) {
                    val x = parts[0].toFloatOrNull()
                    val y = parts[1].toFloatOrNull()
                    if (x != null && y != null) SignaturePoint(x, y) else null
                } else null
            }
            pts.takeIf { it.isNotEmpty() }
        }
    }
}

object FormatUtils {
    private val englishLocale = Locale.US

    fun formatAmount(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(englishLocale).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return formatter.format(amount)
    }

    fun formatMoney(amount: Double, currency: Currency): String {
        return "${formatAmount(amount)} ${currency.symbol}"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", englishLocale)
        return sdf.format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long, includeTime: Boolean): String {
        return if (includeTime) "${formatDate(millis)} - ${formatTime(millis)}" else formatDate(millis)
    }
}
