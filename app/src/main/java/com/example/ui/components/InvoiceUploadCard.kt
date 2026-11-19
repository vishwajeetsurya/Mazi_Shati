package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimaryText
import com.example.ui.theme.EmeraldSecondaryText
import com.example.ui.theme.ExpenseCardSurface
import com.example.ui.theme.ExpenseEmeraldAccent
import com.example.ui.theme.ExpenseTileUnselectedBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/**
 * Reusable Dashed Emerald Invoice / Bill Upload Card using Android zero-permission Photo Picker.
 */
@Composable
fun InvoiceUploadCard(
    invoiceUrl: String?,
    isUploading: Boolean,
    isMarathi: Boolean,
    onImageSelected: (Uri) -> Unit,
    onRemoveImage: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "invoice_upload"
) {
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onImageSelected(uri)
        }
    }

    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = invoiceUrl) {
        value = if (invoiceUrl.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    when {
                        invoiceUrl.startsWith("http://") || invoiceUrl.startsWith("https://") -> {
                            URL(invoiceUrl).openStream().use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }
                        invoiceUrl.startsWith("file://") -> {
                            val file = File(Uri.parse(invoiceUrl).path.orEmpty())
                            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                        }
                        else -> {
                            context.contentResolver.openInputStream(Uri.parse(invoiceUrl))?.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }
                    }
                }.getOrNull()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isMarathi) "पावती / बिल फोटो (पर्यायी)" else "INVOICE IMAGE / BILL (OPTIONAL)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = EmeraldSecondaryText
        )

        val dashColor = ExpenseEmeraldAccent.copy(alpha = 0.55f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpenseCardSurface)
                .drawBehind {
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                        )
                    )
                }
                .clickable(enabled = !isUploading) {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
                .padding(16.dp)
                .testTag("${testTagPrefix}_box"),
            contentAlignment = Alignment.Center
        ) {
            when {
                isUploading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = ExpenseEmeraldAccent,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = if (isMarathi) "पावती अपलोड होत आहे..." else "Uploading invoice image...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ExpenseEmeraldAccent
                        )
                    }
                }

                !invoiceUrl.isNullOrBlank() -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap!!,
                                contentDescription = if (isMarathi) "पावती पूर्वावलोकन" else "Uploaded invoice preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ExpenseTileUnselectedBg)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ExpenseTileUnselectedBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = ExpenseEmeraldAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ExpenseEmeraldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isMarathi) "पावती जोडली गेली" else "Invoice Image Attached",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimaryText
                                )
                            }
                            Text(
                                text = if (isMarathi) "बदलण्यासाठी टॅप करा" else "Tap to replace image",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSecondaryText
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = ExpenseTileUnselectedBg,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = onRemoveImage,
                                modifier = Modifier.testTag("${testTagPrefix}_remove")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isMarathi) "पावती काढा" else "Remove invoice image",
                                    tint = EmeraldPrimaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ExpenseEmeraldAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = if (isMarathi) "पावती अपलोड करा" else "Upload invoice icon",
                                tint = ExpenseEmeraldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isMarathi) "पावती फोटो अपलोड करण्यासाठी क्लिक करा" else "Click to Upload Invoice Image",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimaryText,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "JPG, PNG, GIF UP TO 5MB",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            color = EmeraldSecondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
