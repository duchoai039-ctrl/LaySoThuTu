# Danh sách chức năng – Đ41: Lấy số thứ tự và nhiều quầy phục vụ

Bản nháp do AI soạn. Nhóm cần dò lại từng dòng với đề.

## Đề bài (nguyên văn)

- **Mô tả:** Khách lấy số theo loại dịch vụ, các quầy gọi số kế tiếp.
- **Ứng dụng mạng:** Máy chủ TCP; khách LAY số, quầy GOI số; bảng hiển thị phát cho mọi khách.
- **Đồng thời:** AtomicInteger cấp số; quầy là luồng riêng; bảng chung cập nhật đúng khi nhiều quầy gọi cùng lúc.
- **Dữ liệu và Streams:** BlockingQueue theo loại; thống kê thời gian chờ và số khách mỗi quầy bằng Streams.
- **Kỹ thuật bắt buộc:** BlockingQueue, AtomicInteger, socket đa luồng, java.time, Streams.
- **Mở rộng:** Giờ cao điểm và khách vắng khi gọi được đưa về cuối hàng một lần.

## Bảng chức năng

Cột Nguồn dùng tên các mục của đề. Phần đề trên không có mục "Trường hợp biên", nên cả cột này là đề xuất.
Ký hiệu `(đề)` là kỹ thuật đề bắt buộc nhưng không có trong slide chương 1–6.

| Mã | Chức năng | Nguồn | Trường hợp biên | Kỹ thuật Java (chương) | Phụ thuộc | Người phụ trách |
|----|-----------|-------|-----------------|------------------------|-----------|-----------------|
| F01 | Mô hình dữ liệu: loại dịch vụ, vé, lượt phục vụ | Mô tả | Loại dịch vụ không hợp lệ; dữ liệu không đổi sau khi tạo | enum (Ch6), record (Ch6), LocalDateTime (Ch5) | – | |
| F02 | Cấp số theo loại và đưa vào hàng đợi | Đồng thời; Dữ liệu và Streams | Nhiều khách lấy số cùng lúc: không trùng, không mất, **vào hàng đúng thứ tự số**; hàng đợi đầy | AtomicInteger `(đề)`, ArrayBlockingQueue (Ch4), ConcurrentHashMap (Ch5), synchronized (Ch4) | F01 | |
| F03 | Quầy gọi số kế tiếp đúng thứ tự vào hàng | Mô tả; Đồng thời | Hàng rỗng: chờ có thời hạn rồi báo hết; hai quầy không gọi trùng một vé; quầy gọi khách mới khi khách cũ chưa xong | BlockingQueue.poll (Ch4), Optional (Ch6) | F02 | |
| F04 | Bảng chung: quầy nào đang gọi số nào | Đồng thời | Nhiều quầy gọi cùng lúc: mỗi quầy hiện đúng vé của mình; bảng rỗng; chưa có quầy nào gọi | synchronized (Ch4), TreeMap (Ch3), Collectors.joining (Ch2) | F03 | |
| F05 | Máy chủ TCP đa luồng và giao thức dòng lệnh | Ứng dụng mạng | Lệnh sai, thiếu tham số, dòng rỗng; máy khách ngắt đột ngột; quá số kết nối của bể luồng; cổng đã bị chiếm | ServerSocket, Socket, bể luồng cố định, ClientHandler (Ch5), switch (Ch6), try-with-resources (Ch6) | – | |
| F06 | Lệnh LAY của khách | Ứng dụng mạng | Loại sai; hàng đầy | Socket (Ch5) | F02, F05 | |
| F07 | Lệnh QUAY (đăng ký) và GOI, mỗi quầy một luồng riêng | Ứng dụng mạng; Đồng thời | GOI khi chưa đăng ký; hai kết nối trùng tên quầy; quầy ngắt khi đang chờ hoặc vừa lấy được vé: vé không được mất | Socket (Ch5), Runnable (Ch4) | F03, F05 | |
| F08 | Phát bảng cho mọi khách đang kết nối | Ứng dụng mạng | Khách ngắt giữa lúc phát; khách chậm không làm kẹt các quầy; khách vào sau vẫn thấy bảng hiện tại | ConcurrentHashMap (Ch5), PrintWriter (Ch5) | F04, F05 | |
| F09 | Chương trình máy khách cho khách, quầy, bảng | Ứng dụng mạng | Máy chủ chưa bật hoặc tắt giữa chừng; vừa gõ lệnh vừa nhận bảng | Socket, luồng nghe riêng (Ch4, Ch5) | F05 | |
| F10 | Thống kê thời gian chờ theo loại | Dữ liệu và Streams | Chưa có dữ liệu; khách vắng không tính là đã phục vụ; khách quay lại vẫn tính từ giờ lấy số đầu | Streams, groupingBy, averagingDouble (Ch2), Duration `(đề)` | F03 | |
| F11 | Thống kê số khách mỗi quầy | Dữ liệu và Streams | Quầy chưa phục vụ ai; đọc thống kê trong lúc quầy đang gọi | Streams, groupingBy, counting (Ch2) | F03 | |
| F12 | Khách vắng về cuối hàng một lần | Mở rộng | Vắng lần 2: huỷ vé; báo vắng khi quầy chưa gọi ai; hàng đầy lúc đưa về; giữ nguyên số cũ | record (Ch6), synchronized (Ch4) | F03, F04 | |
| F13 | Giờ cao điểm | Mở rộng | Đúng mốc giờ bắt đầu và kết thúc; kiểm thử không phụ thuộc giờ thật | LocalTime, Clock `(đề)`, groupingBy (Ch2) | F01, F10 | |
| F14 | Lưu và nạp lịch sử phục vụ ra CSV | Luật chung 1.2 | Tệp chưa có; dòng hỏng thì báo số dòng và dừng, không ghi đè; máy tắt giữa lúc ghi; tên quầy có dấu phẩy | try-with-resources, ngoại lệ tự định nghĩa (Ch6), Files (đề) | F01, F10 | |

