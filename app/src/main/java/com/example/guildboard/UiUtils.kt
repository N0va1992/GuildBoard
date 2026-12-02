package com.example.guildboard

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale

// funkcje do UI używane na kilku ekranach
object UiUtils {

    data class CategoryStyle(
        @DrawableRes val icon: Int,
        @ColorRes val color: Int,
        @ColorRes val container: Int
    )

    fun categoryStyle(category: String): CategoryStyle = when {
        category.contains("RPG", ignoreCase = true) ->
            CategoryStyle(R.drawable.ic_sword, R.color.cat_rpg, R.color.cat_rpg_container)
        category.contains("Turniej", ignoreCase = true) ->
            CategoryStyle(R.drawable.ic_trophy, R.color.cat_tournament, R.color.cat_tournament_container)
        else ->
            CategoryStyle(R.drawable.ic_dice, R.color.cat_board, R.color.cat_board_container)
    }

    // np. Jan_Gracz -> JG
    fun initials(name: String): String {
        val parts = name.split('_', ' ', '-', '.').filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0][0]}${parts[1][0]}"
            name.length >= 2 -> name.substring(0, 2)
            name.isNotEmpty() -> name
            else -> "?"
        }.uppercase()
    }

    private val polish = Locale.forLanguageTag("pl-PL")
    private val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val outputFormat = SimpleDateFormat("EEE, d MMM • HH:mm", polish)

    // 2023-10-20 18:00 -> pt., 20 paź • 18:00 (jak się nie da sparsować, zwraca to co dostało)
    fun formatEventDate(raw: String): String = try {
        inputFormat.parse(raw)?.let { outputFormat.format(it) } ?: raw
    } catch (_: Exception) {
        raw
    }

    // odmiana: 1 gracz, 2 gracze, 5 graczy, 22 gracze
    fun plural(n: Int, one: String, few: String, many: String): String {
        val word = when {
            n == 1 -> one
            n % 10 in 2..4 && n % 100 !in 12..14 -> few
            else -> many
        }
        return "$n $word"
    }

    fun members(n: Int) = plural(n, "członek", "członkowie", "członków")

    // zaznaczona / niezaznaczona zakładka (sekcje gildii)
    fun styleTabChip(chip: TextView, selected: Boolean) {
        val ctx = chip.context
        chip.backgroundTintList = null
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_chip_selected)
            chip.setTextColor(ContextCompat.getColor(ctx, R.color.on_accent))
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip)
            chip.setTextColor(ContextCompat.getColor(ctx, R.color.text_white))
        }
    }

    fun tint(view: TextView, @ColorRes bg: Int, @ColorRes fg: Int) {
        val ctx = view.context
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bg))
        view.setTextColor(ContextCompat.getColor(ctx, fg))
    }
}
