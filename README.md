# BtrieuWeaponCustom

Plugin vũ khí độc lập cho Paper 1.21.11, Java 21.

**Phiên bản 1.0.0:** Solaris – Kiếm Nhật Thần, sử dụng `NETHERITE_SWORD`. Các vũ khí Phoenix Requiem, Titanfall, Aetherion và Eclipse là kế hoạch cho các bản sau.

## Build bằng GitHub Actions
Vào tab Actions, chọn workflow **Build BtrieuWeaponCustom**, chờ chạy xong rồi tải artifact `BtrieuWeaponCustom-1.0.0` để lấy JAR.

## Build local
```bash
mvn -B clean package
```
JAR: `target/BtrieuWeaponCustom-1.0.0.jar`.

## Cài đặt
Chép JAR vào `plugins/` của Paper 1.21.11 rồi khởi động server.

## Lệnh
- `/bwc help`
- `/bwc give <player> solaris` (quyền `bwc.admin`)
- `/bwc reload` (quyền `bwc.admin`)

Người chơi cần `bwc.use` để dùng vũ khí.

## Solaris
- Vật phẩm: Kiếm Netherite.
- Chuột phải: Solar Pierce.
- Shift + chuột phải: Sun Ring.
- Phím đổi tay (F): Solar Apocalypse.
- Solar Mark tăng sát thương ở đòn đánh tiếp theo trong thời hạn cấu hình.

Model hiện tại là prototype dùng ItemDisplay và vật phẩm vanilla, chưa phải custom geometry/resource pack hoàn chỉnh. Chưa hỗ trợ Folia.