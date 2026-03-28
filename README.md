# 📱 App Đăng Nhập / Đăng Ký — Firebase + MVVM + Clean Architecture

## 🗂️ Mục lục
- [Tổng quan](#tổng-quan)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Cấu trúc thư mục](#cấu-trúc-thư-mục)
- [Luồng hoạt động](#luồng-hoạt-động)
- [Giải thích từng file](#giải-thích-từng-file)
- [Cách lưu dữ liệu lên Firebase](#cách-lưu-dữ-liệu-lên-firebase)

---

## Tổng quan

Ứng dụng Android cho phép người dùng:
- **Đăng ký** tài khoản với `username`, `email`, `password`
- **Đăng nhập** bằng `email` + `password`
- Sau khi đăng nhập thành công → chuyển sang màn hình **Home**
- Có thể **Đăng xuất** để quay về màn hình đăng nhập

Dữ liệu người dùng được lưu trên **Firebase Authentication** (xác thực) và **Cloud Firestore** (lưu thông tin bổ sung như username).

---

## Công nghệ sử dụng

| Thư viện | Mục đích |
|---|---|
| **Jetpack Compose** | Xây dựng giao diện UI |
| **Firebase Authentication** | Quản lý tài khoản (đăng ký / đăng nhập) |
| **Cloud Firestore** | Lưu trữ thông tin user (username, email, uid) |
| **Navigation Compose** | Điều hướng giữa các màn hình |
| **ViewModel + StateFlow** | Quản lý trạng thái UI (MVVM) |
| **Coroutines + kotlinx-coroutines-play-services** | Gọi Firebase bất đồng bộ |
| **Clean Architecture** | Tách biệt Domain / Data / Presentation |

---

## Cấu trúc thư mục

```
com.example.firebase/
│
├── MainActivity.kt                  # Điểm khởi động app
│
├── navigation/
│   └── AppNavGraph.kt               # Định nghĩa điều hướng giữa các màn hình
│
├── domain/                          # TẦNG DOMAIN (logic thuần, không phụ thuộc Android)
│   ├── model/
│   │   └── User.kt                  # Data class đại diện cho người dùng
│   ├── repository/
│   │   └── UserRepository.kt        # Interface định nghĩa các hành động với dữ liệu
│   └── usecase/
│       ├── LoginUseCase.kt          # Logic nghiệp vụ đăng nhập
│       └── RegisterUseCase.kt       # Logic nghiệp vụ đăng ký
│
├── data/                            # TẦNG DATA (kết nối Firebase thực tế)
│   └── repository/
│       └── UserRepositoryImpl.kt    # Triển khai UserRepository dùng Firebase
│
└── presentation/                    # TẦNG PRESENTATION (UI + ViewModel)
    ├── auth/
    │   ├── AuthViewModel.kt         # ViewModel xử lý trạng thái đăng nhập/đăng ký
    │   ├── AuthViewModelFactory.kt  # Factory khởi tạo AuthViewModel
    │   ├── LoginScreen.kt           # Màn hình đăng nhập
    │   └── RegisterScreen.kt        # Màn hình đăng ký
    └── home/
        └── HomeScreen.kt            # Màn hình sau khi đăng nhập thành công
```

---

## Luồng hoạt động

### 🔐 Đăng nhập
```
LoginScreen (nhập email + password)
    │
    ▼
AuthViewModel.login(email, password)
    │
    ▼
LoginUseCase.invoke(email, password)   ← validate dữ liệu đầu vào
    │
    ▼
UserRepositoryImpl.login(email, password)
    │
    ├─► Firebase Auth: signInWithEmailAndPassword(email, password)
    │       └─ Thành công → lấy uid
    │
    └─► Firestore: usersCollection.document(uid).get()
            └─ Lấy username → trả về User object
    │
    ▼
AuthViewModel cập nhật uiState.isSuccess = true
    │
    ▼
LoginScreen nhận isSuccess → điều hướng sang HomeScreen
```

### 📝 Đăng ký
```
RegisterScreen (nhập username + email + password)
    │
    ▼
AuthViewModel.register(username, email, password)
    │
    ▼
RegisterUseCase.invoke(...)   ← validate: email hợp lệ, password >= 6 ký tự
    │
    ▼
UserRepositoryImpl.register(username, email, password)
    │
    ├─► Firestore: kiểm tra username đã tồn tại chưa
    │       └─ Nếu trùng → trả về lỗi "Tên đăng nhập đã tồn tại"
    │
    ├─► Firebase Auth: createUserWithEmailAndPassword(email, password)
    │       └─ Tạo tài khoản → lấy uid
    │
    └─► Firestore: usersCollection.document(uid).set({ uid, username, email })
            └─ Lưu thông tin user vào collection "users"
    │
    ▼
AuthViewModel cập nhật uiState.isSuccess = true
    │
    ▼
RegisterScreen → điều hướng về LoginScreen
```

---

## Giải thích từng file

### `MainActivity.kt`
> Điểm khởi động của ứng dụng.  
> Gọi `setContent { AppNavGraph() }` để hiển thị toàn bộ app thông qua Navigation.

---

### `navigation/AppNavGraph.kt`
> Quản lý điều hướng giữa 3 màn hình: `login` → `register` → `home`.

- Khởi tạo `AuthViewModel` duy nhất chia sẻ giữa `LoginScreen` và `RegisterScreen`
- Định nghĩa 3 route: `Routes.LOGIN`, `Routes.REGISTER`, `Routes.HOME`
- Khi đăng nhập thành công → `popUpTo(LOGIN) { inclusive = true }` (xoá màn hình login khỏi back stack)
- Khi đăng xuất → quay về `login`, xoá `home` khỏi back stack

---

### `domain/model/User.kt`
> **Data class** đại diện cho thông tin người dùng trong toàn bộ app.

```kotlin
data class User(val username: String, val email: String, val password: String)
```
> Lưu ý: `password` luôn là chuỗi rỗng `""` sau khi lấy từ Firebase (không lưu password trong app).

---

### `domain/repository/UserRepository.kt`
> **Interface** (hợp đồng) định nghĩa những gì tầng Data phải làm.  
> Tầng Domain **không biết** Firebase là gì — chỉ biết có 2 hành động:

```kotlin
suspend fun login(email: String, password: String): Result<User>
suspend fun register(username: String, email: String, password: String): Result<User>
```

---

### `domain/usecase/LoginUseCase.kt`
> Chứa **logic nghiệp vụ** trước khi gọi repository.

- Kiểm tra `email` không rỗng
- Kiểm tra format email hợp lệ (dùng `Patterns.EMAIL_ADDRESS`)
- Kiểm tra `password` không rỗng
- Nếu hợp lệ → gọi `repository.login()`

---

### `domain/usecase/RegisterUseCase.kt`
> Chứa **logic nghiệp vụ** trước khi đăng ký.

- Kiểm tra `username`, `email` không rỗng
- Kiểm tra format email hợp lệ
- Kiểm tra `password` có ít nhất 6 ký tự
- Nếu hợp lệ → gọi `repository.register()`

---

### `data/repository/UserRepositoryImpl.kt`
> **Triển khai thực tế** của `UserRepository` — nơi duy nhất kết nối Firebase.

**Đăng nhập (`login`):**
1. Gọi `FirebaseAuth.signInWithEmailAndPassword(email, password)` → lấy `uid`
2. Truy vấn Firestore document `users/{uid}` → lấy `username`
3. Trả về `User` object

**Đăng ký (`register`):**
1. Kiểm tra Firestore xem `username` đã tồn tại chưa
2. Gọi `FirebaseAuth.createUserWithEmailAndPassword(email, password)` → lấy `uid`
3. Lưu `{ uid, username, email }` vào Firestore collection `users`

---

### `presentation/auth/AuthViewModel.kt`
> **ViewModel** quản lý trạng thái UI cho cả màn hình đăng nhập và đăng ký.

- Dùng `StateFlow<AuthUiState>` để phát trạng thái UI ra màn hình
- Dùng `viewModelScope.launch` để chạy coroutine bất đồng bộ
- `AuthUiState` gồm: `isLoading`, `isSuccess`, `errorMessage`, `successMessage`

---

### `presentation/auth/AuthViewModelFactory.kt`
> **Factory** khởi tạo `AuthViewModel` thủ công (không dùng DI framework).

- Tạo `UserRepositoryImpl` → `LoginUseCase` + `RegisterUseCase` → `AuthViewModel`
- Đảm bảo ViewModel nhận đúng dependencies

---

### `presentation/auth/LoginScreen.kt`
> **Màn hình đăng nhập** — gồm 2 trường nhập liệu:
- `Gmail / Email` (KeyboardType.Email)
- `Mật khẩu` (ẩn/hiện với icon con mắt)
- Hiển thị `CircularProgressIndicator` khi đang xử lý
- Hiển thị lỗi màu đỏ nếu `errorMessage != null`
- Nút "Đăng ký ngay" để chuyển sang `RegisterScreen`

---

### `presentation/auth/RegisterScreen.kt`
> **Màn hình đăng ký** — gồm 3 trường nhập liệu:
- `Tên đăng nhập` (username)
- `Gmail / Email`
- `Mật khẩu` (ẩn/hiện)
- Sau khi đăng ký thành công → tự động chuyển về `LoginScreen`

---

### `presentation/home/HomeScreen.kt`
> **Màn hình Home** hiển thị sau khi đăng nhập thành công.
- Hiển thị thông báo "Đăng nhập thành công!"
- Nút "Đăng xuất" → quay về màn hình đăng nhập

---

## Cách lưu dữ liệu lên Firebase

### Firebase Authentication
> Lưu thông tin **xác thực** (email + password được mã hóa).  
> Mỗi user có một `uid` duy nhất do Firebase tạo ra.

### Cloud Firestore — Collection `users`
> Lưu thông tin **bổ sung** của user với cấu trúc:

```
Firestore
└── users/               ← Collection
    └── {uid}/           ← Document (id = uid từ Firebase Auth)
        ├── uid: "abc123..."
        ├── username: "nguyen_van_a"
        └── email: "a@gmail.com"
```

**Tại sao cần Firestore ngoài Firebase Auth?**  
Firebase Auth chỉ lưu `email` và `password`. Để lưu thêm `username`, ta cần Firestore làm nơi lưu trữ profile người dùng.

---

## Kiến trúc tổng thể (Clean Architecture)

```
┌─────────────────────────────────────────┐
│           PRESENTATION LAYER            │
│  LoginScreen / RegisterScreen /         │
│  HomeScreen / AuthViewModel             │
└─────────────┬───────────────────────────┘
              │ gọi UseCase
┌─────────────▼───────────────────────────┐
│             DOMAIN LAYER                │
│  LoginUseCase / RegisterUseCase         │
│  UserRepository (interface)             │
│  User (model)                           │
└─────────────┬───────────────────────────┘
              │ implement interface
┌─────────────▼───────────────────────────┐
│              DATA LAYER                 │
│  UserRepositoryImpl                     │
│  Firebase Auth + Cloud Firestore        │
└─────────────────────────────────────────┘
```

> **Nguyên tắc:** Tầng trên chỉ phụ thuộc vào tầng dưới qua **interface**, không phụ thuộc trực tiếp vào Firebase. Điều này giúp dễ dàng thay thế Firebase bằng Room hoặc API khác mà không cần sửa tầng Domain hay Presentation.
