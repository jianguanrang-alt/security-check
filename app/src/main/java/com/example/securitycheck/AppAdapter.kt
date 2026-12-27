package com.example.securitycheck

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val apps: List<AppInfo>
) : RecyclerView.Adapter<AppAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val name: TextView = view.findViewById(R.id.appName)
        val pkg: TextView = view.findViewById(R.id.appPackage)
        val tags: LinearLayout = view.findViewById(R.id.tagContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = apps.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = apps[position]
        holder.name.text = app.name
        holder.pkg.text = app.packageName
        holder.icon.setImageDrawable(app.icon)

        holder.tags.removeAllViews()
        app.sensitiveTags.forEach { tag ->
            holder.tags.addView(buildTag(holder, tag))
        }
        if (app.sensitiveTags.isEmpty()) {
            holder.tags.addView(buildTag(holder, "无敏感权限", muted = true))
        }
    }

    private fun buildTag(holder: VH, text: String, muted: Boolean = false): TextView {
        val ctx = holder.itemView.context
        val pad = (10 * ctx.resources.displayMetrics.density).toInt()
        val tv = TextView(ctx)
        tv.text = text
        tv.textSize = 11f
        tv.setPadding(pad, pad / 2, pad, pad / 2)
        tv.setTextColor(if (muted) 0xFF6B8299.toInt() else 0xFF38BDF8.toInt())
        tv.setBackgroundColor(if (muted) 0xFF213044.toInt() else 0x1F38BDF8)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.marginEnd = (8 * ctx.resources.displayMetrics.density).toInt()
        tv.layoutParams = lp
        return tv
    }
}
