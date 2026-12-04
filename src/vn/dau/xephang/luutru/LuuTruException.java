package vn.dau.xephang.luutru;

// Ngoại lệ tự định nghĩa (Ch6): lỗi khi đọc hoặc ghi tệp lịch sử. Checked để nơi gọi buộc phải xử lý.
public class LuuTruException extends Exception {

    public LuuTruException(String thongDiep) {
        super(thongDiep);
    }

    public LuuTruException(String thongDiep, Throwable nguyenNhan) {
        super(thongDiep, nguyenNhan); // giữ vết lỗi gốc
    }
}
