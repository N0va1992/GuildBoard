package com.example.guildboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// dymki: moje po prawej, cudze po lewej, systemowe na środku
class ChatAdapter(
    private val messages: MutableList<ChatMessage>,
    private val currentUserNick: String? = null
) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    companion object {
        private const val TYPE_OTHER = 0
        private const val TYPE_ME = 1
        private const val TYPE_SYSTEM = 2
    }

    class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvSender: TextView = itemView.findViewById(R.id.tvMessageSender)
        val tvTime: TextView = itemView.findViewById(R.id.tvMessageTime)
        val tvText: TextView = itemView.findViewById(R.id.tvMessageText)
        val tvAvatar: TextView? = itemView.findViewById(R.id.tvMessageAvatar)
    }

    override fun getItemViewType(position: Int): Int {
        val msg = messages[position]
        return when {
            msg.isSystem -> TYPE_SYSTEM
            currentUserNick != null && msg.senderName == currentUserNick -> TYPE_ME
            else -> TYPE_OTHER
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val layout = when (viewType) {
            TYPE_ME -> R.layout.item_chat_message_me
            TYPE_SYSTEM -> R.layout.item_chat_system
            else -> R.layout.item_chat_message
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val msg = messages[position]
        holder.tvSender.text = msg.senderName
        holder.tvTime.text = msg.time
        holder.tvText.text = msg.messageText

        // jak ktoś pisze kilka wiadomości pod rząd to nick i avatar tylko przy pierwszej
        val previous = messages.getOrNull(position - 1)
        val continued = previous != null && !previous.isSystem && previous.senderName == msg.senderName
        if (getItemViewType(position) == TYPE_OTHER) {
            holder.tvSender.visibility = if (continued) View.GONE else View.VISIBLE
            holder.tvAvatar?.text = UiUtils.initials(msg.senderName)
            holder.tvAvatar?.visibility = if (continued) View.INVISIBLE else View.VISIBLE
        }
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(msg: ChatMessage) {
        messages.add(msg)
        notifyItemInserted(messages.size - 1)
    }
}
