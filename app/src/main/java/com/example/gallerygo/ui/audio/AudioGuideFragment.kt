package com.example.gallerygo.ui.audio

import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.audio.PlaybackService
import com.example.gallerygo.databinding.FragmentAudioGuideBinding
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.TrackRepository
import com.example.gallerygo.ui.adapter.TrackAdapter
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

/**
 * AudioGuideFragment provides a full-screen experience for listening to audio guides.
 * It connects to the PlaybackService via a MediaController to handle audio playback.
 */
class AudioGuideFragment : Fragment() {
    private var _binding: FragmentAudioGuideBinding? = null
    private val binding get() = _binding!!

    // Arguments passed via Navigation Component (safe args)
    private val args: AudioGuideFragmentArgs by navArgs()
    private val viewModel: AudioGuideViewModel by viewModels {
        AudioGuideViewModelFactory(
            ArtworkRepository(),
            TrackRepository()
        )
    }

    private lateinit var trackAdapter: TrackAdapter
    private var controllerFuture: ListenableFuture<MediaController>? = null
    // Convenience getter for the Media3 MediaController
    private val mediaController: MediaController?
        get() = if (controllerFuture?.isDone == true) controllerFuture?.get() else null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAudioGuideBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupUI()
        observeViewModel()
        // Initialize data load for the selected artwork
        viewModel.loadArtworkAndTracks(args.artworkId)
    }

    // Handler to periodically update the seek bar and time display
    private val progressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            updateProgress()
            progressHandler.postDelayed(this, 1000)
        }
    }

    override fun onStart() {
        super.onStart()
        // Initialize Media3 controller when fragment becomes visible
        initializeController()
        progressHandler.post(updateProgressRunnable)
    }

    override fun onStop() {
        super.onStop()
        // Release Media3 controller when fragment is hidden
        releaseController()
        progressHandler.removeCallbacks(updateProgressRunnable)
    }

    /**
     * Connects to the PlaybackService to control media.
     */
    private fun initializeController() {
        val sessionToken = SessionToken(requireContext(), ComponentName(requireContext(), PlaybackService::class.java))
        controllerFuture = MediaController.Builder(requireContext(), sessionToken).buildAsync()
        controllerFuture?.addListener({
            setupPlayerListeners()
        }, MoreExecutors.directExecutor())
    }

    /**
     * Releases the MediaController future.
     */
    private fun releaseController() {
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
    }

    /**
     * Configures the track list RecyclerView.
     */
    private fun setupRecyclerView() {
        trackAdapter = TrackAdapter { track, index ->
            playTrack(track.audioUrl)
            viewModel.setCurrentTrack(index)
        }
        binding.rvTrackList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = trackAdapter
        }
    }

    /**
     * Initializes button listeners and UI components.
     */
    private fun setupUI() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnPlayPause.setOnClickListener {
            mediaController?.let {
                if (it.isPlaying) it.pause() else it.play()
            }
        }

        binding.btnSkipBack.setOnClickListener { mediaController?.seekBack() }
        binding.btnSkipForward.setOnClickListener { mediaController?.seekForward() }

        // Slider listener for user-initiated seeking
        binding.audioSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                mediaController?.let {
                    val duration = it.duration
                    if (duration > 0) {
                        it.seekTo((value * duration / 100).toLong())
                    }
                }
            }
        }
    }

    /**
     * Attaches listeners to the MediaController for playback state changes.
     */
    private fun setupPlayerListeners() {
        mediaController?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlayPauseIcon(isPlaying)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                updateProgress()
            }
        })
        
        // Reflect current playback state immediately
        mediaController?.let { updatePlayPauseIcon(it.isPlaying) }
    }

    /**
     * Observes data changes from the ViewModel to update the UI.
     */
    private fun observeViewModel() {
        viewModel.artwork.observe(viewLifecycleOwner) { artwork ->
            artwork?.let {
                binding.tvTrackTitle.text = it.title
                binding.tvArtistInfo.text = "${it.artist}, ${it.year}"
                // Asynchronously load the artwork image using Coil
                binding.ivArtworkPreview.load(it.imageUrl) {
                    crossfade(true)
                    placeholder(R.color.border_gray)
                    error(R.color.border_gray)
                }
            }
        }

        viewModel.tracks.observe(viewLifecycleOwner) { tracks ->
            Log.d("AudioGuideFragment", "Updating track list with ${tracks.size} tracks")
            trackAdapter.submitList(tracks)
        }
    }

    /**
     * Tells the MediaController to load and play a specific audio URL.
     */
    private fun playTrack(url: String) {
        val artwork = viewModel.artwork.value
        mediaController?.let {
            val mediaItem = MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(artwork?.title ?: "Audio Guide")
                        .setArtist(artwork?.artist)
                        .build()
                )
                .build()
            it.setMediaItem(mediaItem)
            it.prepare()
            it.play()
        }
    }

    /**
     * Toggles the play/pause button icon.
     */
    private fun updatePlayPauseIcon(isPlaying: Boolean) {
        binding.btnPlayPause.setImageResource(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
    }

    /**
     * Updates the seek bar and time labels based on current playback position.
     */
    private fun updateProgress() {
        mediaController?.let {
            val current = it.currentPosition
            val total = it.duration
            if (total > 0) {
                binding.audioSlider.value = (current * 100 / total).toFloat()
                binding.tvCurrentTime.text = formatTime(current)
                binding.tvTotalDuration.text = formatTime(total)
            }
        }
    }

    /**
     * Formats milliseconds into M:SS string.
     */
    private fun formatTime(millis: Long): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / (1000 * 60)) % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
