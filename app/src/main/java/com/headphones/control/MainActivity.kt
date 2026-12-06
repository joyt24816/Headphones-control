package com.headphones.control

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private lateinit var deviceList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var audioManager: AudioManager
    private lateinit var deviceCount: TextView

    private val ink = Color.rgb(25, 28, 40)
    private val muted = Color.rgb(126, 132, 147)
    private val purple = Color.rgb(104, 89, 232)
    private val page = Color.rgb(246, 247, 251)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        buildScreen()
        refreshDevices()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setFillViewport(true)
            setBackgroundColor(page)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(root)
        setContentView(scroll)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = column()
        heading.addView(label("SOUND SPACE", 11f, purple, true))
        heading.addView(label("Headphones", 27f, ink, true))
        heading.addView(label("Your audio, your way.", 13f, muted))
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(ink)
            background = rounded(Color.WHITE, 18)
            setPadding(dp(13), dp(10), dp(13), dp(10))
            setOnClickListener { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        }
        top.addView(settings)
        root.addView(top, match().apply { bottomMargin = dp(22) })

        val hero = column().apply {
            background = rounded(0xFF191B2C.toInt(), 26)
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        val heroTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heroText = column()
        heroText.addView(label("NOW CONNECTING", 10f, 0xFFB9B5FF.toInt(), true))
        heroText.addView(label("Your headphones", 20f, Color.WHITE, true).apply { setPadding(0, dp(5), 0, dp(5)) })
        statusText = label("Checking Bluetooth…", 12f, 0xFFD0D0DC.toInt())
        heroText.addView(statusText)
        heroTop.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        val headphone = ImageView(this).apply {
            setImageResource(com.headphones.control.R.drawable.ic_headphones_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        heroTop.addView(headphone, LinearLayout.LayoutParams(dp(86), dp(86)))
        hero.addView(heroTop)
        val connect = button("CONNECT DEVICE", purple) {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
        hero.addView(connect, match().apply { topMargin = dp(18) })
        root.addView(hero, match().apply { bottomMargin = dp(24) })

        section(root, "Quick controls", "Adjust your listening")
        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quick.addView(infoCard("◉", "Battery", "Not available", 0xFFECEAFF.toInt()), LinearLayout.LayoutParams(0, dp(112), 1f).apply { marginEnd = dp(8) })
        quick.addView(infoCard("♫", "Connection", "Bluetooth", 0xFFE4F5EF.toInt()), LinearLayout.LayoutParams(0, dp(112), 1f).apply { marginStart = dp(8) })
        root.addView(quick, match().apply { bottomMargin = dp(22) })

        section(root, "Sound control", "System media volume")
        val volumeCard = column().apply {
            background = rounded(Color.WHITE, 22)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val volumeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        volumeRow.addView(label("Media volume", 15f, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        val volumeValue = label("", 13f, purple, true)
        volumeRow.addView(volumeValue)
        volumeCard.addView(volumeRow)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val seek = SeekBar(this).apply {
            max = maxVolume
            progress = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    volumeValue.text = "${if (maxVolume == 0) 0 else value * 100 / maxVolume}%"
                    if (fromUser) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        volumeValue.text = "${if (maxVolume == 0) 0 else seek.progress * 100 / maxVolume}%"
        volumeCard.addView(seek, match())
        root.addView(volumeCard, match().apply { bottomMargin = dp(22) })

        section(root, "Listening modes", "Availability depends on your headphone model")
        val modes = column().apply {
            background = rounded(Color.WHITE, 22)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        listOf("Noise cancelling", "Transparency", "Equalizer presets").forEachIndexed { index, name ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, dp(12)) }
            val icon = listOf("◉", "◎", "≋")[index]
            line.addView(label(icon, 22f, purple, true), LinearLayout.LayoutParams(dp(42), dp(42)))
            val texts = column()
            texts.addView(label(name, 14f, ink, true))
            texts.addView(label("Requires manufacturer support", 11f, muted))
            line.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            line.addView(label("Unavailable", 10f, muted, true))
            modes.addView(line)
            if (index < 2) modes.addView(View(this).apply { setBackgroundColor(0xFFF0F1F5.toInt()) }, LinearLayout.LayoutParams(-1, dp(1)))
        }
        root.addView(modes, match().apply { bottomMargin = dp(22) })

        section(root, "My devices", "Paired Bluetooth devices")
        val devicesCard = column().apply {
            background = rounded(Color.WHITE, 22)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val deviceHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        deviceHeader.addView(label("Saved devices", 15f, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        deviceCount = label("0 devices", 11f, muted)
        deviceHeader.addView(deviceCount)
        devicesCard.addView(deviceHeader)
        deviceList = column().apply { setPadding(0, dp(12), 0, 0) }
        devicesCard.addView(deviceList)
        val refresh = button("Refresh devices", 0xFFECEAFF.toInt()) { refreshDevices() }.apply { setTextColor(purple) }
        devicesCard.addView(refresh, match().apply { topMargin = dp(12) })
        root.addView(devicesCard, match())

        root.addView(label("Made for better listening", 11f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        }, match())
    }

    private fun section(root: LinearLayout, title: String, subtitle: String) {
        val block = column()
        block.addView(label(title, 19f, ink, true))
        block.addView(label(subtitle, 12f, muted).apply { setPadding(0, dp(3), 0, dp(12)) })
        root.addView(block)
    }

    private fun infoCard(symbol: String, title: String, value: String, tint: Int): View {
        val card = column().apply {
            background = rounded(Color.WHITE, 20)
            setPadding(dp(14), dp(12), dp(12), dp(12))
        }
        card.addView(label(symbol, 20f, purple, true))
        card.addView(label(title, 12f, muted).apply { setPadding(0, dp(5), 0, 0) })
        card.addView(label(value, 14f, ink, true))
        return card
    }

    private fun refreshDevices() {
        if (!::deviceList.isInitialized) return
        deviceList.removeAllViews()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            statusText.text = "Bluetooth is not supported on this phone"
            deviceCount.text = "Unavailable"
            addMessage("This phone does not support Bluetooth.")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 100)
            statusText.text = "Allow Bluetooth permission to continue"
            deviceCount.text = "Permission needed"
            return
        }
        try {
            if (!adapter.isEnabled) {
                statusText.text = "Bluetooth is turned off"
                deviceCount.text = "Bluetooth off"
                addMessage("Turn on Bluetooth, then refresh to see your paired headphones.")
                return
            }
            val devices = adapter.bondedDevices.sortedBy { it.name ?: it.address }
            statusText.text = if (devices.isEmpty()) "No headphones connected yet" else "Bluetooth is ready · ${devices.size} paired"
            deviceCount.text = "${devices.size} devices"
            if (devices.isEmpty()) {
                addMessage("No paired devices yet. Tap Connect Device above to pair your headphones.")
            } else {
                devices.forEach { device ->
                    val item = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        background = rounded(0xFFF7F7FB.toInt(), 14)
                    }
                    item.addView(label("♫", 22f, purple, true), LinearLayout.LayoutParams(dp(42), dp(42)))
                    val details = column()
                    details.addView(label(device.name ?: "Bluetooth device", 14f, ink, true))
                    details.addView(label(device.address, 10f, muted))
                    item.addView(details)
                    deviceList.addView(item, match().apply { bottomMargin = dp(8) })
                }
            }
        } catch (_: SecurityException) {
            statusText.text = "Bluetooth permission is required"
            deviceCount.text = "Permission needed"
            Toast.makeText(this, "Please allow Bluetooth permission", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addMessage(message: String) {
        deviceList.addView(label(message, 12f, muted).apply { setPadding(dp(4), dp(10), dp(4), dp(10)) })
    }

    private fun button(text: String, color: Int, action: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (color == purple) Color.WHITE else purple)
            background = rounded(color, 14)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            stateListAnimator = null
            setOnClickListener { action() }
        }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) refreshDevices()
    }
}
