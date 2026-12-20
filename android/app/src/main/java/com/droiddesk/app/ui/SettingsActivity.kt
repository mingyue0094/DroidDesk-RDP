package com.droiddesk.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.droiddesk.app.BuildConfig
import com.droiddesk.app.databinding.ActivitySettingsBinding
import com.droiddesk.app.model.ProfileStore
import com.freerdp.freerdpcore.services.LibFreeRDP

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.swClipboard.isChecked = ProfileStore.clipboardEnabled(this)
        binding.swKeepAwake.isChecked = ProfileStore.keepAwake(this)
        binding.swShowStats.isChecked = ProfileStore.showStats(this)
        binding.swInvertScroll.isChecked = ProfileStore.invertScroll(this)
        binding.swPhysLayout.isChecked = ProfileStore.physicalDeviceLayout(this)

        binding.swClipboard.setOnCheckedChangeListener { _, v -> ProfileStore.setClipboardEnabled(this, v) }
        binding.swKeepAwake.setOnCheckedChangeListener { _, v -> ProfileStore.setKeepAwake(this, v) }
        binding.swShowStats.setOnCheckedChangeListener { _, v -> ProfileStore.setShowStats(this, v) }
        binding.swInvertScroll.setOnCheckedChangeListener { _, v -> ProfileStore.setInvertScroll(this, v) }
        binding.swPhysLayout.setOnCheckedChangeListener { _, v -> ProfileStore.setPhysicalDeviceLayout(this, v) }

        var about = "远程桌面（DroidDesk RDP）v${BuildConfig.VERSION_NAME}\n"
        about += "远程桌面协议引擎：FreeRDP " + (if (LibFreeRDP.isLoaded() && LibFreeRDP.getVersion().isNotBlank()) LibFreeRDP.getVersion() else "3.35") + "\n"
        about += "原生引擎状态：" + if (LibFreeRDP.isLoaded()) "已加载" else "未加载"
        if (!LibFreeRDP.isLoaded() && !LibFreeRDP.getLoadError().isNullOrBlank()) {
            about += "\n" + LibFreeRDP.getLoadError()
        }
        binding.tvAbout.text = about
    }
}