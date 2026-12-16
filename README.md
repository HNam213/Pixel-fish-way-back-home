# Way Back Home

**Way Back Home** là trò chơi phiêu lưu 2D phong cách pixel art, lấy cảm hứng từ cơ chế cá lớn ăn cá bé của Feeding Frenzy 2. Người chơi điều khiển cá vượt qua các vùng biển, kiếm thức ăn, trưởng thành và khám phá hành trình trở về nhà.

## 1. Cài đặt và khởi chạy

### Yêu cầu

- Máy tính Windows.
- Java JDK tương thích với cấu hình Gradle của dự án.
- Kết nối Internet trong lần build đầu tiên để Gradle tải thư viện.

### Tải game

Tải mã nguồn tại [GitHub](https://github.com/HNam213/Pixel-fish-way-back-home) bằng **Code → Download ZIP**, sau đó giải nén.

Hoặc sử dụng Git:

```bash
git clone https://github.com/HNam213/Pixel-fish-way-back-home.git
cd Pixel-fish-way-back-home
```

Mở PowerShell tại thư mục chứa `gradlew.bat` và chạy:

```powershell
.\gradlew.bat lwjgl3:run
```

Nếu gặp lỗi build, kiểm tra JDK và thử:

```powershell
.\gradlew.bat clean lwjgl3:run
```

## 2. Bắt đầu chơi

1. Khởi động game và mở màn hình **Choose User**.
2. Tạo hồ sơ mới hoặc chọn hồ sơ đã có.
3. Vào chế độ chơi và chọn màn đã mở khóa.
4. Ăn các sinh vật phù hợp với kích thước của cá, tránh kẻ săn mồi và hoàn thành mục tiêu của màn.
5. Theo dõi tiến độ trên thanh thông tin phía trên màn hình.

## 3. Điều khiển

| Thao tác | Điều khiển |
| --- | --- |
| Di chuyển cá | Chuột |
| DASH – tăng tốc | Chuột trái (LMB) |
| SUCTION – kỹ năng hút của Firefish | Giữ chuột phải (RMB) khi kỹ năng khả dụng |
| Tạm dừng | Esc |

Theo dõi hướng dẫn trong từng màn và trạng thái kỹ năng trên gamebar.

## 4. Thanh thông tin (Gamebar)

- **Score:** Điểm hiện tại.
- **Growth:** Tiến độ trưởng thành và các mốc tăng trưởng.
- **Dash / Suction:** Trạng thái và thời gian hồi kỹ năng.
- **Lives:** Số mạng còn lại.
- **Combo:** Phần thưởng khi thực hiện chuỗi hành động phù hợp.
- **Timer:** Thời gian còn lại ở những màn có giới hạn thời gian.

## 5. Các chương

| Chương | Màn chơi | Nội dung |
| --- | --- | --- |
| Chapter 1 | Map 1–4 | Làm quen với cá xanh, cơ chế tăng trưởng và thử thách dưới nước. |
| Chapter 2 | Map 5–7 | Tiếp tục hành trình với Firefish và các thử thách mới. |

Phiên bản hiện tại có 7 màn chơi. Các màn tiếp theo thuộc kế hoạch phát triển.

## 6. Hồ sơ và tính năng bổ sung

- **Choose User:** Mỗi hồ sơ có tiến độ riêng.
- **Statistics:** Xem thời gian chơi thực, điểm ghi nhận, con mồi, số lượt chơi, khám phá và combo. Tab **Map Records** hiển thị kỷ lục từng màn.
- **Achievements:** Theo dõi thành tựu, huy hiệu và tiến độ mở khóa.
- **Journal:** Xem thông tin sinh vật đã khám phá.
- **Dynamic Music:** Nhạc nền thay đổi theo tình huống chơi.
- **Screen Transition:** Hiệu ứng chuyển cảnh giữa các màn hình.

Dữ liệu hồ sơ được lưu cục bộ trên máy. Không xóa dữ liệu lưu nếu muốn giữ tiến độ. Thống kê mới chỉ tính đầy đủ từ thời điểm hệ thống bắt đầu ghi nhận.

## 7. Mẹo chơi

- Ưu tiên ăn cá nhỏ hơn và tránh cá lớn.
- Quan sát thanh Growth để biết tiến độ trưởng thành.
- Sử dụng kỹ năng đúng lúc để thoát nguy hiểm hoặc tiếp cận con mồi.
- Chú ý số mạng và mục tiêu riêng của mỗi màn.
- Tạm dừng bằng Esc khi cần nghỉ.

## 8. Công nghệ

- Java
- LibGDX
- LWJGL3
- Gradle

## 9. Xử lý lỗi thường gặp

| Lỗi | Cách xử lý |
| --- | --- |
| Không tìm thấy `gradlew.bat` | Mở terminal tại đúng thư mục gốc của dự án. |
| Gradle không tải được thư viện | Kiểm tra kết nối Internet và chạy lại. |
| Lỗi phiên bản Java | Kiểm tra `java -version` và cấu hình JDK của dự án. |
| Game không mở | Chạy từ terminal để xem thông báo lỗi và gửi thông tin qua GitHub Issues. |

## 10. Tác giả và mã nguồn

Dự án Way Back Home — HNam213.

- [Repository](https://github.com/HNam213/Pixel-fish-way-back-home)
- [Báo lỗi và góp ý](https://github.com/HNam213/Pixel-fish-way-back-home/issues)
