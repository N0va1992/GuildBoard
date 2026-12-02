package com.example.guildboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GuildMemberAdapter(
    private var members: List<GuildMember>,
    private val currentUserRole: String, // "OWNER", "MODERATOR", "MEMBER"
    private val currentUserId: Long,
    private val onActionClick: (GuildMember, View) -> Unit
) : RecyclerView.Adapter<GuildMemberAdapter.MemberViewHolder>() {

    class MemberViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNick: TextView = itemView.findViewById(R.id.tvMemberNick)
        val tvRoleStatus: TextView = itemView.findViewById(R.id.tvMemberRoleAndStatus)
        val btnAction: Button = itemView.findViewById(R.id.btnMemberAction)
        val tvAvatar: TextView = itemView.findViewById(R.id.tvMemberAvatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_guild_member, parent, false)
        return MemberViewHolder(view)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        val member = members[position]
        holder.tvNick.text = member.userNick

        val roleLabel = when (member.role) {
            "OWNER" -> "Właściciel"
            "MODERATOR" -> "Moderator"
            else -> "Członek"
        }

        val isPending = member.status.equals("PENDING", ignoreCase = true)
        holder.tvRoleStatus.text = if (isPending) "Prośba o dołączenie" else roleLabel
        UiUtils.tint(
            holder.tvRoleStatus,
            if (isPending) R.color.accent_gold_container else when (member.role) {
                "OWNER" -> R.color.accent_gold_container
                "MODERATOR" -> R.color.cat_board_container
                else -> R.color.card_elevated
            },
            if (isPending) R.color.accent_gold else when (member.role) {
                "OWNER" -> R.color.accent_gold
                "MODERATOR" -> R.color.cat_board
                else -> R.color.text_muted
            }
        )
        holder.tvAvatar.text = UiUtils.initials(member.userNick)

        // Weryfikacja uprawnień do przycisku opcji
        val canPerformAction = when (currentUserRole) {
            "OWNER" -> member.userId != currentUserId
            "MODERATOR" -> member.role == "MEMBER" || member.status == "PENDING"
            else -> false
        }

        if (canPerformAction) {
            holder.btnAction.visibility = View.VISIBLE
            holder.btnAction.setOnClickListener { view ->
                onActionClick(member, view)
            }
        } else {
            holder.btnAction.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = members.size

    fun updateMembers(newMembers: List<GuildMember>) {
        members = newMembers
        notifyDataSetChanged()
    }
}