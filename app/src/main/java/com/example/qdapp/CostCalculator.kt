package com.example.qdapp

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

@Composable
fun CalculatorPanelContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        ExpandableCard(title = "🎨 Design Cost") {
            DesignCostCalculator()
        }

        Spacer(modifier = Modifier.height(16.dp))

        ExpandableCard(title = "📌 Patch Cost") {
            PatchCostCalculator()
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignCostCalculator() {
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var paymentMethod by remember { mutableStateOf("PayPal") }
    var conversionRate by remember { mutableStateOf("260") }
    var internalCost by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGenerating by remember { mutableStateOf(false) }

    LaunchedEffect(paymentMethod) {
        if (paymentMethod == "CashApp") conversionRate = "230"
        else if (paymentMethod == "PayPal") conversionRate = "260"
    }

    val amt = amount.toDoubleOrNull() ?: 0.0
    val rate = conversionRate.toDoubleOrNull() ?: 1.0
    val iCost = internalCost.toDoubleOrNull() ?: 0.0
    val fee = if (paymentMethod == "PayPal") (amt * 0.044) + 0.30 else 0.0
    val netAmount = amt - fee
    val netPKR = netAmount * rate
    val profit = netPKR - iCost

    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        CalculatorTextField(value = amount, onValueChange = { amount = it }, label = "Amount", keyboardType = KeyboardType.Number)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalculatorDropdown(selectedOption = currency, options = listOf("USD", "PKR", "EUR"), onOptionSelected = { currency = it }, label = "Currency", modifier = Modifier.weight(1f))
            CalculatorDropdown(selectedOption = paymentMethod, options = listOf("PayPal", "CashApp"), onOptionSelected = { paymentMethod = it }, label = "Method", modifier = Modifier.weight(1f))
        }
        CalculatorTextField(value = conversionRate, onValueChange = { conversionRate = it }, label = "Conversion Rate", keyboardType = KeyboardType.Number)
        CalculatorTextField(value = internalCost, onValueChange = { internalCost = it }, label = "Internal Cost (PKR)", keyboardType = KeyboardType.Number, isLast = true)

        ResultCard(title = "Design Cost Result") {
            ResultRow("Total Amount", "$amt $currency")
            ResultRow("Payment Fee", String.format(Locale.US, "%.2f", fee) + " " + currency)
            ResultRow("Net Amount", String.format(Locale.US, "%.2f", netAmount) + " " + currency)
            HorizontalDivider(color = Color(0xFF333333), modifier = Modifier.padding(vertical = 8.dp))
            ResultRow("Net in PKR", String.format(Locale.US, "%.0f", netPKR) + " PKR")
            ResultRow("Internal Cost", String.format(Locale.US, "%.0f", iCost) + " PKR")
            ResultRow("Final Profit", String.format(Locale.US, "%.0f", profit) + " PKR", isProfit = true, valueColor = if (profit >= 0) Color(0xFF46C816) else Color.Red)

            Button(
                onClick = {
                    if (isGenerating) return@Button
                    isGenerating = true
                    val data = linkedMapOf(
                        "Calculator" to "Design Cost",
                        "Total Amount" to "$amt $currency",
                        "Payment Fee" to String.format(Locale.US, "%.2f", fee) + " " + currency,
                        "Net Amount" to String.format(Locale.US, "%.2f", netAmount) + " " + currency,
                        "Net in PKR" to String.format(Locale.US, "%.0f", netPKR) + " PKR",
                        "Internal Cost" to String.format(Locale.US, "%.0f", iCost) + " PKR",
                        "Final Profit" to String.format(Locale.US, "%.0f", profit) + " PKR"
                    )
                    scope.launch {
                        saveResultAsJpeg(context, data, profit >= 0)
                        isGenerating = false
                    }
                },
                modifier = Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA726)),
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (isGenerating) "Generating..." else "Generate JPEG", fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatchCostCalculator() {
    var amount by remember { mutableStateOf("") }
    var patchType by remember { mutableStateOf("Embroidery") }
    var currency by remember { mutableStateOf("USD") }
    var paymentMethod by remember { mutableStateOf("PayPal") }
    var conversionRate by remember { mutableStateOf("260") }
    var internalCost by remember { mutableStateOf("") }
    var deliveryCost by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGenerating by remember { mutableStateOf(false) }

    LaunchedEffect(paymentMethod) {
        if (paymentMethod == "CashApp") conversionRate = "230"
        else if (paymentMethod == "PayPal") conversionRate = "260"
    }

    val amt = amount.toDoubleOrNull() ?: 0.0
    val rate = conversionRate.toDoubleOrNull() ?: 1.0
    val iCost = internalCost.toDoubleOrNull() ?: 0.0
    val dCost = deliveryCost.toDoubleOrNull() ?: 0.0
    val fee = if (paymentMethod == "PayPal") (amt * 0.044) + 0.30 else 0.0
    val netAmount = amt - fee
    val netReceivedPKR = netAmount * rate
    val totalExpensePKR = iCost + dCost
    val profit = netReceivedPKR - totalExpensePKR

    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        CalculatorTextField(value = amount, onValueChange = { amount = it }, label = "Amount", keyboardType = KeyboardType.Number)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalculatorDropdown(selectedOption = patchType, options = listOf("Embroidery", "Woven", "Chenille", "PVC", "Sublimation", "Leather", "Applique"), onOptionSelected = { patchType = it }, label = "Patch Type", modifier = Modifier.weight(1f))
            CalculatorDropdown(selectedOption = currency, options = listOf("USD", "PKR", "EUR"), onOptionSelected = { currency = it }, label = "Currency", modifier = Modifier.weight(1f))
        }
        CalculatorDropdown(selectedOption = paymentMethod, options = listOf("PayPal", "CashApp"), onOptionSelected = { paymentMethod = it }, label = "Payment Method")
        CalculatorTextField(value = conversionRate, onValueChange = { conversionRate = it }, label = "Conversion Rate", keyboardType = KeyboardType.Number)
        CalculatorTextField(value = internalCost, onValueChange = { internalCost = it }, label = "Internal Cost (PKR)", keyboardType = KeyboardType.Number)
        CalculatorTextField(value = deliveryCost, onValueChange = { deliveryCost = it }, label = "Delivery Charges (PKR)", keyboardType = KeyboardType.Number, isLast = true)

        ResultCard(title = "Patch Cost Result") {
            ResultRow("Patch Type", patchType)
            ResultRow("Total Amount", "$amt $currency")
            ResultRow("Net Received", String.format(Locale.US, "%.2f", netAmount) + " " + currency)
            HorizontalDivider(color = Color(0xFF333333), modifier = Modifier.padding(vertical = 8.dp))
            ResultRow("Net in PKR", String.format(Locale.US, "%.0f", netReceivedPKR) + " PKR")
            ResultRow("Internal Cost", String.format(Locale.US, "%.0f", iCost) + " PKR")
            ResultRow("Delivery Charges", String.format(Locale.US, "%.0f", dCost) + " PKR")
            ResultRow("Total Expense", String.format(Locale.US, "%.0f", totalExpensePKR) + " PKR")
            ResultRow("Net Profit", String.format(Locale.US, "%.0f", profit) + " PKR", isProfit = true, valueColor = if (profit >= 0) Color(0xFF46C816) else Color.Red)

            Button(
                onClick = {
                    if (isGenerating) return@Button
                    isGenerating = true
                    val data = linkedMapOf(
                        "Calculator" to "Patch Cost",
                        "Patch Type" to patchType,
                        "Total Amount" to "$amt $currency",
                        "Net Received" to String.format(Locale.US, "%.2f", netAmount) + " " + currency,
                        "Net in PKR" to String.format(Locale.US, "%.0f", netReceivedPKR) + " PKR",
                        "Internal Cost" to String.format(Locale.US, "%.0f", iCost) + " PKR",
                        "Delivery Charges" to String.format(Locale.US, "%.0f", dCost) + " PKR",
                        "Total Expense" to String.format(Locale.US, "%.0f", totalExpensePKR) + " PKR",
                        "Net Profit" to String.format(Locale.US, "%.0f", profit) + " PKR"
                    )
                    scope.launch {
                        saveResultAsJpeg(context, data, profit >= 0)
                        isGenerating = false
                    }
                },
                modifier = Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA726)),
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (isGenerating) "Generating..." else "Generate JPEG", fontSize = 12.sp)
            }
        }
    }
}

