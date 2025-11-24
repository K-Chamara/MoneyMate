package com.example.moneymate

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var dataManager: DataManager
    private lateinit var firstNameInput: TextInputEditText
    private lateinit var lastNameInput: TextInputEditText
    private lateinit var dobInput: TextInputEditText
    private lateinit var genderSpinner: AutoCompleteTextView
    private lateinit var emailInput: TextInputEditText
    private lateinit var phoneInput: TextInputEditText
    private lateinit var saveButton: Button
    private lateinit var resetPasswordButton: Button
    private lateinit var backButton: ImageView
    private lateinit var profilePic: ImageView
    private var profilePicUri: Uri? = null
    private var firstName: String = ""
    private var lastName: String = ""

    // Activity Result Launcher for picking an image
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        Log.d("ProfileActivity", "Image picker result: $uri")
        uri?.let {
            // Take persistable URI permission to retain access
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                contentResolver.takePersistableUriPermission(uri, flags)
                Log.d("ProfileActivity", "Persistable URI permission taken for: $uri")
            } catch (e: SecurityException) {
                Log.e("ProfileActivity", "Error taking persistable URI permission: ${e.message}", e)
                Toast.makeText(this, "Failed to persist image access", Toast.LENGTH_SHORT).show()
            }

            profilePicUri = it
            try {
                profilePic.setImageURI(it)
                Log.d("ProfileActivity", "Profile picture set successfully")
            } catch (e: Exception) {
                Log.e("ProfileActivity", "Error setting profile picture: ${e.message}", e)
                profilePic.setImageResource(R.drawable.profile)
                Toast.makeText(this, "Failed to load profile picture", Toast.LENGTH_SHORT).show()
            }
        } ?: run {
            Toast.makeText(this, "Failed to select image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("ProfileActivity", "onCreate started")

        try {
            setContentView(R.layout.activity_profile)
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error setting content view: ${e.message}", e)
            Toast.makeText(this, "Error loading profile screen", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        Log.d("ProfileActivity", "Initializing DataManager")
        dataManager = try {
            DataManager(this)
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error initializing DataManager: ${e.message}", e)
            Toast.makeText(this, "Error initializing data", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        Log.d("ProfileActivity", "Finding views")
        try {
            firstNameInput = findViewById(R.id.first_name_input)
            lastNameInput = findViewById(R.id.last_name_input)
            dobInput = findViewById(R.id.dob_input)
            genderSpinner = findViewById(R.id.gender_spinner)
            emailInput = findViewById(R.id.email_input)
            phoneInput = findViewById(R.id.phone_input)
            saveButton = findViewById(R.id.save_profile_button)
            resetPasswordButton = findViewById(R.id.reset_password_button)
            backButton = findViewById(R.id.back_button)
            profilePic = findViewById(R.id.profile_pic)
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error finding views: ${e.message}", e)
            Toast.makeText(this, "Error loading UI components", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        Log.d("ProfileActivity", "Loading profile details")
        try {
            val fullName = dataManager.getProfileName() ?: "Unknown User"
            val nameParts = fullName.split(" ", limit = 2)
            firstName = nameParts.getOrNull(0) ?: ""
            lastName = nameParts.getOrNull(1) ?: ""
            firstNameInput.setText(firstName)
            lastNameInput.setText(lastName)
            dobInput.setText(dataManager.getProfileDob() ?: "Not set")
            emailInput.setText(dataManager.getProfileEmail() ?: "Not set")
            emailInput.isEnabled = false
            phoneInput.setText(dataManager.getProfilePhone() ?: "Not set")

            // Load profile picture
            dataManager.getProfilePicUri()?.let { uriString ->
                try {
                    profilePicUri = Uri.parse(uriString)
                    profilePic.setImageURI(profilePicUri)
                    Log.d("ProfileActivity", "Profile picture loaded successfully: $uriString")
                } catch (e: Exception) {
                    Log.e("ProfileActivity", "Error loading profile picture: ${e.message}", e)
                    profilePic.setImageResource(R.drawable.profile)
                }
            }
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error loading profile details: ${e.message}", e)
            Toast.makeText(this, "Error loading profile data", Toast.LENGTH_LONG).show()
        }

        Log.d("ProfileActivity", "Setting up gender spinner")
        try {
            val genderOptions = arrayOf("Select Gender", "Male", "Female", "Other")
            val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, genderOptions)
            genderSpinner.setAdapter(adapter)
            val savedGender = dataManager.getProfileGender()
            genderSpinner.setText(savedGender ?: "Select Gender", false)
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error setting up gender spinner: ${e.message}", e)
            Toast.makeText(this, "Error setting up gender options", Toast.LENGTH_SHORT).show()
        }

        Log.d("ProfileActivity", "Setting up date picker")
        try {
            dobInput.setOnClickListener {
                val calendar = Calendar.getInstance()
                val year = calendar.get(Calendar.YEAR)
                val month = calendar.get(Calendar.MONTH)
                val day = calendar.get(Calendar.DAY_OF_MONTH)

                val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                    val selectedDate = Calendar.getInstance()
                    selectedDate.set(selectedYear, selectedMonth, selectedDay)
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    dobInput.setText(dateFormat.format(selectedDate.time))
                }, year, month, day)

                // Set maximum date to 15 years ago
                val maxDate = Calendar.getInstance()
                maxDate.add(Calendar.YEAR, -15)
                datePickerDialog.datePicker.maxDate = maxDate.timeInMillis

                datePickerDialog.show()
            }
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error setting up date picker: ${e.message}", e)
            Toast.makeText(this, "Error setting up date picker", Toast.LENGTH_SHORT).show()
        }

        Log.d("ProfileActivity", "Setting up click listeners")
        try {
            // Profile picture click listener
            findViewById<View>(R.id.edit_pic_icon).setOnClickListener {
                pickImageLauncher.launch("image/*")
            }

            // Back button click listener
            backButton.setOnClickListener {
                finish()
            }

            saveButton.setOnClickListener {
                val newFirstName = firstNameInput.text.toString().trim()
                val newLastName = lastNameInput.text.toString().trim()
                val dob = dobInput.text.toString().trim()
                val phone = phoneInput.text.toString().trim()
                val gender = genderSpinner.text.toString()

                if (newFirstName.isEmpty() || newLastName.isEmpty() || dob.isEmpty() || phone.isEmpty() || gender == "Select Gender") {
                    Toast.makeText(this, "Please fill in all editable fields", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Validate DOB format before proceeding
                if (!isValidDobFormat(dob)) {
                    Toast.makeText(this, "Please enter a valid date of birth in the format YYYY-MM-DD", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Validate DOB (must be at least 15 years ago)
                if (!isAtLeast15YearsOld(dob)) {
                    Toast.makeText(this, "You must be at least 15 years old to update your profile", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val fullName = "$newFirstName $newLastName"
                dataManager.saveProfile(
                    name = fullName,
                    email = dataManager.getProfileEmail(),
                    phone = phone,
                    dob = dob,
                    gender = gender,
                    profilePicUri = profilePicUri?.toString()
                )
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
            }

            resetPasswordButton.setOnClickListener {
                showResetPasswordDialog()
            }
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error setting up click listeners: ${e.message}", e)
            Toast.makeText(this, "Error setting up interactions", Toast.LENGTH_SHORT).show()
        }

        Log.d("ProfileActivity", "onCreate completed")
    }

    // Validate DOB format (yyyy-MM-dd)
    private fun isValidDobFormat(dob: String): Boolean {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        dateFormat.isLenient = false // Strict parsing
        return try {
            dateFormat.parse(dob) != null
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Invalid DOB format: ${e.message}")
            false
        }
    }

    // Validate that the user is at least 15 years old
    private fun isAtLeast15YearsOld(dob: String): Boolean {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dobDate = dateFormat.parse(dob) ?: throw IllegalArgumentException("Invalid DOB format")
            val today = Calendar.getInstance()
            val dobCalendar = Calendar.getInstance().apply { time = dobDate }

            // Calculate the difference in years
            var age = today.get(Calendar.YEAR) - dobCalendar.get(Calendar.YEAR)
            // Adjust age if the birthday hasn't occurred this year
            if (today.get(Calendar.DAY_OF_YEAR) < dobCalendar.get(Calendar.DAY_OF_YEAR)) {
                age--
            }
            age >= 15
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error parsing DOB: ${e.message}")
            false
        }
    }

    private fun showResetPasswordDialog() {
        Log.d("ProfileActivity", "Showing reset password dialog")
        try {
            val dialogView = layoutInflater.inflate(R.layout.dialog_reset_password, null)
            val currentPasswordInput = dialogView.findViewById<TextInputEditText>(R.id.current_password_input)
            val newPasswordInput = dialogView.findViewById<TextInputEditText>(R.id.new_password_input)
            val confirmPasswordInput = dialogView.findViewById<TextInputEditText>(R.id.confirm_password_input)
            val saveButton = dialogView.findViewById<Button>(R.id.save_password_button)
            val cancelButton = dialogView.findViewById<Button>(R.id.cancel_password_button)

            val dialog = AlertDialog.Builder(this)
                .setView(dialogView)
                .create()

            saveButton.setOnClickListener {
                val currentPassword = currentPasswordInput.text.toString().trim()
                val newPassword = newPasswordInput.text.toString().trim()
                val confirmPassword = confirmPasswordInput.text.toString().trim()

                if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                    Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (newPassword != confirmPassword) {
                    Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (!dataManager.isValidLogin(dataManager.getActiveUser(), currentPassword)) {
                    Toast.makeText(this, "Current password is incorrect", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                dataManager.saveUserCredentials(dataManager.getActiveUser(), newPassword)
                Toast.makeText(this, "Password reset successful", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }

            cancelButton.setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error showing reset password dialog: ${e.message}", e)
            Toast.makeText(this, "Error showing password reset dialog", Toast.LENGTH_SHORT).show()
        }
    }
}