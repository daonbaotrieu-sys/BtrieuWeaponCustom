# BtrieuWeaponCustom

Plugin vũ khí độc lập cho Paper 1.21.11, Java 21.

## Phiên bản 1.2.0
Solaris – Kiếm Nhật Thần, sử dụng Netherite Sword và có ba kỹ năng mới:
- Chuột phải: **Solar Rend** – lướt ngắn về phía trước, tạo lưỡi liềm nhật quang gây sát thương trên đường đi.
- Shift + Chuột phải: **Solar Sigil** – đặt ấn nhật quang tại điểm ngắm, tích tụ rồi phát nổ trong khu vực.
- Phím đổi tay (F): **Zenith Nova** – tích tụ lõi mặt trời rồi giải phóng sóng xung kích lan rộng.

Các kỹ năng có hồi chiêu, tự kết thúc; tác vụ hiệu ứng dừng khi người chơi rời thế giới hoặc plugin tắt. Không dùng sét thật.

## Build
GitHub Actions: chọn workflow **Build BtrieuWeaponCustom**, chờ toàn bộ job thành công rồi tải artifact `BtrieuWeaponCustom-1.2.0`.
Local: `mvn --batch-mode clean package`.
JAR: `target/BtrieuWeaponCustom-1.2.0.jar`.

## Cài đặt
Chép JAR vào `plugins/` của Paper 1.21.11 chạy Java 21 rồi khởi động server.

## Lệnh
- `/bwc help`
- `/bwc give <player> solaris` (quyền `bwc.admin`)
- `/bwc reload` (quyền `bwc.admin`)

Người chơi cần `bwc.use` để dùng kỹ năng.

Model hiện tại là prototype dùng ItemDisplay và vật phẩm vanilla, chưa phải custom geometry/resource pack hoàn chỉnh. Chưa hỗ trợ Folia.
