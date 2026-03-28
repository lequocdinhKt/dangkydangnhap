package com.example.firebase.domain.usecase

import com.example.firebase.domain.model.User
import com.example.firebase.domain.repository.UserRepository

class RegisterUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(username: String, email: String, password: String): Result<User> {
        if (username.isBlank()) return Result.failure(Exception("Tên đăng nhập không được để trống"))
        if (email.isBlank()) return Result.failure(Exception("Email không được để trống"))
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches())
            return Result.failure(Exception("Email không hợp lệ"))
        if (password.length < 6) return Result.failure(Exception("Mật khẩu phải có ít nhất 6 ký tự"))
        return repository.register(username, email, password)
    }
}