suspend fun saveResultAsJpeg(context: Context, data: Map<String, String>, isSuccess: Boolean) {
    withContext(Dispatchers.IO) {
        try {
            val width = 800
            val height = 1100
            val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888).applyCanvas {
                drawColor("#0A0A0A".toColorInt())

                val paint = Paint().apply { isAntiAlias = true }

                paint.color = "#1E1E1E".toColorInt()
                drawRoundRect(RectF(20f, 20f, 780f, 1080f), 40f, 40f, paint)

                paint.color = "#FFA726".toColorInt()
                paint.textSize = 50f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                drawText(data["Calculator"] ?: "Result", 60f, 100f, paint)

                paint.color = "#333333".toColorInt()
                paint.strokeWidth = 3f
                drawLine(60f, 140f, 740f, 140f, paint)

                paint.textSize = 36f
                var y = 220f

                data.forEach { (key, value) ->
                    if (key != "Calculator") {
                        paint.color = android.graphics.Color.GRAY
                        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                        drawText(key, 60f, y, paint)

                        if (key.contains("Profit")) {
                            paint.color = if (isSuccess) "#46C816".toColorInt() else android.graphics.Color.RED
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        } else {
                            paint.color = android.graphics.Color.WHITE
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }

                        val valueWidth = paint.measureText(value)
                        drawText(value, 740f - valueWidth, y, paint)

                        y += 85f

                        if (key == "Net Amount" || key == "Net Received") {
                            paint.color = "#333333".toColorInt()
                            drawLine(60f, y - 40f, 740f, y - 40f, paint)
                            y += 40f
                        }
                    }
                }

                try {
                    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.qdwhitelogo)
                    if (logo != null) {
                        val logoWidth = 260f
                        val aspectRatio = logo.height.toFloat() / logo.width.toFloat()
                        val logoHeight = logoWidth * aspectRatio
                        val logoX = (width - logoWidth) / 2f
                        val logoY = 820f
                        val logoRect = RectF(logoX, logoY, logoX + logoWidth, logoY + logoHeight)

                        val logoPaint = Paint().apply {
                            isAntiAlias = true
                            isFilterBitmap = true
                            alpha = 102
                        }
                        drawBitmap(logo, null, logoRect, logoPaint)
                    }
                } catch (ignore: Exception) {}

                paint.color = "#444444".toColorInt()
                paint.textSize = 28f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val footerText = "Generated by Quantum Digitizing"
                val footerWidth = paint.measureText(footerText)
                drawText(footerText, (width - footerWidth) / 2f, 1040f, paint)
            }

            val filename = "QD_Cost_${System.currentTimeMillis()}.jpg"
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ChatheadPanel")
                }
            }

            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Saved to Gallery ✔", Toast.LENGTH_LONG).show()
                    }
                }
            }

        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error saving: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
