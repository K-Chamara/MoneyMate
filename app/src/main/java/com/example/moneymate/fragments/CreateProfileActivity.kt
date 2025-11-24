package com.example.moneymate

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class CreateProfileActivity : AppCompatActivity() {

    private lateinit var dataManager: DataManager
    private lateinit var firstNameInput: TextInputEditText
    private lateinit var lastNameInput: TextInputEditText
    private lateinit var dobInput: TextInputEditText
    private lateinit var genderSpinner: AutoCompleteTextView
    private lateinit var emailInput: TextInputEditText
    private lateinit var phoneInput: TextInputEditText
    private lateinit var saveButton: Button
    private lateinit var profilePic: ImageView
    private lateinit var backButton: ImageView
    private var profilePicUri: Uri? = null

    // Activity Result Launcher for picking an image
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            profilePicUri = it
            profilePic.setImageURI(it)
            Log.d("CreateProfileActivity", "Profile picture selected: $uri")
        } ?: run {
            Toast.makeText(this, "Failed to select image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_profile)

        dataManager = DataManager(this)

        // Initialize views
        firstNameInput = findViewById(R.id.first_name_input)
        lastNameInput = findViewById(R.id.last_name_input)
        dobInput = findViewById(R.id.dob_input)
        genderSpinner = findViewById(R.id.gender_spinner)
        emailInput = findViewById(R.id.email_input)
        phoneInput = findViewById(R.id.phone_input)
        saveButton = findViewById(R.id.save_profile_button)
        profilePic = findViewById(R.id.profile_pic)
        backButton = findViewById(R.id.back_button)

        // Set email from logged-in user, disable editing
        emailInput.setText(dataManager.getActiveUser())
        emailInput.isEnabled = false

        // Back button click listener
        backButton.setOnClickListener {
            finish()
        }

        // Profile picture click listener
        findViewById<View>(R.id.edit_pic_icon).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Gender Spinner setup
        val genderOptions = arrayOf("Select Gender", "Male", "Female", "Other")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, genderOptions)
        genderSpinner.setAdapter(adapter)
        genderSpinner.setText("Select Gender", false)

        // Date of Birth picker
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

        saveButton.setOnClickListener {
            val firstName = firstNameInput.text.toString().trim()
            val lastName = lastNameInput.text.toString().trim()
            val dob = dobInput.text.toString().trim()
            val gender = genderSpinner.text.toString()
            val phone = phoneInput.text.toString().trim()
            val email = dataManager.getActiveUser()

            // Validate all fields are filled
            if (firstName.isEmpty() || lastName.isEmpty() || dob.isEmpty() || gender == "Select Gender" || phone.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validate DOB format before proceeding
            if (!isValidDobFormat(dob)) {
                Toast.makeText(this, "Please enter a valid date of birth in the format YYYY-MM-DD", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validate DOB (must be at least 15 years ago)
            if (!isAtLeast15YearsOld(dob)) {
                Toast.makeText(this, "You must be at least 15 years old to create a profile", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fullName = "$firstName $lastName"
            // Save profile data
            dataManager.saveProfile(
                name = fullName,
                email = email,
                phone = phone,
                dob = dob,
                gender = gender,
                profilePicUri = profilePicUri?.toString()
            )
            Log.d("CreateProfileActivity", "Profile saved with URI: ${profilePicUri?.toString()}")

            Toast.makeText(this, "Profile created!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    // Validate DOB format (yyyy-MM-dd)
    private fun isValidDobFormat(dob: String): Boolean {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        dateFormat.isLenient = false // Strict parsing
        return try {
            dateFormat.parse(dob) != null
        } catch (e: Exception) {
            Log.e("CreateProfileActivity", "Invalid DOB format: ${e.message}")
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
            Log.e("CreateProfileActivity", "Error parsing DOB: ${e.message}")
            false
        }
    }
}