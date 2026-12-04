package vn.dau.xephang.mang;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// F05–F09 qua socket thật trên localhost.
class MayChuTest {

    private static final String BANG_RONG = "BANG (chua quay nao goi so)";

    private MayChu mayChu;
    private final List<KetNoi> moDaMo = new ArrayList<>();

    // Một kết nối thử: gửi lệnh, đọc phản hồi, bỏ qua các dòng bảng phát xen giữa.
    private final class KetNoi implements AutoCloseable {
        final Socket s;
        final BufferedReader in;
        final PrintWriter out;
        final String dongDau;

        KetNoi() throws IOException {
            s = new Socket("localhost", mayChu.cong());
            s.setSoTimeout(5_000); // chờ quá lâu thì test hỏng thay vì treo
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
            dongDau = in.readLine();
            moDaMo.add(this);
        }

        String gui(String lenh) throws IOException {
            out.println(lenh);
            return doi(d -> !d.startsWith("BANG "));
        }

        String doi(Predicate<String> dieuKien) throws IOException {
            String d;
            while ((d = in.readLine()) != null) {
                if (dieuKien.test(d)) return d;
            }
            return null; // máy chủ đã đóng kết nối
        }

        @Override public void close() throws IOException { s.close(); }
    }

    @TempDir
    Path thuMuc;

    @BeforeEach
    void batMayChu() throws Exception {
        mayChu = batMayChuMoi(0);
    }

    private MayChu batMayChuMoi(int cong) throws Exception {
        MayChu mc = new MayChu(cong, Clock.systemDefaultZone(), thuMuc.resolve("lich-su.csv"));
        Thread t = new Thread(mc::chay);
        t.setDaemon(true);
        t.start();
        return mc;
    }

    @AfterEach
    void tatMayChu() throws IOException {
        for (KetNoi k : moDaMo) k.close();
        mayChu.close();
    }

    @Test
    void chaoVaThayBangHienTai() throws IOException {
        KetNoi k = new KetNoi();
        assertTrue(k.dongDau.startsWith("CHAO"));
        assertEquals(BANG_RONG, k.doi(d -> d.startsWith("BANG ")));
    }

    @Test
    void lenhSaiThieuThamSoDongRong() throws IOException {
        KetNoi k = new KetNoi();
        assertTrue(k.gui("").startsWith("LOI Dong rong"));
        assertTrue(k.gui("ABC").startsWith("LOI Lenh khong ro"));
        assertTrue(k.gui("LAY").startsWith("LOI Cu phap"));
        assertTrue(k.gui("LAY A B").startsWith("LOI Cu phap"));
        assertTrue(k.gui("LAY X").contains("khong hop le"));
        assertTrue(k.gui("QUAY Q1").startsWith("LOI Cu phap"));
        assertTrue(k.gui("GOI").contains("Chua dang ky"));
        assertTrue(k.gui("VANG").contains("Chua dang ky"));
    }

    @Test
    void khachLayQuayGoiMoiNguoiThayBang() throws IOException {
        KetNoi khach = new KetNoi();
        KetNoi manHinh = new KetNoi();
        KetNoi quay = new KetNoi();
        assertTrue(khach.gui("lay a").startsWith("VE A001"), "lenh khong phan biet hoa thuong");
        assertTrue(khach.gui("LAY A").startsWith("VE A002"));
        assertEquals("OK Quay Q1 phuc vu loai A", quay.gui("QUAY Q1 A"));
        assertEquals("GOI A001 moi den quay Q1", quay.gui("GOI"));
        assertEquals("BANG Q1:A001", manHinh.doi(d -> d.equals("BANG Q1:A001")));
        assertEquals("BANG Q1:A001", khach.doi(d -> d.equals("BANG Q1:A001")));
        khach.out.println("BANG"); // sau khi đã thấy bảng mới, mọi dòng bảng tiếp theo đều phải là bảng này
        assertEquals("BANG Q1:A001", khach.doi(d -> d.startsWith("BANG ")));

        KetNoi denSau = new KetNoi();
        assertEquals("BANG Q1:A001", denSau.doi(d -> d.startsWith("BANG ")), "khach vao sau thay bang hien tai");
    }

    @Test
    void dangKyQuayTrungTenHoacDangKyHaiLan() throws IOException {
        KetNoi q1 = new KetNoi();
        KetNoi q2 = new KetNoi();
        assertTrue(q1.gui("QUAY Q1 A").startsWith("OK"));
        assertTrue(q1.gui("QUAY Q9 B").contains("da la quay Q1"));
        assertTrue(q2.gui("QUAY Q1 B").contains("dang duoc dung"));
    }

    @Test
    void vangThiVeCuoiHangRoiDuocGoiLai() throws IOException {
        KetNoi khach = new KetNoi();
        KetNoi quay = new KetNoi();
        khach.gui("LAY B");
        khach.gui("LAY B");
        quay.gui("QUAY Q1 B");
        assertEquals("GOI B001 moi den quay Q1", quay.gui("GOI"));
        assertEquals("OK B001 vang, da dua ve cuoi hang", quay.gui("VANG"));
        assertEquals("GOI B002 moi den quay Q1", quay.gui("GOI"));
        assertEquals("GOI B001 moi den quay Q1", quay.gui("GOI"));
        assertTrue(quay.gui("VANG").contains("vang lan hai, da huy"));
        assertTrue(quay.gui("THONGKE").startsWith("THONGKE da phuc vu 1"));
    }

