package com.example.qdapp

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs

/**
 * FloatingBubbleService provides a persistent overlay for quick access to messaging scripts.
 * Optimized for performance and stability with improved error handling and lifecycle management.
 */
class FloatingBubbleService : Service() {

    companion object {
        const val ACTION_STOP_SERVICE = "STOP_FLOATING_SERVICE"
        const val ACTION_UPDATE_PROFILES = "UPDATE_PROFILES"
        const val ACTION_TOGGLE_NEXT_BUBBLE = "TOGGLE_NEXT_BUBBLE"
        
        @Volatile
        var isRunning = false
    }

    private var windowManager: WindowManager? = null
    private var mainBubble: View? = null
    private var nextBubble: View? = null
    private var subBubblesContainer: LinearLayout? = null
    
    private var isExpanded = false
    private var bubbleSize = 180
    private var hideMainBubble = false
    private var isSpecialMode = false
    private var isCombinedMode = false

    private var profileLinks = listOf<String>()
    private var currentIndex = 0
    private var isNextBubbleVisible = false

    // Restored Original Scripts as requested by user
    private val categoryData = mapOf(
        "DM" to mapOf(
            "Vector" to listOf(
                "Hey 👋 just saw your artwork, really clean work. Do you usually prep your vector files yourself or have someone helping you with that?",
                "Hi! Came across your designs and liked the detailing 👏 Are you handling vector conversions on your own these days?",
                "Hey 😊 I work with print-ready vector artwork. If you ever need an extra hand, I can show you a quick example.",
                "Quick question, when you need artwork converted to vector, do you manage it in-house or get support?"
            ),
            "Digitize" to listOf(
                "Hi 👋 your stitch quality looks solid. Do you usually take care of digitizing yourself?",
                "Hey! I help brands with clean, machine-ready embroidery files for logos, caps, and patches. If you ever want to compare quality, I can share a sample.",
                "Hi 😊 do you already have someone handling your digitizing, or do you arrange it design by design?",
                "Hey! The embroidery finish looks neat 👏 Are you managing digitizing internally right now?"
            ),
            "Patch" to listOf(
                "Hi 👋 I was checking your patches, nice detailing on those. Do you prep the embroidery files yourself?",
                "Hey! Your patch work looks well done 👏 Are you currently working with someone for digitizing?",
                "Hi 👋 I noticed you’re doing custom patches. Do you handle the digitizing side as well?",
                "Hey! Really liked your recent post. If you ever need backup support for digitizing, I’d be happy to connect."
            ),
            "CAP" to listOf(
                "Hi 👋 the cap embroidery looks sharp. Are you doing the digitizing in-house?",
                "Hey! That cap design caught my eye 👏 Do you manage production yourself or work with someone?",
                "Hi 😊 I prepare structured embroidery files specially for caps. Let me know if you’d ever like to see a sample.",
                "Hey! The stitching looks clean on your caps. Are you currently set up with a digitizer?"
            ),
            "DTF" to listOf(
                "Hi 👋 this DTF print came out really clean. Are you preparing the print files yourself?",
                "Hey! The colors in your DTF transfer look great 👏 Do you handle the file setup in-house?",
                "Hi 😊 I help brands with clean, press-ready DTF files. If you ever want to compare output quality, I can share something.",
                "Hey! That DTF detail looks sharp. Are you managing the artwork prep internally?"
            )
        ),
        "Comm" to mapOf(
            "Vector" to listOf(
                "Really clean artwork 👌 Do you prepare your own vector files for production or work with someone?",
                "Nice detailing on this design. Just curious — do you handle the vector setup yourself?"
            ),
            "Digitize" to listOf(
                "Stitch flow looks smooth 👍 Do you digitize in-house or have someone doing it for you?",
                "Embroidery came out nice and clean. Are you managing the digitizing side yourself?"
            ),
            "Patch" to listOf(
                "That patch finish looks solid 👌 Are you producing these in-house or working with a supplier?",
                "Clean edges on the patch. Do you also handle the artwork and setup yourself?"
            ),
            "CAP" to listOf(
                "Cap embroidery looks well done 👍 Do you prepare the cap files yourself before production?",
                "Nice cap work. Are you handling the embroidery setup in-house?"
            ),
            "DTF" to listOf(
                "The DTF print looks sharp 👌 Do you prepare your print-ready artwork yourself?",
                "Colors came out nice on this DTF. Just wondering — do you manage the artwork setup in-house?"
            )
        ),
        "Special" to mapOf(
            "Music" to listOf(
                "Hey 👋 your band looks great, do you guys ever get patches made for your merch or not really?",
                "Hi 😊 I was checking your band, do you already have someone who makes your patches or still manage it sometimes?",
                "Hey 👋 quick question, are you fully satisfied with your patch quality or still looking to improve it?"
            ),
            "Biker" to listOf(
                "Hey 👋 your club patch looks solid, do you guys have a fixed person for patches or do it case by case?",
                "Hi! I noticed your back patch, are you happy with the quality or still face small issues sometimes?",
                "Hey 👋 quick one, do you handle patches yourself or work with someone for them?"
            ),
            "Gamer" to listOf(
                "Hey 👋 your branding looks clean, have you ever turned it into patches or not yet?",
                "Hi 😊 quick question, do you guys have someone who can make clean patches from your logo?",
                "Hey 👋 if you made your logo into a patch today do you think it would come out perfect or need fixing?"
            ),
            "G Units" to listOf(
                "Hello 👋 your insignia looks very professional, do you handle your patches in-house or work with a supplier?",
                "Hi 😊 are you fully satisfied with your current patch quality or still improving it?",
                "Hello 👋 quick question, do your patches come out exactly like your design or do they need adjustments?"
            )
        )
    )

