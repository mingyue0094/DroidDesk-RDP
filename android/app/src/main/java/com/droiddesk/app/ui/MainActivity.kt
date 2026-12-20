package com.droiddesk.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.droiddesk.app.R
import com.droiddesk.app.databinding.ActivityMainBinding
import com.droiddesk.app.databinding.ItemPcBinding
import com.droiddesk.app.model.PcProfile
import com.droiddesk.app.model.ProfileStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: PcAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = PcAdapter(
            onClick = { p -> startActivity(SessionActivity.intent(this, p.id)) },
            onMore = { anchor, p -> showItemMenu(anchor, p) }
        )
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        binding.fabAdd.setOnClickListener { startActivity(Intent(this, AddEditActivity::class.java)) }
        binding.btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        binding.btnHelp.setOnClickListener { HelpDialog.show(this) }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        val list = ProfileStore.loadProfiles(this).sortedByDescending { it.lastConnected }
        adapter.submit(list)
        binding.emptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun showItemMenu(anchor: View, p: PcProfile) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "连接")
        popup.menu.add(0, 2, 1, "编辑")
        popup.menu.add(0, 3, 2, "复制一份")
        popup.menu.add(0, 4, 3, "删除")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> startActivity(SessionActivity.intent(this, p.id))
                2 -> {
                    val i = Intent(this, AddEditActivity::class.java)
                    i.putExtra(AddEditActivity.EXTRA_PROFILE_ID, p.id)
                    startActivity(i)
                }
                3 -> {
                    val copy = p.copy(id = ProfileStore.newId(), name = (p.name.ifBlank { p.host }) + " 副本", lastConnected = 0L)
                    ProfileStore.addOrUpdate(this, copy)
                    reload()
                    Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show()
                }
                4 -> confirmDelete(p)
            }
            true
        }
        popup.show()
    }

    private fun confirmDelete(p: PcProfile) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("删除电脑")
            .setMessage("确定删除“${p.name.ifBlank { p.host }}”吗？保存的密码也会一并删除。")
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                ProfileStore.delete(this, p.id)
                reload()
            }
            .show()
    }

    private class PcAdapter(
        private val onClick: (PcProfile) -> Unit,
        private val onMore: (View, PcProfile) -> Unit
    ) : RecyclerView.Adapter<PcAdapter.VH>() {

        private val items = mutableListOf<PcProfile>()
        private val fmt = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)

        fun submit(list: List<PcProfile>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        class VH(val b: ItemPcBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemPcBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val p = items[position]
            val b = holder.b
            b.tvName.text = p.name.ifBlank { p.host }
            val user = if (p.username.isNotBlank()) " · ${p.username}" else ""
            val last = if (p.lastConnected > 0) " · 上次 ${fmt.format(Date(p.lastConnected))}" else ""
            b.tvAddress.text = "${p.host}:${p.port}$user$last"
            b.root.setOnClickListener { onClick(p) }
            b.btnMore.setOnClickListener { onMore(it, p) }
        }
    }
}