package vn.dau.xephang.model;

import java.time.LocalDateTime;

// Một vé số thứ tự (F01, F12): bất biến, giữ nguyên số và giờ lấy kể cả khi bị đưa về cuối hàng.
public record Ve(int so, LoaiDichVu loai, LocalDateTime layLuc, boolean daVang) {

    public Ve {
        if (so <= 0) throw new IllegalArgumentException("so ve phai > 0: " + so);
        if (loai == null) throw new IllegalArgumentException("thieu loai dich vu");
        if (layLuc == null) throw new IllegalArgumentException("thieu gio lay so");
    }

    // Mã hiển thị trên bảng, ví dụ A005.
    public String ma() { return String.format("%s%03d", loai.name(), so); }

    // Bản sao đã đánh dấu vắng một lần; số và giờ lấy giữ nguyên.
    public Ve danhDauVang() { return new Ve(so, loai, layLuc, true); }
}
