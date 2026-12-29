package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeBitmapToBase64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Decodes a bitmap safely from a content [Uri] with downsampling and EXIF rotation correction.
 */
fun decodeSampledBitmapFromUri(
    context: Context,
    uri: Uri,
    maxDim: Int = 1280
): Result<Bitmap> = try {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, boundsOpts)
    } ?: return Result.failure(IllegalStateException("ছবিটি পড়া সম্ভব হয়নি।"))

    var sampleSize = 1
    val srcMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
    while (srcMax / (sampleSize * 2) >= maxDim && srcMax > 0) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return Result.failure(IllegalStateException("বৈধ ছবি ফাইল নির্বাচন করুন।"))

    val rotationDegrees = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) {
        0f
    }

    val oriented = if (rotationDegrees != 0f) {
        val m = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        if (rotated != decoded) decoded.recycle()
        rotated
    } else {
        decoded
    }
    Result.success(oriented)
} catch (e: Exception) {
    Result.failure(e)
}

private fun rotateBitmap90(source: Bitmap): Bitmap {
    val m = Matrix().apply { postRotate(90f) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
}

/**
 * Interactive circular Profile Photo Crop & Reposition Dialog.
 * Supports drag-to-pan, pinch-to-zoom, zoom slider, 90° rotation, and reset.
 */
@Composable
fun ProfileImageCropDialog(
    sourceBitmap: Bitmap,
    isEn: Boolean,
    outputSizePx: Int = 256,
    maxBytes: Int = 90_000,
    maxBase64Len: Int = 135_000,
    onDismiss: () -> Unit,
    onCropped: (base64: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var rotationSteps by remember(sourceBitmap) { mutableIntStateOf(0) }
    val workingBitmap = remember(sourceBitmap, rotationSteps) {
        var bmp = sourceBitmap
        repeat(rotationSteps % 4) {
            bmp = rotateBitmap90(bmp)
        }
        bmp
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var userZoom by remember(rotationSteps) { mutableFloatStateOf(1f) }
    var offsetX by remember(rotationSteps) { mutableFloatStateOf(0f) }
    var offsetY by remember(rotationSteps) { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isCropping by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cropDiameterFraction = 0.80f

    fun clampOffsets(rawX: Float, rawY: Float, zoom: Float, vp: IntSize, bmp: Bitmap): Pair<Float, Float> {
        if (vp.width <= 0 || vp.height <= 0) return 0f to 0f
        val cropDiameter = min(vp.width, vp.height) * cropDiameterFraction
        val baseScale = max(cropDiameter / bmp.width.toFloat(), cropDiameter / bmp.height.toFloat())
        val renderedW = bmp.width * baseScale * zoom
        val renderedH = bmp.height * baseScale * zoom
        val maxOffX = ((renderedW - cropDiameter) / 2f).coerceAtLeast(0f)
        val maxOffY = ((renderedH - cropDiameter) / 2f).coerceAtLeast(0f)
        return rawX.coerceIn(-maxOffX, maxOffX) to rawY.coerceIn(-maxOffY, maxOffY)
    }

    val bmpW = workingBitmap.width.toFloat().coerceAtLeast(1f)
    val bmpH = workingBitmap.height.toFloat().coerceAtLeast(1f)
    val vpW = viewportSize.width.toFloat().coerceAtLeast(1f)
    val vpH = viewportSize.height.toFloat().coerceAtLeast(1f)
    val cropDiameter = min(vpW, vpH) * cropDiameterFraction
    val baseScale = max(cropDiameter / bmpW, cropDiameter / bmpH)
    val imageDisplayW = bmpW * baseScale
    val imageDisplayH = bmpH * baseScale

    Dialog(
        onDismissRequest = { if (!isCropping) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Crop & Adjust Photo" else "ছবি ক্রপ ও পজিশন ঠিক করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) "Drag to reposition • Pinch or slide to zoom"
                            else "টেনে পজিশন ঠিক করুন • জুম করে ফ্রেমে বসান",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { if (!isCropping) onDismiss() },
                        modifier = Modifier.testTag("crop_dialog_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Close" else "বন্ধ করুন")
                    }
                }

                // Interactive Crop Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0E1318))
                        .clipToBounds()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(workingBitmap, viewportSize) {
                            detectTransformGestures { _, pan, zoomChange, _ ->
                                isDragging = true
                                val nextZoom = (userZoom * zoomChange).coerceIn(1f, 4f)
                                val (clampedX, clampedY) = clampOffsets(
                                    offsetX + pan.x,
                                    offsetY + pan.y,
                                    nextZoom,
                                    viewportSize,
                                    workingBitmap
                                )
                                userZoom = nextZoom
                                offsetX = clampedX
                                offsetY = clampedY
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    userZoom = if (userZoom > 1.2f) 1f else 2f
                                    val (cx, cy) = clampOffsets(offsetX, offsetY, userZoom, viewportSize, workingBitmap)
                                    offsetX = cx
                                    offsetY = cy
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = workingBitmap.asImageBitmap(),
                        contentDescription = if (isEn) "Photo to crop" else "ক্রপ করার ছবি",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .graphicsLayer {
                                val fitScale = if (viewportSize.width > 0 && viewportSize.height > 0) {
                                    // Match rendered dimensions using baseScale * userZoom
                                    1f
                                } else 1f
                                scaleX = userZoom * fitScale
                                scaleY = userZoom * fitScale
                                translationX = offsetX
                                translationY = offsetY
                            }
                            .then(
                                if (viewportSize.width > 0 && viewportSize.height > 0) {
                                    with(density) {
                                        Modifier.size(
                                            width = imageDisplayW.toDp(),
                                            height = imageDisplayH.toDp()
                                        )
                                    }
                                } else {
                                    Modifier.fillMaxSize()
                                }
                            )
                    )

                    // Dark translucent circular mask + crisp white guide ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = min(size.width, size.height) * cropDiameterFraction
                        val left = (size.width - diameter) / 2f
                        val top = (size.height - diameter) / 2f
                        val circleRect = Rect(left, top, left + diameter, top + diameter)

                        val scrimPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addOval(circleRect)
                        }
                        drawPath(scrimPath, color = Color.Black.copy(alpha = 0.56f))

                        // Subtle guide grid inside circle when zoomed/adjusted
                        if (isDragging || userZoom > 1.01f) {
                            val third = diameter / 3f
                            val lineColor = Color.White.copy(alpha = 0.28f)
                            drawLine(
                                lineColor,
                                Offset(left + third, top + third * 0.35f),
                                Offset(left + third, top + diameter - third * 0.35f),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                lineColor,
                                Offset(left + third * 2f, top + third * 0.35f),
                                Offset(left + third * 2f, top + diameter - third * 0.35f),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                lineColor,
                                Offset(left + third * 0.35f, top + third),
                                Offset(left + diameter - third * 0.35f, top + third),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                lineColor,
                                Offset(left + third * 0.35f, top + third * 2f),
                                Offset(left + diameter - third * 0.35f, top + third * 2f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        drawOval(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(diameter, diameter),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Zoom Slider + Rotate + Reset controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = userZoom,
                        onValueChange = { next ->
                            userZoom = next
                            val (cx, cy) = clampOffsets(offsetX, offsetY, next, viewportSize, workingBitmap)
                            offsetX = cx
                            offsetY = cy
                        },
                        valueRange = 1f..4f,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            rotationSteps = (rotationSteps + 1) % 4
                            userZoom = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.testTag("crop_rotate_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = if (isEn) "Rotate 90°" else "৯০° ঘোরান"
                        )
                    }
                    IconButton(
                        onClick = {
                            userZoom = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.testTag("crop_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (isEn) "Reset" else "রিসেট"
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (!isCropping) onDismiss() },
                        enabled = !isCropping,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(if (isEn) "Cancel" else "বাতিল")
                    }
                    Button(
                        onClick = {
                            if (viewportSize.width <= 0 || viewportSize.height <= 0) return@Button
                            isCropping = true
                            errorMsg = null
                            val snapBmp = workingBitmap
                            val snapZoom = userZoom
                            val snapOffX = offsetX
                            val snapOffY = offsetY
                            val snapVp = viewportSize
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    try {
                                        val d = min(snapVp.width, snapVp.height) * cropDiameterFraction
                                        val bScale = max(d / snapBmp.width.toFloat(), d / snapBmp.height.toFloat())
                                        val totalScale = bScale * snapZoom

                                        val cropCenterInBmpX = snapBmp.width / 2f - snapOffX / totalScale
                                        val cropCenterInBmpY = snapBmp.height / 2f - snapOffY / totalScale
                                        val cropSizeInBmp = d / totalScale

                                        val srcLeft = (cropCenterInBmpX - cropSizeInBmp / 2f)
                                            .roundToInt()
                                            .coerceIn(0, (snapBmp.width - 1).coerceAtLeast(0))
                                        val srcTop = (cropCenterInBmpY - cropSizeInBmp / 2f)
                                            .roundToInt()
                                            .coerceIn(0, (snapBmp.height - 1).coerceAtLeast(0))
                                        val srcW = cropSizeInBmp
                                            .roundToInt()
                                            .coerceIn(1, snapBmp.width - srcLeft)
                                        val srcH = cropSizeInBmp
                                            .roundToInt()
                                            .coerceIn(1, snapBmp.height - srcTop)

                                        val squareCrop = Bitmap.createBitmap(snapBmp, srcLeft, srcTop, srcW, srcH)
                                        val scaled = if (srcW != outputSizePx || srcH != outputSizePx) {
                                            Bitmap.createScaledBitmap(squareCrop, outputSizePx, outputSizePx, true)
                                        } else {
                                            squareCrop
                                        }
                                        val encoded = encodeBitmapToBase64(
                                            bitmap = scaled,
                                            maxDim = outputSizePx,
                                            maxBytes = maxBytes,
                                            maxBase64Len = maxBase64Len
                                        )
                                        if (scaled != squareCrop) scaled.recycle()
                                        if (squareCrop != snapBmp) squareCrop.recycle()
                                        encoded
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                }
                                isCropping = false
                                res.onSuccess { onCropped(it) }
                                    .onFailure {
                                        errorMsg = it.localizedMessage ?: if (isEn) "Failed to crop image." else "ছবি ক্রপ করা যায়নি।"
                                    }
                            }
                        },
                        enabled = !isCropping,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("crop_confirm_btn")
                    ) {
                        if (isCropping) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Crop & Apply" else "ক্রপ ও সেভ",
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen zoomable Document/Image Preview Dialog used BEFORE submitting forms
 * (or to inspect any already-attached receipt/document image).
 */
@Composable
fun PreSubmitImagePreviewDialog(
    imageBase64: String,
    title: String,
    isEn: Boolean,
    confirmLabel: String? = if (isEn) "Use This Photo" else "এই ছবিটি ব্যবহার করুন",
    onChangeImage: (() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val bitmap = remember(imageBase64) { decodeBase64ToBitmap(imageBase64) }
    PreSubmitBitmapPreviewDialog(
        bitmap = bitmap,
        title = title,
        isEn = isEn,
        confirmLabel = confirmLabel,
        onChangeImage = onChangeImage,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun PreSubmitBitmapPreviewDialog(
    bitmap: Bitmap?,
    title: String,
    isEn: Boolean,
    confirmLabel: String? = if (isEn) "Use This Photo" else "এই ছবিটি ব্যবহার করুন",
    onChangeImage: (() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableFloatStateOf(1f) }
    var offX by remember { mutableFloatStateOf(0f) }
    var offY by remember { mutableFloatStateOf(0f) }
    val zoomAnim = remember { Animatable(1f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF0070B10))
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isEn) "Pinch to zoom • Double tap to reset" else "জুম করে যাচাই করুন • ডাবল ট্যাপে রিসেট",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("doc_preview_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Close" else "বন্ধ করুন", tint = Color.White)
                }
            }

            // Zoomable image canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 76.dp, bottom = if (onConfirm != null || onChangeImage != null) 104.dp else 28.dp, start = 12.dp, end = 12.dp)
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val next = (zoom * zoomChange).coerceIn(1f, 4.5f)
                            zoom = next
                            if (next > 1f) {
                                offX += pan.x
                                offY += pan.y
                            } else {
                                offX = 0f
                                offY = 0f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                val target = if (zoom > 1.25f) 1f else 2.2f
                                scope.launch {
                                    zoomAnim.snapTo(zoom)
                                    zoomAnim.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 420f)) {
                                        zoom = value
                                    }
                                    if (target == 1f) {
                                        offX = 0f
                                        offY = 0f
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offX
                                translationY = offY
                            }
                    )
                } else {
                    Text(
                        text = if (isEn) "Unable to display image preview." else "ছবি প্রিভিউ দেখানো সম্ভব হয়নি।",
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            // Bottom action bar
            if (onConfirm != null || onChangeImage != null) {
                Surface(
                    color = Color(0xFF101822).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onChangeImage != null) {
                            OutlinedButton(
                                onClick = onChangeImage,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("doc_preview_change_btn")
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Change" else "বদলান",
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (isEn) "Cancel" else "বাতিল", color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        if (onConfirm != null && confirmLabel != null) {
                            Button(
                                onClick = onConfirm,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("doc_preview_confirm_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(confirmLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
