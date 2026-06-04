package com.example.qall.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.qall.MainActivity
import com.example.qall.data.model.User
import com.example.qall.databinding.ActivityLoginBinding
import com.example.qall.ui.mvvm.AuthViewModel
import com.example.qall.utils.Constants.RC_SIGN_IN
import com.example.qall.utils.SharedPrefManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var googleSignInClient: GoogleSignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (isUserAlreadyLoggedIn()) return

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupGoogleClient()
        setupClickListeners()
        observeUserLogin()
    }

    private fun isUserAlreadyLoggedIn(): Boolean {
        val token = SharedPrefManager.getToken(this)
        return if (token != null) {
            navigateToMain()
            true
        } else {
            false
        }
    }

    private fun setupGoogleClient() {
        googleSignInClient = authViewModel.getGoogleClient(this)
    }

    private fun setupClickListeners() {
        binding.gotoSignup.setOnClickListener {
            navigateToSignup()
        }

        binding.loginBtn.setOnClickListener {
            launchGoogleSignIn()
        }
    }

    private fun observeUserLogin() {
        authViewModel.user.observe(this) { user ->
            user?.let {


                it.getIdToken(false).addOnSuccessListener { result ->
                    result.token?.let { token ->
                        SharedPrefManager.saveToken(this, token)
                    }
                }
//                saveFCMToken()
                showToast("Login Successful")
                navigateToMain()
            }
        }
    }
//
//    private fun saveFCMToken() {
//        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
//            val uid = FirebaseAuth.getInstance().currentUser?.uid
//            if (uid != null) {
//                val userMap = mapOf("fcmToken" to token)
//                FirebaseFirestore.getInstance().collection("qall-users").document(uid).update(userMap)
//            }
//        }
//    }

    private fun launchGoogleSignIn() {
        googleSignInClient.signOut().addOnCompleteListener {
            val signInIntent = googleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }




    private fun navigateToSignup() {
        startActivity(Intent(this, SignupActivity::class.java))
        finish()
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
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
