package vn.dau.xephang.nghiepvu;

import java.time.LocalTime;
import java.util.List;

// Giờ cao điểm (F13): mỗi khung tính từ mốc bắt đầu (có) tới mốc kết thúc (không).
public final class GioCaoDiem {

    record Khung(LocalTime batDau, LocalTime ketThuc) {
        Khung {
            if (!batDau.isBefore(ketThuc)) throw new IllegalArgumentException("khung gio sai");
        }

        boolean chua(LocalTime t) { return !t.isBefore(batDau) && t.isBefore(ketThuc); }
    }

    private static final List<Khung> CAC_KHUNG = List.of(
            new Khung(LocalTime.of(7, 0), LocalTime.of(9, 0)),
            new Khung(LocalTime.of(11, 0), LocalTime.of(13, 0)),
            new Khung(LocalTime.of(16, 30), LocalTime.of(18, 30)));

    private GioCaoDiem() { }

    public static boolean laCaoDiem(LocalTime t) {
        return CAC_KHUNG.stream().anyMatch(k -> k.chua(t));
    }
}