    private val categoryIndices = mutableMapOf<String, Int>()

    private val colorGoldenOrange = intArrayOf(Color.parseColor("#FF8C00"), Color.parseColor("#FFA500"), Color.parseColor("#FFD700"))
    private val colorSkyBlue = intArrayOf(Color.parseColor("#00BFFF"), Color.parseColor("#1E90FF"), Color.parseColor("#87CEEB"))
    private val colorTeal = intArrayOf(Color.parseColor("#008080"), Color.parseColor("#008B8B"), Color.parseColor("#20B2AA"))
    private val colorIndigo = intArrayOf(Color.parseColor("#4B0082"), Color.parseColor("#483D8B"), Color.parseColor("#6A5ACD"))
    private val colorRose = intArrayOf(Color.parseColor("#C71585"), Color.parseColor("#DB7093"), Color.parseColor("#FF69B4"))
    private val colorScripts = intArrayOf(Color.parseColor("#4B0082"), Color.parseColor("#800080"), Color.parseColor("#9932CC"))
    private val colorComments = intArrayOf(Color.parseColor("#8B0000"), Color.parseColor("#B22222"), Color.parseColor("#DC143C"))
    private val colorDTF = intArrayOf(Color.parseColor("#00C853"), Color.parseColor("#64DD17"), Color.parseColor("#AEEA00"))
    private val neonGreen = intArrayOf(Color.parseColor("#00FF00"), Color.parseColor("#00CC00"), Color.parseColor("#00FF00"))
    
    private val colorSMGreen = intArrayOf(Color.parseColor("#00C853"), Color.parseColor("#64DD17"), Color.parseColor("#AEEA00"))

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                when (intent?.action) {
                    "com.example.qdapp.UPDATE_SIZE" -> {
                        bubbleSize = intent.getIntExtra("size", 180)
                        updateAllBubblesSize()
                    }
                    "com.example.qdapp.UPDATE_SETTINGS" -> {
                        loadSettings()
                        applyHideQDMode()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            startForegroundInternal()
            
            isRunning = true
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            
            loadSettings()
            loadProfileData()

            val filter = IntentFilter().apply {
                addAction("com.example.qdapp.UPDATE_SIZE")
                addAction("com.example.qdapp.UPDATE_SETTINGS")
            }
            
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(settingsReceiver, filter)
            }
            
            createMainBubble()
            applyHideQDMode()
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("qd_prefs", Context.MODE_PRIVATE)
        bubbleSize = prefs.getInt("bubble_size", 180)
        hideMainBubble = prefs.getBoolean("hide_main_bubble", false)
        isSpecialMode = prefs.getBoolean("niche_mode", false)
        isCombinedMode = prefs.getBoolean("combined_mode", false)
    }

    private fun applyHideQDMode() {
        val mb = mainBubble ?: return
        if (hideMainBubble) {
            mb.visibility = View.GONE
            expandLevel1()
        } else {
            mb.visibility = View.VISIBLE
            collapse()
        }
    }

