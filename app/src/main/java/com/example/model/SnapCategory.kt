package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.BillAccentDark
import com.example.ui.theme.BillAccentLight
import com.example.ui.theme.BillBgDark
import com.example.ui.theme.BillBgLight
import com.example.ui.theme.CodeAccentDark
import com.example.ui.theme.CodeAccentLight
import com.example.ui.theme.CodeBgDark
import com.example.ui.theme.CodeBgLight
import com.example.ui.theme.IdeaAccentDark
import com.example.ui.theme.IdeaAccentLight
import com.example.ui.theme.IdeaBgDark
import com.example.ui.theme.IdeaBgLight
import com.example.ui.theme.RecipeAccentDark
import com.example.ui.theme.RecipeAccentLight
import com.example.ui.theme.RecipeBgDark
import com.example.ui.theme.RecipeBgLight
import com.example.ui.theme.TicketAccentDark
import com.example.ui.theme.TicketAccentLight
import com.example.ui.theme.TicketBgDark
import com.example.ui.theme.TicketBgLight

enum class SnapCategory(
    val displayName: String,
    val icon: ImageVector,
) {
    TICKETS_PASSES(
        displayName = "Tickets & Passes",
        icon = Icons.Rounded.ConfirmationNumber,
    ),
    BILLS_DEADLINES(
        displayName = "Bills & Deadlines",
        icon = Icons.Rounded.ReceiptLong,
    ),
    CODES_PASSWORDS(
        displayName = "Codes & Passwords",
        icon = Icons.Rounded.Password,
    ),
    RECIPES_SHOPPING(
        displayName = "Recipes & Shopping",
        icon = Icons.Rounded.ShoppingBag,
    ),
    IDEAS_NOTES(
        displayName = "Ideas & Notes",
        icon = Icons.Rounded.Lightbulb,
    );

    fun badgeColors(isDark: Boolean): Pair<Color, Color> = when (this) {
        TICKETS_PASSES -> if (isDark) TicketBgDark to TicketAccentDark else TicketBgLight to TicketAccentLight
        BILLS_DEADLINES -> if (isDark) BillBgDark to BillAccentDark else BillBgLight to BillAccentLight
        CODES_PASSWORDS -> if (isDark) CodeBgDark to CodeAccentDark else CodeBgLight to CodeAccentLight
        RECIPES_SHOPPING -> if (isDark) RecipeBgDark to RecipeAccentDark else RecipeBgLight to RecipeAccentLight
        IDEAS_NOTES -> if (isDark) IdeaBgDark to IdeaAccentDark else IdeaBgLight to IdeaAccentLight
    }

    companion object {
        fun fromStoredName(raw: String): SnapCategory =
            entries.firstOrNull { it.name == raw || it.displayName.equals(raw, ignoreCase = true) }
                ?: IDEAS_NOTES
    }
}
