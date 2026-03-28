package com.example.firebase.domain.usecase

import com.example.firebase.domain.model.User
import com.example.firebase.domain.repository.UserRepository

class LoginUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        if (email.isBlank()) return Result.failure(Exception("Email không được để trống"))
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches())
            return Result.failure(Exception("Email không hợp lệ"))
        if (password.isBlank()) return Result.failure(Exception("Mật khẩu không được để trống"))
        return repository.login(email, password)
    }
}
