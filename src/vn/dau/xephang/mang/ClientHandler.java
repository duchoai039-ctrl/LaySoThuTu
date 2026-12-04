package vn.dau.xephang.mang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import vn.dau.xephang.model.KetQua;
import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.Ve;
import vn.dau.xephang.nghiepvu.GioCaoDiem;
import vn.dau.xephang.nghiepvu.HeThongXepHang;
import vn.dau.xephang.nghiepvu.ThongKe;

// Phục vụ một kết nối (F05–F08): đọc từng dòng lệnh, gọi tầng nghiệp vụ, trả một dòng.
// Kết nối nào đăng ký QUAY thì chính luồng này là luồng riêng của quầy đó.
final class ClientHandler implements Runnable {

    static final long CHO_GOI_MS = 3_000;
    static final String CAC_LENH = "LAY <loai> | QUAY <ten> <loai> | GOI | VANG | BANG | THONGKE | THOAT";

    private final Socket socket;
    private final MayChu mayChu;
    private final HeThongXepHang heThong;
    private String tenQuay; // chỉ luồng này đọc ghi

    ClientHandler(Socket socket, MayChu mayChu) {
        this.socket = socket;
        this.mayChu = mayChu;
        this.heThong = mayChu.heThong();
    }

    @Override
    public void run() {
        PrintWriter out = null;
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
            out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
            out.println("CHAO Lenh: " + CAC_LENH);
            mayChu.themNguoiNghe(out);
            heThong.phatLaiBang(); // khách vào sau vẫn thấy bảng hiện tại, đi cùng hàng phát nên không lẫn thứ tự
            String dong;
            while ((dong = in.readLine()) != null) {
                String traLoi = xuLy(dong);
                if (traLoi == null) {
                    out.println("TAM BIET");
                    break;
                }
                out.println(traLoi);
            }
        } catch (IOException e) {
            // khách ngắt đột ngột: dọn dẹp ở finally
        } finally {
            heThong.goQuay(tenQuay);
            mayChu.ketNoiDong(out);
        }
    }

    // Trả về dòng phản hồi, hoặc null khi khách xin THOAT.
    String xuLy(String dong) {
        String[] p = dong.strip().split("\\s+");
        String lenh = p[0].toUpperCase();
        return switch (lenh) {
            case "" -> "LOI Dong rong. Lenh: " + CAC_LENH;
            case "LAY" -> p.length != 2 ? "LOI Cu phap: LAY <loai>" : lay(p[1]);
            case "QUAY" -> p.length != 3 ? "LOI Cu phap: QUAY <ten> <loai>" : dangKy(p[1], p[2]);
            case "GOI" -> tenQuay == null ? "LOI Chua dang ky quay, gui QUAY <ten> <loai> truoc"
                    : traLoi(heThong.goiSo(tenQuay, CHO_GOI_MS), ve -> "GOI " + ve.ma() + " moi den quay " + tenQuay);
            case "VANG" -> tenQuay == null ? "LOI Chua dang ky quay"
                    : traLoi(heThong.baoVang(tenQuay), ve -> "OK " + ve.ma() + " vang, da dua ve cuoi hang");
            case "BANG" -> heThong.bang();
            case "THONGKE" -> ThongKe.tomTat(heThong.lichSu());
            case "THOAT" -> null;
            default -> "LOI Lenh khong ro: " + p[0] + ". Lenh: " + CAC_LENH;
        };
    }

    private String lay(String maLoai) {
        return switch (LoaiDichVu.tu(maLoai)) {
            case KetQua.ThatBai<LoaiDichVu> tb -> "LOI " + tb.lyDo();
            case KetQua.ThanhCong<LoaiDichVu> tc -> traLoi(heThong.layVe(tc.giaTri()), this::moTaVe);
        };
    }

    private String moTaVe(Ve ve) {
        String s = "VE " + ve.ma() + " lay luc " + ve.layLuc().toLocalTime().withNano(0);
        return GioCaoDiem.laCaoDiem(ve.layLuc().toLocalTime()) ? s + " | Dang gio cao diem, co the phai cho lau" : s;
    }

    private String dangKy(String ten, String maLoai) {
        if (tenQuay != null) return "LOI Ket noi nay da la quay " + tenQuay;
        return switch (LoaiDichVu.tu(maLoai)) {
            case KetQua.ThatBai<LoaiDichVu> tb -> "LOI " + tb.lyDo();
            case KetQua.ThanhCong<LoaiDichVu> tc -> traLoi(heThong.dangKyQuay(ten, tc.giaTri()), loai -> {
                tenQuay = ten;
                return "OK Quay " + ten + " phuc vu loai " + loai;
            });
        };
    }

    private static <T> String traLoi(KetQua<T> kq, Function<T, String> khiThanhCong) {
        return switch (kq) {
            case KetQua.ThanhCong<T> tc -> khiThanhCong.apply(tc.giaTri());
            case KetQua.ThatBai<T> tb -> "LOI " + tb.lyDo();
        };
    }
}
