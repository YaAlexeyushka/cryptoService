package ru.samsung.itacademy.mdev.getusdrate

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel : ViewModel() {
    val usdRate = MutableLiveData<String>()
    val fullRates = MutableLiveData<Map<String, Double>>()
    val historyItem = MutableLiveData<RateHistoryItem>()
    val rateCheckInteractor = RateCheckInteractor()

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun onCreate() {
        refreshRate()
    }

    fun onRefreshClicked() {
        refreshRate()
    }

    private fun refreshRate() {
        GlobalScope.launch(Dispatchers.Main) {
            val rates = rateCheckInteractor.requestFullRates()
            if (rates.isNotEmpty()) {
                val usd = rates["USD"] ?: 0.0
                usdRate.value = usd.toString()
                fullRates.value = rates

                val now = Date()
                val item = RateHistoryItem(
                    date = dateFormat.format(now),
                    time = timeFormat.format(now),
                    rateUsd = rates["USD"] ?: 0.0,
                    rateJpy = rates["JPY"] ?: 0.0,
                    rateRub = rates["RUB"] ?: 0.0
                )
                historyItem.value = item

                Log.d(TAG, "rates = $rates")
            }
        }
    }

    companion object {
        const val TAG = "MainViewModel"
        const val API_KEY = "ab20c8e8de9bae82712a111c39896ca57558cd26d81e01693cab291d6c564368"
        const val CRYPTO_RATE_URL =
            "https://min-api.cryptocompare.com/data/price?fsym=ETH&tsyms=USD,JPY,RUB&api_key=$API_KEY"
    }
}
