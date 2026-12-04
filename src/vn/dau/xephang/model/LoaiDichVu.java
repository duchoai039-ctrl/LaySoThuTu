package vn.dau.xephang.model;

// Loại dịch vụ cố định (F01): enum mang dữ liệu và hành vi (Ch6).
public enum LoaiDichVu {
    A("Gửi tiền"),
    B("Rút tiền"),
    C("Tư vấn");

    private final String moTa;

    LoaiDichVu(String moTa) { this.moTa = moTa; }

    public String moTa() { return moTa; }

    // Đọc mã loại do người dùng gõ (không phân biệt hoa thường); sai thì trả ThatBai thay vì ném ngoại lệ.
    public static KetQua<LoaiDichVu> tu(String ma) {
        if (ma != null) {
            for (LoaiDichVu loai : values()) {
                if (loai.name().equalsIgnoreCase(ma.strip())) return KetQua.thanhCong(loai);
            }
        }
        return KetQua.thatBai("Loai dich vu khong hop le: " + ma + " (chi nhan A, B, C)");
    }
}
