package vn.dau.xephang.model;

import java.time.Duration;
import java.time.LocalDateTime;

// Một lần quầy gọi một vé (F01, F10, F11): dữ liệu nguồn cho thống kê.
public record LuotPhucVu(Ve ve, String quay, LocalDateTime goiLuc) {

    public LuotPhucVu {
        if (ve == null) throw new IllegalArgumentException("thieu ve");
        if (quay == null || quay.isBlank()) throw new IllegalArgumentException("thieu ten quay");
        if (goiLuc == null) throw new IllegalArgumentException("thieu gio goi");
        if (goiLuc.isBefore(ve.layLuc()))
            throw new IllegalArgumentException("gio goi truoc gio lay so");
    }

    // Thời gian chờ tính từ lúc lấy số đầu tiên, kể cả khi khách từng vắng.
    public Duration choDoi() { return Duration.between(ve.layLuc(), goiLuc); }
}
