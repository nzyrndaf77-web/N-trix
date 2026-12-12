package com.example.trixfloatingcounter

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import android.graphics.Typeface

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null
    private lateinit var params: WindowManager.LayoutParams
    private val selected = mutableSetOf<String>()
    private val allCards = mutableListOf<ToggleButton>()
    private lateinit var countText: TextView
    private val suits = listOf(
        "♠" to listOf("A","K","Q","J","10","9","8","7","6","5","4","3","2"),
        "♥" to listOf("A","K","Q","J","10","9","8","7","6","5","4","3","2"),
        "♦" to listOf("A","K","Q","J","10","9","8","7","6","5","4","3","2"),
        "♣" to listOf("A","K","Q","J","10","9","8","7","6","5","4","3","2")
    )

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    private fun startAsForeground() {
        val channelId = "trix_counter"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "عداد تركس العائم", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else Notification.Builder(this)
        val n = notification.setContentTitle("عداد تركس يعمل")
            .setContentText("اضغط لإدارة نافذة العداد")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true).build()
        startForeground(7, n)
    }

    private fun showOverlay() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(250, 250, 250))
            elevation = dp(10).toFloat()
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(5), dp(5), dp(5))
            setBackgroundColor(Color.rgb(30, 90, 65))
        }
        val heading = TextView(this).apply {
            text = "♠ عدّاد تركس"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val close = TextView(this).apply {
            text = " ✕ "
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(dp(8), 0, dp(4), 0)
            setOnClickListener { stopSelf() }
        }
        header.addView(heading, LinearLayout.LayoutParams(0, dp(38), 1f))
        header.addView(close)
        header.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var touchX = 0f
            var touchY = 0f
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x; startY = params.y
                        touchX = event.rawX; touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        wm.updateViewLayout(root, params)
                        return true
                    }
                }
                return false
            }
        })
        countText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.BLACK)
            setPadding(dp(9), dp(7), dp(9), dp(7))
            text = "باقي 52 من 52 | انلعب 0"
        }
        val reset = Button(this).apply {
            text = "تصفير الجولة"
            textSize = 12f
            setOnClickListener {
                selected.clear()
                allCards.forEach { it.isChecked = false }
                updateCount()
            }
        }
        val scroll = ScrollView(this)
        val cardsColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), 0, dp(6), dp(6))
        }
        suits.forEach { (suit, ranks) ->
            val label = TextView(this).apply {
                text = suit
                textSize = 18f
                setTextColor(if (suit == "♥" || suit == "♦") Color.rgb(190, 35, 45) else Color.BLACK)
                setPadding(0, dp(5), 0, dp(2))
                typeface = Typeface.DEFAULT_BOLD
            }
            cardsColumn.addView(label)
            val grid = GridLayout(this).apply { columnCount = 7 }
            ranks.forEach { rank ->
                val key = rank + suit
                val button = ToggleButton(this).apply {
                    textOn = rank + suit
                    textOff = rank + suit
                    text = rank + suit
                    textSize = 11f
                    isAllCaps = false
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minHeight = dp(37)
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selected.add(key) else selected.remove(key)
                        updateCount()
                    }
                }
                allCards.add(button)
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(39)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                }
                grid.addView(button, lp)
            }
            cardsColumn.addView(grid)
        }
        scroll.addView(cardsColumn)
        root.addView(header)
        root.addView(countText)
        root.addView(reset, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(330)))
        params = WindowManager.LayoutParams(
            dp(300), WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12); y = dp(90)
        }
        panel = root
        wm.addView(root, params)
    }

    private fun updateCount() {
        val left = 52 - selected.size
        countText.text = "باقي $left من 52 | انلعب ${selected.size}"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
