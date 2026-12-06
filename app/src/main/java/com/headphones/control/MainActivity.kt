package com.headphones.control

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private lateinit var deviceList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var audioManager: AudioManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        buildScreen()
        refreshDevices()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF7F8FA.toInt())
        }

        val title = TextView(this).apply {
            text = "Headphones Control"
            textSize = 26f
            setTextColor(0xFF17191C.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())

        statusText = TextView(this).apply {
            text = "Manage your Bluetooth headphones"
            textSize = 14f
            setTextColor(0xFF626A73.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 22)
        }
        root.addView(statusText, matchWrap())

        val connectButton = Button(this).apply {
            text = "Open Bluetooth settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        }
        root.addView(connectButton, matchWrap())

        val volumeTitle = TextView(this).apply {
            text = "Media volume"
            textSize = 18f
            setTextColor(0xFF17191C.toInt())
            setPadding(0, 26, 0, 8)
        }
        root.addView(volumeTitle, matchWrap())

        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val volume = SeekBar(this).apply {
            max = maxVolume
            progress = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(volume, matchWrap())

        val devicesTitle = TextView(this).apply {
            text = "Paired devices"
            textSize = 18f
            setTextColor(0xFF17191C.toInt())
            setPadding(0, 26, 0, 8)
        }
        root.addView(devicesTitle, matchWrap())

        deviceList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(deviceList, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val refresh = Button(this).apply {
            text = "Refresh devices"
            setOnClickListener { refreshDevices() }
        }
        root.addView(refresh, matchWrap())
        setContentView(root)
    }

    private fun refreshDevices() {
        deviceList.removeAllViews()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            statusText.text = "Bluetooth is not supported on this device"
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 100)
            statusText.text = "Allow Bluetooth permission to show paired devices"
            return
        }

        try {
            if (!adapter.isEnabled) {
                statusText.text = "Bluetooth is turned off"
                addMessage("Turn on Bluetooth to see your headphones.")
                return
            }

            val devices = adapter.bondedDevices
            statusText.text = "${devices.size} paired device(s)"
            if (devices.isEmpty()) {
                addMessage("No paired devices yet. Open Bluetooth settings and pair your headphones.")
            } else {
                devices.sortedBy { it.name ?: it.address }.forEach { device ->
                    val item = TextView(this).apply {
                        text = "🎧  ${device.name ?: "Bluetooth device"}\n      ${device.address}"
                        textSize = 15f
                        setTextColor(0xFF20252B.toInt())
                        setPadding(16, 14, 16, 14)
                        setBackgroundColor(0xFFFFFFFF.toInt())
                    }
                    val params = matchWrap().apply { bottomMargin = 10 }
                    deviceList.addView(item, params)
                }
            }
        } catch (_: SecurityException) {
            statusText.text = "Bluetooth permission is required"
            Toast.makeText(this, "Please allow Bluetooth permission", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addMessage(message: String) {
        deviceList.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFF626A73.toInt())
            setPadding(8, 12, 8, 12)
        }, matchWrap())
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) refreshDevices()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
