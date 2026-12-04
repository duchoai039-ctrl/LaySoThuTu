package vn.dau.xephang.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

// F01: mô hình dữ liệu và kiểu KetQua.
class ModelTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 4, 8, 0);

    @Test
    void docLoaiHopLeKhongPhanBietHoaThuong() {
        assertEquals(new KetQua.ThanhCong<>(LoaiDichVu.B), LoaiDichVu.tu(" b "));
    }

    @Test
    void loaiSaiHoacRongTraVeThatBai() {
        for (String ma : new String[] { "X", "", "AB", null }) {
            assertInstanceOf(KetQua.ThatBai.class, LoaiDichVu.tu(ma), "ma = " + ma);
        }
    }

    @Test
    void switchTrenKetQuaKhongCanDefault() {
        String s = switch (LoaiDichVu.tu("c")) {
            case KetQua.ThanhCong<LoaiDichVu> ok -> ok.giaTri().moTa();
            case KetQua.ThatBai<LoaiDichVu> loi -> loi.lyDo();
        };
        assertEquals("Tư vấn", s);
    }

    @Test
    void thatBaiPhaiCoLyDo() {
        assertThrows(IllegalArgumentException.class, () -> KetQua.thatBai(" "));
    }

    @Test
    void veHienMaBaChuSo() {
        assertEquals("A005", new Ve(5, LoaiDichVu.A, T0, false).ma());
        assertEquals("C123", new Ve(123, LoaiDichVu.C, T0, false).ma());
    }

    @Test
    void veKhongHopLeBiTuChoi() {
        assertThrows(IllegalArgumentException.class, () -> new Ve(0, LoaiDichVu.A, T0, false));
        assertThrows(IllegalArgumentException.class, () -> new Ve(1, null, T0, false));
        assertThrows(IllegalArgumentException.class, () -> new Ve(1, LoaiDichVu.A, null, false));
    }

    @Test
    void danhDauVangGiuNguyenSoVaGioLay() {
        Ve goc = new Ve(7, LoaiDichVu.A, T0, false);
        Ve vang = goc.danhDauVang();
        assertTrue(vang.daVang());
        assertEquals(goc.so(), vang.so());
        assertEquals(goc.layLuc(), vang.layLuc());
        assertFalse(goc.daVang(), "record bat bien: ban goc khong doi");
    }

    @Test
    void thoiGianChoTinhTuLucLaySo() {
        Ve ve = new Ve(1, LoaiDichVu.A, T0, true);
        assertEquals(Duration.ofMinutes(12), new LuotPhucVu(ve, "Q1", T0.plusMinutes(12)).choDoi());
    }

    @Test
    void luotPhucVuKhongHopLeBiTuChoi() {
        Ve ve = new Ve(1, LoaiDichVu.A, T0, false);
        assertThrows(IllegalArgumentException.class, () -> new LuotPhucVu(ve, " ", T0));
        assertThrows(IllegalArgumentException.class, () -> new LuotPhucVu(ve, "Q1", T0.minusSeconds(1)));
    }
}
