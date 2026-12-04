package vn.dau.xephang.nghiepvu;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

// Đồng hồ giả cho test: đứng yên ở một thời điểm, tự chỉnh được, không phụ thuộc giờ thật.
final class DongHoGia extends Clock {

    private static final ZoneId VUNG = ZoneId.of("Asia/Ho_Chi_Minh");
    private volatile Instant hienTai;

    DongHoGia(LocalDateTime batDau) { this.hienTai = batDau.atZone(VUNG).toInstant(); }

    void troiQua(Duration d) { hienTai = hienTai.plus(d); }

    @Override public ZoneId getZone() { return VUNG; }

    @Override public Clock withZone(ZoneId zone) { throw new UnsupportedOperationException(); }

    @Override public Instant instant() { return hienTai; }
}
