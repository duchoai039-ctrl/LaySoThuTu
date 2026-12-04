package vn.dau.xephang.luutru;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.model.Ve;

// Lưu và nạp lại lịch sử, ngoại lệ tự định nghĩa khi tệp hỏng.
class LichSuCsvTest {

    @TempDir
    Path thuMuc;

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 4, 8, 30, 15);

    @Test
    void ghiRoiDocLaiGiongHet() throws LuuTruException {
        List<LuotPhucVu> goc = List.of(
                new LuotPhucVu(new Ve(1, LoaiDichVu.A, T0, false), "Q1", T0.plusMinutes(3)),
                new LuotPhucVu(new Ve(7, LoaiDichVu.C, T0, true), "Quay-2", T0.plusMinutes(9)));
        LichSuCsv kho = new LichSuCsv(thuMuc.resolve("con").resolve("lich-su.csv"));
        kho.ghiTatCa(goc);
        assertEquals(goc, kho.docTatCa(), "record so sanh theo gia tri");
    }

    @Test
    void tepChuaCoThiLichSuRong() throws LuuTruException {
        assertTrue(new LichSuCsv(thuMuc.resolve("khong-co.csv")).docTatCa().isEmpty());
    }

    @Test
    void ghiDeLanSauThayLanTruoc() throws LuuTruException {
        LichSuCsv kho = new LichSuCsv(thuMuc.resolve("lich-su.csv"));
        kho.ghiTatCa(List.of(new LuotPhucVu(new Ve(1, LoaiDichVu.A, T0, false), "Q1", T0)));
        kho.ghiTatCa(List.of());
        assertTrue(kho.docTatCa().isEmpty());
        assertFalse(Files.exists(thuMuc.resolve("lich-su.csv.tmp")), "khong de lai tep tam");
    }

    @Test
    void dongHongBaoDungSoDong() throws Exception {
        Path tep = thuMuc.resolve("hong.csv");
        Files.writeString(tep, LichSuCsv.TIEU_DE + "\n"
                + "1,A,2026-12-04T08:00,false,Q1,2026-12-04T08:05\n"
                + "2,X,2026-12-04T08:00,false,Q1,2026-12-04T08:06\n", StandardCharsets.UTF_8);
        LuuTruException e = assertThrows(LuuTruException.class, () -> new LichSuCsv(tep).docTatCa());
        assertTrue(e.getMessage().startsWith("Dong 3"), e.getMessage());
        assertNotNull(e.getCause(), "giu vet loi goc");
    }

    @Test
    void thieuCotHoacGioGoiTruocGioLay() throws Exception {
        Path tep = thuMuc.resolve("hong2.csv");
        Files.writeString(tep, "1,A,2026-12-04T08:00\n", StandardCharsets.UTF_8);
        assertTrue(assertThrows(LuuTruException.class, () -> new LichSuCsv(tep).docTatCa())
                .getMessage().contains("can 6 cot"));
        Files.writeString(tep, "1,A,2026-12-04T08:00,false,Q1,2026-12-04T07:00\n", StandardCharsets.UTF_8);
        assertThrows(LuuTruException.class, () -> new LichSuCsv(tep).docTatCa());
    }
}
