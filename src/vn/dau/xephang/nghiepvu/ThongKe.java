package vn.dau.xephang.nghiepvu;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import vn.dau.xephang.model.LoaiDichVu;
import vn.dau.xephang.model.LuotPhucVu;

// Thống kê bằng Streams (F10, F11, F13) trên bản chụp lịch sử, không đụng tới dữ liệu đang chạy.
public final class ThongKe {

    private ThongKe() { }

    // F10: thời gian chờ trung bình (giây) theo loại dịch vụ.
    public static Map<LoaiDichVu, Double> choTrungBinhTheoLoai(List<LuotPhucVu> ds) {
        return ds.stream().collect(Collectors.groupingBy(l -> l.ve().loai(), TreeMap::new,
                Collectors.averagingDouble(l -> l.choDoi().toSeconds())));
    }

    // F11: số khách mỗi quầy đã phục vụ.
    public static Map<String, Long> soKhachTheoQuay(List<LuotPhucVu> ds) {
        return ds.stream().collect(Collectors.groupingBy(LuotPhucVu::quay, TreeMap::new, Collectors.counting()));
    }

    // F13: thời gian chờ trung bình (giây), tách giờ cao điểm (true) với giờ thường (false) theo giờ lấy số.
    public static Map<Boolean, Double> choTrungBinhTheoCaoDiem(List<LuotPhucVu> ds) {
        return ds.stream().collect(Collectors.groupingBy(
                l -> GioCaoDiem.laCaoDiem(l.ve().layLuc().toLocalTime()), TreeMap::new,
                Collectors.averagingDouble(l -> l.choDoi().toSeconds())));
    }

    public static String tomTat(List<LuotPhucVu> ds) {
        if (ds.isEmpty()) return "THONGKE chua co luot phuc vu nao";
        Map<Boolean, Double> caoDiem = choTrungBinhTheoCaoDiem(ds);
        return "THONGKE da phuc vu " + ds.size()
                + " | cho TB (giay) theo loai " + choTrungBinhTheoLoai(ds)
                + " | so khach theo quay " + soKhachTheoQuay(ds)
                + " | cho TB cao diem " + (caoDiem.containsKey(true) ? caoDiem.get(true) : "chua co")
                + ", gio thuong " + (caoDiem.containsKey(false) ? caoDiem.get(false) : "chua co");
    }
}
