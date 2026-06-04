package com.example.qall.ui.mvvm

import android.app.Activity
import androidx.lifecycle.*
import com.example.qall.data.model.User
import com.example.qall.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _user = MutableLiveData<FirebaseUser?>()
    val user: LiveData<FirebaseUser?> = _user

    private val _users = MutableLiveData<List<User>>()
    val users: LiveData<List<User>> = _users


    // New: Single-user fetch
    private val _selectedUser = MutableLiveData<User?>()
    val selectedUser: LiveData<User?> = _selectedUser

    fun fetchUsers() {
        val currentUser = repository.getCurrentUser()
        repository.fetchAllUsersFromFirestore(
            onSuccess = { userList ->
                val filteredList = userList.filter { it.uid != currentUser?.uid }
                _users.postValue(filteredList)
            },
            onFailure = {
                _users.postValue(emptyList())
            }
        )
    }

    fun signInWithGoogle(idToken: String) {
        repository.firebaseAuthWithGoogle(idToken)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _user.value = repository.getCurrentUser()
                } else {
                    _user.value = null
                }
            }
    }
    fun getGoogleClient(activity: Activity) = repository.getGoogleClient(activity)

    fun fetchAllUsers(
        onSuccess: (List<User>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        repository.fetchAllUsersFromFirestore(onSuccess, onFailure)
    }
    fun signOut() {
        repository.signOut()
        _user.value = null
    }

    fun setCurrentUserIfLoggedIn() {
        _user.value = repository.getCurrentUser()
    }


    fun fetchUserById(uid: String) {
        repository.fetchUserById(
            uid,
            onSuccess = { u -> _selectedUser.postValue(u) },
            onFailure = { _selectedUser.postValue(null) }
        )
    }

}
