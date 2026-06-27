package com.bitchat.android.model

import com.google.gson.Gson
import java.util.Date

data class BitchatAlertPayload(
    val isBitchatAlert: Boolean = true,
    val disasterType: String,
    val message: String,
    val latitude: Double?,
    val longitude: Double?,
    val locationName: String?,
    val severity: String?,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toJson(): String {
        return Gson().toJson(this)
    }

    companion object {
        fun fromJson(json: String): BitchatAlertPayload? {
            return try {
                if (!json.trim().startsWith("{") || !json.contains("isBitchatAlert")) return null
                val payload = Gson().fromJson(json, BitchatAlertPayload::class.java)
                if (payload != null && payload.isBitchatAlert) payload else null
            } catch (_: Exception) {
                null
            }
        }
    }
}
