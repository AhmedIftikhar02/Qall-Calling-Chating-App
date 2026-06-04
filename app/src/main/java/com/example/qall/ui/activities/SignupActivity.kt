package com.example.qall.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.qall.data.model.User
import com.example.qall.databinding.ActivitySignupBinding
import com.example.qall.ui.mvvm.AuthViewModel
import com.example.qall.utils.Constants.RC_SIGN_UP
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var googleSignInClient: GoogleSignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupGoogleClient()
        setupClickListeners()
        observeUserAuth()
    }

    private fun setupGoogleClient() {
        googleSignInClient = authViewModel.getGoogleClient(this)
    }

    private fun setupClickListeners() {
        binding.btnGoogleSignup.setOnClickListener {
            launchGoogleSignIn()
        }

        binding.gotoLogin.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun launchGoogleSignIn() {
        googleSignInClient.signOut().addOnCompleteListener {
            val signInIntent = googleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_UP)
        }
    }

    private fun saveUserToFirestore(user: FirebaseUser) {
        val userData = User(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            lastMessage = null
        )

        val db = FirebaseFirestore.getInstance()
        db.collection("qall-users")
            .document(user.uid)
            .set(userData)
            .addOnSuccessListener {
                showToast("User data saved")
            }
            .addOnFailureListener { e ->
                showToast("Failed to save user data: ${e.message}")
            }
    }

    private fun observeUserAuth() {
        authViewModel.user.observe(this) { user ->
            // Save user data to Firestore
            user?.let { saveUserToFirestore(it) }
            user?.let {
                showToast("Signup Successful")
                navigateToLogin()
            }
        }
    }

    private fun navigateToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_UP) {
            handleGoogleSignInResult(data)
        }
    }

    private fun handleGoogleSignInResult(data: Intent?) {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        if (task.isSuccessful) {
            task.result.idToken?.let { idToken ->
                authViewModel.signInWithGoogle(idToken)
            } ?: showToast("ID Token is null")
        } else {
            showToast("Google Sign-In Failed")
        }
    }
}
