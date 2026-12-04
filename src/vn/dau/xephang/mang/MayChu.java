package vn.dau.xephang.mang;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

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
    private final Thread luongPhat;

    public MayChu(int cong, Clock dongHo) throws IOException {
        server = new ServerSocket(cong);
        heThong = new HeThongXepHang(dongHo, this::xepBangChoPhat);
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
            }
        } catch (InterruptedException e) {
            // máy chủ đóng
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
        server.close();
        luongPhat.interrupt();
        for (PrintWriter out : nguoiNghe) out.close(); // đóng luồng ra cũng đóng socket, gỡ các handler đang chờ đọc
        pool.shutdownNow();
    }

    public static void main(String[] args) {
        int cong = args.length > 0 ? Integer.parseInt(args[0]) : CONG_MAC_DINH;
        try (MayChu mayChu = new MayChu(cong, Clock.systemDefaultZone())) {
            System.out.println("May chu lay so dang chay o cong " + mayChu.cong() + ". Ctrl+C de dung.");
            mayChu.chay();
        } catch (BindException e) {
            System.err.println("Cong " + cong + " dang bi chuong trinh khac chiem. Tat chuong trinh do hoac chon cong khac.");
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Loi may chu: " + e.getMessage());
            System.exit(1);
        }
    }
}