## Đã chốt (2026-11-06)

1. **Giờ cao điểm:** làm tối thiểu, gồm báo cho khách và tách thống kê giờ cao điểm với giờ thường. Các khung giờ: 7:00–9:00, 11:00–13:00, 16:30–18:30. Xem lại nếu giảng viên yêu cầu thêm.
2. **Quầy:** đăng ký trước loại phục vụ bằng `QUAY <tên> <loại>`, sau đó chỉ cần gõ `GOI`. Mỗi quầy phục vụ một loại.
3. **Loại dịch vụ:** enum cố định gồm A (gửi tiền), B (rút tiền), C (tư vấn). Đề không quy định tên, nhóm có thể đổi.
4. **Giới hạn:** hàng đợi 100 vé mỗi loại, tối đa 20 kết nối. Vượt quá thì báo lỗi rồi đóng kết nối.
5. **Lưu tệp:** ban đầu chốt không làm. Sửa ngày 2026-12-04 sau khi đọc `de-tai-45.pdf`: luật chung 1.2 buộc mọi đề lưu dữ liệu bằng tệp và có ngoại lệ tự định nghĩa, nên thêm F14.

## Bài học từ bản nháp cũ (thư mục `XepHang`, không nộp)

Bản làm lại phải tránh các lỗi sau; mỗi dòng có test tương ứng ở đợt làm chức năng đó.

| Lỗi ở bản nháp | Cách làm ở bản này | Thuộc |
|----------------|--------------------|-------|
| Cấp số và đưa vào hàng là hai bước tách rời: 8 luồng lấy 20.000 số thì 1.681–6.844 lần gọi sai thứ tự. Bài kiểm tra cũ chỉ kiểm trùng và mất nên không phát hiện | Mỗi loại một khoá; `incrementAndGet` và `offer` nằm chung một khối `synchronized`. Test kiểm cả thứ tự, chạy 5 lần | F02 |
| Ghi socket trong lúc giữ khoá: một khách chậm có thể làm kẹt mọi quầy | Bảng được chụp và đặt vào hàng phát (chỉ giữ bảng mới nhất) ngay trong khoá, nên các bảng không đến sai thứ tự; một luồng phát riêng ghi socket ngoài khoá, khách chậm không làm kẹt quầy | F08 |
| Quầy ngắt kết nối vẫn nằm trên bảng; hai kết nối trùng tên quầy ghi đè nhau | Gỡ quầy trong `finally`; đăng ký bằng `putIfAbsent`, trùng tên thì báo lỗi | F07 |
| Dùng `CopyOnWriteArrayList`, `partitioningBy`, `newCachedThreadPool` (không có trong slide) | `ArrayList` + `synchronized` + `List.copyOf`; `groupingBy`; `newFixedThreadPool(20)` | F05, F10, F13 |
| Báo lỗi lẫn lộn `null`, chuỗi, ngoại lệ | Mọi phép nghiệp vụ trả `KetQua<T>` (sealed) | Tất cả |
