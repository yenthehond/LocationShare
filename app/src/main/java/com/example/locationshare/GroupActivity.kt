package com.example.locationshare

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.locationshare.databinding.ActivityGroupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlin.random.Random

class GroupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().getReference("groups")
    private val prefs by lazy { getSharedPreferences("locationshare", MODE_PRIVATE) }

    // Characters chosen to avoid look-alikes (no 0/O, 1/I/l).
    private val codeChars = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding.nameInput.setText(prefs.getString("display_name", ""))

        // If opened via a shared invite link (locationshare://join?code=XXXX), prefill the code.
        intent?.data?.getQueryParameter("code")?.let { binding.codeInput.setText(it) }

        binding.createButton.setOnClickListener { createGroup() }
        binding.joinButton.setOnClickListener { joinGroup() }
        binding.signOutButton.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun requireName(): String? {
        val name = binding.nameInput.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter your name first", Toast.LENGTH_SHORT).show()
            return null
        }
        prefs.edit().putString("display_name", name).apply()
        return name
    }

    private fun createGroup() {
        val name = requireName() ?: return
        val code = (1..10).map { codeChars.random(Random) }.joinToString("")
        enterGroup(code, name, isNew = true)
    }

    private fun joinGroup() {
        val name = requireName() ?: return
        val code = binding.codeInput.text.toString().trim().uppercase()
        if (code.isEmpty()) {
            Toast.makeText(this, "Enter a group code first", Toast.LENGTH_SHORT).show()
            return
        }
        enterGroup(code, name, isNew = false)
    }

    private fun enterGroup(code: String, name: String, isNew: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        db.child(code).child("members").child(uid).setValue(name)
            .addOnSuccessListener {
                if (isNew) {
                    Toast.makeText(this, "Group created: $code", Toast.LENGTH_LONG).show()
                }
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("groupCode", code)
                intent.putExtra("displayName", name)
                startActivity(intent)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Couldn't join group: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }
}
