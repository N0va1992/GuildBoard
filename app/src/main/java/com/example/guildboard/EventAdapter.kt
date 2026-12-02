package com.example.guildboard

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class EventAdapter(
    private var events: List<GameEvent>,
    private val onJoinClick: (GameEvent) -> Unit,
    private val onOpenChatClick: (GameEvent) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivThumb: ImageView = itemView.findViewById(R.id.ivGameThumbnail)
        val tvCategory: TextView = itemView.findViewById(R.id.tvCategoryBadge)
        val tvJoinedBadge: TextView = itemView.findViewById(R.id.tvJoinedBadge)
        val tvTitle: TextView = itemView.findViewById(R.id.tvGameTitle)
        val tvOrganizer: TextView = itemView.findViewById(R.id.tvOrganizer)
        val tvDesc: TextView = itemView.findViewById(R.id.tvEventDescription)
        val tvDateTime: TextView = itemView.findViewById(R.id.tvEventDateTime)
        val tvAddress: TextView = itemView.findViewById(R.id.tvEventAddress)
        val tvSeats: TextView = itemView.findViewById(R.id.tvDistanceAndSeats)
        val tvSeatsLeft: TextView = itemView.findViewById(R.id.tvSeatsLeft)
        val pbSeats: ProgressBar = itemView.findViewById(R.id.pbSeats)
        val tvUserStatus: TextView = itemView.findViewById(R.id.tvUserStatus)
        val btnJoin: Button = itemView.findViewById(R.id.btnJoinEvent)
        val btnOpenChat: Button = itemView.findViewById(R.id.btnOpenChat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_event_card, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]
        val ctx = holder.itemView.context
        fun color(id: Int) = ContextCompat.getColor(ctx, id)

        // kolor i ikonka zależnie od kategorii
        val style = UiUtils.categoryStyle(event.category)
        holder.ivThumb.setImageResource(style.icon)
        holder.ivThumb.imageTintList = ColorStateList.valueOf(color(style.color))
        holder.ivThumb.backgroundTintList = ColorStateList.valueOf(color(style.container))
        holder.ivThumb.contentDescription = event.category
        holder.tvCategory.text = event.category
        UiUtils.tint(holder.tvCategory, style.container, style.color)

        holder.tvTitle.text = event.title
        holder.tvOrganizer.text = "Organizuje: ${event.organizerNick}"
        holder.tvDesc.text = event.description
        holder.tvDesc.visibility = if (event.description.isBlank()) View.GONE else View.VISIBLE
        holder.tvDateTime.text = UiUtils.formatEventDate(event.startsAt)
        holder.tvAddress.text = when {
            event.city.isBlank() -> event.address
            event.address.contains(event.city, ignoreCase = true) -> event.address
            event.address.isBlank() -> event.city
            else -> "${event.city}, ${event.address}"
        }

        // miejsca przy stole
        val max = event.maxSeats.coerceAtLeast(1)
        val taken = event.currentSeats.coerceIn(0, max)
        val free = max - taken
        holder.tvSeats.text = "$taken/$max miejsc zajętych"
        holder.pbSeats.progress = taken * 100 / max
        val isFull = free == 0
        val almostFull = !isFull && free <= 1
        val seatColor = when {
            isFull -> R.color.danger
            almostFull -> R.color.accent_gold
            else -> R.color.accent_green
        }
        holder.tvSeatsLeft.text = when {
            isFull -> "Komplet"
            free == 1 -> "Ostatnie miejsce!"
            else -> UiUtils.plural(free, "wolne", "wolne", "wolnych")
        }
        holder.tvSeatsLeft.setTextColor(color(seatColor))
        holder.pbSeats.progressTintList = ColorStateList.valueOf(color(seatColor))

        // czy user już dołączył
        if (event.isJoined) {
            holder.tvJoinedBadge.visibility = View.VISIBLE
            holder.tvUserStatus.visibility = View.VISIBLE
            holder.tvUserStatus.text = "Twój status: ${event.userCommitment} • ${event.userEventRole}"
            holder.btnJoin.text = "Zmień status"
            holder.btnJoin.isEnabled = true
            styleJoinButton(holder.btnJoin, primary = false)
        } else {
            holder.tvJoinedBadge.visibility = View.GONE
            holder.tvUserStatus.visibility = View.GONE
            // brak miejsc -> można tylko obserwować (obserwator nie zajmuje miejsca)
            holder.btnJoin.text = if (isFull) "Obserwuj (brak miejsc)" else "Dołącz do stołu"
            holder.btnJoin.isEnabled = true
            styleJoinButton(holder.btnJoin, primary = !isFull)
        }

        holder.btnJoin.setOnClickListener { onJoinClick(event) }
        holder.btnOpenChat.setOnClickListener { onOpenChatClick(event) }
    }

    private fun styleJoinButton(button: Button, primary: Boolean) {
        val ctx = button.context
        val bg = if (primary) R.color.accent_gold else R.color.card_elevated
        val fg = if (primary) R.color.on_accent else R.color.text_white
        button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bg))
        button.setTextColor(ContextCompat.getColor(ctx, fg))
        button.alpha = if (button.isEnabled) 1f else 0.5f
    }

    override fun getItemCount(): Int = events.size

    fun updateEvents(newEvents: List<GameEvent>) {
        events = newEvents
        notifyDataSetChanged()
    }
}
