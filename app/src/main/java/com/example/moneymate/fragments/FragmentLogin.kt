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

class FragmentLogin : Fragment() {

    private lateinit var dataManager: DataManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.activity_fragment_login, container, false)

        dataManager = DataManager(requireContext())

        val emailInput = view.findViewById<EditText>(R.id.email_input)
        val passwordInput = view.findViewById<EditText>(R.id.password_input)
        val loginButton = view.findViewById<Button>(R.id.login_button)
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

        loginButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (dataManager.isValidLogin(email, password)) {
                dataManager.saveActiveUser(email)
                dataManager.markFirstLaunchCompleted() // so Landing is skipped next time
                startActivity(Intent(requireContext(), Home::class.java))
                requireActivity().finish()
            } else {
                Toast.makeText(requireContext(), "Invalid credentials", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }
}