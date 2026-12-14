package com.kenalan.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.util.GeoPointData
import com.kenalan.app.util.GeoUtils
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@SuppressLint("ClickableViewAccessibility")
@Composable
fun StampMapView(
    stamps: List<LocationStamp>,
    userCoords: GeoPointData?,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    onStampClick: ((LocationStamp) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(!readOnly)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(if (readOnly) 16.5 else 15.5)
            controller.setCenter(
                GeoPoint(GeoUtils.CAMPUS_CENTER.lat, GeoUtils.CAMPUS_CENTER.lng)
            )
            if (!readOnly) {
                setOnTouchListener { view, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()

            val positionedStamps = stamps.filter { it.lat != null && it.lng != null }
            positionedStamps.forEach { stamp ->
                val marker = Marker(view).apply {
                    position = GeoPoint(stamp.lat!!, stamp.lng!!)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    val authorName = stamp.author?.fullName ?: "Kenalan"
                    title = authorName
                    snippet = stamp.message
                    icon = createPinDrawable(
                        context = context,
                        fillColor = colorCodeHex(stamp.author?.colorCode ?: ColorCode.DEFAULT),
                        isUserDot = false
                    )
                    if (onStampClick != null) {
                        setOnMarkerClickListener { _, _ ->
                            onStampClick(stamp)
                            true
                        }
                    }
                }
                view.overlays.add(marker)
            }

            if (userCoords != null) {
                val userMarker = Marker(view).apply {
                    position = GeoPoint(userCoords.lat, userCoords.lng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    title = "Lokasiku"
                    icon = createPinDrawable(
                        context = context,
                        fillColor = AndroidColor.parseColor("#0EA5E9"),
                        isUserDot = true
                    )
                }
                view.overlays.add(userMarker)
            }

            val focusPoint = when {
                readOnly && positionedStamps.isNotEmpty() ->
                    GeoPoint(positionedStamps.first().lat!!, positionedStamps.first().lng!!)
                userCoords != null ->
                    GeoPoint(userCoords.lat, userCoords.lng)
                positionedStamps.isNotEmpty() ->
                    GeoPoint(positionedStamps.first().lat!!, positionedStamps.first().lng!!)
                else ->
                    GeoPoint(GeoUtils.CAMPUS_CENTER.lat, GeoUtils.CAMPUS_CENTER.lng)
            }
            view.controller.setCenter(focusPoint)
            view.invalidate()
        }
    )
}

private fun colorCodeHex(code: ColorCode): Int = when (code) {
    ColorCode.MINT -> AndroidColor.parseColor("#34D399")
    ColorCode.YELLOW -> AndroidColor.parseColor("#FBBF24")
    ColorCode.GREY -> AndroidColor.parseColor("#94A3B8")
    ColorCode.RED -> AndroidColor.parseColor("#FB7185")
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    isUserDot: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = ((if (isUserDot) 28 else 32) * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    if (isUserDot) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            alpha = 70
        }
        canvas.drawCircle(cx, cy, sizePx * 0.46f, haloPaint)
    }

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
    }
    canvas.drawCircle(cx, cy, sizePx * 0.34f, ringPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    canvas.drawCircle(cx, cy, sizePx * 0.24f, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}
