package vn.dau.xephang.nghiepvu;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.dau.xephang.model.KetQua;
import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.model.Ve;

// F02, F03, F04, F12 và các trường hợp biên trong bảng chức năng.
class HeThongXepHangTest {

    private static final LoaiDichVu A = LoaiDichVu.A;
    private static final LoaiDichVu B = LoaiDichVu.B;

    private DongHoGia dongHo;
    private List<String> bangDaPhat;
    private HeThongXepHang ht;

    @BeforeEach
    void taoMoi() {
        dongHo = new DongHoGia(LocalDateTime.of(2026, 12, 4, 10, 0));
        bangDaPhat = Collections.synchronizedList(new ArrayList<>());
        ht = new HeThongXepHang(dongHo, bangDaPhat::add);
    }

    private static <T> T ok(KetQua<T> kq) {
        return switch (kq) {
            case KetQua.ThanhCong<T> tc -> tc.giaTri();
            case KetQua.ThatBai<T> tb -> fail("Mong thanh cong nhung that bai: " + tb.lyDo());
        };
    }

    private static String loi(KetQua<?> kq) {
        return assertInstanceOf(KetQua.ThatBai.class, kq).lyDo();
    }

    // ---- F02: cấp số ----

    @Test
    void moiLoaiDemSoRieng() {
        assertEquals(1, ok(ht.layVe(A)).so());
        assertEquals(2, ok(ht.layVe(A)).so());
        assertEquals(1, ok(ht.layVe(B)).so());
        assertEquals("A003", ok(ht.layVe(A)).ma());
    }

