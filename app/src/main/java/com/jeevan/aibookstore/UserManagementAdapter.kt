package com.jeevan.aibookstore

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class UserManagementAdapter(
    private val users: List<Map<String, Any>>,
    private val onClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<UserManagementAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val name = v.findViewById<TextView>(R.id.userName)
        val email = v.findViewById<TextView>(R.id.userEmail)
        val role = v.findViewById<TextView>(R.id.userRole)
        val avatar = v.findViewById<TextView>(R.id.userAvatarText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_user_management, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(h: ViewHolder, p: Int) {
        val u = users[p]
        val nameStr = u["name"]?.toString() ?: "User"
        h.name.text = nameStr
        h.email.text = u["email"]?.toString() ?: ""
        h.role.text = u["role"]?.toString() ?: "Reader"
        h.avatar.text = nameStr.take(1).uppercase()

        h.itemView.setOnClickListener { onClick(u) }
    }

    override fun getItemCount() = users.size
}