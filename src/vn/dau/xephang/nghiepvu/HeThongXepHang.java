package vn.dau.xephang.nghiepvu;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import vn.dau.xephang.model.KetQua;
import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.model.Ve;

// Lõi nghiệp vụ (F02, F03, F04, F12): cấp số, hàng đợi theo loại, quầy gọi số, bảng chung, khách vắng.
// Không biết gì về mạng: bảng mới được đẩy ra qua phatBang.
public final class HeThongXepHang {

    public static final int SUC_CHUA = 100;

    private final Clock dongHo;
    private final Consumer<String> phatBang;

    // Hai map dưới đây được điền đủ trong hàm dựng và không đổi về sau, nên đọc từ nhiều luồng là an toàn.
    private final Map<LoaiDichVu, AtomicInteger> boDem = new HashMap<>();
    private final Map<LoaiDichVu, BlockingQueue<Ve>> hangDoi = new HashMap<>();

    private final Map<String, LoaiDichVu> quayDaDangKy = new ConcurrentHashMap<>();

    // Hai trường dưới đây chỉ đọc ghi bên trong synchronized (this).
    private final Map<String, LuotPhucVu> dangGoi = new TreeMap<>();
    private final List<LuotPhucVu> lichSu = new ArrayList<>();

    // phatBang được gọi bên trong khoá để các bảng đi ra đúng thứ tự, nên nó phải trả về ngay (không ghi socket trực tiếp).
    public HeThongXepHang(Clock dongHo, Consumer<String> phatBang) {
        this(dongHo, phatBang, List.of());
    }

    // lichSuCu: lịch sử nạp lại từ tệp khi máy chủ khởi động, để thống kê không mất sau khi tắt.
    public HeThongXepHang(Clock dongHo, Consumer<String> phatBang, List<LuotPhucVu> lichSuCu) {
        this.dongHo = dongHo;
        this.phatBang = phatBang;
        this.lichSu.addAll(lichSuCu);
        for (LoaiDichVu loai : LoaiDichVu.values()) {
            boDem.put(loai, new AtomicInteger());
            hangDoi.put(loai, new ArrayBlockingQueue<>(SUC_CHUA));
        }
    }

    // F02. Cấp số và đưa vào hàng trong cùng một khoá của loại đó, nên thứ tự trong hàng luôn đúng thứ tự số.
    // Hàng đầy thì từ chối trước khi cấp số, không có số nào bị bỏ phí.
    public KetQua<Ve> layVe(LoaiDichVu loai) {
        BlockingQueue<Ve> hang = hangDoi.get(loai);
        synchronized (hang) {
            if (hang.remainingCapacity() == 0)
                return KetQua.thatBai("Hang " + loai + " da du " + SUC_CHUA + " ve, vui long quay lai sau");
            Ve ve = new Ve(boDem.get(loai).incrementAndGet(), loai, LocalDateTime.now(dongHo), false);
            hang.offer(ve); // không thể thất bại: chỉ luồng giữ khoá này mới thêm vào hàng
            return KetQua.thanhCong(ve);
        }
    }

    // F07 (phần nghiệp vụ): mỗi tên quầy chỉ một nơi dùng, mỗi quầy phục vụ một loại.
    public KetQua<LoaiDichVu> dangKyQuay(String ten, LoaiDichVu loai) {
        if (ten == null || ten.isBlank()) return KetQua.thatBai("Ten quay khong duoc rong");
        // Tên được ghi vào tệp CSV, nên không cho dấu phẩy hay ký tự lạ.
        if (!ten.matches("[A-Za-z0-9_-]{1,20}"))
            return KetQua.thatBai("Ten quay chi gom chu, so, dau _ va -, toi da 20 ky tu");
        LoaiDichVu cu = quayDaDangKy.putIfAbsent(ten, loai);
        if (cu != null) return KetQua.thatBai("Ten quay " + ten + " dang duoc dung");
        return KetQua.thanhCong(loai);
    }

    // Quầy rời đi (ngắt kết nối): gỡ đăng ký và gỡ khỏi bảng.
    public void goQuay(String ten) {
        if (ten == null || quayDaDangKy.remove(ten) == null) return;
        synchronized (this) {
            if (dangGoi.remove(ten) != null) phatBang.accept(taoBang());
        }
    }

    // F03, F04. Chờ vé kế tiếp tối đa choToiDaMs; có vé thì ghi lên bảng và vào lịch sử.
    public KetQua<Ve> goiSo(String ten, long choToiDaMs) {
        LoaiDichVu loai = ten == null ? null : quayDaDangKy.get(ten);
        if (loai == null) return KetQua.thatBai("Quay chua dang ky, hay gui QUAY <ten> <loai> truoc");
        Ve ve;
        try {
            ve = hangDoi.get(loai).poll(choToiDaMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return KetQua.thatBai("Bi ngat khi dang cho ve");
        }
        if (ve == null) return KetQua.thatBai("Hang " + loai + " dang trong");
        synchronized (this) {
            LuotPhucVu luot = new LuotPhucVu(ve, ten, LocalDateTime.now(dongHo));
            dangGoi.put(ten, luot);
            lichSu.add(luot);
            phatBang.accept(taoBang());
        }
        return KetQua.thanhCong(ve);
    }

    // F12. Khách quầy vừa gọi không có mặt: lần đầu về cuối hàng (giữ số cũ), lần hai thì huỷ vé.
    // Lượt bị báo vắng không tính là đã phục vụ.
    public synchronized KetQua<Ve> baoVang(String ten) {
        LuotPhucVu luot = dangGoi.remove(ten);
        if (luot == null) return KetQua.thatBai("Quay " + ten + " chua goi ai");
        lichSu.remove(luot);
        phatBang.accept(taoBang());
        Ve ve = luot.ve();
        if (ve.daVang()) return KetQua.thatBai("Ve " + ve.ma() + " vang lan hai, da huy");
        BlockingQueue<Ve> hang = hangDoi.get(ve.loai());
        Ve veVang = ve.danhDauVang();
        // Thứ tự khoá luôn là this rồi tới khoá hàng; layVe chỉ giữ khoá hàng nên không thể khoá chết.
        synchronized (hang) {
            if (!hang.offer(veVang)) return KetQua.thatBai("Hang " + ve.loai() + " da day, ve " + ve.ma() + " bi huy");
        }
        return KetQua.thanhCong(veVang);
    }

    public synchronized String bang() { return taoBang(); }

    // Phát lại bảng hiện tại, ví dụ khi có màn hình mới nối vào.
    public synchronized void phatLaiBang() { phatBang.accept(taoBang()); }

    // Bản chụp để thống kê; danh sách gốc vẫn có thể thay đổi bởi các quầy.
    public synchronized List<LuotPhucVu> lichSu() { return List.copyOf(lichSu); }

    public int soVeDangCho(LoaiDichVu loai) { return hangDoi.get(loai).size(); }

    private String taoBang() {
        if (dangGoi.isEmpty()) return "BANG (chua quay nao goi so)";
        return dangGoi.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue().ve().ma())
                .collect(Collectors.joining(" | ", "BANG ", ""));
    }
}
