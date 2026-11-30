package com.example.guildboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup

class PlayerAdapter(
    private var players: List<PlayerProfile>,
    private val onInviteClick: (PlayerProfile) -> Unit
) : RecyclerView.Adapter<PlayerAdapter.PlayerViewHolder>() {

    class PlayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvAvatar: TextView = itemView.findViewById(R.id.tvPlayerInitials)
        val tvNick: TextView = itemView.findViewById(R.id.tvPlayerNick)
        val tvRole: TextView = itemView.findViewById(R.id.tvPlayerRole)
        val tvDistance: TextView = itemView.findViewById(R.id.tvPlayerDistance)
        val tvOwnedGames: TextView = itemView.findViewById(R.id.tvPlayerOwnedGames)
        val cgGames: ChipGroup = itemView.findViewById(R.id.cgPlayerGames)
        val btnInvite: Button = itemView.findViewById(R.id.btnInvitePlayer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlayerViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_player_card, parent, false)
        return PlayerViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlayerViewHolder, position: Int) {
        val player = players[position]
        holder.tvAvatar.text = UiUtils.initials(player.nickname)
        holder.tvNick.text = player.nickname
        holder.tvRole.text = player.roleAndLevel
        val isOrganizer = player.roleAndLevel.contains("Organizator", ignoreCase = true)
        UiUtils.tint(
            holder.tvRole,
            if (isOrganizer) R.color.accent_gold_container else R.color.card_elevated,
            if (isOrganizer) R.color.accent_gold else R.color.text_muted
        )
        holder.tvDistance.text = player.distanceText

        val games = parseGames(player.ownedGamesText)
        GameChips.fill(holder.cgGames, games, maxVisible = 4)
        holder.cgGames.visibility = if (games.isEmpty()) View.GONE else View.VISIBLE
        holder.tvOwnedGames.visibility = if (games.isEmpty()) View.VISIBLE else View.GONE
        holder.tvOwnedGames.text = "Nie podał jeszcze swoich gier"

        holder.btnInvite.setOnClickListener { onInviteClick(player) }
    }

    private fun parseGames(text: String): List<String> {
        if (text.isBlank() || text.startsWith("Brak")) return emptyList()
        return text.removePrefix("Posiadam:").split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    override fun getItemCount(): Int = players.size

    fun updatePlayers(newPlayers: List<PlayerProfile>) {
        players = newPlayers
        notifyDataSetChanged()
    }
}
