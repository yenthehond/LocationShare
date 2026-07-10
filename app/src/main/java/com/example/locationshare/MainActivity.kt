package com.example.locationshare

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.locationshare.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var locationManager: LocationManager
    private lateinit var groupCode: String
    private lateinit var displayName: String
    private val auth = FirebaseAuth.getInstance()
    private val database by lazy {
        FirebaseDatabase.getInstance().getReference("groups").child(groupCode)
    }

    private var isSharing = false
    private var hasCenteredMap = false

    private val locationListener = LocationListener { location ->
        val uid = auth.currentUser?.uid ?: return@LocationListener
        database.child("locations").child(uid).setValue(
            LocationEntry(location.latitude, location.longitude, System.currentTimeMillis(), displayName)
        )
        if (!hasCenteredMap) {
            binding.mapView.controller.setCenter(GeoPoint(location.latitude, location.longitude))
            hasCenteredMap = true
        }
    }

    private val requestPermission = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startSharing() else Toast.makeText(
            this, "Location permission is required to share your location", Toast.LENGTH_LONG
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = auth.currentUser
        val code = intent.getStringExtra("groupCode")
        val name = intent.getStringExtra("displayName")
        if (user == null || code == null || name == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        groupCode = code
        displayName = name

        Configuration.getInstance().load(
            this, PreferenceManager.getDefaultSharedPreferences(this)
        )
        Configuration.getInstance().userAgentValue = packageName

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.groupCodeText.text = "Group: $groupCode"
        binding.shareCodeButton.setOnClickListener { shareInvite() }

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        binding.mapView.setTileSource(TileSourceFactory.MAPNIK)
        binding.mapView.setMultiTouchControls(true)
        binding.mapView.controller.setZoom(15.0)

        binding.shareButton.setOnClickListener {
            if (isSharing) stopSharing() else {
                if (ContextCompat.checkSelfPermission(
                        this, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    startSharing()
                } else {
                    requestPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
        }

        listenForFriends()
    }

    private fun shareInvite() {
        val link = "locationshare://join?code=$groupCode"
        val message = "Join my Location Share group! Open this link if you have the app " +
            "installed, or just enter the code \"$groupCode\" manually.\n$link"
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, message)
        startActivity(Intent.createChooser(intent, "Invite someone"))
    }

    private fun startSharing() {
        isSharing = true
        binding.shareButton.text = "Stop Sharing"
        binding.statusText.text = "Sharing as \"$displayName\""
        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER, 10_000L, 10f, locationListener
        )
        if (locationManager.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER, 10_000L, 10f, locationListener
            )
        }
    }

    private fun stopSharing() {
        isSharing = false
        binding.shareButton.text = "Start Sharing"
        binding.statusText.text = "Not sharing"
        locationManager.removeUpdates(locationListener)
        val uid = auth.currentUser?.uid ?: return
        database.child("locations").child(uid).removeValue()
    }

    private fun listenForFriends() {
        database.child("locations").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                binding.mapView.overlays.clear()
                for (child in snapshot.children) {
                    val entry = child.getValue(LocationEntry::class.java) ?: continue
                    val marker = Marker(binding.mapView)
                    marker.position = GeoPoint(entry.lat, entry.lng)
                    marker.title = entry.name.ifEmpty { "Someone" }
                    marker.snippet = lastUpdatedLabel(entry.timestamp)
                    binding.mapView.overlays.add(marker)
                }
                binding.mapView.invalidate()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun lastUpdatedLabel(timestamp: Long): String {
        val minutesAgo = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - timestamp)
        return when {
            minutesAgo < 1 -> "Just now"
            minutesAgo == 1L -> "1 min ago"
            else -> "$minutesAgo min ago"
        }
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }
}
