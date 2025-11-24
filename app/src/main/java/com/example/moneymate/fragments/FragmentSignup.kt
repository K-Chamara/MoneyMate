package com.example.moneymate.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.moneymate.DataManager
import com.example.moneymate.Home
import com.example.moneymate.R

class FragmentSignup : Fragment() {

    private lateinit var dataManager: DataManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.activity_fragment_signup, container, false)

        dataManager = DataManager(requireContext())

        val emailInput = view.findViewById<EditText>(R.id.email_input)
        val passwordInput = view.findViewById<EditText>(R.id.password_input)
        val signUpButton = view.findViewById<Button>(R.id.signup_button)
        val scrollView = view as ScrollView

        // Programmatically scroll the ScrollView to the focused input field
        emailInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                scrollView.post {
                    scrollView.smoothScrollTo(0, emailInput.top - 50) // Add offset to ensure field is fully visible
                }
            }
        }
        passwordInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                scrollView.post {
                    scrollView.smoothScrollTo(0, passwordInput.top - 50) // Add offset to ensure field is fully visible
                }
            }
        }

        signUpButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()

            // Check if fields are empty
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validate email format
            if (!isValidEmail(email)) {
                Toast.makeText(requireContext(), "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validate password requirements
            if (!isValidPassword(password)) {
                Toast.makeText(
                    requireContext(),
                    "Password must be at least 8 characters long, contain at least one uppercase letter, one lowercase letter, one number, and one symbol",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            // Check if user already exists
            if (dataManager.isUserExists(email)) {
                Toast.makeText(requireContext(), "Email already registered", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save user credentials and proceed
            dataManager.saveUserCredentials(email, password)
            dataManager.saveActiveUser(email)
            dataManager.markFirstLaunchCompleted()

            Toast.makeText(requireContext(), "Account created!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(requireContext(), Home::class.java))
            requireActivity().finish()
        }

        return view
    }

    // Validate email format using regex
    private fun isValidEmail(email: String): Boolean {
        val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        return email.matches(emailRegex.toRegex())
    }

    // Validate password requirements using regex
    private fun isValidPassword(password: String): Boolean {
        // At least 8 characters, one uppercase, one lowercase, one number, one symbol
        val passwordRegex = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@#$%^&+=!]).{8,}$"
        return password.matches(passwordRegex.toRegex())
    }
}