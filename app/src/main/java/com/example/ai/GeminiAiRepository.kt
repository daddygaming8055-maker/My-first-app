package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.model.AnalyzedScreenshot
import com.example.model.SnapCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val TAG = "GeminiAiRepository"

class GeminiAiRepository : AiRepository {

    private val screenshotSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(
                description = "A short, clear 3-6 word summary title (e.g., 'IndiGo Flight Boarding Pass' or 'Electricity Bill Due').",
            ),
            "category" to Schema.enumeration(
                values = SnapCategory.entries.map { it.displayName },
                description = "Category that best fits the screenshot.",
            ),
            "summary" to Schema.string(
                description = "A 1-2 sentence plain-English summary of what is in the screenshot.",
            ),
            "extracted_value" to Schema.string(
                description = "Any key copyable string found in the image (PNR number, tracking ID, Wi-Fi password, promo code, phone number, or URL), or null if none.",
                nullable = true,
            ),
            "due_date" to Schema.string(
                description = "Any date/time mentioned formatted nicely (e.g., 'Nov 30, 2026 at 5:00 PM'), or null if none.",
                nullable = true,
            ),
            "due_date_iso" to Schema.string(
                description = "ISO-8601 local or UTC timestamp for the due date/time (e.g. '2026-11-30T17:00:00') if a date is present, or null if none.",
                nullable = true,
            ),
            "auto_expire_24h" to Schema.boolean(
                description = "True if the screenshot is temporary clutter like an OTP, payment confirmation, or single-use code; false otherwise.",
            ),
            "action_items" to Schema.array(
                items = Schema.string(),
                description = "A short array of 1-3 actionable checklist steps or ingredients if applicable; empty array if none.",
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "3-5 short lowercase search keywords relevant to the screenshot.",
            ),
        ),
        optionalProperties = listOf("extracted_value", "due_date", "due_date_iso"),
    )

    private val model by lazy {
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = screenshotSchema
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config,
        )
    }

    override suspend fun analyzeScreenshot(
        imageFile: File,
        samplePreset: SamplePreset?,
    ): AnalyzedScreenshot {
        val bitmap = decodeScaledBitmap(imageFile)
        try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(ANALYSIS_PROMPT)
                    },
                )
            }
            val jsonString = response.text
            if (jsonString.isNullOrBlank()) {
                throw IllegalStateException("Gemini returned an empty response.")
            }
            return parseStructuredResponse(jsonString)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Vision analysis timed out", e)
            throw IllegalStateException("Analysis timed out after 60 seconds. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Vision analysis failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Failed to analyze screenshot with Gemini.",
                e,
            )
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun decodeScaledBitmap(imageFile: File): Bitmap = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imageFile.absolutePath, bounds)

        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxSide / sampleSize > 1440) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        BitmapFactory.decodeFile(imageFile.absolutePath, decodeOptions)
            ?: throw IllegalStateException("Unable to decode screenshot image.")
    }

    private fun parseStructuredResponse(jsonString: String): AnalyzedScreenshot {
        val json = JSONObject(jsonString)

        val title = json.optString("title", "Captured Screenshot").trim()
            .ifBlank { "Captured Screenshot" }
        val categoryRaw = json.optString("category", SnapCategory.IDEAS_NOTES.displayName)
        val summary = json.optString("summary", "Extracted details from uploaded screenshot.").trim()

        val extractedValue = json.optNullableString("extracted_value")
        val dueDate = json.optNullableString("due_date")
        val dueDateIso = json.optNullableString("due_date_iso")
        val autoExpire24h = json.optBoolean("auto_expire_24h", false)

        val actionItems = buildList {
            val array = json.optJSONArray("action_items")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val item = array.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        val tags = buildList {
            val array = json.optJSONArray("tags")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val tag = array.optString(i).trim().lowercase(Locale.US)
                    if (tag.isNotEmpty()) add(tag)
                }
            }
        }

        return AnalyzedScreenshot(
            title = title,
            category = SnapCategory.fromStoredName(categoryRaw),
            summary = summary,
            extractedValue = extractedValue,
            dueDate = dueDate,
            dueDateEpochMillis = parseIsoToEpochMillis(dueDateIso),
            autoExpire24h = autoExpire24h,
            actionItems = actionItems.take(3),
            tags = tags,
            isPlaceholderResponse = false,
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key).trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private fun parseIsoToEpochMillis(isoString: String?): Long? {
        if (isoString.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            try {
                val formatter = SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                val parsed = formatter.parse(isoString)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next ISO format
            }
        }
        return null
    }

    private companion object {
        const val ANALYSIS_PROMPT = """
            Analyze this mobile screenshot and extract structured actionable metadata.
            Follow these rules strictly:
            - title: 3 to 6 concise words summarizing the screenshot.
            - category: Choose the single best fit from:
              'Tickets & Passes', 'Bills & Deadlines', 'Codes & Passwords', 'Recipes & Shopping', or 'Ideas & Notes'.
            - summary: 1 to 2 clear plain-English sentences describing what is shown.
            - extracted_value: The single most useful copyable string (PNR, confirmation code, tracking ID, Wi-Fi password, promo code, phone number, or URL), or null if none.
            - due_date: Any deadline, departure, or event date/time formatted cleanly like 'Nov 30, 2026 at 5:00 PM', or null if none.
            - due_date_iso: The same date/time in ISO-8601 format ('yyyy-MM-ddTHH:mm:ss'), or null if none.
            - auto_expire_24h: true ONLY for temporary clutter like OTPs, payment confirmations, or single-use verification codes; false otherwise.
            - action_items: 1 to 3 concise actionable next steps or ingredients if applicable.
            - tags: 3 to 5 relevant lowercase keywords for search.
        """
    }
}
