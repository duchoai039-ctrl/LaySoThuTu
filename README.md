# Đ41: Lấy số thứ tự và nhiều quầy phục vụ

Bài tập lớn AJP20101 (Java nâng cao, ĐH Kiến trúc Đà Nẵng). Khách lấy số theo loại dịch vụ, các quầy gọi số kế tiếp qua máy chủ TCP; bảng hiển thị phát cho mọi khách.

- Bảng chức năng: [docs/danh-sach-chuc-nang.md](docs/danh-sach-chuc-nang.md)
- Sơ đồ: `docs/so-do/`

## Cây thư mục

```
src/vn/dau/xephang/
  model/      LoaiDichVu, Ve, LuotPhucVu, KetQua   (dữ liệu, kiểu kết quả dùng chung)
  nghiepvu/   cấp số, hàng đợi, quầy, bảng, thống kê (không phụ thuộc mạng)
  luutru/     LichSuCsv, LuuTruException          (lưu và nạp lịch sử phục vụ)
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

## Chạy chương trình (sau khi biên dịch)

Máy chủ (cổng mặc định 5000):

```
java -cp bin vn.dau.xephang.mang.MayChu 5000
```

Mỗi khách, quầy hoặc màn hình bảng mở một cửa sổ khác:

```
java -cp bin vn.dau.xephang.mang.MayKhach localhost 5000
```

| Lệnh | Ai dùng | Ý nghĩa |
|------|---------|---------|
| `LAY <A\|B\|C>` | khách | lấy số theo loại: A gửi tiền, B rút tiền, C tư vấn |
| `QUAY <tên> <A\|B\|C>` | quầy | đăng ký quầy và loại phục vụ (mỗi kết nối một quầy) |
| `GOI` | quầy | gọi số kế tiếp (chờ tối đa 3 giây nếu hàng trống) |
| `VANG` | quầy | khách vừa gọi không có mặt: lần đầu về cuối hàng, lần hai huỷ vé |
| `BANG` | mọi người | xem bảng hiện tại (bảng cũng được phát tự động mỗi khi thay đổi) |
| `THONGKE` | mọi người | thời gian chờ trung bình theo loại, số khách mỗi quầy, giờ cao điểm |
| `THOAT` | mọi người | ngắt kết nối |

Giới hạn: 100 vé chờ mỗi loại, 20 kết nối cùng lúc. Phản hồi lỗi bắt đầu bằng `LOI`.

Lịch sử phục vụ được lưu vào `data/lich-su.csv` (trong thư mục đang đứng khi chạy máy chủ) mỗi khi bảng thay đổi, và được nạp lại khi máy chủ khởi động, nên thống kê không mất sau khi tắt. Tệp hỏng thì máy chủ báo dòng hỏng và dừng, không ghi đè lên dữ liệu cũ.

## Đóng gói jar

```
dong-goi.bat
java -jar LaySoThuTu.jar 5000
java -cp LaySoThuTu.jar vn.dau.xephang.mang.MayKhach localhost 5000
```

## Kiểm thử bằng một lệnh

```
.\kiemthu.bat
```

Lệnh này xoá `bin\`, biên dịch lại toàn bộ `src\` và `test\` với `--release 21`, chạy toàn bộ test JUnit 5 lần (đề có đa luồng), in từng lần đạt hay hỏng rồi in dòng tổng kết `KẾT QUẢ: ĐẠT` hoặc `KẾT QUẢ: HỎNG`. Có test hỏng thì mã thoát khác 0. Toàn bộ kết quả ghi vào [docs/ket-qua-kiem-thu.txt](docs/ket-qua-kiem-thu.txt).

## Sơ đồ

Các tệp `.drawio.png` trong [docs/so-do/](docs/so-do/) vừa là ảnh, vừa mở và sửa được bằng draw.io.

| Tệp | Nội dung |
|-----|----------|
| `1-phan-ra-chuc-nang` | Cây chức năng F01–F13 |
| `2-kien-truc-tang` | Ba tầng mạng, nghiệp vụ, dữ liệu và chiều phụ thuộc |
| `3-so-do-lop` | Sơ đồ lớp UML |
| `4a-tuan-tu-lay-so`, `4b-tuan-tu-goi-so`, `4c-tuan-tu-khach-vang` | Sơ đồ tuần tự ba luồng chính |
| `5-luu-do-loi` | Lưu đồ phần lõi: lấy số, gọi số, khách vắng |
