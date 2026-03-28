package com.example.firebase.data.repository

import com.example.firebase.domain.model.User
import com.example.firebase.domain.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class UserRepositoryImpl : UserRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val usersCollection = firestore.collection("users")

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            // Đăng nhập trực tiếp bằng email + password
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(Exception("Đăng nhập thất bại"))

            // Lấy username từ Firestore
            val doc = usersCollection.document(uid).get().await()
            val username = doc.getString("username") ?: email

            Result.success(User(username = username, email = email, password = ""))
        } catch (e: Exception) {
            val message = when {
                e.message?.contains("password") == true ||
                e.message?.contains("credential") == true -> "Email hoặc mật khẩu không đúng"
                e.message?.contains("no user record") == true ||
                e.message?.contains("user-not-found") == true -> "Tài khoản không tồn tại"
                e.message?.contains("network") == true -> "Lỗi kết nối mạng"
                else -> e.message ?: "Đăng nhập thất bại"
            }
            Result.failure(Exception(message))
        }
    }

    override suspend fun register(username: String, email: String, password: String): Result<User> {
        return try {
            // Kiểm tra username đã tồn tại chưa
            val snapshot = usersCollection
                .whereEqualTo("username", username)
                .get()
                .await()

            if (!snapshot.isEmpty) {
                return Result.failure(Exception("Tên đăng nhập đã tồn tại"))
            }

            // Tạo tài khoản Firebase Auth
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(Exception("Đăng ký thất bại"))

            // Lưu thông tin user vào Firestore
            val userMap = mapOf(
                "uid" to uid,
                "username" to username,
                "email" to email
            )
            usersCollection.document(uid).set(userMap).await()

            Result.success(User(username = username, email = email, password = ""))
        } catch (e: Exception) {
            val message = when {
                e.message?.contains("email address is already in use") == true -> "Email đã được sử dụng"
                e.message?.contains("badly formatted") == true -> "Email không hợp lệ"
                e.message?.contains("password") == true -> "Mật khẩu phải có ít nhất 6 ký tự"
                e.message?.contains("network") == true -> "Lỗi kết nối mạng"
                else -> e.message ?: "Đăng ký thất bại"
            }
            Result.failure(Exception(message))
        }
    }
}
