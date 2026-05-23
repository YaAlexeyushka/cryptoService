package ru.samsung.itacademy.mdev.getusdrate

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class RateCheckInteractor {
    val networkClient = NetworkClient()

    suspend fun requestRate(): String {
        return withContext(Dispatchers.IO) {
            val result = networkClient.request(MainViewModel.CRYPTO_RATE_URL)
            if (!result.isNullOrEmpty()) {
                parseRate(result)
            } else {
                ""
            }
        }
    }

    suspend fun requestFullRates(): Map<String, Double> {
        return withContext(Dispatchers.IO) {
            val result = networkClient.request(MainViewModel.CRYPTO_RATE_URL)
            if (!result.isNullOrEmpty()) {
                parseFullRates(result)
            } else {
                emptyMap()
            }
        }
    }

    private fun parseRate(jsonString: String): String {
        try {
            val json = JSONObject(jsonString)
            return json.getDouble("USD").toString()
        } catch (e: Exception) {
            Log.e("RateCheckInteractor", "", e)
        }
        return ""
    }

    private fun parseFullRates(jsonString: String): Map<String, Double> {
        val rates = mutableMapOf<String, Double>()
        try {
            val json = JSONObject(jsonString)
            if (json.has("USD")) rates["USD"] = json.getDouble("USD")
            if (json.has("JPY")) rates["JPY"] = json.getDouble("JPY")
            if (json.has("RUB")) rates["RUB"] = json.getDouble("RUB")
        } catch (e: Exception) {
            Log.e("RateCheckInteractor", "", e)
        }
        return rates
    }
}
