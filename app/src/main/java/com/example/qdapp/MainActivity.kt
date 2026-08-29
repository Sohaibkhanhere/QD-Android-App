package com.example.qdapp

import android.app.ActivityManager
import android.content.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.qdapp.ui.theme.QDAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            startFloatingService()
        } else {
            Toast.makeText(this, "Overlay permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    private var profileIndexState = mutableIntStateOf(0)

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.qdapp.UPDATE_PROFILE_INDEX") {
                val prefs = getSharedPreferences("qd_profile_prefs", Context.MODE_PRIVATE)
                profileIndexState.intValue = prefs.getInt("current_index", 0)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // 1. Official SplashScreen API call - This improves boot speed and eliminates white flash
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        // --- INITIAL STATE MANAGEMENT ---
        val profilePrefs = getSharedPreferences("qd_profile_prefs", Context.MODE_PRIVATE)
        profileIndexState.intValue = profilePrefs.getInt("current_index", 0)

        val filter = IntentFilter("com.example.qdapp.UPDATE_PROFILE_INDEX")
        try {
            if (Build.VERSION.SDK_INT >= 33) { // Android 13+
                registerReceiver(updateReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(updateReceiver, filter)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            QDAppTheme {
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                var selectedItem by remember { mutableStateOf("Chathead Panel") }
                val themeColor = Color(0xFF151C24)

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = themeColor
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            NavigationDrawerItem(
                                label = { Text("Chathead Panel", color = Color.White) },
                                selected = selectedItem == "Chathead Panel",
                                onClick = {
                                    selectedItem = "Chathead Panel"
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color(0xFFF4A850).copy(alpha = 0.2f),
                                    unselectedContainerColor = Color.Transparent
                                )
                            )
                            NavigationDrawerItem(
                                label = { Text("Cost Calculator", color = Color.White) },
                                selected = selectedItem == "Cost Calculator",
                                onClick = {
                                    selectedItem = "Cost Calculator"
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color(0xFFF4A850).copy(alpha = 0.2f),
                                    unselectedContainerColor = Color.Transparent
                                )
                            )
                            NavigationDrawerItem(
                                label = { Text("Profile Loader", color = Color.White) },
                                selected = selectedItem == "Profile Loader",
                                onClick = {
                                    selectedItem = "Profile Loader"
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color(0xFFF4A850).copy(alpha = 0.2f),
                                    unselectedContainerColor = Color.Transparent
                                )
                            )
                        }
                    }
                ) {
                    Scaffold(
                        containerColor = themeColor,
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = themeColor,
                                    titleContentColor = Color.White,
                                    navigationIconContentColor = Color(0xFFF4A850)
                                ),
                                title = { Text(selectedItem, color = Color.White) },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        scope.launch { drawerState.open() }
                                    }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                                    }
                                }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .background(themeColor)
                        ) {
                            when (selectedItem) {
                                "Chathead Panel" -> ChatheadPanelScreen()
                                "Cost Calculator" -> CalculatorPanelContent()
                                "Profile Loader" -> ProfileLoaderScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ProfileLoaderScreen() {
        val context = LocalContext.current
        val prefs = remember { context.getSharedPreferences("qd_profile_prefs", Context.MODE_PRIVATE) }
        
        var linksInput by remember { mutableStateOf(prefs.getString("links_input", "") ?: "") }
        var profileLinks by remember { mutableStateOf(prefs.getString("profile_links", "")?.split("\n")?.filter { it.isNotBlank() } ?: listOf<String>()) }
        var isLoaderActive by remember { mutableStateOf(prefs.getBoolean("is_active", false)) }
        var jumpInput by remember { mutableStateOf("") }
        
        val neonColor = Color(0xFF00FF00)
        val listState = rememberLazyListState()

        LaunchedEffect(profileIndexState.intValue) {
            if (profileLinks.isNotEmpty() && profileIndexState.intValue in profileLinks.indices) {
                listState.animateScrollToItem(profileIndexState.intValue)
            }
        }

        LaunchedEffect(profileLinks, profileIndexState.intValue, isLoaderActive) {
            prefs.edit().apply {
                putString("profile_links", profileLinks.joinToString("\n"))
                putInt("current_index", profileIndexState.intValue)
                putBoolean("is_active", isLoaderActive)
                apply()
            }
            
            if (FloatingBubbleService.isRunning) {
                val intent = Intent(context, FloatingBubbleService::class.java).apply {
                    action = FloatingBubbleService.ACTION_UPDATE_PROFILES
                }
                try {
                    context.startService(intent)
                } catch (e: Exception) {}
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                prefs.edit().putString("links_input", linksInput).apply()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { 
                        isLoaderActive = !isLoaderActive
                        checkPermissionAndToggleBubble(isLoaderActive)
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Floating NEXT Button", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (isLoaderActive) "Active" else "Hidden", color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = isLoaderActive, onCheckedChange = { 
                            isLoaderActive = it
                            checkPermissionAndToggleBubble(it)
                        }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF00FF00)))
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = jumpInput,
                                onValueChange = { jumpInput = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Jump to #", color = Color.Gray, fontSize = 12.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = neonColor, unfocusedBorderColor = Color.Gray)
                            )
                            Button(
                                onClick = {
                                    val index = jumpInput.toIntOrNull()?.minus(1)
                                    if (index != null && index in profileLinks.indices) {
                                        profileIndexState.intValue = index
                                        jumpInput = ""
                                        openProfile(context, profileLinks[index])
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF4A850)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("GO", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Button(
                            onClick = {
                                profileLinks = linksInput.split("\n").filter { it.isNotBlank() }
                                prefs.edit().putString("links_input", linksInput).apply()
                                if (profileIndexState.intValue >= profileLinks.size) {
                                    profileIndexState.intValue = 0
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Load Profiles", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("List (${profileLinks.size})", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { if (profileLinks.isEmpty()) 0f else (profileIndexState.intValue + 1).toFloat() / profileLinks.size },
                                    modifier = Modifier.size(40.dp),
                                    color = neonColor,
                                    strokeWidth = 3.dp,
                                    trackColor = Color.Gray.copy(alpha = 0.2f),
                                )
                                Text("${if (profileLinks.isEmpty()) 0 else profileIndexState.intValue + 1}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color(0xFF333333).copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(profileLinks) { index, link ->
                                val isSelected = index == profileIndexState.intValue
                                val username = extractUsername(link)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) neonColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(1.dp, if (isSelected) neonColor else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable {
                                            profileIndexState.intValue = index
                                            openProfile(context, link)
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(modifier = Modifier.size(20.dp), shape = CircleShape, color = if (isSelected) neonColor else Color.DarkGray) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("${index + 1}", color = if (isSelected) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = username, color = if (isSelected) Color.White else Color.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Paste Links", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (linksInput.isNotEmpty()) {
                                IconButton(onClick = { linksInput = ""; profileLinks = emptyList(); profileIndexState.intValue = 0 }, modifier = Modifier.size(20.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red.copy(alpha = 0.6f))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = linksInput,
                            onValueChange = { linksInput = it },
                            modifier = Modifier.fillMaxWidth().height(80.dp),
                            placeholder = { Text("List here...", color = Color.Gray, fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = neonColor, unfocusedBorderColor = Color.Gray)
                        )
                    }
                }
            }
        }
    }

    private fun extractUsername(url: String): String {
        return try {
            val uri = Uri.parse(if (!url.startsWith("http")) "https://$url" else url)
            val path = uri.path?.trim('/') ?: return url
            if (path.isEmpty()) return url
            path.split('/').lastOrNull { it.isNotEmpty() } ?: url
        } catch (e: Exception) {
            url
        }
    }

    private fun checkPermissionAndToggleBubble(show: Boolean) {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            overlayPermissionLauncher.launch(intent)
        } else {
            if (!FloatingBubbleService.isRunning && show) {
                startFloatingService()
            }
            val intent = Intent(this, FloatingBubbleService::class.java).apply {
                action = FloatingBubbleService.ACTION_TOGGLE_NEXT_BUBBLE
                putExtra("show", show)
            }
            try {
                startService(intent)
            } catch (e: Exception) {}
        }
    }

    private fun openProfile(context: Context, link: String) {
        val url = link.trim()
        if (url.isNotEmpty()) {
            val finalUrl = if (!url.startsWith("http")) "https://$url" else url
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Error opening link", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @Composable
    fun ChatheadPanelScreen() {
        val context = LocalContext.current
        val prefs = remember { context.getSharedPreferences("qd_prefs", Context.MODE_PRIVATE) }
        
        var isServiceRunning by remember { mutableStateOf(FloatingBubbleService.isRunning) }
        var bubbleSize by remember { mutableFloatStateOf(prefs.getInt("bubble_size", 160).toFloat()) }
        var hideMainBubble by remember { mutableStateOf(prefs.getBoolean("hide_main_bubble", false)) }
        var isNicheMode by remember { mutableStateOf(prefs.getBoolean("niche_mode", false)) }
        var isCombinedMode by remember { mutableStateOf(prefs.getBoolean("combined_mode", false)) }
        var isQuickCopyExpanded by remember { mutableStateOf(false) }

        // Periodically refresh service status
        LaunchedEffect(Unit) {
            while(true) {
                kotlinx.coroutines.delay(1000)
                isServiceRunning = FloatingBubbleService.isRunning
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth().clickable { isQuickCopyExpanded = !isQuickCopyExpanded }.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("📌", fontSize = 18.sp); Spacer(modifier = Modifier.width(8.dp))
                                Text("Quick Copy Messages", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Icon(imageVector = if (isQuickCopyExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White)
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = Color.Gray.copy(alpha = 0.3f), thickness = 1.dp)
                        AnimatedVisibility(visible = isQuickCopyExpanded) { Box(modifier = Modifier.heightIn(max = 500.dp)) { QuickCopyList(context) } }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth().clickable { 
                    isServiceRunning = !isServiceRunning
                    if (isServiceRunning) checkPermissionAndStart() else context.stopService(Intent(context, FloatingBubbleService::class.java))
                }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("QD Chathead Menu", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (isServiceRunning) "Active" else "Inactive", color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = isServiceRunning, onCheckedChange = {
                            isServiceRunning = it
                            if (it) checkPermissionAndStart() else context.stopService(Intent(context, FloatingBubbleService::class.java))
                        }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF4CAF50)))
                    }
                }

                Card(modifier = Modifier.fillMaxWidth().clickable { 
                    hideMainBubble = !hideMainBubble
                    prefs.edit().putBoolean("hide_main_bubble", hideMainBubble).apply()
                    if (isServiceRunning) {
                        val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                        updateIntent.setPackage(packageName)
                        context.sendBroadcast(updateIntent)
                    }
                }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Main 'QD' Bubble", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Show DM/Comm directly", color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = hideMainBubble, onCheckedChange = {
                            hideMainBubble = it
                            prefs.edit().putBoolean("hide_main_bubble", it).apply()
                            if (isServiceRunning) {
                                val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                                updateIntent.setPackage(packageName)
                                context.sendBroadcast(updateIntent)
                            }
                        }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFF4A850)))
                    }
                }

                Card(modifier = Modifier.fillMaxWidth().clickable { 
                    isCombinedMode = !isCombinedMode
                    if (isCombinedMode) isNicheMode = false
                    prefs.edit().putBoolean("combined_mode", isCombinedMode).putBoolean("niche_mode", isNicheMode).apply()
                    if (isServiceRunning) {
                        val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                        updateIntent.setPackage(packageName)
                        context.sendBroadcast(updateIntent)
                    }
                }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Combined Script Mode", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Show DM, Comm, SM together", color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = isCombinedMode, onCheckedChange = {
                            isCombinedMode = it
                            if (it) isNicheMode = false 
                            prefs.edit().putBoolean("combined_mode", it).putBoolean("niche_mode", isNicheMode).apply()
                            if (isServiceRunning) {
                                val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                                updateIntent.setPackage(packageName)
                                context.sendBroadcast(updateIntent)
                            }
                        }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF00BCD4)))
                    }
                }

                Card(modifier = Modifier.fillMaxWidth().clickable { 
                    isNicheMode = !isNicheMode
                    if (isNicheMode) isCombinedMode = false
                    prefs.edit().putBoolean("niche_mode", isNicheMode).putBoolean("combined_mode", isCombinedMode).apply()
                    if (isServiceRunning) {
                        val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                        updateIntent.setPackage(packageName)
                        context.sendBroadcast(updateIntent)
                    }
                }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Special Script Mode", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Show Music, Biker, Gamer, G Units", color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = isNicheMode, onCheckedChange = {
                            isNicheMode = it
                            if (it) isCombinedMode = false 
                            prefs.edit().putBoolean("niche_mode", it).putBoolean("combined_mode", isCombinedMode).apply()
                            if (isServiceRunning) {
                                val updateIntent = Intent("com.example.qdapp.UPDATE_SETTINGS")
                                updateIntent.setPackage(packageName)
                                context.sendBroadcast(updateIntent)
                            }
                        }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF9C27B0)))
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2730))) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Adjust Chathead Size", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Slider(value = bubbleSize, onValueChange = { bubbleSize = it; updateBubbleSize(context, it.toInt()) }, valueRange = 100f..250f, colors = SliderDefaults.colors(thumbColor = Color(0xFF4CAF50), activeTrackColor = Color(0xFF4CAF50)))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Text("Reset", color = Color(0xFF4CAF50), modifier = Modifier.clickable { bubbleSize = 160f; updateBubbleSize(context, 160) })
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun QuickCopyList(context: Context) {
        val messages = remember {
            listOf(
                MessageGroup("DESIGN SEND", listOf(
                    MessageItem("Mail Subject", "Your Design “X” Is Ready – Files Attached"),
                    MessageItem("Mail Body", "Hey!\nYour design for “X” is ready. Please find the attached files.\nLet me know if you’d like any tweaks or extra formats — happy to help!\n\nLooking forward to your feedback.")
                )),
                MessageGroup("INVOICE DETAIL", listOf(
                    MessageItem("Payment Link", "Here’s the link where you can make the payment:\nhttp://paypal.me/quantumdigitizing\n\nYou can also use my PayPal email: paypalquantumdigitizing@gmail.com"),
                    MessageItem("FNF Request", "And if you send the payment as Friends & Family (FNF), that would be great for us, we’d really appreciate it.")
                )),
                MessageGroup("REFER", listOf(MessageItem(null, "If you're happy with the quality, feel free to refer us to anyone who needs vector art, embroidery digitizing, custom patches or cap work. I’d truly appreciate it 🙌"))),
                MessageGroup("CLIENT REPLIES", listOf(
                    MessageItem("No Thanks", "No problem at all 😊 If you ever need help with vector art, embroidery digitizing, caps or custom patches, feel free to reach out anytime."),
                    MessageItem("I Do Work Myself", "Totally understand 👍 It’s great that you handle everything yourself. If things ever get busy or you need an extra hand, feel free to reach out anytime."),
                    MessageItem("Not Interested", "No worries 😊 Thanks for your time. If you ever need support with digitizing, vector work, caps or patches in the future, I’d be glad to help."),
                    MessageItem("Okay, Show Me a Sample", "Sure 😊 You can check our recent work on our page: @Quantumdigitizing\nLet me know which type of work you’d like to see and I’ll share a specific sample."),
                    MessageItem("Seen but No Reply", "Hi there 👋 Just checking in if you're still considering digitizing, vector work, custom patches or caps, I’d love to help out.")
                )),
                MessageGroup("PATCH TYPE", listOf(MessageItem(null, "We provide Embroidery Patches, Woven Patches, Chenille Patches, PVC Patches, Printed Sublimation Patches, Leather Patches and Applique Patches."))),
                MessageGroup("OUR SERVICES", listOf(MessageItem(null, "We provide professional embroidery digitizing, vector art conversion, custom patch production and cap embroidery services with fast turnaround and clean results."))),
                MessageGroup("FOLLOW UP", listOf(
                    MessageItem("Follow-Up 1", "Hey! 😊 just returning here in case my previous message didn't go through. Happens often when inboxes fill up 😅"),
                    MessageItem("Follow-Up 2", "Hi 👋 not sure if the timing was right before, would another time work better to talk about it?")
                )),
                MessageGroup("SHIPMENT DETAILS", listOf(
                    MessageItem(null, "Please fill this form for the shipping thanks\n\nFull Name : \nCountry : \nState : \npostal code : \ncomplete address : \ncontact number :")
                ))
            )
        }
        val expandedSubGroups = remember { mutableStateMapOf<String, Boolean>() }
        LazyColumn(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            itemsIndexed(messages) { index, group ->
                val isExp = expandedSubGroups[group.title] ?: false
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().clickable { expandedSubGroups[group.title] = !isExp }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(modifier = Modifier.size(22.dp), shape = RoundedCornerShape(4.dp), color = Color(0xFF455A64)) { Box(contentAlignment = Alignment.Center) { Text(text = (index + 1).toString(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = group.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFFF4A850), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Icon(imageVector = if (isExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    if (isExp) {
                        group.list.forEach { item ->
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { copyToClipboard(context, item.content) }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C))) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (item.title != null) Text(text = item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                                    Text(text = item.content, color = Color.Gray, fontSize = 14.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    data class MessageGroup(val title: String, val list: List<MessageItem>)
    data class MessageItem(val title: String?, val content: String)

    private fun copyToClipboard(context: Context, text: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("QD Message", text))
            Toast.makeText(context.applicationContext, "Copied ✔", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { e.printStackTrace() }
    }

    @Composable
    fun PlaceholderScreen(text: String) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = text, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
    }

    private fun checkPermissionAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            overlayPermissionLauncher.launch(intent)
        } else {
            startFloatingService()
        }
    }

    private fun startFloatingService() {
        val intent = Intent(this, FloatingBubbleService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try { startService(intent) } catch (e2: Exception) {}
        }
    }

    private fun updateBubbleSize(context: Context, size: Int) {
        context.getSharedPreferences("qd_prefs", Context.MODE_PRIVATE).edit().putInt("bubble_size", size).apply()
        val updateIntent = Intent("com.example.qdapp.UPDATE_SIZE")
        updateIntent.putExtra("size", size)
        updateIntent.setPackage(packageName)
        context.sendBroadcast(updateIntent)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(updateReceiver) } catch (e: Exception) {}
    }
}
