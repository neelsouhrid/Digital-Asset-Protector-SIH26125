package com.assetvault.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.assetvault.Constants
import com.assetvault.databinding.FragmentAuditLogBinding
import com.assetvault.databinding.ItemAuditLogBinding
import com.assetvault.network.AuditLogEntry
import com.assetvault.network.SupabaseManager
import kotlinx.coroutines.launch

class AuditLogFragment : Fragment() {

    private var _binding: FragmentAuditLogBinding? = null
    private val binding get() = _binding!!

    private val auditAdapter = AuditAdapter { entry ->
        val tx = entry.blockchain_tx
        if (!tx.isNull_or_empty()) {
            val url = "${Constants.AMOY_TX_URL}$tx"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAuditLogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupRecyclerView()
        loadAuditLogs()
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

    private fun setupRecyclerView() {
        binding.rvAuditLogs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = auditAdapter
        }
    }

    private fun loadAuditLogs() {
        binding.progressBar.visibility = View.VISIBLE
        binding.rvAuditLogs.visibility = View.GONE
        binding.tvEmptyAuditLogs.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val logs = SupabaseManager.fetchAuditLogs()
                binding.progressBar.visibility = View.GONE

                if (logs.isEmpty()) {
                    binding.tvEmptyAuditLogs.visibility = View.VISIBLE
                } else {
                    binding.rvAuditLogs.visibility = View.VISIBLE
                    auditAdapter.submitList(logs)
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(
                    requireContext(),
                    "Failed to load audit logs: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun String?.isNull_or_empty(): Boolean = this == null || this.trim().isEmpty()

    // ══════════════════════════════════════════════════════════════
    // Inner Audit Adapter
    // ══════════════════════════════════════════════════════════════

    class AuditAdapter(
        private val onItemClick: (AuditLogEntry) -> Unit
    ) : RecyclerView.Adapter<AuditAdapter.VH>() {

        private val items = mutableListOf<AuditLogEntry>()

        fun submitList(newItems: List<AuditLogEntry>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        inner class VH(val binding: ItemAuditLogBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemAuditLogBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            with(holder.binding) {
                tvAuditAction.text = item.action.uppercase().replace("_", " ")

                tvActionIcon.text = when (item.action.lowercase()) {
                    "identity_created" -> "🆔"
                    "asset_minted", "asset_protected" -> "🛡️"
                    "role_assigned" -> "👑"
                    "transfer", "transfer_approved" -> "🔄"
                    "asset_challenged" -> "⚠️"
                    else -> "📝"
                }

                val actorStr = item.actor_email ?: item.actor_wallet ?: "System"
                val targetStr = if (!item.target_email.isNullOrEmpty()) " -> ${item.target_email}" else ""
                tvAuditActor.text = "Actor: $actorStr$targetStr"

                val metaStr = item.metadata ?: item.asset_phash ?: ""
                if (metaStr.isNotEmpty()) {
                    tvAuditMetadata.visibility = View.VISIBLE
                    tvAuditMetadata.text = "Details: $metaStr"
                } else {
                    tvAuditMetadata.visibility = View.GONE
                }

                if (!item.blockchain_tx.isNullOrEmpty()) {
                    tvAuditTxHash.visibility = View.VISIBLE
                    tvAuditTxHash.text = "Polygon TX: ${item.blockchain_tx?.take(16)}... (Tap to view)"
                } else {
                    tvAuditTxHash.visibility = View.GONE
                }

                tvAuditTimestamp.text = item.created_at?.take(16)?.replace("T", " ") ?: ""

                root.setOnClickListener { onItemClick(item) }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
