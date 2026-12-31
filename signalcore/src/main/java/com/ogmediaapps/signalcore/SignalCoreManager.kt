package com.ogmediaapps.signalcore

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics

object SignalCoreManager {

    const val DEFAULT_DEV_TAG = "PaidEvent"
    private lateinit var appContext: Context
    private lateinit var sharedPref: SharedPreferences
    private lateinit var firebaseAnalytics: FirebaseAnalytics

    // Thresholds in micros
    private const val THRESHOLD_001_MICROS = 10_000L    // $0.01
    private const val THRESHOLD_005_MICROS = 50_000L    // $0.05
    private const val THRESHOLD_01_MICROS = 100_000L    // $0.10
    private const val THRESHOLD_025_MICROS = 250_000L   // $0.25

    // SharedPreferences keys
    private const val PREF_CACHE_001 = "troas_cache_micros_001"
    private const val PREF_CACHE_005 = "troas_cache_micros_005"
    private const val PREF_CACHE_01 = "troas_cache_micros_01"
    private const val PREF_CACHE_025 = "troas_cache_micros_025"
    private const val PREF_ENABLED = "troas_tracking_enabled"

    // Event names
    private const val EVENT_001 = "Total_Ads_Revenue_001"
    private const val EVENT_005 = "Total_Ads_Revenue_005"
    private const val EVENT_01 = "Total_Ads_Revenue_01"
    private const val EVENT_025 = "Total_Ads_Revenue_025"

    private const val EVENT_TOTAL = "Total_Ads_Revenue"
    private const val EVENT_MINUS = "Total_Ads_Revenue_Minus"

    // In-memory cache of the pref, defaults to true until init() loads the real value
    @Volatile
    var allPaidEventTrackingEnabled: Boolean = true


    // MUST call once from Application class
    fun init(context: Context) {
        appContext = context.applicationContext
        sharedPref = appContext.getSharedPreferences("PaidEvtMgr", Context.MODE_PRIVATE)
        firebaseAnalytics = Firebase.analytics
        allPaidEventTrackingEnabled = sharedPref.getBoolean(PREF_ENABLED, true)
        logDebug(DEFAULT_DEV_TAG, "NextGenPaidEventManager initialized, trackingEnabled=$allPaidEventTrackingEnabled")
    }

    fun setPaidEventTrackingEnabled(enabled: Boolean) {
        allPaidEventTrackingEnabled = enabled
        if (::sharedPref.isInitialized) {
            sharedPref.edit(commit = true) { putBoolean(PREF_ENABLED, enabled) }
        }
        logDebug(DEFAULT_DEV_TAG, "PaidEventTrackingEnabled set to $enabled")
    }

    fun isPaidEventTrackingEnabled(): Boolean = allPaidEventTrackingEnabled

    @Synchronized
    fun trackAdRevenueMicros(valueMicros: Long, currencyCode: String?, onPaidEvent: Boolean = true) {
        if (!::appContext.isInitialized || !::sharedPref.isInitialized || !::firebaseAnalytics.isInitialized) {
            logDebug(DEFAULT_DEV_TAG, "NextGenPaidEventManager NOT initialized")
            return
        }
        if (!isPaidEventTrackingEnabled()) {
            logDebug(DEFAULT_DEV_TAG, "NextGenPaidEventManager tracking disabled, skipping")
            return
        }
        // perticuler paid event

        logDebug(DEFAULT_DEV_TAG, "Fetch Values: adRevenue micros: $valueMicros, currency: $currencyCode")
        if (valueMicros <= 0L) return

        val safeCurrency = currencyCode ?: "USD"
        logDebug(DEFAULT_DEV_TAG, "Final Values: adRevenue micros: $valueMicros, currency: $safeCurrency")

        if (onPaidEvent) {

            processThreshold(prefKey = PREF_CACHE_001, thresholdMicros = THRESHOLD_001_MICROS, eventName = EVENT_001, incomingMicros = valueMicros, currency = safeCurrency)
            processThreshold(prefKey = PREF_CACHE_005, thresholdMicros = THRESHOLD_005_MICROS, eventName = EVENT_005, incomingMicros = valueMicros, currency = safeCurrency)
            processThreshold(prefKey = PREF_CACHE_01, thresholdMicros = THRESHOLD_01_MICROS, eventName = EVENT_01, incomingMicros = valueMicros, currency = safeCurrency)
            processThreshold(prefKey = PREF_CACHE_025, thresholdMicros = THRESHOLD_025_MICROS, eventName = EVENT_025, incomingMicros = valueMicros, currency = safeCurrency)

            totalEvent(eventName = EVENT_MINUS, incomingMicros = valueMicros, currency = safeCurrency)
        }

        totalEvent(eventName = EVENT_TOTAL, incomingMicros = valueMicros, currency = safeCurrency)

    }

    private fun totalEvent(eventName: String, incomingMicros: Long, currency: String) {
        val value = incomingMicros / 1_000_000.0
        logPaidEvent(eventName = eventName, value = value, currency = currency)
    }

    private fun processThreshold(prefKey: String, thresholdMicros: Long, eventName: String, incomingMicros: Long, currency: String) {
        val storedMicros = sharedPref.getLong(prefKey, 0L)
        val newMicros = storedMicros + incomingMicros
        logDebug(DEFAULT_DEV_TAG, "[$eventName] Stored=$storedMicros, Incoming=$incomingMicros, NewTotal=$newMicros, Threshold=$thresholdMicros")
        if (newMicros >= thresholdMicros) {
            val value = newMicros / 1_000_000.0
            logDebug(DEFAULT_DEV_TAG, "[$eventName] Threshold hit -> Sending Firebase: $value $currency")
            logPaidEvent(eventName = eventName, value = value, currency = currency)
            sharedPref.edit(commit = true) { putLong(prefKey, 0L) }
        } else {
            sharedPref.edit(commit = true) { putLong(prefKey, newMicros) }
        }
    }

    private fun logPaidEvent(eventName: String, value: Double, currency: String) {
        try {
            if (!::firebaseAnalytics.isInitialized) return
            val bundle = Bundle().apply {
                putDouble(FirebaseAnalytics.Param.VALUE, value)
                putString(FirebaseAnalytics.Param.CURRENCY, currency)
            }
            firebaseAnalytics.logEvent(eventName, bundle)
            logDebug(DEFAULT_DEV_TAG, "Firebase Event Logged: $eventName = $value $currency")
        } catch (e: Exception) {
            logDebug(DEFAULT_DEV_TAG, "Firebase logEvent failed: ${e.message}")
        }
    }

    fun logDebug(message: String?) = logDebug(DEFAULT_DEV_TAG, message)

    fun logDebug(tag: String?, message: String?) {
        try {
            Log.e(if (tag.isNullOrEmpty()) DEFAULT_DEV_TAG else tag, "$message")
        } catch (_: Exception) {
            systemLogE(message)
        }
    }

    fun systemLogE(message: String?) = systemLogE(DEFAULT_DEV_TAG, message)

    fun systemLogE(tag: String, message: String?) {
        try {
            Log.e(tag, "$message")
        } catch (_: Exception) {
        }
    }
}