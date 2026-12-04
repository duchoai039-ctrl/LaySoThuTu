package vn.dau.xephang.luutru;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;
import vn.dau.xephang.model.Ve;

// Lưu lịch sử phục vụ ra tệp CSV và nạp lại khi khởi động (luật chung: dữ liệu lưu bằng tệp).
// Mỗi dòng: so,loai,layLuc,daVang,quay,goiLuc; thời gian theo ISO-8601.
public final class LichSuCsv {

    static final String TIEU_DE = "so,loai,layLuc,daVang,quay,goiLuc";

    private final Path tep;

    public LichSuCsv(Path tep) { this.tep = tep; }

    // Tệp chưa có thì coi như lịch sử rỗng; dòng hỏng thì báo đúng số dòng, không bỏ qua im lặng.
    public List<LuotPhucVu> docTatCa() throws LuuTruException {
        List<LuotPhucVu> ds = new ArrayList<>();
        if (!Files.exists(tep)) return ds;
        try (BufferedReader in = Files.newBufferedReader(tep, StandardCharsets.UTF_8)) {
            String dong;
            int soDong = 0;
            while ((dong = in.readLine()) != null) {
                soDong++;
                if (soDong == 1 && dong.equals(TIEU_DE)) continue;
                if (dong.isBlank()) continue;
                ds.add(docDong(dong, soDong));
            }
        } catch (IOException e) {
            throw new LuuTruException("Khong doc duoc tep " + tep, e);
        }
        return ds;
    }

    // Ghi ra tệp tạm rồi đổi tên đè lên tệp cũ, để máy tắt giữa chừng không để lại tệp ghi dở.
    public void ghiTatCa(List<LuotPhucVu> ds) throws LuuTruException {
        Path tam = tep.resolveSibling(tep.getFileName() + ".tmp");
        try {
            if (tep.getParent() != null) Files.createDirectories(tep.getParent());
            try (BufferedWriter out = Files.newBufferedWriter(tam, StandardCharsets.UTF_8)) {
                out.write(TIEU_DE);
                out.newLine();
                for (LuotPhucVu l : ds) {
                    Ve v = l.ve();
                    out.write(v.so() + "," + v.loai() + "," + v.layLuc() + "," + v.daVang() + ","
                            + l.quay() + "," + l.goiLuc());
                    out.newLine();
                }
            }
            Files.move(tam, tep, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new LuuTruException("Khong ghi duoc tep " + tep, e);
        }
    }

    private static LuotPhucVu docDong(String dong, int soDong) throws LuuTruException {
        String[] p = dong.split(",", -1);
        if (p.length != 6) throw new LuuTruException("Dong " + soDong + " can 6 cot, co " + p.length + ": " + dong);
        try {
            Ve ve = new Ve(Integer.parseInt(p[0]), LoaiDichVu.valueOf(p[1]),
                    LocalDateTime.parse(p[2]), Boolean.parseBoolean(p[3]));
            return new LuotPhucVu(ve, p[4], LocalDateTime.parse(p[5]));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            // NumberFormatException và lỗi kiểm tra của record đều là IllegalArgumentException
            throw new LuuTruException("Dong " + soDong + " hong: " + dong, e);
        }
    }
}
