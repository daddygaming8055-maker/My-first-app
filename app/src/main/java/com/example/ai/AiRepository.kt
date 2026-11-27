package com.example.ai

import androidx.annotation.DrawableRes
import com.example.R
import com.example.model.AnalyzedScreenshot
import java.io.File

enum class SamplePreset(
    val key: String,
    val label: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int,
) {
    BOARDING_PASS(
        key = "boarding_pass",
        label = "IndiGo Flight Boarding Pass",
        subtitle = "Tickets & Passes · PNR + Gate reminder",
        drawableRes = R.drawable.img_sample_boarding_pass,
    ),
    ELECTRICITY_BILL(
        key = "electricity_bill",
        label = "Electricity Bill Due Notice",
        subtitle = "Bills & Deadlines · Account ID + Due date",
        drawableRes = R.drawable.img_sample_electricity_bill,
    ),
    WIFI_AND_OTP(
        key = "wifi_otp",
        label = "Roastery Guest Wi-Fi & Code",
        subtitle = "Codes & Passwords · 24h auto-expire",
        drawableRes = R.drawable.img_sample_wifi_code,
    ),
}

interface AiRepository {
    suspend fun analyzeScreenshot(
        imageFile: File,
        samplePreset: SamplePreset? = null,
    ): AnalyzedScreenshot
}
