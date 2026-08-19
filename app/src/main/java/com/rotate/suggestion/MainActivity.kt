package com.rotate.suggestion

import android.content.Context
import android.content.Intent

import android.graphics.Color
import android.app.NotificationManager
import android.os.Build
import android.os.SystemClock
import java.util.Locale
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
        const val PREF_LANG = "ui_language"
        const val PREF_THEME = "ui_theme"
        const val PREF_AUTO_START = "auto_start_enabled"
    }

    private lateinit var tvBatteryStatusDetail: TextView
    private lateinit var tvOverlayStatus: TextView
    private lateinit var tvWriteSettingsStatus: TextView
    private lateinit var tvDurationValue: TextView
    private lateinit var btnEnableService: Button
    private lateinit var btnEnableOverlay: Button
    private lateinit var btnWriteSettings: Button
    private lateinit var btnStopService: Button
    private lateinit var btnDisableBatteryOpt: Button
    private lateinit var seekDuration: SeekBar
    private lateinit var adbInfoCard: com.google.android.material.card.MaterialCardView
    private lateinit var colorPreview: View
    private lateinit var btnColorPicker: Button
    private lateinit var bgPreview: View
    private lateinit var btnBgColorPicker: Button
    private lateinit var btnSizeMinus: Button
    private lateinit var btnSizePlus: Button
    private lateinit var tvSizeValue: TextView
    private lateinit var seekOpacity: SeekBar
    private lateinit var tvOpacityValue: TextView
    private lateinit var btnPaddingMinus: Button
    private lateinit var btnPaddingPlus: Button
    private lateinit var tvPaddingValue: TextView
    private lateinit var btnOffsetMinus: Button
    private lateinit var btnOffsetPlus: Button
    private lateinit var tvOffsetValue: TextView
    private lateinit var btnIconStyle: Button
    private lateinit var iconStylePreview: ImageView
    private var selectedIconStyle: Int = 0
    private lateinit var btnLanguage: Button
    private lateinit var btnTheme: Button
    private lateinit var switchAutoStart: androidx.appcompat.widget.SwitchCompat
    private lateinit var btnBlacklist: Button
    private lateinit var tvBlacklistAccessibilityStatus: TextView
    private lateinit var btnBlacklistAccessibility: Button

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            LogUtil.w(TAG, "POST_NOTIFICATIONS permission not granted")
        }
    }

 

    private var overlayVisibleDuration: Float = 1.0f
    private var selectedIconColor: Int = Color.WHITE
    private var selectedIconSize: Int = 32
    private var selectedIconOpacity: Int = 204
    private var selectedIconPadding: Int = 12
    private var selectedIconOffset: Int = 80
    private var selectedColorMix: Int = 127
    private var selectedBgColor: Int = Color.BLACK
    private var selectedBgColorMix: Int = 127
    private var lastActivityVisibilitySent = 0L
    private var lastVisibilityState = false

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val themeVal = prefs.getInt(PREF_THEME, -1)
        val langVal = prefs.getInt(PREF_LANG, -1)

        when (themeVal) {
            0 -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            1 -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        val base = if (langVal == 1) {
            val res = newBase.resources
            val config = res.configuration
            config.setLocale(Locale("ru", "RU"))
            newBase.createConfigurationContext(config)
        } else {
            newBase
        }

        super.attachBaseContext(base)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyThemeStyleFromIntent()
        super.onCreate(savedInstanceState)
        applyRestartExtras()
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        tvBatteryStatusDetail = findViewById(R.id.tvBatteryStatus)
        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        tvWriteSettingsStatus = findViewById(R.id.tvWriteSettingsStatus)
        tvDurationValue = findViewById(R.id.tvDurationValue)
        btnEnableService = findViewById(R.id.btnEnableService)
        btnEnableOverlay = findViewById(R.id.btnEnableOverlay)
        btnWriteSettings = findViewById(R.id.btnWriteSettings)
        btnStopService = findViewById(R.id.btnStopService)
        btnDisableBatteryOpt = findViewById(R.id.btnDisableBatteryOpt)
        seekDuration = findViewById(R.id.seekDuration)
        adbInfoCard = findViewById(R.id.adbInfoCard)
        colorPreview = findViewById(R.id.colorPreview)
        btnColorPicker = findViewById(R.id.btnColorPicker)
        bgPreview = findViewById(R.id.bgColorPreview)
        btnBgColorPicker = findViewById(R.id.btnBgColorPicker)
        btnSizeMinus = findViewById(R.id.btnSizeMinus)
        btnSizePlus = findViewById(R.id.btnSizePlus)
        tvSizeValue = findViewById(R.id.tvSizeValue)
        seekOpacity = findViewById(R.id.seekOpacity)
        tvOpacityValue = findViewById(R.id.tvOpacityValue)
        btnPaddingMinus = findViewById(R.id.btnPaddingMinus)
        btnPaddingPlus = findViewById(R.id.btnPaddingPlus)
        tvPaddingValue = findViewById(R.id.tvPaddingValue)
        btnOffsetMinus = findViewById(R.id.btnOffsetMinus)
        btnOffsetPlus = findViewById(R.id.btnOffsetPlus)
        tvOffsetValue = findViewById(R.id.tvOffsetValue)
        btnIconStyle = findViewById(R.id.btnIconStyle)
        iconStylePreview = findViewById(R.id.iconStylePreview)
        btnLanguage = findViewById(R.id.btnLanguage)
        btnTheme = findViewById(R.id.btnTheme)
        switchAutoStart = findViewById(R.id.switchAutoStart)
        btnBlacklist = findViewById(R.id.btnBlacklist)
        tvBlacklistAccessibilityStatus = findViewById(R.id.tvBlacklistAccessibilityStatus)
        btnBlacklistAccessibility = findViewById(R.id.btnBlacklistAccessibility)

        overlayVisibleDuration = prefs.getInt("overlay_visible_duration", 10) / 10f
        tvDurationValue.text = String.format("%.1f", overlayVisibleDuration)
        seekDuration.progress = (overlayVisibleDuration * 10 - 5).toInt()

        loadAppearanceSettings()
        updateColorPreview()
        updateIconStylePreview()

        checkOverlayPermission()
        checkWriteSettingsPermission()
        checkBatteryOptimization()
        checkBlacklistAccessibilityPermission()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        updateEnableButtonColor()

        btnEnableService.setOnClickListener {
            startAllServices()
        }

        btnEnableOverlay.setOnClickListener {
            openOverlaySettings()
        }

        btnWriteSettings.setOnClickListener {
            requestWriteSettingsPermission()
        }

        btnDisableBatteryOpt.setOnClickListener {
            openBatteryOptimizationSettings()
        }

        btnBlacklist.setOnClickListener {
            openBlacklist()
        }

        btnBlacklistAccessibility.setOnClickListener {
            openBlacklistAccessibilitySettings()
        }

        btnStopService.setOnClickListener {
            stopAllServices()
        }

  

        btnColorPicker.setOnClickListener {
            showColorPickerDialog(isBg = false)
        }

        btnBgColorPicker.setOnClickListener {
            showColorPickerDialog(isBg = true)
        }

        btnSizeMinus.setOnClickListener {
            if (selectedIconSize > 16) {
                selectedIconSize -= 4
                tvSizeValue.text = selectedIconSize.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

        btnPaddingMinus.setOnClickListener {
            if (selectedIconPadding > 0) {
                selectedIconPadding -= 2
                tvPaddingValue.text = selectedIconPadding.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

      btnPaddingPlus.setOnClickListener {
            if (selectedIconPadding < 48) {
                selectedIconPadding += 2
                tvPaddingValue.text = selectedIconPadding.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

        btnSizePlus.setOnClickListener {
            if (selectedIconSize < 64) {
                selectedIconSize += 4
                tvSizeValue.text = selectedIconSize.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

        btnOffsetMinus.setOnClickListener {
            if (selectedIconOffset > 0) {
                selectedIconOffset -= 2
                tvOffsetValue.text = selectedIconOffset.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

        btnOffsetPlus.setOnClickListener {
            if (selectedIconOffset < 120) {
                selectedIconOffset += 2
                tvOffsetValue.text = selectedIconOffset.toString()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
        }

        btnIconStyle.setOnClickListener {
            showIconPickerDialog()
        }

        seekOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                selectedIconOpacity = progress
                val percentage = (progress * 100 / 255)
                tvOpacityValue.text = "$percentage%"
                updateColorPreview()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekDuration.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                overlayVisibleDuration = (progress + 5) / 10f
                tvDurationValue.text = String.format("%.1f", overlayVisibleDuration)
                updateOverlayVisibleDuration(overlayVisibleDuration)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        updateLanguageButtonText()
        updateThemeButtonText()

        btnLanguage.setOnClickListener {
            showLanguagePicker()
        }

        btnTheme.setOnClickListener {
            showThemePicker()
        }

        switchAutoStart.isChecked = prefs.getBoolean("auto_start_enabled", true)
        switchAutoStart.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("auto_start_enabled", isChecked).apply()
        }
    }

    private fun openBlacklist() {
        val intent = Intent(this, BlacklistActivity::class.java)
        startActivity(intent)
    }

    private fun updateLanguageButtonText() {
        val langVal = prefs.getInt(PREF_LANG, -1)
        btnLanguage.text = when (langVal) {
            -1 -> getString(R.string.language_system)
            0 -> getString(R.string.language_english)
            1 -> getString(R.string.language_russian)
            else -> getString(R.string.language_system)
        }
    }

    private fun updateThemeButtonText() {
        val themeVal = prefs.getInt(PREF_THEME, -1)
        btnTheme.text = when (themeVal) {
            -1 -> getString(R.string.theme_system)
            0 -> getString(R.string.theme_light)
            1 -> getString(R.string.theme_dark)
            else -> getString(R.string.theme_system)
        }
    }

    private fun loadAppearanceSettings() {
        selectedIconColor = prefs.getInt("overlay_icon_color", Color.WHITE)
        selectedIconSize = prefs.getInt("overlay_icon_size", 32)
        selectedIconOpacity = prefs.getInt("overlay_icon_opacity", 204)
        selectedIconPadding = prefs.getInt("overlay_icon_padding", 12)
        selectedIconOffset = prefs.getInt("overlay_icon_offset", 80)
        selectedColorMix = prefs.getInt("overlay_icon_color_mix", 127)
        selectedBgColor = prefs.getInt("overlay_bg_color", Color.BLACK)
        selectedBgColorMix = prefs.getInt("overlay_bg_color_mix", 127)
        selectedIconStyle = prefs.getInt("overlay_icon_style", 0)

        tvSizeValue.text = selectedIconSize.toString()
        tvPaddingValue.text = selectedIconPadding.toString()
        tvOffsetValue.text = selectedIconOffset.toString()
        val opacityPercentage = selectedIconOpacity * 100 / 255
        tvOpacityValue.text = "$opacityPercentage%"
        seekOpacity.progress = selectedIconOpacity
    }

    private fun saveAppearanceSettings() {
        with(prefs.edit()) {
            putInt("overlay_icon_color", selectedIconColor)
            putInt("overlay_icon_color_mix", selectedColorMix)
            putInt("overlay_icon_size", selectedIconSize)
            putInt("overlay_icon_opacity", selectedIconOpacity)
            putInt("overlay_icon_padding", selectedIconPadding)
            putInt("overlay_icon_offset", selectedIconOffset)
            putInt("overlay_icon_style", selectedIconStyle)
            putInt("overlay_bg_color", selectedBgColor)
            putInt("overlay_bg_color_mix", selectedBgColorMix)
            apply()
        }
    }

    private fun updateColorPreview() {
        val mixedColor = getColorAtMix(selectedIconColor, selectedColorMix)
        val previewColor = Color.argb(selectedIconOpacity, Color.red(mixedColor), Color.green(mixedColor), Color.blue(mixedColor))
        colorPreview.setBackgroundColor(previewColor)
        updateBgColorPreview()
    }

    private fun updateBgColorPreview() {
        val mixedBgColor = getColorAtMix(selectedBgColor, selectedBgColorMix)
        val bgPreviewColor = Color.argb(selectedIconOpacity, Color.red(mixedBgColor), Color.green(mixedBgColor), Color.blue(mixedBgColor))
        bgPreview.setBackgroundColor(bgPreviewColor)
    }

    private fun updateIconStylePreview() {
        val iconRes = when (selectedIconStyle) {
            0 -> R.drawable.ic_rotate_1
            1 -> R.drawable.ic_rotate_2
            2 -> R.drawable.ic_rotate_3
            3 -> R.drawable.ic_rotate_4
            4 -> R.drawable.ic_rotate_5
            5 -> R.drawable.ic_rotate_6
            6 -> R.drawable.ic_rotate_7
            7 -> R.drawable.ic_rotate_8
            8 -> R.drawable.ic_rotate_9
            9 -> R.drawable.ic_rotate_10
            10 -> R.drawable.ic_rotate_11
            11 -> R.drawable.ic_rotate_12
            else -> R.drawable.ic_rotate_1
        }
        iconStylePreview.setImageResource(iconRes)
        iconStylePreview.setColorFilter(android.graphics.Color.GRAY, android.graphics.PorterDuff.Mode.SRC_IN)
    }

      private fun showColorPickerDialog(isBg: Boolean) {
        val dialog = android.app.Dialog(this, getDialogThemeResId())
        dialog.setContentView(R.layout.dialog_color_picker)
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.5f)
        dialog.window?.setLayout(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val colorWheelContainer = dialog.findViewById<android.widget.FrameLayout>(R.id.colorWheelContainer)
        val colorWheel = dialog.findViewById<android.widget.ImageView>(R.id.colorWheel)
        val dialogTitle = dialog.findViewById<TextView>(R.id.dialogTitle)
        val brightnessSeek = dialog.findViewById<SeekBar>(R.id.brightnessSeek)
        val brightnessValue = dialog.findViewById<TextView>(R.id.brightnessValue)

        dialogTitle.text = if (isBg) getString(R.string.dialog_color_bg_title) else getString(R.string.dialog_color_icon_title)

        val markerView = View(this).apply {
            layoutParams = android.view.ViewGroup.LayoutParams(24, 24)
            background = android.graphics.drawable.GradientDrawable().apply {
                setCornerRadii(floatArrayOf(12f, 12f, 12f, 12f, 12f, 12f, 12f, 12f))
                setColor(android.graphics.Color.BLACK)
                setStroke(3, android.graphics.Color.WHITE)
            }
        }
        colorWheelContainer.addView(markerView)

        fun updateMarker(hue: Float, sat: Float) {
            val w = colorWheel.measuredWidth
            val h = colorWheel.measuredHeight
            if (w == 0 || h == 0) return
            val mid = w / 2f
            val radius = w / 2f
            val angle = Math.toRadians(hue.toDouble())
            val markerX = (mid + sat * Math.cos(angle) * radius - 12).toInt()
            val markerY = (mid + sat * Math.sin(angle) * radius - 12).toInt()
            markerView.layout(markerX, markerY, markerX + 24, markerY + 24)
        }

        colorWheel.post {
            val size = colorWheel.measuredWidth.coerceAtLeast(colorWheel.measuredHeight)
            if (size == 0) return@post
            val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val mid = size / 2f
            val radius = size / 2f
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val dx = x.toFloat() - mid
                    val dy = y.toFloat() - mid
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (dist <= radius) {
                        var hue = Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble())).toInt() % 360
                        if (hue < 0) hue += 360
                        val sat = (dist / radius).toFloat()
                        pixels[y * size + x] = Color.HSVToColor(floatArrayOf(hue.toFloat(), sat, 1f))
                    } else {
                        pixels[y * size + x] = 0
                    }
                }
            }
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
            colorWheel.post {
                colorWheel.setImageBitmap(bitmap)
                colorWheel.post {
                    val hsv = FloatArray(3)
                    Color.colorToHSV(if (isBg) selectedBgColor else selectedIconColor, hsv)
                    updateMarker(hsv[0], hsv[1])
                }
            }
        }

       var tempHue: Float = 0f
        var tempSat: Float = 0f
         colorWheel.setOnTouchListener { view, event ->
            val iv = view as android.widget.ImageView
            val w = iv.measuredWidth
            val h = iv.measuredHeight
            if (w == 0 || h == 0) return@setOnTouchListener false

            val mid = w / 2f
            val radius = w / 2f

            val location = IntArray(2)
            iv.getLocationOnScreen(location)
            val screenX = location[0].toFloat()
            val screenY = location[1].toFloat()

            val touchX = event.rawX - screenX
            val touchY = event.rawY - screenY
            val dx = touchX - mid
            val dy = touchY - mid
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)

            if (dist > radius) return@setOnTouchListener false

            var hue = Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble())).toInt() % 360
            if (hue < 0) hue += 360
            tempHue = hue.toFloat()
            tempSat = (dist / radius).toFloat().coerceIn(0f, 1f)

            val hsvColor = Color.HSVToColor(floatArrayOf(tempHue, tempSat, 1f))
            updateMarker(tempHue, tempSat)

            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                if (isBg) {
                    selectedBgColor = hsvColor
                } else {
                    selectedIconColor = hsvColor
                }
                updateColorPreview()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
            true
        }

        brightnessSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isBg) {
                    selectedBgColorMix = progress
                } else {
                    selectedColorMix = progress
                }
                val percentage = progress * 100 / 255
                brightnessValue.text = "$percentage%"
                updateColorPreview()
                saveAppearanceSettings()
                notifyOverlayAppearanceChange()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

 

        brightnessSeek.progress = if (isBg) selectedBgColorMix else selectedColorMix
        val brightnessPct = (if (isBg) selectedBgColorMix else selectedColorMix) * 100 / 255
        brightnessValue.text = "$brightnessPct%"

        dialog.findViewById<ImageView>(R.id.btnCloseDialog).setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            dialog.window?.decorView?.setOnTouchListener(null)
        }
        dialog.window?.decorView?.setOnTouchListener { _, _ ->
            dialog.dismiss()
            false
        }

        dialog.show()
    }

    private fun getColorAtMix(selectedColor: Int, mix: Int): Int {
        val r = if (mix <= 127) {
            (Color.red(selectedColor) * mix / 127).toInt()
        } else {
            (Color.red(selectedColor) + (255 - Color.red(selectedColor)) * (mix - 127) / 128).toInt()
        }
        val g = if (mix <= 127) {
            (Color.green(selectedColor) * mix / 127).toInt()
        } else {
            (Color.green(selectedColor) + (255 - Color.green(selectedColor)) * (mix - 127) / 128).toInt()
        }
        val b = if (mix <= 127) {
            (Color.blue(selectedColor) * mix / 127).toInt()
        } else {
            (Color.blue(selectedColor) + (255 - Color.blue(selectedColor)) * (mix - 127) / 128).toInt()
        }
        return Color.argb(255, r, g, b)
    }

    private fun showIconPickerDialog() {
        val dialog = android.app.Dialog(this, getDialogThemeResId())
        dialog.setContentView(R.layout.dialog_icon_picker)
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.5f)

        val radioStyle1 = dialog.findViewById<RadioButton>(R.id.radioStyle1)
        val radioStyle2 = dialog.findViewById<RadioButton>(R.id.radioStyle2)
        val radioStyle3 = dialog.findViewById<RadioButton>(R.id.radioStyle3)
        val radioStyle4 = dialog.findViewById<RadioButton>(R.id.radioStyle4)
        val radioStyle5 = dialog.findViewById<RadioButton>(R.id.radioStyle5)
        val radioStyle6 = dialog.findViewById<RadioButton>(R.id.radioStyle6)
        val radioStyle7 = dialog.findViewById<RadioButton>(R.id.radioStyle7)
        val radioStyle8 = dialog.findViewById<RadioButton>(R.id.radioStyle8)
        val radioStyle9 = dialog.findViewById<RadioButton>(R.id.radioStyle9)
        val radioStyle10 = dialog.findViewById<RadioButton>(R.id.radioStyle10)
        val radioStyle11 = dialog.findViewById<RadioButton>(R.id.radioStyle11)
        val radioStyle12 = dialog.findViewById<RadioButton>(R.id.radioStyle12)

        val card1 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle1)
        val card2 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle2)
        val card3 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle3)
        val card4 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle4)
        val card5 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle5)
        val card6 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle6)
        val card7 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle7)
        val card8 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle8)
        val card9 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle9)
        val card10 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle10)
        val card11 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle11)
        val card12 = dialog.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardStyle12)

        fun clearAll() {
            radioStyle1.isChecked = false
            radioStyle2.isChecked = false
            radioStyle3.isChecked = false
            radioStyle4.isChecked = false
            radioStyle5.isChecked = false
            radioStyle6.isChecked = false
            radioStyle7.isChecked = false
            radioStyle8.isChecked = false
            radioStyle9.isChecked = false
            radioStyle10.isChecked = false
            radioStyle11.isChecked = false
            radioStyle12.isChecked = false
        }

        fun selectStyle(style: Int) {
            selectedIconStyle = style
            clearAll()
            when (style) {
                0 -> radioStyle1.isChecked = true
                1 -> radioStyle2.isChecked = true
                2 -> radioStyle3.isChecked = true
                3 -> radioStyle4.isChecked = true
                4 -> radioStyle5.isChecked = true
                5 -> radioStyle6.isChecked = true
                6 -> radioStyle7.isChecked = true
                7 -> radioStyle8.isChecked = true
                8 -> radioStyle9.isChecked = true
                9 -> radioStyle10.isChecked = true
                10 -> radioStyle11.isChecked = true
                11 -> radioStyle12.isChecked = true
            }
            saveAppearanceSettings()
            notifyOverlayAppearanceChange()
            updateIconStylePreview()
            dialog.dismiss()
        }

        when (selectedIconStyle) {
            0 -> radioStyle1.isChecked = true
            1 -> radioStyle2.isChecked = true
            2 -> radioStyle3.isChecked = true
            3 -> radioStyle4.isChecked = true
            4 -> radioStyle5.isChecked = true
            5 -> radioStyle6.isChecked = true
            6 -> radioStyle7.isChecked = true
            7 -> radioStyle8.isChecked = true
            8 -> radioStyle9.isChecked = true
            9 -> radioStyle10.isChecked = true
            10 -> radioStyle11.isChecked = true
            11 -> radioStyle12.isChecked = true
        }

        fun getFirstImageView(card: com.google.android.material.card.MaterialCardView?): ImageView? {
            card ?: return null
            for (i in 0 until card.childCount) {
                val child = card.getChildAt(i)
                if (child is ImageView) return child
                if (child is android.widget.LinearLayout) {
                    for (j in 0 until child.childCount) {
                        val inner = child.getChildAt(j)
                        if (inner is ImageView) return inner
                    }
                }
            }
            return null
        }

        for (card in listOf(card1, card2, card3, card4, card5, card6, card7, card8, card9, card10, card11, card12)) {
            getFirstImageView(card)?.setColorFilter(android.graphics.Color.GRAY, android.graphics.PorterDuff.Mode.SRC_IN)
        }

        card1.setOnClickListener { selectStyle(0) }
        card2.setOnClickListener { selectStyle(1) }
        card3.setOnClickListener { selectStyle(2) }
        card4.setOnClickListener { selectStyle(3) }
        card5.setOnClickListener { selectStyle(4) }
        card6.setOnClickListener { selectStyle(5) }
        card7.setOnClickListener { selectStyle(6) }
        card8.setOnClickListener { selectStyle(7) }
        card9.setOnClickListener { selectStyle(8) }
        card10.setOnClickListener { selectStyle(9) }
        card11.setOnClickListener { selectStyle(10) }
        card12.setOnClickListener { selectStyle(11) }

        radioStyle1.setOnClickListener { selectStyle(0) }
        radioStyle2.setOnClickListener { selectStyle(1) }
        radioStyle3.setOnClickListener { selectStyle(2) }
        radioStyle4.setOnClickListener { selectStyle(3) }
        radioStyle5.setOnClickListener { selectStyle(4) }
        radioStyle6.setOnClickListener { selectStyle(5) }
        radioStyle7.setOnClickListener { selectStyle(6) }
        radioStyle8.setOnClickListener { selectStyle(7) }
        radioStyle9.setOnClickListener { selectStyle(8) }
        radioStyle10.setOnClickListener { selectStyle(9) }
        radioStyle11.setOnClickListener { selectStyle(10) }
        radioStyle12.setOnClickListener { selectStyle(11) }

        dialog.findViewById<ImageView>(R.id.btnCloseDialog)?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            dialog.window?.decorView?.setOnTouchListener(null)
        }
        dialog.window?.decorView?.setOnTouchListener { _, _ ->
            dialog.dismiss()
            false
        }

        dialog.window?.setLayout(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    private fun notifyOverlayAppearanceChange() {
        val intent = Intent(this, OverlayService::class.java)
        intent.action = "UPDATE_APPEARANCE"
        ContextCompat.startForegroundService(this, intent)
    }

    override fun onResume() {
        super.onResume()
        checkOverlayPermission()
        checkWriteSettingsPermission()
        checkBatteryOptimization()
        checkServiceStatus()
        checkBlacklistAccessibilityPermission()
        notifyServiceActivityVisible()
    }

    private fun notifyServiceActivityVisible() {
        if (AppStatus.monitorServiceRunning) {
            val now = SystemClock.uptimeMillis()
            if (lastVisibilityState && now - lastActivityVisibilitySent < 500) return
            lastVisibilityState = true
            lastActivityVisibilitySent = now
            val intent = Intent(this, RotationMonitorService::class.java)
            intent.action = "ACTION_MAIN_ACTIVITY_VISIBLE"
            ContextCompat.startForegroundService(this, intent)
        }
    }

    private fun checkServiceStatus() {
        if (AppStatus.monitorServiceRunning) {
            btnEnableService.visibility = Button.GONE
            btnStopService.visibility = Button.VISIBLE
        } else {
            btnEnableService.visibility = Button.VISIBLE
            btnStopService.visibility = Button.GONE
            updateEnableButtonColor()
        }
    }

    private fun updateEnableButtonColor() {
        val overlayManager = OverlayManager(this)
        val hasOverlay = overlayManager.isOverlayEnabled
        val hasBattery = isBatteryOptimizationDisabled()
        val hasWriteSettings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(this)
        } else {
            true
        }

        if (hasOverlay && hasBattery && hasWriteSettings) {
            btnEnableService.backgroundTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.status_success))
        } else {
            btnEnableService.backgroundTintList = android.content.res.ColorStateList.valueOf(getColor(android.R.color.darker_gray))
        }
    }

    private fun checkOverlayPermission() {
        val overlayManager = OverlayManager(this)
        if (!overlayManager.isOverlayEnabled) {
            btnEnableOverlay.visibility = Button.VISIBLE
            tvOverlayStatus.text = getString(R.string.status_not_granted)
            tvOverlayStatus.setTextColor(getColor(R.color.status_error))
        } else {
            btnEnableOverlay.visibility = Button.GONE
            tvOverlayStatus.text = getString(R.string.status_granted)
            tvOverlayStatus.setTextColor(getColor(R.color.status_success))
        }
        if (!AppStatus.monitorServiceRunning) {
            updateEnableButtonColor()
        }
    }

    private fun isBatteryOptimizationDisabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            powerManager.isIgnoringBatteryOptimizations(packageName)
        } else {
            true
        }
    }

    private fun checkBatteryOptimization() {
        val ignored = isBatteryOptimizationDisabled()
        if (ignored) {
            tvBatteryStatusDetail.text = getString(R.string.status_disabled)
            tvBatteryStatusDetail.setTextColor(getColor(R.color.status_success))
            btnDisableBatteryOpt.visibility = Button.GONE
        } else {
            tvBatteryStatusDetail.text = getString(R.string.status_battery_blocked)
            tvBatteryStatusDetail.setTextColor(getColor(R.color.status_error))
            btnDisableBatteryOpt.visibility = Button.VISIBLE
        }
        if (!AppStatus.monitorServiceRunning) {
            updateEnableButtonColor()
        }
    }

    private fun openBatteryOptimizationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                android.net.Uri.parse("package:${packageName}")
            )
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }

     private fun openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:${packageName}")
            )
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }

    private fun checkWriteSettingsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.System.canWrite(this)) {
                btnWriteSettings.visibility = Button.VISIBLE
                adbInfoCard.visibility = android.view.View.VISIBLE
                tvWriteSettingsStatus.text = getString(R.string.status_not_granted)
                tvWriteSettingsStatus.setTextColor(getColor(R.color.status_error))
            } else {
                btnWriteSettings.visibility = Button.GONE
                adbInfoCard.visibility = android.view.View.GONE
                tvWriteSettingsStatus.text = getString(R.string.status_granted)
                tvWriteSettingsStatus.setTextColor(getColor(R.color.status_success))
            }
        } else {
            btnWriteSettings.visibility = Button.GONE
        }
        if (!AppStatus.monitorServiceRunning) {
            updateEnableButtonColor()
        }
    }

    private fun requestWriteSettingsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = android.net.Uri.parse("package:${packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        }
    }

    private fun checkBlacklistAccessibilityPermission() {
        val enabled = isBlacklistA11yServiceEnabled()
        if (enabled) {
            tvBlacklistAccessibilityStatus.text = getString(R.string.status_granted)
            tvBlacklistAccessibilityStatus.setTextColor(getColor(R.color.status_success))
            btnBlacklistAccessibility.visibility = Button.GONE
        } else {
            tvBlacklistAccessibilityStatus.text = getString(R.string.blacklist_a11y_not_enabled)
            tvBlacklistAccessibilityStatus.setTextColor(getColor(R.color.status_error))
            btnBlacklistAccessibility.visibility = Button.VISIBLE
        }
    }

    private fun isBlacklistA11yServiceEnabled(): Boolean {
        val enabledSetting = try {
            Settings.Secure.getInt(
                contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            )
        } catch (e: Exception) {
            0
        }

        if (enabledSetting != 1) return false

        val mixinString = try {
            Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        } catch (e: Exception) {
            null
        }

        if (mixinString.isNullOrEmpty()) return false

        val colonSplitter = ":".toRegex()
        val services = colonSplitter.split(mixinString).toSet()

        val serviceName = "${packageName}/com.rotate.suggestion.BlacklistAccessibilityService"
        return services.contains(serviceName) || services.contains("com.rotate.suggestion/.BlacklistAccessibilityService")
    }

    private fun openBlacklistAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
    }

    private fun startAllServices() {
        if (!isBatteryOptimizationDisabled()) {
            Toast.makeText(this, R.string.service_blocked_battery, Toast.LENGTH_LONG).show()
            openBatteryOptimizationSettings()
            return
        }

        val overlayManager = OverlayManager(this)
        if (!overlayManager.isOverlayEnabled) {
            Toast.makeText(this, R.string.overlay_not_enabled, Toast.LENGTH_SHORT).show()
            openOverlaySettings()
            return
        }

        val monitorIntent = Intent(this, RotationMonitorService::class.java).apply {
            action = "START_SERVICE"
            putExtra("overlay_visible_duration", (overlayVisibleDuration * 10).toInt())
            putExtra("main_activity_visible", true)
        }
        ContextCompat.startForegroundService(this, monitorIntent)

        btnEnableService.visibility = Button.GONE
        btnStopService.visibility = Button.VISIBLE

        Toast.makeText(this, R.string.service_running, Toast.LENGTH_SHORT).show()
    }

    private fun stopAllServices() {
        val overlayManager = OverlayManager(this)
        overlayManager.hideOverlay()

        AppStatus.monitorServiceRunning = false

        val monitorIntent = Intent(this, RotationMonitorService::class.java)
        monitorIntent.action = "STOP"
        stopService(monitorIntent)

        val overlayIntent = Intent(this, OverlayService::class.java)
        overlayIntent.action = "HIDE"
        stopService(overlayIntent)

        try {
            getSystemService(NotificationManager::class.java).cancel(1)
            getSystemService(NotificationManager::class.java).cancel(2)
        } catch (e: Exception) {
            LogUtil.w("MainActivity", "Error cancelling notifications", e)
        }

       checkServiceStatus()
        checkOverlayPermission()
        checkWriteSettingsPermission()
        checkBatteryOptimization()
        checkBlacklistAccessibilityPermission()

        Toast.makeText(this, R.string.service_stopped, Toast.LENGTH_LONG).show()
    }

    private fun updateOverlayVisibleDuration(seconds: Float) {
        val tenths = (seconds * 10).toInt()
        val intent = Intent(this, RotationMonitorService::class.java)
        intent.putExtra("overlay_visible_duration", tenths)
        ContextCompat.startForegroundService(this, intent)
    }

    override fun onPause() {
        super.onPause()
        notifyServiceActivityHidden()
    }

    private fun notifyServiceActivityHidden() {
        if (AppStatus.monitorServiceRunning) {
            val now = SystemClock.uptimeMillis()
            if (!lastVisibilityState && now - lastActivityVisibilitySent < 500) return
            lastVisibilityState = false
            lastActivityVisibilitySent = now
            val intent = Intent(this, RotationMonitorService::class.java)
            intent.action = "ACTION_MAIN_ACTIVITY_HIDDEN"
            ContextCompat.startForegroundService(this, intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private fun showLanguagePicker() {
        val dialog = android.app.Dialog(this, getDialogThemeResId())
        dialog.setContentView(R.layout.dialog_language_picker)
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.5f)
        dialog.window?.setLayout(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        val radioSystem = dialog.findViewById<RadioButton>(R.id.radioSystem)
        val radioEnglish = dialog.findViewById<RadioButton>(R.id.radioEnglish)
        val radioRussian = dialog.findViewById<RadioButton>(R.id.radioRussian)
        val btnApply = dialog.findViewById<TextView>(R.id.btnApply)
        val btnCancel = dialog.findViewById<TextView>(R.id.btnCancel)

        val currentLang = prefs.getInt(PREF_LANG, -1)
        when (currentLang) {
            -1 -> radioSystem.isChecked = true
            0 -> radioEnglish.isChecked = true
            1 -> radioRussian.isChecked = true
        }

        btnApply?.setOnClickListener {
            val selected = when {
                radioSystem.isChecked -> -1
                radioEnglish.isChecked -> 0
                radioRussian.isChecked -> 1
                else -> -1
            }
            prefs.edit().putInt(PREF_LANG, selected).apply()
            dialog.dismiss()
            restartApp()
        }

        btnCancel?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<ImageView>(R.id.btnCloseDialog)?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            dialog.window?.decorView?.setOnTouchListener(null)
        }
        dialog.window?.decorView?.setOnTouchListener { _, _ ->
            dialog.dismiss()
            false
        }

        dialog.show()
    }

    private fun showThemePicker() {
        val dialog = android.app.Dialog(this, getDialogThemeResId())
        dialog.setContentView(R.layout.dialog_theme_picker)
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.5f)
        dialog.window?.setLayout(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        val radioSystem = dialog.findViewById<RadioButton>(R.id.radioSystem)
        val radioLight = dialog.findViewById<RadioButton>(R.id.radioLight)
        val radioDark = dialog.findViewById<RadioButton>(R.id.radioDark)
        val btnApply = dialog.findViewById<TextView>(R.id.btnApply)
        val btnCancel = dialog.findViewById<TextView>(R.id.btnCancel)

        val currentTheme = prefs.getInt(PREF_THEME, -1)
        when (currentTheme) {
            -1 -> radioSystem.isChecked = true
            0 -> radioLight.isChecked = true
            1 -> radioDark.isChecked = true
        }

        btnApply?.setOnClickListener {
            val selected = when {
                radioSystem.isChecked -> -1
                radioLight.isChecked -> 0
                radioDark.isChecked -> 1
                else -> -1
            }
            prefs.edit().putInt(PREF_THEME, selected).apply()
            dialog.dismiss()
            restartApp()
        }

        btnCancel?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<ImageView>(R.id.btnCloseDialog)?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            dialog.window?.decorView?.setOnTouchListener(null)
        }
        dialog.window?.decorView?.setOnTouchListener { _, _ ->
            dialog.dismiss()
            false
        }

        dialog.show()
    }

    private fun restartApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra("RESTART_WITH_LANG", prefs.getInt(PREF_LANG, -1))
            putExtra("RESTART_WITH_THEME", prefs.getInt(PREF_THEME, -1))
        }
        intent?.let {
            startActivity(it)
            finish()
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }

    private fun applyRestartExtras() {
        val restartLang = this.intent.getIntExtra("RESTART_WITH_LANG", -2)
        val restartTheme = this.intent.getIntExtra("RESTART_WITH_THEME", -2)

        if (restartLang != -2) {
            prefs.edit().putInt(PREF_LANG, restartLang).apply()
            applyLanguage(restartLang)
        }

        if (restartTheme != -2) {
            prefs.edit().putInt(PREF_THEME, restartTheme).apply()
        }

        this.intent.replaceExtras(Bundle())
    }

    private fun applyLanguage(langVal: Int) {
        val locale = when (langVal) {
            0 -> Locale("en", "US")
            1 -> Locale("ru", "RU")
            else -> Locale.getDefault()
        }
        val res = this.resources
        val config = res.configuration
        config.setLocale(locale)
        this.createConfigurationContext(config)
        res.updateConfiguration(config, res.displayMetrics)
    }

    private fun applyThemeStyleFromIntent() {
        val restartTheme = this.intent.getIntExtra("RESTART_WITH_THEME", -2)
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        val themeVal = if (restartTheme != -2) restartTheme else prefs.getInt(PREF_THEME, -1)
        when (themeVal) {
            0 -> setTheme(R.style.Theme_RotateSuggestion_Light)
            1 -> setTheme(R.style.Theme_RotateSuggestion_Dark)
            else -> setTheme(R.style.Theme_RotateSuggestion_System)
        }
    }

    private val prefs
        get() = getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun getDialogThemeResId(): Int {
        val themeVal = prefs.getInt(PREF_THEME, -1)
        return when (themeVal) {
            0 -> R.style.Theme_RotateSuggestion_Light
            1 -> R.style.Theme_RotateSuggestion_Dark
            else -> R.style.Theme_RotateSuggestion_System
        }
    }
}
