package vn.dau.xephang.mang;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import vn.dau.xephang.luutru.LichSuCsv;
import vn.dau.xephang.luutru.LuuTruException;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.nghiepvu.HeThongXepHang;

// Máy chủ TCP (F05, F08): luồng chính chỉ accept, mỗi kết nối một ClientHandler trên bể luồng cố định;
// một luồng phát riêng gửi bảng cho mọi kết nối.
public final class MayChu implements AutoCloseable {

    public static final int CONG_MAC_DINH = 5000;
    public static final int TOI_DA_KET_NOI = 20;

    private final ServerSocket server;
    private final ExecutorService pool = Executors.newFixedThreadPool(TOI_DA_KET_NOI);
    private final AtomicInteger soKetNoi = new AtomicInteger();
    private final Set<PrintWriter> nguoiNghe = ConcurrentHashMap.newKeySet();
    // Chỉ giữ bảng mới nhất: mỗi bảng là ảnh chụp đầy đủ, nên khách chậm bỏ lỡ bảng trung gian cũng không sai.
    private final BlockingQueue<String> bangChoPhat = new ArrayBlockingQueue<>(1);
    private final HeThongXepHang heThong;
    private final LichSuCsv khoLichSu;
    private final Thread luongPhat;
    private volatile boolean dangDong; // cờ trạng thái giữa các luồng (Ch4: volatile cho cờ)

    // Nạp lịch sử trước khi mở cổng: tệp hỏng thì dừng luôn, không ghi đè lịch sử rỗng lên dữ liệu cũ.
    public MayChu(int cong, Clock dongHo, Path tepLichSu) throws IOException, LuuTruException {
        khoLichSu = new LichSuCsv(tepLichSu);
        List<LuotPhucVu> lichSuCu = khoLichSu.docTatCa();
        server = new ServerSocket(cong);
        heThong = new HeThongXepHang(dongHo, this::xepBangChoPhat, lichSuCu);
        luongPhat = new Thread(this::phatBangLienTuc, "phat-bang");
        luongPhat.setDaemon(true);
        luongPhat.start();
    }

    public int cong() { return server.getLocalPort(); }

    // Chạy tới khi close() được gọi.
    public void chay() {
        while (!server.isClosed()) {
            Socket s;
            try {
                s = server.accept();
            } catch (IOException e) {
                continue; // server vừa đóng thì vòng while tự dừng
            }
            if (soKetNoi.incrementAndGet() > TOI_DA_KET_NOI) {
                soKetNoi.decrementAndGet();
                try (s; PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
                    out.println("LOI May chu da du " + TOI_DA_KET_NOI + " ket noi, vui long thu lai sau");
                } catch (IOException e) {
                    // khách đã tự ngắt, không cần báo
                }
                continue;
            }
            pool.submit(new ClientHandler(s, this));
        }
    }

    // Được HeThongXepHang gọi bên trong khoá của nó, nên clear + offer không bị luồng khác chen vào và không bao giờ chặn.
    private void xepBangChoPhat(String bang) {
        bangChoPhat.clear();
        bangChoPhat.offer(bang);
    }

    // shortcut: một khách không đọc dữ liệu có thể làm luồng phát chờ (các quầy vẫn chạy bình thường);
    // cần chặt hơn thì mỗi kết nối một hàng gửi riêng.
    private void phatBangLienTuc() {
        try {
            while (true) {
                String bang = bangChoPhat.take();
                for (PrintWriter out : nguoiNghe) {
                    out.println(bang);
                    if (out.checkError()) nguoiNghe.remove(out); // kết nối đã đứt
                }
                luuLichSu(); // bảng đổi đúng lúc lịch sử đổi (gọi số, báo vắng)
            }
        } catch (InterruptedException e) {
            // máy chủ đóng
        }
    }

    // shortcut: ghi đè cả tệp mỗi lần, ổn với vài nghìn lượt mỗi ngày; nhiều hơn thì chuyển sang ghi nối tiếp.
    private synchronized void luuLichSu() {
        try {
            khoLichSu.ghiTatCa(heThong.lichSu());
        } catch (LuuTruException e) {
            // Lúc đang đóng, luồng phát bị ngắt giữa chừng ghi là bình thường: close() sẽ lưu lại lần cuối.
            if (!dangDong) System.err.println("Loi luu lich su: " + e.getMessage());
        }
    }

    HeThongXepHang heThong() { return heThong; }

    void themNguoiNghe(PrintWriter out) { nguoiNghe.add(out); }

    void ketNoiDong(PrintWriter out) {
        if (out != null) nguoiNghe.remove(out);
        soKetNoi.decrementAndGet();
    }

    @Override
    public void close() throws IOException {
        dangDong = true;
        server.close();
        // Chờ luồng phát dừng hẳn rồi mới lưu lần cuối: nếu không, nó có thể còn ghi tệp sau khi close() trả về.
        luongPhat.interrupt();
        try {
            luongPhat.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        luuLichSu();
        for (PrintWriter out : nguoiNghe) out.close(); // đóng luồng ra cũng đóng socket, gỡ các handler đang chờ đọc
        pool.shutdownNow();
    }

    public static void main(String[] args) {
        int cong = args.length > 0 ? Integer.parseInt(args[0]) : CONG_MAC_DINH;
        Path tep = Path.of("data", "lich-su.csv");
        try (MayChu mayChu = new MayChu(cong, Clock.systemDefaultZone(), tep)) {
            System.out.println("May chu lay so dang chay o cong " + mayChu.cong() + ", lich su luu o " + tep
                    + ". Ctrl+C de dung.");
            mayChu.chay();
        } catch (LuuTruException e) {
            System.err.println(e.getMessage() + ". Sua hoac doi ten tep " + tep + " roi chay lai.");
            System.exit(1);
        } catch (BindException e) {
            System.err.println("Cong " + cong + " dang bi chuong trinh khac chiem. Tat chuong trinh do hoac chon cong khac.");
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Loi may chu: " + e.getMessage());
            System.exit(1);
        }
    }
}