    @Test
    void hangDayThiTuChoiVaKhongPhiSo() {
        for (int i = 0; i < HeThongXepHang.SUC_CHUA; i++) ok(ht.layVe(A));
        assertTrue(loi(ht.layVe(A)).contains("da du"));
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.goiSo("Q1", 0));
        assertEquals(HeThongXepHang.SUC_CHUA + 1, ok(ht.layVe(A)).so(), "so bi tu choi khong duoc tinh");
    }

    // Lỗi của bản nháp cũ: nhiều luồng lấy số thì vé vào hàng sai thứ tự số. Một quầy gọi phải thấy số tăng đều.
    // Mỗi đợt: 8 luồng cùng lấy 12 vé (96 < sức chứa, không luồng nào phải chờ chỗ trống, tranh chấp tối đa),
    // rồi một quầy gọi hết và kiểm tra số tăng liền mạch. Lặp nhiều đợt để lỗi xen kẽ hiếm cũng lộ ra.
    @Test
    void nhieuLuongLaySoMotQuayGoiDungThuTu() throws Exception {
        final int soLuong = 8, moiLuong = 12, soDot = 300;
        ok(ht.dangKyQuay("Q1", A));
        ExecutorService pool = Executors.newFixedThreadPool(soLuong);
        try {
            int kyVong = 1;
            for (int dot = 0; dot < soDot; dot++) {
                List<Future<?>> cacLuong = new ArrayList<>();
                for (int t = 0; t < soLuong; t++) {
                    cacLuong.add(pool.submit(() -> {
                        for (int i = 0; i < moiLuong; i++) ok(ht.layVe(A));
                    }));
                }
                for (Future<?> f : cacLuong) f.get(10, TimeUnit.SECONDS);
                for (int i = 0; i < soLuong * moiLuong; i++, kyVong++) {
                    assertEquals(kyVong, ok(ht.goiSo("Q1", 0)).so(), "dot " + dot + ": sai thu tu hoac mat ve");
                }
            }
            assertEquals(0, ht.soVeDangCho(A));
        } finally {
            pool.shutdownNow();
        }
    }

    // ---- F03, F04: nhiều quầy gọi cùng lúc ----

    @Test
    void nhieuQuayGoiCungLucKhongTrungKhongMatBangDung() throws Exception {
        final int soQuay = 4, tong = 2_000;
        List<String> tenQuay = List.of("Q1", "Q2", "Q3", "Q4");
        for (String q : tenQuay) ok(ht.dangKyQuay(q, A));
        ExecutorService pool = Executors.newFixedThreadPool(soQuay + 2);
        try {
            pool.submit(() -> {
                for (int i = 0; i < tong; i++) {
                    while (!(ht.layVe(A) instanceof KetQua.ThanhCong)) { }
                }
            });
            AtomicInteger daGoi = new AtomicInteger();
            List<Future<List<Integer>>> ketQua = new ArrayList<>();
            for (String q : tenQuay) {
                ketQua.add(pool.submit(() -> {
                    List<Integer> cuaQuay = new ArrayList<>();
                    while (daGoi.get() < tong) {
                        if (ht.goiSo(q, 20) instanceof KetQua.ThanhCong<Ve> tc) {
                            cuaQuay.add(tc.giaTri().so());
                            daGoi.incrementAndGet();
                        }
                    }
                    return cuaQuay;
                }));
            }
            // Đọc thống kê trong lúc các quầy đang gọi không được lỗi.
            Future<?> docThongKe = pool.submit(() -> {
                while (daGoi.get() < tong) ThongKe.tomTat(ht.lichSu());
            });

            List<Integer> tatCa = new ArrayList<>();
            StringBuilder bangMongDoi = new StringBuilder("BANG ");
            for (int i = 0; i < soQuay; i++) {
                List<Integer> cuaQuay = ketQua.get(i).get(30, TimeUnit.SECONDS);
                for (int j = 1; j < cuaQuay.size(); j++)
                    assertTrue(cuaQuay.get(j - 1) < cuaQuay.get(j), "quay " + tenQuay.get(i) + " goi lui so");
                tatCa.addAll(cuaQuay);
                if (!cuaQuay.isEmpty()) {
                    if (bangMongDoi.length() > 5) bangMongDoi.append(" | ");
                    bangMongDoi.append(tenQuay.get(i)).append(":")
                            .append(String.format("A%03d", cuaQuay.get(cuaQuay.size() - 1)));
                }
            }
            docThongKe.get(30, TimeUnit.SECONDS);

            Collections.sort(tatCa);
            assertEquals(tong, tatCa.size(), "so ve da goi");
            for (int i = 0; i < tong; i++) assertEquals(i + 1, tatCa.get(i), "trung hoac mat ve");
            assertEquals(bangMongDoi.toString(), ht.bang(), "bang phai hien ve cuoi cua tung quay");
            assertEquals(ht.bang(), bangDaPhat.get(bangDaPhat.size() - 1), "bang phat cuoi cung phai la bang hien tai");
            assertEquals(tong, ht.lichSu().size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void goiKhiChuaDangKyHoacHangTrong() {
        assertTrue(loi(ht.goiSo("Q9", 0)).contains("chua dang ky"));
        ok(ht.dangKyQuay("Q1", A));
        assertTrue(loi(ht.goiSo("Q1", 50)).contains("trong"));
    }

    @Test
    void quayChiGoiDungLoaiCuaMinh() {
        ok(ht.layVe(B));
        ok(ht.dangKyQuay("Q1", A));
        assertInstanceOf(KetQua.ThatBai.class, ht.goiSo("Q1", 20));
        assertEquals(1, ht.soVeDangCho(B));
    }

    @Test
    void dangKyQuayTrungTenHoacRong() {
        ok(ht.dangKyQuay("Q1", A));
        assertTrue(loi(ht.dangKyQuay("Q1", B)).contains("dang duoc dung"));
        assertInstanceOf(KetQua.ThatBai.class, ht.dangKyQuay(" ", A));
        assertInstanceOf(KetQua.ThatBai.class, ht.dangKyQuay(null, A));
    }

    @Test
    void goQuayThiMatKhoiBangVaDangKyLaiDuoc() {
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        ok(ht.goiSo("Q1", 0));
        assertEquals("BANG Q1:A001", ht.bang());
        ht.goQuay("Q1");
        assertEquals("BANG (chua quay nao goi so)", ht.bang());
        assertEquals(ht.bang(), bangDaPhat.get(bangDaPhat.size() - 1));
        ok(ht.dangKyQuay("Q1", B));
    }

    @Test
    void bangSapTheoTenQuayVaPhatMoiLanDoi() {
        assertEquals("BANG (chua quay nao goi so)", ht.bang());
        ok(ht.dangKyQuay("Q2", B));
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        ok(ht.layVe(B));
        ok(ht.goiSo("Q2", 0));
        ok(ht.goiSo("Q1", 0));
        assertEquals("BANG Q1:A001 | Q2:B001", ht.bang());
        assertEquals(List.of("BANG Q2:B001", "BANG Q1:A001 | Q2:B001"), bangDaPhat);
    }

    @Test
    void goiKhachMoiKhiKhachCuChuaXongThiThayTrenBang() {
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        ok(ht.layVe(A));
        ok(ht.goiSo("Q1", 0));
        ok(ht.goiSo("Q1", 0));
        assertEquals("BANG Q1:A002", ht.bang());
    }

    // ---- F12: khách vắng ----

    @Test
    void baoVangKhiChuaGoiAi() {
        ok(ht.dangKyQuay("Q1", A));
        assertTrue(loi(ht.baoVang("Q1")).contains("chua goi ai"));
    }

    @Test
    void vangLanDauVeCuoiHangLanHaiBiHuy() {
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        ok(ht.layVe(A));
        ok(ht.layVe(A));
        assertEquals(1, ok(ht.goiSo("Q1", 0)).so());

        Ve veVang = ok(ht.baoVang("Q1"));
        assertEquals(1, veVang.so(), "giu nguyen so cu");
        assertTrue(veVang.daVang());
        assertEquals("BANG (chua quay nao goi so)", ht.bang());
        assertTrue(ht.lichSu().isEmpty(), "luot vang khong tinh la da phuc vu");

        assertEquals(2, ok(ht.goiSo("Q1", 0)).so());
        assertEquals(3, ok(ht.goiSo("Q1", 0)).so());
        assertEquals(1, ok(ht.goiSo("Q1", 0)).so(), "khach vang duoc goi lai sau cung");

        assertTrue(loi(ht.baoVang("Q1")).contains("da huy"));
        assertEquals(0, ht.soVeDangCho(A), "vang lan hai khong vao hang nua");
        assertEquals(List.of(2, 3), ht.lichSu().stream().map(l -> l.ve().so()).toList());
    }

    @Test
    void khachQuayLaiTinhChoTuLucLaySoDau() {
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        dongHo.troiQua(Duration.ofMinutes(5));
        ok(ht.goiSo("Q1", 0));
        ok(ht.baoVang("Q1"));
        dongHo.troiQua(Duration.ofMinutes(3));
        ok(ht.goiSo("Q1", 0));
        LuotPhucVu luot = ht.lichSu().get(0);
        assertEquals(Duration.ofMinutes(8), luot.choDoi());
    }

    @Test
    void hangDayLucDuaVeThiVeBiHuy() {
        ok(ht.dangKyQuay("Q1", A));
        ok(ht.layVe(A));
        ok(ht.goiSo("Q1", 0));
        for (int i = 0; i < HeThongXepHang.SUC_CHUA; i++) ok(ht.layVe(A));
        assertTrue(loi(ht.baoVang("Q1")).contains("bi huy"));
        assertEquals(HeThongXepHang.SUC_CHUA, ht.soVeDangCho(A));
    }
}
