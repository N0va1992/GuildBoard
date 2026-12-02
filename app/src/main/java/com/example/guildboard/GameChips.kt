package com.example.guildboard

import android.content.res.ColorStateList
import android.util.TypedValue
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

// tytuły gier jako chipy (karta gracza i profil)
object GameChips {

    fun fill(group: ChipGroup, games: List<String>, maxVisible: Int = Int.MAX_VALUE) {
        group.removeAllViews()
        val visible = games.take(maxVisible)
        visible.forEach { group.addView(makeChip(group, it)) }
        val hidden = games.size - visible.size
        if (hidden > 0) group.addView(makeChip(group, "+$hidden", muted = true))
    }

    private fun makeChip(group: ChipGroup, label: String, muted: Boolean = false): Chip {
        val ctx = group.context
        return Chip(ctx).apply {
            text = label
            isClickable = false
            isCheckable = false
            setEnsureMinTouchTargetSize(false)
            chipMinHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 28f, resources.displayMetrics)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_elevated))
            chipStrokeWidth = 0f
            setTextColor(ContextCompat.getColor(ctx, if (muted) R.color.text_muted else R.color.text_white))
            if (!muted) {
                chipIcon = ContextCompat.getDrawable(ctx, R.drawable.ic_games_small)
                chipIconTint = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.accent_gold))
                chipIconSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 14f, resources.displayMetrics)
                iconStartPadding = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6f, resources.displayMetrics)
            }
        }
    }
}
