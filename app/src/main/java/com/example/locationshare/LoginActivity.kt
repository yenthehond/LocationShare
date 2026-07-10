package com.example.locationshare

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.locationshare.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Already signed in? Skip straight to groups.
        if (auth.currentUser != null) {
            goToGroups()
            return
        }

        binding.signInButton.setOnClickListener { submit(isSignUp = false) }
        binding.signUpButton.setOnClickListener { submit(isSignUp = true) }
    }

    private fun submit(isSignUp: Boolean) {
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter an email and password", Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        binding.signInButton.isEnabled = false
        binding.signUpButton.isEnabled = false

        val task = if (isSignUp) {
            auth.createUserWithEmailAndPassword(email, password)
        } else {
            auth.signInWithEmailAndPassword(email, password)
        }

        task.addOnCompleteListener { result ->
            binding.signInButton.isEnabled = true
            binding.signUpButton.isEnabled = true
            if (result.isSuccessful) {
                goToGroups()
            } else {
                Toast.makeText(
                    this,
                    result.exception?.localizedMessage ?: "Something went wrong",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun goToGroups() {
        startActivity(Intent(this, GroupActivity::class.java))
        finish()
    }
}
