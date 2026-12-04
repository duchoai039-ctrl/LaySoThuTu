# Đ41: Lấy số thứ tự và nhiều quầy phục vụ

Bài tập lớn AJP201 (Java nâng cao, ĐH Kiến trúc Đà Nẵng). Khách lấy số theo loại dịch vụ, các quầy gọi số kế tiếp qua máy chủ TCP; bảng hiển thị phát cho mọi khách.

- Bảng chức năng: [docs/danh-sach-chuc-nang.md](docs/danh-sach-chuc-nang.md)
- Sơ đồ: `docs/so-do/`

## Cây thư mục

```
src/vn/dau/xephang/
  model/      LoaiDichVu, Ve, LuotPhucVu, KetQua   (dữ liệu, kiểu kết quả dùng chung)
  nghiepvu/   cấp số, hàng đợi, quầy, bảng, thống kê (không phụ thuộc mạng)
  mang/       máy chủ TCP, ClientHandler, máy khách
test/         JUnit 5, cùng cấu trúc package với src/
lib/          junit-platform-console-standalone-1.11.4.jar
docs/         bảng chức năng, sơ đồ, kết quả kiểm thử
```

## Yêu cầu

JDK 21 trở lên (biên dịch với `--release 21`). Không dùng thư viện nào ngoài JUnit 5 (đã có sẵn trong `lib/`).

## Biên dịch và chạy test (cmd, ở thư mục gốc dự án)

```
dir /s /b src\*.java test\*.java > sources.txt
javac --release 21 -encoding UTF-8 -d bin -cp lib\junit-platform-console-standalone-1.11.4.jar @sources.txt
java -jar lib\junit-platform-console-standalone-1.11.4.jar execute -cp bin --scan-class-path
```

Lệnh chạy máy chủ, máy khách và `kiemthu.bat` sẽ được bổ sung khi làm xong phần mạng và phần kiểm thử.
