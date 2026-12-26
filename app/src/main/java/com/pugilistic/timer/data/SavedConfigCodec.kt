package com.pugilistic.timer.data

import com.pugilistic.timer.timer.WarningMode
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** JSON codec for the saved-configuration list stored in Preferences DataStore. */
internal object SavedConfigCodec {

    fun encode(configs: List<SavedTimerConfig>): String {
        val array = JSONArray()
        configs.forEach { config ->
            array.put(
                JSONObject().apply {
                    put(KEY_ID, config.id)
                    put(KEY_NAME, config.name)
                    put(KEY_ROUND_SECONDS, config.roundSeconds)
                    put(KEY_WARNING_SECONDS, config.warningSeconds)
                    put(KEY_WARNING_MODE, config.warningMode.storageKey)
                    put(KEY_COUNTDOWN_SECONDS, config.countdownSeconds)
                    put(KEY_ROUNDS, config.rounds)
                    put(KEY_BREAK_SECONDS, config.breakSeconds)
                    put(KEY_ACCENT_COLOR, config.accentColor)
                    put(KEY_SOUND_ENABLED, config.soundEnabled)
                    put(KEY_VIBRATION_ENABLED, config.vibrationEnabled)
                    put(KEY_SKIP_REST, config.skipRest)
                },
            )
        }
        return array.toString()
    }

    fun decode(raw: String?): List<SavedTimerConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val defaults = AppSettings.Defaults
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString(KEY_ID).takeIf { it.isNotBlank() } ?: continue
                    val name = item.optString(KEY_NAME).trim().takeIf { it.isNotEmpty() } ?: continue
                    add(
                        SavedTimerConfig(
                            id = id,
                            name = name,
                            roundSeconds = item.optInt(KEY_ROUND_SECONDS, defaults.roundSeconds),
                            warningSeconds = item.optInt(KEY_WARNING_SECONDS, defaults.warningSeconds),
                            warningMode = WarningMode.fromStorage(
                                item.optString(KEY_WARNING_MODE, defaults.warningMode.storageKey),
                            ),
                            countdownSeconds = item.optInt(
                                KEY_COUNTDOWN_SECONDS,
                                defaults.countdownSeconds,
                            ),
                            rounds = item.optInt(KEY_ROUNDS, defaults.rounds),
                            breakSeconds = item.optInt(KEY_BREAK_SECONDS, defaults.breakSeconds),
                            accentColor = item.optInt(KEY_ACCENT_COLOR, defaults.accentColor),
                            soundEnabled = item.optBoolean(
                                KEY_SOUND_ENABLED,
                                defaults.soundEnabled,
                            ),
                            vibrationEnabled = item.optBoolean(
                                KEY_VIBRATION_ENABLED,
                                defaults.vibrationEnabled,
                            ),
                            skipRest = item.optBoolean(
                                KEY_SKIP_REST,
                                defaults.skipRest,
                            ),
                        ).normalized(),
                    )
                }
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private const val KEY_ID = "id"
    private const val KEY_NAME = "name"
    private const val KEY_ROUND_SECONDS = "roundSeconds"
    private const val KEY_WARNING_SECONDS = "warningSeconds"
    private const val KEY_WARNING_MODE = "warningMode"
    private const val KEY_COUNTDOWN_SECONDS = "countdownSeconds"
    private const val KEY_ROUNDS = "rounds"
    private const val KEY_BREAK_SECONDS = "breakSeconds"
    private const val KEY_ACCENT_COLOR = "accentColor"
    private const val KEY_SOUND_ENABLED = "soundEnabled"
    private const val KEY_VIBRATION_ENABLED = "vibrationEnabled"
    private const val KEY_SKIP_REST = "skipRest"
}
