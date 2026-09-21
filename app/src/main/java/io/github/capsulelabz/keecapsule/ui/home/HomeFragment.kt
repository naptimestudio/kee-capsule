package io.github.capsulelabz.keecapsule.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
import io.github.capsulelabz.keecapsule.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val openFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                showPasswordDialog(selectedUri)
            }
        }

    private val createFileLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                showCreateDialog(selectedUri)
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecentVaultSection()

        binding.openFileButton.setOnClickListener {
            openFileLauncher.launch(arrayOf("application/octet-stream", "*/*"))
        }

        binding.createFileButton.setOnClickListener {
            createFileLauncher.launch("Passwords.kdbx")
        }

        binding.buttonGithub.setOnClickListener {
            val githubIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))
            try {
                startActivity(githubIntent)
            } catch (e: Exception) {
                Log.w("HomeFragment", "Could not open browser: ${e.message}")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupRecentVaultSection()
    }

    private fun setupRecentVaultSection() {
        val recentVaults = RecentVaultPreferences.getRecentVaults(requireContext())
        binding.containerRecentVaults.removeAllViews()

        if (recentVaults.isNotEmpty()) {
            binding.cardRecentVault.visibility = View.VISIBLE
            val inflater = LayoutInflater.from(requireContext())

            for (vault in recentVaults) {
                val itemBinding =
                    io.github.capsulelabz.keecapsule.databinding.ItemRecentVaultBinding.inflate(
                        inflater,
                        binding.containerRecentVaults,
                        false
                    )
                itemBinding.textRecentName.text = vault.name

                val uri = Uri.parse(vault.uriString)
                itemBinding.root.setOnClickListener {
                    showPasswordDialog(uri)
                }

                binding.containerRecentVaults.addView(itemBinding.root)
            }
        } else {
            binding.cardRecentVault.visibility = View.GONE
        }
    }

    private fun takePersistablePermissions(uri: Uri) {
        try {
            val takeFlags: Int =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            requireContext().contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: SecurityException) {
            Log.w("HomeFragment", "Could not take persistable URI permission: ${e.message}")
        }
    }

    private fun showPasswordDialog(uri: Uri) {
        val dialog = UnlockDialogFragment.newInstance(uri)
        dialog.show(parentFragmentManager, "password_dialog")
    }

    private fun showCreateDialog(uri: Uri) {
        val dialog = CreateDatabaseDialogFragment.newInstance(uri)
        dialog.show(parentFragmentManager, "create_database_dialog")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
