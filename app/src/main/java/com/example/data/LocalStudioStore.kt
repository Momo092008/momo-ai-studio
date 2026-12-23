package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "momo_studio_prefs"
)

data class StoredStudioState(
    val user: UserProfile?,
    val quota: DailyQuota,
    val projects: List<VideoProject>,
    val isDarkTheme: Boolean,
)

class LocalStudioStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val QUOTA_DATE = stringPreferencesKey("quota_date")
        val QUOTA_COUNT = intPreferencesKey("quota_count")
        val PROJECTS_JSON = stringPreferencesKey("projects_json")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val stateFlow: Flow<StoredStudioState> = context.studioDataStore.data.map { prefs ->
        val name = prefs[Keys.USER_NAME].orEmpty()
        val email = prefs[Keys.USER_EMAIL].orEmpty()
        val user = if (name.isNotBlank() && email.isNotBlank()) {
            UserProfile(name = name, email = email, isLocalSession = true)
        } else {
            null
        }

        val todayKey = currentDateKey()
        val savedDate = prefs[Keys.QUOTA_DATE].orEmpty()
        val savedCount = if (savedDate == todayKey) prefs[Keys.QUOTA_COUNT] ?: 0 else 0

        val projects = decodeProjects(prefs[Keys.PROJECTS_JSON].orEmpty())
        val isDark = prefs[Keys.DARK_THEME] ?: true

        StoredStudioState(
            user = user,
            quota = DailyQuota(dateKey = todayKey, usedCount = savedCount, limit = DAILY_VIDEO_LIMIT),
            projects = projects,
            isDarkTheme = isDark,
        )
    }

    suspend fun signIn(name: String, email: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
            prefs[Keys.USER_EMAIL] = email.trim().lowercase(Locale.US)
        }
    }

    suspend fun signOut() {
        context.studioDataStore.edit { prefs ->
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.USER_EMAIL)
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun recordGenerationAndSave(project: VideoProject): Boolean {
        var allowed = false
        val todayKey = currentDateKey()
        context.studioDataStore.edit { prefs ->
            val savedDate = prefs[Keys.QUOTA_DATE].orEmpty()
            val currentCount = if (savedDate == todayKey) prefs[Keys.QUOTA_COUNT] ?: 0 else 0
            if (currentCount >= DAILY_VIDEO_LIMIT) {
                allowed = false
                return@edit
            }
            allowed = true
            prefs[Keys.QUOTA_DATE] = todayKey
            prefs[Keys.QUOTA_COUNT] = currentCount + 1

            val existing = decodeProjects(prefs[Keys.PROJECTS_JSON].orEmpty()).toMutableList()
            existing.add(0, project)
            prefs[Keys.PROJECTS_JSON] = encodeProjects(existing.take(40))
        }
        return allowed
    }

    suspend fun deleteProject(projectId: String) {
        context.studioDataStore.edit { prefs ->
            val remaining = decodeProjects(prefs[Keys.PROJECTS_JSON].orEmpty())
                .filterNot { it.id == projectId }
            prefs[Keys.PROJECTS_JSON] = encodeProjects(remaining)
        }
    }

    private fun currentDateKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    private fun encodeProjects(projects: List<VideoProject>): String {
        val array = JSONArray()
        projects.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("prompt", p.prompt)
                put("style", p.style.id)
                put("resolution", p.resolution.id)
                put("aspectRatio", p.aspectRatio.id)
                put("duration", p.duration.seconds)
                put("voiceEnabled", p.voiceEnabled)
                put("voicePreset", p.voicePreset.id)
                put("voiceScript", p.voiceScript)
                put("createdAtMillis", p.createdAtMillis)
                put("isSamplePreview", p.isSamplePreview)
                val scenesArr = JSONArray()
                p.scenes.forEach { s ->
                    scenesArr.put(
                        JSONObject().apply {
                            put("index", s.index)
                            put("title", s.title)
                            put("caption", s.caption)
                            put("cameraNote", s.cameraNote)
                            put("startFraction", s.startFraction.toDouble())
                            put("endFraction", s.endFraction.toDouble())
                        }
                    )
                }
                put("scenes", scenesArr)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeProjects(raw: String): List<VideoProject> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val scenesArr = obj.optJSONArray("scenes") ?: JSONArray()
                    val scenes = buildList {
                        for (j in 0 until scenesArr.length()) {
                            val s = scenesArr.getJSONObject(j)
                            add(
                                StoryboardScene(
                                    index = s.optInt("index", j),
                                    title = s.optString("title", "Scene ${j + 1}"),
                                    caption = s.optString("caption", ""),
                                    cameraNote = s.optString("cameraNote", ""),
                                    startFraction = s.optDouble("startFraction", 0.0).toFloat(),
                                    endFraction = s.optDouble("endFraction", 1.0).toFloat(),
                                )
                            )
                        }
                    }
                    add(
                        VideoProject(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Untitled Clip"),
                            prompt = obj.optString("prompt", ""),
                            style = VideoStyle.entries.firstOrNull { it.id == obj.optString("style") }
                                ?: VideoStyle.CARTOON,
                            resolution = VideoResolution.entries.firstOrNull { it.id == obj.optString("resolution") }
                                ?: VideoResolution.FHD_1080P,
                            aspectRatio = AspectRatioOption.entries.firstOrNull { it.id == obj.optString("aspectRatio") }
                                ?: AspectRatioOption.PORTRAIT,
                            duration = VideoDuration.entries.firstOrNull { it.seconds == obj.optInt("duration") }
                                ?: VideoDuration.MEDIUM,
                            voiceEnabled = obj.optBoolean("voiceEnabled", true),
                            voicePreset = VoicePreset.entries.firstOrNull { it.id == obj.optString("voicePreset") }
                                ?: VoicePreset.WARM,
                            voiceScript = obj.optString("voiceScript", ""),
                            scenes = scenes,
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            isSamplePreview = obj.optBoolean("isSamplePreview", true),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
