package com.example.qall.data.repository


import android.app.Activity
import com.example.qall.data.api.FirebaseAuthService
import com.example.qall.data.model.User
import com.google.firebase.auth.FirebaseUser
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val firebaseAuthService: FirebaseAuthService
) {
    fun getCurrentUser(): FirebaseUser? = firebaseAuthService.getCurrentUser()

    fun fetchAllUsersFromFirestore(
        onSuccess: (List<User>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        firebaseAuthService.fetchAllUsersFromFirestore(onSuccess, onFailure)
    }

    fun signOut() = firebaseAuthService.signOut()

    fun firebaseAuthWithGoogle(idToken: String) =
        firebaseAuthService.firebaseAuthWithGoogle(idToken)

    fun getGoogleClient(activity: Activity) = FirebaseAuthService.getGoogleSignInClient(activity)

    fun fetchUserById(
        uid: String,
        onSuccess: (User?) -> Unit,
        onFailure: (Exception) -> Unit
    ) = firebaseAuthService.fetchUserById(uid, onSuccess, onFailure)


}
