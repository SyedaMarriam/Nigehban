package com.nigehban.nigehban.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var latitude by remember { mutableStateOf(33.6844) } // Default Islamabad
    var longitude by remember { mutableStateOf(73.0479) }
    var addressDetails by remember { mutableStateOf("Retrieving current address details...") }
    var isLocating by remember { mutableStateOf(false) }
    var isReverseGeocoding by remember { mutableStateOf(false) }



    // Pulse animation for location radar
    val infiniteTransition = rememberInfiniteTransition(label = "gpsRadar")
    val radarPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    val radarAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    // Reverse geocoding worker
    fun performReverseGeocoding(lat: Double, lng: Double) {
        isReverseGeocoding = true
        addressDetails = "Fetching address from OpenStreetMap..."
        val client = OkHttpClient()
        val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&layer=address"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NigehbaanSafetyApp/1.0")
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                scope.launch {
                    isReverseGeocoding = false
                    addressDetails = "Connection error: ${e.localizedMessage ?: "Unable to fetch details."}"
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val body = response.body?.string()
                scope.launch {
                    isReverseGeocoding = false
                    if (response.isSuccessful && body != null) {
                        try {
                            val json = JSONObject(body)
                            val name = json.optString("display_name", "Unknown Address")
                            addressDetails = name
                        } catch (e: Exception) {
                            addressDetails = "Parsing error: ${e.localizedMessage}"
                        }
                    } else {
                        addressDetails = "Server rejected geocoding lookup. Please check connection."
                    }
                }
            }
        })
    }

    // GPS retriever
    fun getGPSLocation() {
        isLocating = true
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasGps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                latitude = loc.latitude
                longitude = loc.longitude
                isLocating = false
                performReverseGeocoding(loc.latitude, loc.longitude)
                locationManager.removeUpdates(this)
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            if (hasGps) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener)
                val lastLoc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                if (lastLoc != null) {
                    latitude = lastLoc.latitude
                    longitude = lastLoc.longitude
                    performReverseGeocoding(lastLoc.latitude, lastLoc.longitude)
                    isLocating = false
                }
            } else if (hasNetwork) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener)
                val lastLoc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (lastLoc != null) {
                    latitude = lastLoc.latitude
                    longitude = lastLoc.longitude
                    performReverseGeocoding(lastLoc.latitude, lastLoc.longitude)
                    isLocating = false
                }
            } else {
                Toast.makeText(context, "Location providers are disabled. Using fallback.", Toast.LENGTH_LONG).show()
                isLocating = false
                performReverseGeocoding(latitude, longitude)
            }
        } catch (e: SecurityException) {
            Toast.makeText(context, "Location permissions missing. Using fallback.", Toast.LENGTH_LONG).show()
            isLocating = false
            performReverseGeocoding(latitude, longitude)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            getGPSLocation()
        } else {
            Toast.makeText(context, "Location permission is required to acquire coordinates.", Toast.LENGTH_LONG).show()
        }
    }

    fun checkAndRequestLocationPermission() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            getGPSLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Trigger on start
    LaunchedEffect(Unit) {
        checkAndRequestLocationPermission()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Active Location", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor),
                actions = {
                    IconButton(onClick = { checkAndRequestLocationPermission() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh GPS", tint = PrimaryColor)
                    }
                }
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Pulse radar circle
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(CircleShape)
                    .background(PrimaryColor.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = PrimaryColor,
                        radius = size.minDimension / 2.2f * radarPulse,
                        alpha = radarAlpha,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryColor, PrimaryVariant)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLocating) Icons.Default.MyLocation else Icons.Default.GpsFixed,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Latitude / Longitude Display
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Latitude", color = OnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format("%.6f", latitude),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(40.dp)
                            .background(OutlineVariant)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Longitude", color = OnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format("%.6f", longitude),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Reverse Geocoded Address Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = if (isReverseGeocoding) SecondaryColor else PrimaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Geocoding Address Details",
                            fontWeight = FontWeight.Bold,
                            color = OnSurface,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isReverseGeocoding) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Loading address from Nominatim...", color = OnSurfaceVariant, fontSize = 13.sp)
                        }
                    } else {
                        Text(
                            text = addressDetails,
                            color = OnSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { checkAndRequestLocationPermission() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLocating && !isReverseGeocoding
            ) {
                if (isLocating) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Acquire Current Coordinates", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
