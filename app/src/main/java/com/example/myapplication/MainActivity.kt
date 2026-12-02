package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var switchFilter: Switch
    private lateinit var seekIntensity: SeekBar
    private lateinit var seekBrightness: SeekBar
    private lateinit var txtIntensity: TextView
    private lateinit var txtBrightness: TextView
    private lateinit var btnTimer: Button
    private lateinit var btnSettings: Button

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.myapplication.SYNC_UI") {
                if (intent.hasExtra("enabled")) {
                    switchFilter.isChecked = intent.getBooleanExtra("enabled", false)
                }
                if (intent.hasExtra("brightness")) {
                    val brightness = intent.getIntExtra("brightness", 50)
                    seekBrightness.progress = brightness
                    txtBrightness.text = "Brightness : $brightness %"
                }
                if (intent.hasExtra("intensity")) {
                    val intensity = intent.getIntExtra("intensity", 25)
                    seekIntensity.progress = intensity
                    txtIntensity.text = "Intensity : $intensity %"
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchFilter = findViewById(R.id.switchFilter)
        seekIntensity = findViewById(R.id.seekIntensity)
        seekBrightness = findViewById(R.id.seekBrightness)
        txtIntensity = findViewById(R.id.txtIntensity)
        txtBrightness = findViewById(R.id.txtBrightness)
        btnTimer = findViewById(R.id.btnTimer)
        btnSettings = findViewById(R.id.btnSettings)

        val syncFilter = IntentFilter("com.example.myapplication.SYNC_UI")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(syncReceiver, syncFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(syncReceiver, syncFilter)
        }

        switchFilter.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (isAccessibilityServiceEnabled()) {
                    updateFilter(true)
                } else {
                    switchFilter.isChecked = false
                    requestAccessibilityPermission()
                }
            } else {
                updateFilter(false)
            }
        }

        seekIntensity.max = 100
        seekIntensity.progress = 25
        seekIntensity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                txtIntensity.text = "Intensity : $progress %"
                if (switchFilter.isChecked) updateFilter(true)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekBrightness.max = 100
        seekBrightness.progress = 50
        seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                txtBrightness.text = "Brightness : $progress %"
                if (switchFilter.isChecked) updateFilter(true)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnTimer.setOnClickListener {
            Toast.makeText(this, "Timer Feature Coming Soon", Toast.LENGTH_SHORT).show()
        }

        btnSettings.setOnClickListener {
            Toast.makeText(this, "Settings Coming Soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateFilter(isEnabled: Boolean) {
        val intent = Intent("com.example.myapplication.UPDATE_FILTER")
        intent.setPackage(packageName)
        intent.putExtra("enabled", isEnabled)
        intent.putExtra("intensity", seekIntensity.progress)
        intent.putExtra("brightness", seekBrightness.progress)
        sendBroadcast(intent)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        if (enabledServices != null) {
            colonSplitter.setString(enabledServices)
            while (colonSplitter.hasNext()) {
                val componentName = colonSplitter.next()
                if (componentName.contains(packageName) && componentName.contains("BlueLightAccessibilityService")) {
                    return true
                }
            }
        }
        return false
    }

    private fun requestAccessibilityPermission() {
        AlertDialog.Builder(this)
            .setTitle("Accessibility Access Needed")
            .setMessage("To dim full display screen (including status bar and navigation bar), please turn ON 'Blue Light Filter' in Accessibility Settings.\n\nNote for Android 13+: If setting is grayed out, go to App Info -> tap top-right 3 dots -> tap 'Allow restricted settings'.")
            .setPositiveButton("Open Settings") { _, _ ->
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (!isAccessibilityServiceEnabled()) {
            switchFilter.isChecked = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(syncReceiver)
    }
}
