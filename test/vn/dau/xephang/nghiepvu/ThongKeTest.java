package vn.dau.xephang.nghiepvu;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.model.Ve;

// F10, F11, F13.
class ThongKeTest {

    private static LuotPhucVu luot(LoaiDichVu loai, String quay, LocalDateTime layLuc, int choGiay) {
        return new LuotPhucVu(new Ve(1, loai, layLuc, false), quay, layLuc.plusSeconds(choGiay));
    }

    private static final LocalDateTime SANG = LocalDateTime.of(2026, 12, 4, 8, 0);   // cao điểm
    private static final LocalDateTime CHIEU = LocalDateTime.of(2026, 12, 4, 14, 0); // giờ thường

    @Test
    void chuaCoDuLieu() {
        assertTrue(ThongKe.choTrungBinhTheoLoai(List.of()).isEmpty());
        assertTrue(ThongKe.soKhachTheoQuay(List.of()).isEmpty());
        assertTrue(ThongKe.choTrungBinhTheoCaoDiem(List.of()).isEmpty());
        assertEquals("THONGKE chua co luot phuc vu nao", ThongKe.tomTat(List.of()));
    }

    @Test
    void thongKeTheoLoaiTheoQuayVaCaoDiem() {
        List<LuotPhucVu> ds = List.of(
                luot(LoaiDichVu.A, "Q1", SANG, 60),
                luot(LoaiDichVu.A, "Q1", CHIEU, 120),
                luot(LoaiDichVu.B, "Q2", SANG, 30));
        assertEquals(Map.of(LoaiDichVu.A, 90.0, LoaiDichVu.B, 30.0), ThongKe.choTrungBinhTheoLoai(ds));
        assertEquals(Map.of("Q1", 2L, "Q2", 1L), ThongKe.soKhachTheoQuay(ds));
        assertEquals(Map.of(true, 45.0, false, 120.0), ThongKe.choTrungBinhTheoCaoDiem(ds));
        assertTrue(ThongKe.tomTat(ds).startsWith("THONGKE da phuc vu 3"));
    }

    @Test
    void tomTatKhongBiaSo0ChoNhomChuaCoDuLieu() {
        String s = ThongKe.tomTat(List.of(luot(LoaiDichVu.A, "Q1", SANG, 60)));
        assertTrue(s.endsWith("cho TB cao diem 60.0, gio thuong chua co"), s);
    }

    @Test
    void quayChuaPhucVuAiKhongXuatHien() {
        assertFalse(ThongKe.soKhachTheoQuay(List.of(luot(LoaiDichVu.A, "Q1", SANG, 1))).containsKey("Q2"));
    }

    @Test
    void mocGioCaoDiem() {
        assertTrue(GioCaoDiem.laCaoDiem(LocalTime.of(7, 0)), "dung moc bat dau la cao diem");
        assertFalse(GioCaoDiem.laCaoDiem(LocalTime.of(6, 59, 59)));
        assertTrue(GioCaoDiem.laCaoDiem(LocalTime.of(8, 59, 59)));
        assertFalse(GioCaoDiem.laCaoDiem(LocalTime.of(9, 0)), "dung moc ket thuc khong con cao diem");
        assertTrue(GioCaoDiem.laCaoDiem(LocalTime.of(12, 0)));
        assertTrue(GioCaoDiem.laCaoDiem(LocalTime.of(16, 30)));
        assertFalse(GioCaoDiem.laCaoDiem(LocalTime.of(18, 30)));
        assertFalse(GioCaoDiem.laCaoDiem(LocalTime.of(14, 0)));
    }
}
