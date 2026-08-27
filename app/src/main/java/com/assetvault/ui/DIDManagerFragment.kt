package com.assetvault.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.assetvault.Constants
import com.assetvault.data.SecurePreferences
import com.assetvault.databinding.FragmentDidManagerBinding
import com.assetvault.network.BlockchainManager
import com.assetvault.network.SupabaseManager
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import android.graphics.Bitmap

class DIDManagerFragment : Fragment() {

    private var _binding: FragmentDidManagerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDidManagerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        loadIdentityData()
        setupMintButton()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }
    }

    private fun loadIdentityData() {
        val prefs = SecurePreferences.getInstance(requireContext())
        val email = prefs.getGoogleEmail() ?: "Not signed in"
        val walletAddress = BlockchainManager.getWalletAddress() ?: "Wallet not initialized"
        val did = prefs.getDID() ?: "did:dap:80002:${walletAddress.lowercase()}"

        binding.tvUserEmail.text = email
        binding.tvWalletAddress.text = walletAddress
        binding.tvDidString.text = did

        val isMinted = prefs.isIdentityMinted()
        val tokenId = prefs.getIdentityTokenId()
        val isVerified = prefs.isVerifiedCreator()

        if (isMinted && tokenId != null) {
            binding.tvSbtStatus.text = "Minted (Token #$tokenId)"
            binding.tvSbtStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            binding.btnMintIdentity.isEnabled = false
            binding.btnMintIdentity.text = "Identity Registered On-Chain ✓"
        } else {
            binding.tvSbtStatus.text = "Not Registered On-Chain"
            binding.tvSbtStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
        }

        binding.tvVerifiedBadge.visibility = if (isVerified) View.VISIBLE else View.GONE

        // Render W3C Verifiable Credential JSON
        renderVerifiableCredential(email, did, walletAddress, tokenId)

        // Generate QR Code
        val role = prefs.getCachedRole()
        generateQRCode(did, email, role, isVerified)

        // Check live on-chain status asynchronously
        checkOnChainIdentity(walletAddress, email)
    }

    private fun renderVerifiableCredential(
        email: String,
        did: String,
        walletAddress: String,
        tokenId: Long?
    ) {
        try {
            val vc = JSONObject().apply {
                put("@context", JSONArray().apply {
                    put("https://www.w3.org/2018/credentials/v1")
                    put("https://schema.org")
                })
                put("id", "urn:uuid:${java.util.UUID.nameUUIDFromBytes(email.toByteArray())}")
                put("type", JSONArray().apply {
                    put("VerifiableCredential")
                    put("DigitalAssetCreatorCredential")
                })
                put("issuer", "did:dap:80002:${Constants.IDENTITY_REGISTRY_ADDRESS.lowercase()}")
                put("issuanceDate", java.time.Instant.now().toString())
                put("credentialSubject", JSONObject().apply {
                    put("id", did)
                    put("email", email)
                    put("ethereumAddress", walletAddress)
                    put("sbtTokenId", tokenId ?: -1L)
                    put("verifiedCreator", true)
                })
            }
            binding.tvVcJson.text = vc.toString(2)
        } catch (e: Exception) {
            binding.tvVcJson.text = "{\n  \"error\": \"Failed to render JSON\"\n}"
        }
    }

    private fun generateQRCode(did: String, email: String, role: String, isVerified: Boolean) {
        try {
            val json = JSONObject()
            json.put("did", did)
            json.put("email", email)
            json.put("role", role)
            json.put("verified", isVerified)

            val barcodeEncoder = BarcodeEncoder()
            val bitmap = barcodeEncoder.encodeBitmap(
                json.toString(),
                BarcodeFormat.QR_CODE,
                800,
                800
            )
            binding.ivQrCode.setImageBitmap(bitmap)
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to generate QR Code", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkOnChainIdentity(walletAddress: String, email: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasOnChain = BlockchainManager.hasIdentity(walletAddress)
                if (hasOnChain) {
                    val rec = BlockchainManager.getIdentity(walletAddress)
                    if (rec != null) {
                        val prefs = SecurePreferences.getInstance(requireContext())
                        prefs.setIdentityTokenId(rec.tokenId.toLong())
                        prefs.setVerifiedCreator(rec.isVerified)

                        binding.tvSbtStatus.text = "Minted (Token #${rec.tokenId})"
                        binding.tvSbtStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                        binding.tvVerifiedBadge.visibility = if (rec.isVerified) View.VISIBLE else View.GONE
                        binding.btnMintIdentity.isEnabled = false
                        binding.btnMintIdentity.text = "Identity Registered On-Chain ✓"
                    }
                }
            } catch (e: Exception) {
                // Ignore silent checks
            }
        }
    }

    private fun setupMintButton() {
        binding.btnMintIdentity.setOnClickListener {
            val prefs = SecurePreferences.getInstance(requireContext())
            val email = prefs.getGoogleEmail() ?: run {
                Toast.makeText(requireContext(), "Not signed in", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val walletAddress = BlockchainManager.getWalletAddress() ?: run {
                Toast.makeText(requireContext(), "Wallet not ready yet. Please wait a moment.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            // Compute DID directly from walletAddress so it never silently fails
            val did = prefs.getDID() ?: "${Constants.DID_PREFIX}:${walletAddress.lowercase()}"

            binding.btnMintIdentity.isEnabled = false
            binding.btnMintIdentity.text = "Minting Soulbound Token..."

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val metadataUri = "ipfs://QmDigitalAssetProtectorIdentityMetadata"
                    val txHash = BlockchainManager.mintIdentity(walletAddress, did, metadataUri)

                    // Fetch tokenId from contract after minting
                    val rec = BlockchainManager.getIdentity(walletAddress)
                    val tokenId = rec?.tokenId?.toLong() ?: 1L

                    // Cache locally
                    prefs.setIdentityTokenId(tokenId)
                    prefs.setIdentityRegistryAddress(Constants.IDENTITY_REGISTRY_ADDRESS)
                    prefs.setVerifiedCreator(true)

                    // Sync to Supabase profile & audit log
                    SupabaseManager.storeUserDID(
                        email = email,
                        did = did,
                        tokenId = tokenId,
                        registryAddress = Constants.IDENTITY_REGISTRY_ADDRESS,
                        walletAddress = walletAddress
                    )

                    Toast.makeText(
                        requireContext(),
                        "Identity Registered On-Chain! TX: ${txHash.take(12)}...",
                        Toast.LENGTH_LONG
                    ).show()

                    loadIdentityData()
                } catch (e: Exception) {
                    Toast.makeText(
                        requireContext(),
                        "Registration failed: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                    binding.btnMintIdentity.isEnabled = true
                    binding.btnMintIdentity.text = "Register Identity On-Chain (SBT)"
                }
            }
        }
    }
}
