# Way Back Home — UI & Gameplay Overhaul

Đợt nâng cấp ngày 02/12/2026, dựa trực tiếp trên `Game(1).zip` do người dùng gửi.

SHA-256 của ZIP nguồn:

`b11a4c4e3edfb9139df8785a58871b6f967a556991960e83fda283e60240a980`

## Phạm vi

### Gamebar

Gamebar dùng bốn nhóm Score, Growth, Skill và Lives trong vùng HUD hiện có. Giữ
nguyên các API gọi từ ba loại gameplay screen, điểm bay vào Score, mốc tăng trưởng,
timer, combo, DASH/SUCTION và avatar cá xanh/Firefish. Các chi tiết giao diện được
vẽ bằng primitive pixel; không cắt một ảnh concept để làm giao diện.

### Statistics

Mỗi hồ sơ tiếp tục dùng UUID hiện có. `ProfileStatistics` dùng các khóa mới có
prefix `stats_v1_`, đọc kỷ lục từ `RunRecords` và dữ liệu khám phá/con mồi từ Journal.

- Ghi thời gian chơi thực, điểm cuối/hiện tại của các lượt, combo, số lượt đã theo
  dõi, số lượt bỏ dở và số liệu theo từng map.
- Không cộng thời gian Pause. Theo dõi cả lượt đang chơi và lượt bỏ dở.
- Checkpoint theo đợt, flush khi kết thúc lượt, rời màn và khi ứng dụng tạm dừng.
- Điểm phạt không bị hiểu thành khởi động lượt mới.
- Dữ liệu trước đây chưa lưu không được suy ra từ best score hoặc tự bịa.
- New Game giữ lịch sử dài hạn; chỉ tiến độ chiến dịch được đặt lại.

### Achievements

12 thành tựu: First Steps, Coastal Explorer, Tunnel Survivor, Seasoned Swimmer,
Hungry Fish, Ocean Appetite, Golden Catch, Rare Collector, Field Observer,
Marine Naturalist, Quick Fins và Combo Current.

Mỗi huy hiệu được vẽ riêng bằng Pixmap. Có trạng thái khóa/mở, tiến độ, hai trang
danh sách và toast khi mở khóa mới. Thành tựu hồi từ save cũ không phát thông báo
hàng loạt và không được gán một ngày mở khóa lịch sử giả.

### Screen Transition

Hòa ảnh khoảng 0,32 giây. Chỉ chụp framebuffer một lần khi đổi màn, không đọc GPU
mỗi frame. Snapshot được giải phóng sau chuyển cảnh. Cả input và mô phỏng gameplay
được chặn trong lúc ảnh cũ che màn mới. Luồng preload Intro và trả về bảng kết quả
sau truyện Map 4/7 được giữ.

### Dynamic Music

Nhạc nền gốc từng màn được giữ làm lớp cơ bản. Controller thêm crossfade và các cue
nguyên bản được tổng hợp bằng `tools/generate_dynamic_music.py`:

- Combo: chuyển sang nhạc có tiết tấu sáng hơn.
- Nguy hiểm: còn một mạng, gần hết thời gian hoặc Kraken áp sát ở Map 7.
- Pause: hạ nhạc; thắng/thua: cue kết thúc.
- Chơi lại: dừng cue của lượt trước.
- Tắt Music/Master hoặc đặt volume 0: không tự phát lại các stream đang tắt.

## Kiểm tra đã thực hiện

| Kiểm tra | Kết quả |
| --- | --- |
| Mã nguồn gốc và bản tích hợp với Java 8 target, LibGDX/LWJGL đúng phiên bản | PASS |
| Gradle compile hai module với cấu hình gốc | PASS |
| Final Gradle `:core:compileJava :lwjgl3:jar`; CRC và 13 lớp/tài nguyên mới trong JAR | PASS |
| ProgressionSmokeTest: hồ sơ, thống kê, backfill, penalty, lifecycle Main | 45 checks PASS |
| AudioSmokeTest: mute, crossfade, cue, retry và quyền sở hữu Music | 17 checks PASS |
| Main + Map 1–7: Intro, vào map, render, transition, pause/resume, restart, về map | 113 checks PASS |
| Luồng thua Map 3, thắng Map 4/7, truyện và trả đúng kết quả, không ghi hai lần | 68 checks PASS |
| Texture được LibGDX quản lý còn lại sau Main.dispose trong hai bộ smoke | 0 |
| HUD preview từ renderer thật | 120 frames, 1280×810; thêm kiểm tra 1280×720 |
| Menu, hai tab Statistics, hai trang Achievements | 5 PNG render thật 1280×720 |
| Tài nguyên Choose User và ProfileScreen đối chiếu ZIP nguồn | Không thay đổi |

## Kết quả tối ưu có đo

Benchmark cùng một fixture HUD, hai JVM riêng, EGL/Mesa, 200 frame làm nóng rồi
600 frame đo; không chụp PNG trong đoạn đo:

| Java allocation trên render thread | HUD gốc | HUD mới |
| --- | ---: | ---: |
| Tổng 600 frame | 894.288 byte | 87.560 byte |
| Trung bình mỗi frame | 1.490,48 byte | 145,93 byte |

Giảm **90,21% cấp phát Java trong workload HUD này**. Đây không phải mức tăng FPS,
không đo allocation native/GPU và không đại diện cho mọi tình huống của toàn game.
Các JSON gốc nằm trong `validation/`.

Hai smoke test backend/audio đã được biên dịch và chạy lại trên chính JAR cuối.
JAR xác minh có dung lượng 106.243.542 byte và SHA-256
`d17d3587a9e34f5cee48300706940a20841587b2c12d203992d22fd294653322`.
JAR là đầu ra kiểm tra; bản ZIP bàn giao dùng mã nguồn đầy đủ và tài nguyên.

Các thay đổi gồm cache chuỗi chỉ cập nhật khi giá trị đổi, giảm formatter và iterator
trong HUD, cache nội dung bảng kết quả và timer, bỏ helper chọn nhạc không còn dùng.
Giữ quyền sở hữu texture/music rõ ràng; không dispose tài nguyên mượn từ cache chung.

## Giới hạn xác minh

Các lần render dùng OpenGL thật qua EGL/Mesa với dữ liệu hồ sơ chỉ tồn tại trong
bộ nhớ. Audio/input device được giả lập để kiểm tra logic. Các terminal state ở bộ
kiểm tra thắng/thua được chủ động tạo để kiểm tra routing và lưu dữ liệu.

Chưa có kiểm tra âm thanh nghe trực tiếp và cảm giác điều khiển trên máy Windows
của người dùng; đây cũng không phải một lượt chơi thủ công từ đầu đến cuối cả bảy map.
Không suy ra tốc độ khung hình trên máy người dùng từ renderer phần mềm này.

## Bàn giao

ZIP chứa toàn bộ nguồn và tài nguyên, cùng hướng dẫn chép đè. Build/cache và lịch sử
`.git` được loại khỏi gói bàn giao. Phần cập nhật GitHub cần kết nối và quyền ghi thực
tế; nhánh cục bộ hoặc ZIP không đồng nghĩa đã xuất bản lên repository.