fun ResultCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color(0xFFFFA726), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun ResultRow(label: String, value: String, isProfit: Boolean = false, valueColor: Color = Color.White) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 14.sp)
        Text(value, color = valueColor, fontWeight = if (isProfit) FontWeight.ExtraBold else FontWeight.Medium, fontSize = 14.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorTextField(value: String, onValueChange: (String) -> Unit, label: String, keyboardType: KeyboardType, isLast: Boolean = false) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = if (isLast) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus() }),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF46C816),
            unfocusedBorderColor = Color(0xFF333333),
            focusedLabelColor = Color(0xFF46C816),
            unfocusedLabelColor = Color.Gray,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorDropdown(selectedOption: String, options: List<String>, onOptionSelected: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier.padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF46C816),
                unfocusedBorderColor = Color(0xFF333333),
                focusedLabelColor = Color(0xFF46C816),
                unfocusedLabelColor = Color.Gray,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(Color(0xFF222222))) {
            options.forEach { selectionOption ->
                DropdownMenuItem(text = { Text(text = selectionOption, color = Color.White) }, onClick = { onOptionSelected(selectionOption); expanded = false })
            }
        }
    }
}

@Composable
fun ExpandableCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val rotationAngle by animateFloatAsState(targetValue = if (expanded) 180f else 0f)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF222222))) {
        Column {
            Row(modifier = Modifier.clickable { expanded = !expanded }.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.rotate(rotationAngle))
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    HorizontalDivider(color = Color(0xFF333333))
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}