    @Test
    void quayNgatThiMatKhoiBangVaTenDungLaiDuoc() throws IOException {
        KetNoi khach = new KetNoi();
        KetNoi quay = new KetNoi();
        khach.gui("LAY A");
        quay.gui("QUAY Q1 A");
        quay.gui("GOI");
        khach.doi(d -> d.equals("BANG Q1:A001"));
        quay.close(); // ngắt đột ngột, không gửi THOAT
        assertEquals(BANG_RONG, khach.doi(d -> d.equals(BANG_RONG)));
        assertTrue(new KetNoi().gui("QUAY Q1 A").startsWith("OK"));
    }

    @Test
    void thoatThiMayChuDongKetNoi() throws IOException {
        KetNoi k = new KetNoi();
        assertEquals("TAM BIET", k.gui("THOAT"));
        assertNull(k.in.readLine());
    }

    @Test
    void quaGioiHanKetNoiThiTuChoi() throws Exception {
        List<KetNoi> du = new ArrayList<>();
        for (int i = 0; i < MayChu.TOI_DA_KET_NOI; i++) {
            KetNoi k = new KetNoi();
            assertTrue(k.dongDau.startsWith("CHAO"), "ket noi thu " + (i + 1));
            du.add(k);
        }
        KetNoi thua = new KetNoi();
        assertTrue(thua.dongDau.startsWith("LOI May chu da du"));
        assertNull(thua.in.readLine(), "bi dong sau khi bao loi");

        du.get(0).gui("THOAT");
        du.get(0).in.readLine();
        // Đợi máy chủ kịp trả chỗ rồi nối lại.
        String dau = null;
        for (int lan = 0; lan < 50 && (dau == null || !dau.startsWith("CHAO")); lan++) {
            dau = new KetNoi().dongDau;
            if (!dau.startsWith("CHAO")) TimeUnit.MILLISECONDS.sleep(50);
        }
        assertTrue(dau.startsWith("CHAO"), "tra cho xong thi nhan ket noi moi");
    }

    @Test
    void haiQuayGoiCungLucQuaMangKhongTrungVaBangCuoiDung() throws Exception {
        final int tong = 40;
        KetNoi khach = new KetNoi();
        for (int i = 0; i < tong; i++) assertTrue(khach.gui("LAY A").startsWith("VE "));
        KetNoi manHinh = new KetNoi();
        KetNoi q1 = new KetNoi();
        KetNoi q2 = new KetNoi();
        q1.gui("QUAY Q1 A");
        q2.gui("QUAY Q2 A");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<List<String>>> ketQua = new ArrayList<>();
            for (KetNoi q : List.of(q1, q2)) {
                ketQua.add(pool.submit(() -> {
                    List<String> ve = new ArrayList<>();
                    String tl;
                    while ((tl = q.gui("GOI")).startsWith("GOI ")) ve.add(tl.split(" ")[1]);
                    return ve;
                }));
            }
            List<String> cuaQ1 = ketQua.get(0).get(30, TimeUnit.SECONDS);
            List<String> cuaQ2 = ketQua.get(1).get(30, TimeUnit.SECONDS);
            List<String> tatCa = new ArrayList<>(cuaQ1);
            tatCa.addAll(cuaQ2);
            Collections.sort(tatCa);
            List<String> mongDoi = new ArrayList<>();
            for (int i = 1; i <= tong; i++) mongDoi.add(String.format("A%03d", i));
            assertEquals(mongDoi, tatCa, "moi ve duoc goi dung mot lan");

            List<String> o = new ArrayList<>();
            if (!cuaQ1.isEmpty()) o.add("Q1:" + cuaQ1.get(cuaQ1.size() - 1));
            if (!cuaQ2.isEmpty()) o.add("Q2:" + cuaQ2.get(cuaQ2.size() - 1));
            String bangCuoi = "BANG " + String.join(" | ", o);
            assertEquals(bangCuoi, manHinh.doi(d -> d.equals(bangCuoi)), "man hinh phai nhan bang moi nhat");
            manHinh.out.println("BANG");
            assertEquals(bangCuoi, manHinh.doi(d -> d.startsWith("BANG ")), "khong co bang cu nao den sau bang moi");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void congDaBiChiem() {
        assertThrows(BindException.class,
                () -> new MayChu(mayChu.cong(), Clock.systemDefaultZone(), thuMuc.resolve("khac.csv")).close());
    }

    // Luật chung: dữ liệu lưu bằng tệp. Tắt máy chủ rồi bật lại thì thống kê vẫn còn.
    @Test
    void tatBatLaiVanConLichSu() throws Exception {
        KetNoi khach = new KetNoi();
        KetNoi quay = new KetNoi();
        khach.gui("LAY C");
        quay.gui("QUAY Q7 C");
        assertTrue(quay.gui("GOI").startsWith("GOI C001"));
        for (KetNoi k : moDaMo) k.close();
        moDaMo.clear();
        mayChu.close();

        assertTrue(Files.readString(thuMuc.resolve("lich-su.csv")).contains(",C,"), "tep phai co luot vua goi");
        mayChu = batMayChuMoi(0);
        assertTrue(new KetNoi().gui("THONGKE").startsWith("THONGKE da phuc vu 1"));
    }

    @Test
    void tenQuayCoDauPhayBiTuChoi() throws IOException {
        assertTrue(new KetNoi().gui("QUAY Q,1 A").contains("chi gom chu, so"));
    }
}
