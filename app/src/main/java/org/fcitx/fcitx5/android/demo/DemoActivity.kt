package org.fcitx.fcitx5.android.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.fcitx.fcitx5.android.demo.databinding.ActivityDemoBinding
import org.fcitx.fcitx5.android.sdk.FcitxImeSdk

class DemoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDemoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDemoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.setupButton.setOnClickListener {
            FcitxImeSdk.openSetup(this)
        }
        binding.settingsButton.setOnClickListener {
            FcitxImeSdk.openSettings(this)
        }
        binding.pickerButton.setOnClickListener {
            FcitxImeSdk.showPicker()
        }
        binding.refreshButton.setOnClickListener {
            refreshStatus()
        }

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        binding.statusText.text = getString(
            R.string.demo_status,
            FcitxImeSdk.isEnabled().toString(),
            FcitxImeSdk.isSelected().toString()
        )
    }
}
