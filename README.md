# Android Message App

Ứng dụng nhắn tin thời gian thực trên Android, xây dựng bằng **Java** và **Firebase Cloud Firestore**. Hỗ trợ đăng ký/đăng nhập, nhắn tin 1-1, nhắn tin nhóm và gửi ảnh.

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java-ED8B00?logo=openjdk&logoColor=white)
![Backend](https://img.shields.io/badge/Backend-Firebase%20Firestore-FFCA28?logo=firebase&logoColor=black)
![minSdk](https://img.shields.io/badge/minSdk-30-blue)
![targetSdk](https://img.shields.io/badge/targetSdk-36-blue)

<!-- Thêm ảnh chụp màn hình ở đây, ví dụ:
## Ảnh minh họa
| Đăng nhập | Danh sách chat | Chat 1-1 | Chat nhóm |
|---|---|---|---|
| ![](docs/login.png) | ![](docs/recent.png) | ![](docs/chat.png) | ![](docs/group.png) |
-->

## Tính năng

**Tài khoản**
- Đăng ký bằng email với kiểm tra dữ liệu đầu vào: tên, số điện thoại 10 số, định dạng email, mật khẩu tối thiểu 8 ký tự, nhập lại mật khẩu, đủ 18 tuổi trở lên.
- Kiểm tra trùng email và số điện thoại trước khi tạo tài khoản.
- Chọn ảnh đại diện từ 5 ảnh có sẵn hoặc tải ảnh từ thư viện của thiết bị.
- Đăng nhập bằng email và mật khẩu, tự động đăng nhập lại ở các lần mở app sau.
- Đăng xuất có hộp thoại xác nhận.

**Nhắn tin 1-1**
- Gửi và nhận tin nhắn văn bản theo thời gian thực nhờ Firestore snapshot listener.
- Gửi ảnh trong cuộc trò chuyện (ảnh được thu nhỏ và nén trước khi gửi).
- Xem thông tin hồ sơ của người đang trò chuyện (tên, số điện thoại, email, ngày sinh).
- Chặn gửi tin khi không có kết nối mạng và thông báo khi mất kết nối.

**Nhắn tin nhóm**
- Tạo nhóm với tên nhóm tự đặt, chọn thành viên có ô tìm kiếm (tối thiểu 3 người tính cả người tạo).
- Tin nhắn nhóm hiển thị tên và ảnh đại diện của người gửi.
- Xem danh sách thành viên, nhận biết người tạo nhóm.
- Rời nhóm; nhóm tự bị xoá khi thành viên cuối cùng rời đi. Người dùng bị loại khỏi nhóm sẽ tự thoát màn hình chat.

**Danh sách hội thoại**
- Hội thoại 1-1 và nhóm hiển thị chung một danh sách, cập nhật thời gian thực, sắp xếp theo tin nhắn mới nhất.
- Tìm kiếm hội thoại theo tên.
- Theo dõi trạng thái hoạt động (availability) của người dùng trên Firestore.

## Công nghệ sử dụng

| Thành phần | Chi tiết |
|---|---|
| Ngôn ngữ | Java 11 |
| Nền tảng | Android (minSdk 30, targetSdk/compileSdk 36) |
| Build | Gradle Kotlin DSL, Android Gradle Plugin 8.13.2, version catalog (`libs.versions.toml`) |
| UI | AppCompat, Material Components, ConstraintLayout, RecyclerView, CardView, Data Binding |
| Backend | Firebase Cloud Firestore |
| Khác | Firebase Cloud Messaging (lưu FCM token), SharedPreferences, BroadcastReceiver |

## Kiến trúc và cấu trúc dự án

Dự án tổ chức theo package chức năng, dùng mô hình Activity + Adapter + Model:

```
app/src/main/java/com/example/appBTL/
├── activity/    # Màn hình: Login, SignUp, Avatar, Mess1 (danh sách chat),
│                #   Chat, GroupChat, CreateGroup, User, Profile, BaseActivity
├── adapter/     # ChatAdapter, RecentConversionAdapter, UserAdapter, SelectUserAdapter
├── model/       # User, ChatMessage, Group
├── listener/    # ConversionListener, UserListener
├── receiver/    # NetworkReceiver (theo dõi kết nối mạng)
└── utility/     # Constants, PreferenceManager
```

### Mô hình dữ liệu Firestore

| Collection | Vai trò | Các trường chính |
|---|---|---|
| `users` | Thông tin người dùng | `name`, `phone`, `email`, `password`, `date`, `image`, `fcmToken`, `availability` |
| `chat` | Toàn bộ tin nhắn (1-1 và nhóm) | `senderId`, `receiverId` hoặc `groupId`, `message`, `image`, `timestamp` |
| `conversation` | Hội thoại 1-1 gần đây | `senderId`, `receiverId`, `senderName`, `receiverName`, `lastMessage`, `timestamp` |
| `groups` | Nhóm chat | `groupName`, `members`, `createdBy`, `lastMessage`, `lastSenderName`, `timestamp` |

Tin nhắn nhóm dùng chung collection `chat` với tin 1-1 nhưng mang trường `groupId` (và không có `receiverId`), nên hai loại không bị lẫn vào nhau.

## Cài đặt và chạy

**Yêu cầu:** Android Studio bản mới (kèm JDK 17), thiết bị hoặc máy ảo Android 11 (API 30) trở lên.

1. Clone dự án:
   ```bash
   git clone https://github.com/NMT205/Android-App-Message.git
   ```
2. Tạo dự án trên [Firebase Console](https://console.firebase.google.com/), thêm ứng dụng Android với package name `com.example.appBTL`.
3. Tải file `google-services.json` của dự án Firebase của bạn và đặt vào thư mục `app/` (thay thế file hiện có).
4. Trong Firebase Console, tạo **Cloud Firestore Database**. Với mục đích học tập, có thể bắt đầu ở chế độ test.
5. Mở dự án bằng Android Studio, chờ Gradle sync xong rồi chạy ứng dụng, hoặc build từ dòng lệnh:
   ```bash
   ./gradlew assembleDebug
   ```

## Hạn chế hiện tại và hướng phát triển

Dự án phục vụ mục đích học tập, một số phần được giữ đơn giản và có thể cải thiện:

- **Xác thực:** hiện kiểm tra đăng nhập trực tiếp trên Firestore. Hướng cải thiện là chuyển sang Firebase Authentication (thư viện đã được khai báo sẵn) và áp dụng Firestore Security Rules.
- **Lưu ảnh:** ảnh đang được mã hoá Base64 và lưu trong Firestore. Hướng cải thiện là chuyển sang Firebase Storage (đã khai báo sẵn) và lưu URL.
- **Thông báo đẩy:** ứng dụng đã lưu FCM token cho mỗi người dùng nhưng chưa có service gửi và nhận thông báo.
- **Đăng nhập Google/Facebook:** mới có giao diện nút bấm, chưa tích hợp.
- **Kiến trúc:** có thể nâng cấp lên MVVM với ViewModel/LiveData và ViewBinding, thêm phân trang cho lịch sử tin nhắn.

## Tác giả

Ngô Minh Tuấn

Repository: [NMT205](https://github.com/NMT205)
