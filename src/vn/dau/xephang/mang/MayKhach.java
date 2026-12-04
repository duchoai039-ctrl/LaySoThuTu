package vn.dau.xephang.mang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Máy khách dòng lệnh (F09) dùng chung cho khách, quầy và màn hình bảng.
// Một luồng nghe riêng in mọi dòng máy chủ gửi (kể cả bảng phát), luồng chính đọc bàn phím.
public final class MayKhach {

    private static final String HUONG_DAN = """
            Vi du:
              Khach:  LAY A          (A gui tien, B rut tien, C tu van)
              Quay:   QUAY Q1 A  roi GOI, khach khong den thi VANG
              Bang:   BANG, THONGKE
              Thoat:  THOAT
            """;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int cong = args.length > 1 ? Integer.parseInt(args[1]) : MayChu.CONG_MAC_DINH;
        try (Socket s = new Socket(host, cong);
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
             BufferedReader banPhim = new BufferedReader(new InputStreamReader(System.in))) {

            Thread nghe = new Thread(() -> {
                try {
                    String dong;
                    while ((dong = in.readLine()) != null) System.out.println(dong);
                } catch (IOException e) {
                    // socket đã đóng
                }
                System.out.println("Da ngat ket noi voi may chu.");
                System.exit(0); // luồng chính đang chờ bàn phím, không ngắt được bằng cách khác
            });
            nghe.setDaemon(true);
            nghe.start();

            System.out.print(HUONG_DAN);
            String dong;
            while ((dong = banPhim.readLine()) != null) {
                out.println(dong);
                if (dong.strip().equalsIgnoreCase("THOAT")) break;
            }
            nghe.join(2_000);
        } catch (ConnectException e) {
            System.err.println("Khong ket noi duoc may chu " + host + ":" + cong + ". May chu da bat chua?");
        } catch (IOException e) {
            System.err.println("Loi ket noi: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
