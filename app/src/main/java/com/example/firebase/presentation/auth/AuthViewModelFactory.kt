package com.example.firebase.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.firebase.data.repository.UserRepositoryImpl
import com.example.firebase.domain.usecase.LoginUseCase
import com.example.firebase.domain.usecase.RegisterUseCase

class AuthViewModelFactory : ViewModelProvider.Factory {
    private val repository = UserRepositoryImpl()
    private val loginUseCase = LoginUseCase(repository)
    private val registerUseCase = RegisterUseCase(repository)

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(loginUseCase, registerUseCase) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
