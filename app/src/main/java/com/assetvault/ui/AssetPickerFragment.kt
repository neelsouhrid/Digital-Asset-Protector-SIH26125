package com.assetvault.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.assetvault.R
import com.assetvault.BuildConfig
import com.assetvault.data.AppDatabase
import com.assetvault.data.SecurePreferences
import com.assetvault.data.SignatureEntity
import com.assetvault.databinding.FragmentAssetPickerBinding
import com.assetvault.network.BlockchainManager
import com.assetvault.network.CloudApiClient
import com.assetvault.ai.PHashGenerator
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * AssetPickerFragment - Module 1
 * Launches system file picker via ACTION_OPEN_DOCUMENT.
 * Handles persistable URI permission grant.
 * Now implements the full Task 4 registration flow:
 *   pHash → /search → blockchain → /register → Room DB → ResultFragment
 */
class AssetPickerFragment : Fragment() {

    private var _binding: FragmentAssetPickerBinding? = null
    private val binding get() = _binding!!

    private val TAG = "AssetPickerFragment"

    // Using ActivityResultContracts.OpenDocument for scoped access
    private val pickDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            handleSelectedUri(uri)
        } else {
            Log.d(TAG, "No file selected")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAssetPickerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val roles = arrayOf("User (Public)", "Auditor", "Manager", "Admin")
        val adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, roles)
        binding.spinnerMinRole.adapter = adapter

        binding.btnSelectAsset.setOnClickListener {
            launchFilePicker()
        }

        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun launchFilePicker() {
        // Open any image or video file with persistable permission
        pickDocument.launch(arrayOf("image/*", "video/*"))
    }

    private fun handleSelectedUri(uri: Uri) {
        Log.d(TAG, "Selected URI: $uri")

        // Take persistable URI permission
        try {
            requireContext().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            Log.d(TAG, "Persistable permission granted for: $uri")
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to take persistable permission", e)
            Toast.makeText(requireContext(), "Could not get persistent access", Toast.LENGTH_SHORT).show()
        }

        // Show processing state
        binding.progressBar.visibility = View.VISIBLE
        binding.tvStatus.text = "Processing asset..."

        // Run the full Task 4 registration flow
        processAssetWithRegistration(uri)
    }

    private fun getBytesFromUri(uri: Uri): ByteArray? {
        val mimeType = requireContext().contentResolver.getType(uri)
        if (mimeType?.startsWith("video/") == true) {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(requireContext(), uri)
                // Get frame at 1 second (1000000 microseconds)
                val bitmap = retriever.getFrameAtTime(1000000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) 
                    ?: retriever.getFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                
                if (bitmap != null) {
                    val stream = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, stream)
                    return stream.toByteArray()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to extract video frame", e)
            } finally {
                retriever.release()
            }
        } else {
            return requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
        return null
    }

    /**
     * Full Task 4 registration flow:
     * Step 1: Generate pHash
     * Step 2: POST /search with pHash + location
     * Step 3a: If match → save as SIGHTING
     * Step 3b: If no match → blockchain register → POST /register → save as PROTECTED
     * Step 4: Show ResultFragment
     */
    private fun processAssetWithRegistration(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val db = AppDatabase.getInstance(requireContext())
                val prefs = SecurePreferences.getInstance(requireContext())

                val ownerEmailForCheck = prefs.getOwnerId()
                // Check if already processed (Rule 6)
                val existing = db.signatureDao().getByUriAndOwner(uri.toString(), ownerEmailForCheck)
                if (existing != null) {
                    withContext(Dispatchers.Main) {
                        binding.progressBar.visibility = View.GONE
                        binding.tvStatus.text = "Asset already exists!"
                        Toast.makeText(requireContext(), "Asset already in vault", Toast.LENGTH_SHORT).show()
                        binding.root.postDelayed({
                            parentFragmentManager.popBackStack()
                        }, 1500)
                    }
                    return@launch
                }

                // Step 1: Read file bytes and generate pHash
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "Generating signature..."
                }

                val bytes = withContext(Dispatchers.IO) {
                    getBytesFromUri(uri)
                }

                if (bytes == null || bytes.isEmpty()) {
                    throw IllegalStateException("Could not read file data")
                }

                Log.d(TAG, "File size: ${bytes.size} bytes")

                val pHash = withContext(Dispatchers.Default) {
                    PHashGenerator.generatePHash(bytes)
                }

                Log.d(TAG, "Generated pHash: $pHash")

                // Check AI generation
                val userFlaggedAi = binding.cbIsAiGenerated.isChecked
                var isAiGenerated = userFlaggedAi

                if (!isAiGenerated) {
                    try {
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bitmap != null) {
                            val model = GenerativeModel(
                                modelName = "gemini-3.5-flash",
                                apiKey = BuildConfig.GEMINI_API_KEY
                            )
                            val response = model.generateContent(
                                content {
                                    image(bitmap)
                                    text("Is this image/video frame AI generated? Reply with only YES or NO.")
                                }
                            )
                            if (response.text?.contains("YES", ignoreCase = true) == true) {
                                isAiGenerated = true
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "AI detection failed", e)
                    }
                }

                // Step 2: Get device info and location for search
                val deviceHash = Settings.Secure.getString(
                    requireContext().contentResolver,
                    Settings.Secure.ANDROID_ID
                ) ?: "unknown"
                val ownerId = prefs.getOwnerId()

                var currentLat = 0.0
                var currentLng = 0.0
                var accuracy = 0.0
                
                try {
                    val locationManager = requireContext().getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
                    if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                        androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        
                        val location = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER) 
                            ?: locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                            
                        if (location != null) {
                            currentLat = location.latitude
                            currentLng = location.longitude
                            accuracy = location.accuracy.toDouble()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to get location", e)
                }

                // Step 3: Search cloud for existing match
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "Checking for existing copies..."
                }

                val searchResult = CloudApiClient.searchAsset(
                    phash = pHash,
                    deviceHash = deviceHash,
                    locationName = "Unknown",
                    lat = currentLat,
                    lng = currentLng
                )

                if (searchResult.matchFound) {
                    // Check if current user is the actual owner (Sync from cloud)
                    val enforcement = try {
                        CloudApiClient.checkEnforcement(pHash)
                    } catch(e: Exception) {
                        com.assetvault.network.EnforcementResponse(isEnforced = searchResult.isEnforced, enforcedAt = null, ownerId = null)
                    }

                    if (enforcement.ownerId == ownerId) {
                        // ── Step 4a: RESTORE PROTECTED ────────────────────────────
                        Log.d(TAG, "Restored own asset from cloud.")
                        val entity = SignatureEntity(
                            uri = uri.toString(),
                            hexVector = pHash,
                            pHash = pHash,
                            timestamp = System.currentTimeMillis(),
                            blockchainTxId = searchResult.ownerBlockchainTx,
                            status = "PROTECTED",
                            isEnforced = enforcement.isEnforced,
                            ownerEmail = ownerId,
                            isAiGenerated = isAiGenerated
                        )
                        db.signatureDao().insert(entity)

                        withContext(Dispatchers.Main) {
                            binding.progressBar.visibility = View.GONE
                            showResult(
                                status = "PROTECTED",
                                txHash = searchResult.ownerBlockchainTx,
                                uri = uri.toString()
                            )
                        }
                    } else {
                        // ── Step 4b: SIGHTING ──────────────────────────────
                        Log.d(TAG, "Match found! Similarity: ${searchResult.similarity}%")

                        // Use the original pHash that was registered on the blockchain
                        val matchedHash = searchResult.matchedPhash ?: pHash

                        // Push Sighting to Supabase if location is available
                        if (currentLat != 0.0 && currentLng != 0.0) {
                            val sighting = com.assetvault.network.AssetSighting(
                                asset_id = matchedHash,
                                lat = currentLat,
                                lng = currentLng
                            )
                            com.assetvault.network.SupabaseManager.pushSighting(sighting)
                        }

                        val entity = SignatureEntity(
                            uri = uri.toString(),
                            hexVector = pHash, // Local pHash vector
                            pHash = matchedHash, // Original pHash for blockchain verification
                            timestamp = System.currentTimeMillis(),
                            blockchainTxId = null,
                            status = "SIGHTING",
                            similarity = searchResult.similarity.toFloat(),
                            ownerEmail = ownerId,
                            isEnforced = searchResult.isEnforced,
                            isAiGenerated = isAiGenerated
                        )
                        db.signatureDao().insert(entity)

                        withContext(Dispatchers.Main) {
                            binding.progressBar.visibility = View.GONE
                            showResult(
                                status = "SIGHTING",
                                similarity = searchResult.similarity.toFloat(),
                                uri = uri.toString()
                            )
                        }
                    }
                } else {
                    val userRole = prefs.getCachedRole()
                    if (userRole == "user" || userRole == "auditor") {
                        withContext(Dispatchers.Main) {
                            binding.progressBar.visibility = View.GONE
                            binding.tvStatus.text = "Permission denied."
                            Toast.makeText(requireContext(), "Cannot register new assets. Contact Admin/Manager to mint.", Toast.LENGTH_LONG).show()
                            binding.root.postDelayed({
                                parentFragmentManager.popBackStack()
                            }, 2000)
                        }
                        return@launch
                    }

                    // ── Step 4b: PROTECT ────────────────────────────────
                    withContext(Dispatchers.Main) {
                        binding.tvStatus.text = "Registering on blockchain..."
                    }

                    // Register on blockchain
                    val txHash = BlockchainManager.registerAsset(pHash)
                    Log.d(TAG, "Blockchain tx: $txHash")

                    // Register on cloud
                    withContext(Dispatchers.Main) {
                        binding.tvStatus.text = "Registering with cloud..."
                    }

                    CloudApiClient.registerAsset(pHash, ownerId, txHash)

                    val isTransferable = binding.cbIsTransferable.isChecked
                    val minRole = when (binding.spinnerMinRole.selectedItemPosition) {
                        1 -> "auditor"
                        2 -> "manager"
                        3 -> "admin"
                        else -> "user"
                    }

                    // Save to Room
                    val entity = SignatureEntity(
                        uri = uri.toString(),
                        hexVector = pHash,
                        pHash = pHash,
                        timestamp = System.currentTimeMillis(),
                        blockchainTxId = txHash,
                        status = "PROTECTED",
                        ownerEmail = ownerId,
                        isAiGenerated = isAiGenerated,
                        isTransferable = isTransferable,
                        minRole = minRole
                    )
                    db.signatureDao().insert(entity)

                    withContext(Dispatchers.Main) {
                        binding.progressBar.visibility = View.GONE
                        showResult(
                            status = "PROTECTED",
                            txHash = txHash,
                            uri = uri.toString()
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing asset", e)
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.tvStatus.text = "Error: ${e.message}"
                    Toast.makeText(requireContext(), "Failed to process asset: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showResult(
        status: String,
        txHash: String? = null,
        similarity: Float? = null,
        uri: String? = null
    ) {
        val resultFragment = ResultFragment.newInstance(
            status = status,
            txHash = txHash,
            similarity = similarity,
            uri = uri
        )
        parentFragmentManager.beginTransaction()
            .replace(com.assetvault.R.id.fragmentContainer, resultFragment)
            .addToBackStack("result")
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}