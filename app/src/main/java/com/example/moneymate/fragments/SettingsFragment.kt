package com.example.moneymate.fragments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.moneymate.CreateProfileActivity
import com.example.moneymate.DataManager
import com.example.moneymate.LoginSignup
import com.example.moneymate.ProfileActivity
import com.example.moneymate.R
import com.example.moneymate.BackupRestoreUtils

class SettingsFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var currencySpinner: Spinner
    private lateinit var profileSection: View
    private lateinit var profileOption: View
    private lateinit var currencyOption: View
    private lateinit var backupOption: View
    private lateinit var restoreOption: View
    private lateinit var logoutOption: View
    private lateinit var currencyDialog: View
    private lateinit var cancelCurrencyButton: View
    private lateinit var saveCurrencyButton: View
    private lateinit var profileAvatar: ImageView
    private lateinit var profileName: TextView
    private lateinit var currencies: Array<String> // Class-level property for currencies
    private val STORAGE_PERMISSION_CODE = 101
    private var pendingAction: (() -> Unit)? = null

    // Activity Result Launchers for folder and file selection
    private val selectBackupFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        Log.d("SettingsFragment", "Backup folder selection result: $uri")
        if (uri != null) {
            backupData(uri)
        } else {
            Toast.makeText(requireContext(), "Folder selection canceled", Toast.LENGTH_SHORT).show()
        }
    }

    private val selectRestoreFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        Log.d("SettingsFragment", "Restore file selection result: $uri")
        if (uri != null) {
            restoreData(uri)
        } else {
            Toast.makeText(requireContext(), "File selection canceled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        Log.d("SettingsFragment", "onCreateView started")
        val view: View = try {
            inflater.inflate(R.layout.activity_settings_fragment, container, false)
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error inflating layout: ${e.message}", e)
            return null
        }

        Log.d("SettingsFragment", "Initializing DataManager")
        dataManager = try {
            DataManager(requireContext())
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error initializing DataManager: ${e.message}", e)
            return view
        }

        // Views
        Log.d("SettingsFragment", "Finding views")
        try {
            profileSection = view.findViewById(R.id.profile_section)
            profileOption = view.findViewById(R.id.profile_option)
            currencyOption = view.findViewById(R.id.currency_option)
            backupOption = view.findViewById(R.id.backup_option)
            restoreOption = view.findViewById(R.id.restore_option)
            logoutOption = view.findViewById(R.id.logout_option)
            currencyDialog = view.findViewById(R.id.currency_dialog)
            currencySpinner = view.findViewById(R.id.currency_spinner)
            cancelCurrencyButton = view.findViewById(R.id.cancel_currency_button)
            saveCurrencyButton = view.findViewById(R.id.save_currency_button)
            profileAvatar = view.findViewById(R.id.profile_avatar)
            profileName = view.findViewById(R.id.profile_name)
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error finding views: ${e.message}", e)
            return view
        }

        // Animations
        Log.d("SettingsFragment", "Applying animations")
        try {
            val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in)
            val scaleIn = AnimationUtils.loadAnimation(requireContext(), R.anim.scale_in)

            profileSection.startAnimation(scaleIn.apply { startOffset = 100 })
            profileOption.startAnimation(fadeIn.apply { startOffset = 150 })
            currencyOption.startAnimation(fadeIn.apply { startOffset = 200 })
            backupOption.startAnimation(fadeIn.apply { startOffset = 250 })
            restoreOption.startAnimation(fadeIn.apply { startOffset = 300 })
            logoutOption.startAnimation(fadeIn.apply { startOffset = 350 })
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error applying animations: ${e.message}", e)
        }

        // Profile Section Setup
        Log.d("SettingsFragment", "Setting up profile section")
        try {
            profileName.text = dataManager.getProfileName()
            dataManager.getProfilePicUri()?.let { uri ->
                try {
                    profileAvatar.setImageURI(Uri.parse(uri))
                } catch (e: Exception) {
                    Log.e("SettingsFragment", "Error setting profile picture: ${e.message}", e)
                    profileAvatar.setImageResource(R.drawable.profile)
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error setting up profile section: ${e.message}", e)
        }

        // Currency Setup
        Log.d("SettingsFragment", "Setting up currency spinner")
        try {
            currencies = resources.getStringArray(R.array.currencies) // Initialize class-level property
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            currencySpinner.adapter = adapter

            val savedCurrency = dataManager.getCurrency()
            val currencyIndex = currencies.indexOf(savedCurrency)
            if (currencyIndex != -1) {
                currencySpinner.setSelection(currencyIndex)
            } else {
                Log.w("SettingsFragment", "Saved currency not found in list: $savedCurrency")
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error setting up currency spinner: ${e.message}", e)
        }

        // Settings Options Click Listeners
        Log.d("SettingsFragment", "Setting up click listeners")
        try {
            profileOption.setOnClickListener {
                Log.d("SettingsFragment", "Profile option clicked")
                val isDefaultProfile = dataManager.getProfileName() == "User"
                val intent = if (isDefaultProfile) {
                    Intent(requireContext(), CreateProfileActivity::class.java)
                } else {
                    Intent(requireContext(), ProfileActivity::class.java)
                }
                startActivity(intent)
            }

            currencyOption.setOnClickListener {
                Log.d("SettingsFragment", "Currency option clicked")
                currencyDialog.visibility = View.VISIBLE
                profileOption.visibility = View.GONE
                currencyOption.visibility = View.GONE
                backupOption.visibility = View.GONE
                restoreOption.visibility = View.GONE
                logoutOption.visibility = View.GONE

                // Animate dialog elements
                val fadeInDialog = AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in)
                currencySpinner.startAnimation(fadeInDialog)
                cancelCurrencyButton.startAnimation(fadeInDialog.apply { startOffset = 100 })
                saveCurrencyButton.startAnimation(fadeInDialog.apply { startOffset = 150 })
            }

            cancelCurrencyButton.setOnClickListener {
                Log.d("SettingsFragment", "Cancel currency button clicked")
                currencyDialog.visibility = View.GONE
                profileOption.visibility = View.VISIBLE
                currencyOption.visibility = View.VISIBLE
                backupOption.visibility = View.VISIBLE
                restoreOption.visibility = View.VISIBLE
                logoutOption.visibility = View.VISIBLE
            }

            saveCurrencyButton.setOnClickListener {
                Log.d("SettingsFragment", "Save currency button clicked")
                val selectedCurrency = currencies[currencySpinner.selectedItemPosition]
                dataManager.saveCurrency(selectedCurrency)
                val rate = when (selectedCurrency) {
                    "USD" -> 1.0f
                    "EUR" -> 0.93f
                    "GBP" -> 0.79f
                    "LKR" -> 300.0f
                    else -> 1.0f
                }
                dataManager.saveConversionRate(rate)
                Toast.makeText(requireContext(), "Currency changed to $selectedCurrency", Toast.LENGTH_SHORT).show()
                currencyDialog.visibility = View.GONE
                profileOption.visibility = View.VISIBLE
                currencyOption.visibility = View.VISIBLE
                backupOption.visibility = View.VISIBLE
                restoreOption.visibility = View.VISIBLE
                logoutOption.visibility = View.VISIBLE
            }

            backupOption.setOnClickListener {
                Log.d("SettingsFragment", "Backup option clicked")
                requestPermissionAndThen {
                    selectBackupFolder.launch(null)
                }
            }

            restoreOption.setOnClickListener {
                Log.d("SettingsFragment", "Restore option clicked")
                requestPermissionAndThen {
                    selectRestoreFile.launch(arrayOf("application/json"))
                }
            }

            logoutOption.setOnClickListener {
                Log.d("SettingsFragment", "Logout option clicked")
                showLogoutConfirmationDialog()
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error setting up click listeners: ${e.message}", e)
        }

        Log.d("SettingsFragment", "onCreateView completed")
        return view
    }

    private fun showLogoutConfirmationDialog() {
        try {
            AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out? This will clear your session.")
                .setPositiveButton("Yes") { _, _ ->
                    dataManager.logout()
                    startActivity(Intent(requireContext(), LoginSignup::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    requireActivity().finish()
                }
                .setNegativeButton("No") { dialog, _ ->
                    dialog.dismiss()
                }
                .setIcon(R.drawable.logout)
                .show()
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error showing logout dialog: ${e.message}", e)
            Toast.makeText(requireContext(), "Error during logout", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestPermissionAndThen(action: () -> Unit) {
        Log.d("SettingsFragment", "Requesting permission")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            Log.d("SettingsFragment", "Permission granted, executing action")
            action()
        } else {
            Log.d("SettingsFragment", "Requesting storage permission")
            pendingAction = action
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                STORAGE_PERMISSION_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Log.d("SettingsFragment", "onRequestPermissionsResult: requestCode=$requestCode, grantResults=${grantResults.contentToString()}")
        if (requestCode == STORAGE_PERMISSION_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            pendingAction?.invoke()
            pendingAction = null
        } else {
            Toast.makeText(requireContext(), "Storage permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private fun backupData(uri: Uri) {
        Log.d("SettingsFragment", "Backing up data to URI: $uri")
        try {
            BackupRestoreUtils.backupData(requireContext(), dataManager.getTransactions(), uri) { success ->
                if (success) {
                    Toast.makeText(requireContext(), "Backup successful", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Backup failed", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error during backup: ${e.message}", e)
            Toast.makeText(requireContext(), "Backup failed", Toast.LENGTH_LONG).show()
        }
    }

    private fun restoreData(uri: Uri) {
        Log.d("SettingsFragment", "Restoring data from URI: $uri")
        try {
            BackupRestoreUtils.restoreData(requireContext(), uri) { transactions ->
                if (transactions != null) {
                    dataManager.saveTransactions(transactions)
                    Toast.makeText(requireContext(), "Restore successful", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.fragments.forEach {
                        when (it) {
                            is AnalysisFragment -> it.loadSpendingAnalysis()
                            is BudgetFragment -> it.updateBudgetUI()
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Restore failed", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error during restore: ${e.message}", e)
            Toast.makeText(requireContext(), "Restore failed", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d("SettingsFragment", "onResume started")
        try {
            // Update profile information when returning to this fragment
            profileName.text = dataManager.getProfileName()
            dataManager.getProfilePicUri()?.let { uri ->
                try {
                    profileAvatar.setImageURI(Uri.parse(uri))
                } catch (e: Exception) {
                    Log.e("SettingsFragment", "Error updating profile picture in onResume: ${e.message}", e)
                    profileAvatar.setImageResource(R.drawable.profile)
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error in onResume: ${e.message}", e)
        }
        Log.d("SettingsFragment", "onResume completed")
    }
}