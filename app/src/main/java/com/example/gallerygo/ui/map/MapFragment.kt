package com.example.gallerygo.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gallerygo.R
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.databinding.FragmentMapBinding
import com.example.gallerygo.ui.adapter.VenueRowAdapter
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapFragment : Fragment(), OnMapReadyCallback {
    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!

    private var googleMap: GoogleMap? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var isInitialLocationSet = false

    // ViewModel for managing venue data and user location state
    private val viewModel: MapViewModel by viewModels {
        MapViewModelFactory(VenueRepository(FirebaseFirestore.getInstance()))
    }

    // Launcher for handling location permission requests
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            ) {
                enableMyLocation()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize the location services client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Find the map fragment and request the GoogleMap object
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupToolbar()
        setupRecyclerView()
        setupZoomSlider()
        observeViewModel()
        
        // FAB to snap back to current location
        binding.fabLocation.setOnClickListener {
            enableMyLocation(forceCenter = true)
        }
        
        // Start loading venues from Firestore
        viewModel.loadVenues()
    }

    /**
     * Public method to refresh the data in this fragment.
     */
    fun refreshData() {
        viewModel.refresh()
        // Reset location to force a re-center if desired, or just reload data
        enableMyLocation(forceCenter = true)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    /**
     * Called when the Google Map is ready for interaction.
     */
    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        
        // Configure basic map UI settings
        map.uiSettings.apply {
            isZoomControlsEnabled = false // Custom zoom slider used instead
            isZoomGesturesEnabled = true
            isScrollGesturesEnabled = true
            isTiltGesturesEnabled = true
            isRotateGesturesEnabled = true
            isMyLocationButtonEnabled = false // Custom FAB used instead
        }
        
        // Sync the custom zoom slider when the user pinches the map
        map.setOnCameraMoveListener {
            binding.sbZoom.progress = map.cameraPosition.zoom.toInt()
        }
        
        checkLocationPermissions()
        updateMapMarkers()
        
        // Fallback camera position (Birmingham) if location is not yet available
        if (!isInitialLocationSet) {
            val birminghamLatLng = LatLng(52.4862, -1.8904)
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(birminghamLatLng, 10f))
        }
    }

    /**
     * Links the custom SeekBar to the map zoom level.
     */
    private fun setupZoomSlider() {
        binding.sbZoom.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    googleMap?.animateCamera(CameraUpdateFactory.zoomTo(progress.toFloat()))
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    /**
     * Verifies if location permissions are granted before enabling location features.
     */
    private fun checkLocationPermissions() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                enableMyLocation()
            }
            else -> {
                // Request permissions if not granted
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    /**
     * Enables the "My Location" blue dot and moves the camera to the user.
     */
    @SuppressLint("MissingPermission")
    private fun enableMyLocation(forceCenter: Boolean = false) {
        googleMap?.isMyLocationEnabled = true
        
        // Get high accuracy current location
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                location?.let {
                    viewModel.updateUserLocation(it)
                    isInitialLocationSet = true
                    googleMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(it.latitude, it.longitude),
                            15f
                        )
                    )
                } ?: run {
                    // Fallback to the last known location if current is unavailable
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                        lastLoc?.let {
                            viewModel.updateUserLocation(it)
                            isInitialLocationSet = true
                            googleMap?.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(it.latitude, it.longitude),
                                    12f
                                )
                            )
                        }
                    }
                }
            }
    }

    /**
     * Places markers on the map for each venue retrieved from the ViewModel.
     */
    private fun updateMapMarkers() {
        val map = googleMap ?: return
        val venues = viewModel.venues.value ?: return

        map.clear()
        venues.forEach { venue ->
            val lat = venue.latitude
            val lng = venue.longitude
            if (lat != null && lng != null) {
                val latLng = LatLng(lat, lng)
                map.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title(venue.name)
                        .snippet(venue.category)
                )
            }
        }
    }

    /**
     * Sets up the list of nearby venues shown below the map.
     */
    private fun setupRecyclerView() {
        binding.rvNearbyVenues.layoutManager = LinearLayoutManager(context)
        val adapter = VenueRowAdapter { venue ->
            val bundle = bundleOf("venueId" to venue.documentId)
            try {
                findNavController().navigate(R.id.navigation_venue_detail, bundle)
            } catch (e: Exception) {
                // Handle navigation error if fragment is not in the graph
            }
        }
        binding.rvNearbyVenues.adapter = adapter
    }

    /**
     * Observes the venue list and updates the map/RecyclerView accordingly.
     */
    private fun observeViewModel() {
        viewModel.venues.observe(viewLifecycleOwner) { venues ->
            (binding.rvNearbyVenues.adapter as? VenueRowAdapter)?.submitList(venues)
            updateMapMarkers()
            
            // Send the list of nearby venues to the Wear OS companion app
            if (venues.isNotEmpty()) {
                com.example.gallerygo.wear.WearDataManager(requireContext()).syncNearbyVenues(venues)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