    private fun loadProfileData() {
        val profilePrefs = getSharedPreferences("qd_profile_prefs", Context.MODE_PRIVATE)
        val linksStr = profilePrefs.getString("profile_links", "") ?: ""
        profileLinks = linksStr.split("\n").filter { it.isNotBlank() }
        currentIndex = profilePrefs.getInt("current_index", 0)
        isNextBubbleVisible = profilePrefs.getBoolean("is_active", false)
        
        if (isNextBubbleVisible && profileLinks.isNotEmpty()) {
            createNextBubble()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundInternal()
        if (intent == null) return START_STICKY
        
        try {
            when (intent.action) {
                ACTION_STOP_SERVICE -> {
                    stopSelf()
                    return START_NOT_STICKY
                }
                ACTION_UPDATE_PROFILES -> {
                    loadProfileData()
                    updateNextBubbleCounter()
                }
                ACTION_TOGGLE_NEXT_BUBBLE -> {
                    val show = intent.getBooleanExtra("show", false)
                    if (show) {
                        loadProfileData()
                        if (nextBubble == null && profileLinks.isNotEmpty()) createNextBubble()
                    } else {
                        removeNextBubble()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return START_STICKY
    }

    private fun createNextBubble() {
        if (nextBubble != null) return
        val size = 150 
        val view = createBubbleView("NEXT\n${currentIndex + 1}", neonGreen, size, isNext = true)
        nextBubble = view
        val displayMetrics = resources.displayMetrics
        val initialXPos = 0
        val initialYPos = (displayMetrics.heightPixels * 0.5).toInt() - (size / 2)
        val params = createLayoutParams(initialXPos, initialYPos, size, size)
        view.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0; private var startY = 0
            private var initialTouchX = 0f; private var initialTouchY = 0f
            private var moved = false
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val lp = try { v.layoutParams as WindowManager.LayoutParams } catch (e: Exception) { return false }
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = lp.x; startY = lp.y
                        initialTouchX = event.rawX; initialTouchY = event.rawY
                        moved = false; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (abs(dx) > 10 || abs(dy) > 10) moved = true
                        lp.x = startX + dx; lp.y = startY + dy
                        safeUpdateView(v, lp); return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) handleNextClick(); return true }
                }
                return false
            }
        })
        safeAddView(view, params)
    }

    private fun handleNextClick() {
        if (currentIndex < profileLinks.size) {
            val link = profileLinks[currentIndex]
            val finalUrl = if (!link.startsWith("http")) "https://$link" else link
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            try {
                startActivity(intent)
                if (currentIndex < profileLinks.size - 1) {
                    currentIndex++
                    getSharedPreferences("qd_profile_prefs", Context.MODE_PRIVATE).edit().putInt("current_index", currentIndex).apply()
                    updateNextBubbleCounter()
                    val updateIntent = Intent("com.example.qdapp.UPDATE_PROFILE_INDEX")
                    updateIntent.setPackage(packageName)
                    sendBroadcast(updateIntent)
                } else { 
                    Toast.makeText(this, "Done!", Toast.LENGTH_SHORT).show() 
                }
            } catch (e: Exception) { 
                Toast.makeText(this, "Link Error", Toast.LENGTH_SHORT).show() 
            }
        }
    }

    private fun updateNextBubbleCounter() {
        nextBubble?.let {
            try {
                val frame = it as FrameLayout
                val tv = frame.getChildAt(0) as TextView
                tv.text = "NEXT\n${currentIndex + 1}"
            } catch (e: Exception) {}
        }
    }

    private fun removeNextBubble() {
        safeRemoveView(nextBubble)
        nextBubble = null
    }

    private fun startForegroundInternal() {
        val channelId = "floating_bubble_service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Floating Bubble", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
        
        val stopIntent = Intent(this, FloatingBubbleService::class.java).apply { action = ACTION_STOP_SERVICE }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        
        val stopPendingIntent = PendingIntent.getService(this, 0, stopIntent, pendingIntentFlags)
        
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("QD Tools Active")
            .setContentText("Floating tools are running.")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Close All", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true).build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(1, notification)
            }
        } catch (e: Exception) {
            try { startForeground(1, notification) } catch (ex: Exception) {}
        }
    }

    private fun createMainBubble() {
        val view = createBubbleView("QD", colorGoldenOrange, bubbleSize)
        mainBubble = view
        val displayMetrics = resources.displayMetrics
        val initialX = displayMetrics.widthPixels - bubbleSize
        val initialY = (displayMetrics.heightPixels * 0.4).toInt() - (bubbleSize / 2)
        val params = createLayoutParams(initialX, initialY, bubbleSize, bubbleSize)
        view.setOnTouchListener(object : View.OnTouchListener {
            private var initialXPos = 0; private var initialYPos = 0
            private var initialTouchX = 0f; private var initialTouchY = 0f
            private var moved = false
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val lp = try { v.layoutParams as WindowManager.LayoutParams } catch (e: Exception) { return false }
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialXPos = lp.x; initialYPos = lp.y
                        initialTouchX = event.rawX; initialTouchY = event.rawY
                        moved = false; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (abs(dx) > 5 || abs(dy) > 5) moved = true
                        lp.x = initialXPos + dx; lp.y = initialYPos + dy
                        safeUpdateView(v, lp)
                        if (isExpanded) updateSubBubblesPosition()
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) toggleExpansion() else if (isExpanded) updateSubBubblesPosition(); return true }
                }
                return false
            }
        })
        safeAddView(view, params)
    }

    private fun updateAllBubblesSize() {
        val bubble = mainBubble ?: return
        try {
            val mainParams = bubble.layoutParams as WindowManager.LayoutParams
            mainParams.width = bubbleSize; mainParams.height = bubbleSize
            val mainFrame = bubble as FrameLayout
            val mainTv = mainFrame.getChildAt(0) as TextView
            val mainLp = mainTv.layoutParams as FrameLayout.LayoutParams
            mainLp.width = bubbleSize; mainLp.height = bubbleSize
            mainTv.layoutParams = mainLp; mainTv.textSize = getOptimalTextSize("QD")
            safeUpdateView(bubble, mainParams)
            if (isExpanded) updateSubBubblesPosition()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun toggleExpansion() {
        if (isExpanded) {
            if (hideMainBubble) return 
            collapse()
        } else expandLevel1()
    }

    private fun expandLevel1() {
        isExpanded = true
        when {
            isCombinedMode -> showSubBubbles(listOf("DM", "Comm", "SM")) { label -> 
                if (label == "SM") expandLevel2("Special") else expandLevel2(label) 
            }
            isSpecialMode -> showSubBubbles(listOf("Music", "Biker", "Gamer", "G Units")) { label -> copySpecialMessage(label) }
            else -> showSubBubbles(listOf("DM", "Comm")) { label -> expandLevel2(label) }
        }
    }

    private fun expandLevel2(category: String) {
        val options = if (category == "Special") {
            listOf("Music", "Biker", "Gamer", "G Units")
        } else {
            listOf("Vector", "Digitize", "Patch", "CAP", "DTF")
        }
        showSubBubbles(options) { subCategory -> 
            if (category == "Special") copySpecialMessage(subCategory)
            else copyToClipboard(category, subCategory)
        }
    }

    private fun collapse() {
        if (hideMainBubble) {
            expandLevel1() 
            return
        }
        clearSubBubbles()
        isExpanded = false
    }

    private fun showSubBubbles(labels: List<String>, onClick: (String) -> Unit) {
        clearSubBubbles()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val subSize = (bubbleSize * 0.95).toInt() 
        val gap = (bubbleSize * 0.06).toInt() 
        
        labels.forEach { label ->
            val gradient = when (label) {
                "DM" -> colorGoldenOrange; "Comm" -> colorComments; "SM" -> colorSMGreen
                "Vector", "Music" -> colorSkyBlue
                "Digitize", "Biker" -> colorTeal
                "Patch", "Gamer" -> colorIndigo
                "CAP", "G Units" -> colorRose
                "DTF" -> colorDTF
                else -> colorScripts
            }
            val bubble = createBubbleView(label, gradient, subSize)
            
            if (hideMainBubble && (label in listOf("DM", "Comm", "SM", "Music", "Biker", "Gamer", "G Units"))) {
                bubble.setOnTouchListener(object : View.OnTouchListener {
                    private var initialX = 0; private var initialY = 0
                    private var initialTouchX = 0f; private var initialTouchY = 0f
                    private var hasMoved = false
                    override fun onTouch(v: View, event: MotionEvent): Boolean {
                        val mb = mainBubble ?: return false
                        val mainLp = try { mb.layoutParams as WindowManager.LayoutParams } catch (e: Exception) { return false }
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                initialX = mainLp.x; initialY = mainLp.y
                                initialTouchX = event.rawX; initialTouchY = event.rawY
                                hasMoved = false; return true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                val dx = (event.rawX - initialTouchX).toInt()
                                val dy = (event.rawY - initialTouchY).toInt()
                                if (abs(dx) > 10 || abs(dy) > 10) hasMoved = true
                                mainLp.x = initialX + dx; mainLp.y = initialY + dy
                                safeUpdateView(mb, mainLp)
                                updateSubBubblesPosition(); return true
                            }
                            MotionEvent.ACTION_UP -> { if (!hasMoved) onClick(label); return true }
                        }
                        return false
                    }
                })
            } else {
                bubble.setOnClickListener { onClick(label) }
            }
            
            container.addView(bubble, LinearLayout.LayoutParams(subSize, subSize).apply { topMargin = gap })
        }

        mainBubble?.let { mb ->
            try {
                val mainLp = mb.layoutParams as WindowManager.LayoutParams
                val containerParams = createLayoutParams(mainLp.x, mainLp.y + bubbleSize + gap, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
                safeAddView(container, containerParams)
                subBubblesContainer = container
                refreshMainBubbleLayer()
                container.post { updateSubBubblesPosition() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun refreshMainBubbleLayer() {
        val mb = mainBubble ?: return
        try {
            val params = mb.layoutParams as WindowManager.LayoutParams
            safeRemoveView(mb)
            safeAddView(mb, params)
        } catch (e: Exception) {}
    }

    private fun updateSubBubblesPosition() {
        val mb = mainBubble ?: return
        subBubblesContainer?.let { container ->
            try {
                val mainLp = mb.layoutParams as WindowManager.LayoutParams
                val params = container.layoutParams as WindowManager.LayoutParams
                container.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
                params.x = mainLp.x + (bubbleSize / 2) - (container.measuredWidth / 2)
                params.y = if (hideMainBubble) mainLp.y else mainLp.y + bubbleSize + 10
                safeUpdateView(container, params)
            } catch (e: Exception) {}
        }
    }

    private fun getOptimalTextSize(text: String, size: Int = bubbleSize): Float {
        if (text.equals("Digitize", ignoreCase = true)) return (size / 13.5f)
        return if (text.contains("\n")) (size / 15f) else (size / 10f)
    }

    private fun clearSubBubbles() {
        safeRemoveView(subBubblesContainer)
        subBubblesContainer = null
    }

    private fun createBubbleView(text: String, gradientColors: IntArray, size: Int, isNext: Boolean = false): View {
        val frame = FrameLayout(this)
        val tv = TextView(this)
        tv.text = text
        tv.setTextColor(if (isNext) Color.parseColor("#00FF00") else Color.WHITE)
        tv.gravity = Gravity.CENTER
        tv.textSize = getOptimalTextSize(text, size)
        tv.setTypeface(null, Typeface.BOLD)
        tv.setShadowLayer(6f, 2f, 2f, Color.BLACK)
        if (!isNext) tv.setSingleLine(true)
        val shape = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, if (isNext) intArrayOf(Color.BLACK, Color.BLACK) else gradientColors)
        shape.shape = GradientDrawable.OVAL
        if (isNext) shape.setStroke(4, Color.parseColor("#00FF00"))
        frame.background = shape
        frame.elevation = 10f
        val lp = FrameLayout.LayoutParams(size, size)
        frame.addView(tv, lp)
        return frame
    }

    private fun createLayoutParams(x: Int, y: Int, width: Int, height: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(width, height, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.TOP or Gravity.START
        params.x = x; params.y = y
        return params
    }

    private fun copyToClipboard(category: String, subCategory: String) {
        val messages = categoryData[category]?.get(subCategory) ?: return
        val key = "$category-$subCategory"
        val index = categoryIndices.getOrDefault(key, 0)
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("QD message", messages[index]))
        val toastText = if (category == "DM") "DM Copied ✔" else "Comm Copied ✔"
        Toast.makeText(this, toastText, Toast.LENGTH_SHORT).show()
        categoryIndices[key] = (index + 1) % messages.size
        collapse()
    }
    
    private fun copySpecialMessage(label: String) {
        val messages = categoryData["Special"]?.get(label) ?: return
        val key = "Special-$label"
        val index = categoryIndices.getOrDefault(key, 0)
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("QD special message", messages[index]))
        Toast.makeText(this, "$label Copied ✔", Toast.LENGTH_SHORT).show()
        categoryIndices[key] = (index + 1) % messages.size
        if (!hideMainBubble) collapse()
    }

    private fun safeAddView(view: View, params: WindowManager.LayoutParams) {
        try {
            val wm = windowManager ?: return
            if (view.parent == null) {
                wm.addView(view, params)
            }
        } catch (e: Exception) {}
    }

    private fun safeRemoveView(view: View?) {
        try {
            val wm = windowManager ?: return
            if (view != null && view.parent != null) {
                wm.removeView(view)
            }
        } catch (e: Exception) {}
    }

    private fun safeUpdateView(view: View, params: WindowManager.LayoutParams) {
        try {
            val wm = windowManager ?: return
            if (view.parent != null) {
                wm.updateViewLayout(view, params)
            }
        } catch (e: Exception) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        try { unregisterReceiver(settingsReceiver) } catch (e: Exception) {}
        safeRemoveView(mainBubble)
        removeNextBubble()
        clearSubBubbles()
        super.onDestroy()
    }
}
