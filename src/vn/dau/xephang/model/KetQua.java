package vn.dau.xephang.model;

// Kiểu kết quả dùng chung cho mọi phép nghiệp vụ (F01): thành công kèm giá trị, hoặc thất bại kèm lý do.
// sealed + record (Ch6), generic (Ch2): switch trên KetQua không cần default.
public sealed interface KetQua<T> permits KetQua.ThanhCong, KetQua.ThatBai {

    record ThanhCong<T>(T giaTri) implements KetQua<T> { }

    record ThatBai<T>(String lyDo) implements KetQua<T> {
        public ThatBai {
            if (lyDo == null || lyDo.isBlank())
                throw new IllegalArgumentException("thieu ly do that bai");
        }
    }

    static <T> KetQua<T> thanhCong(T giaTri) { return new ThanhCong<>(giaTri); }

    static <T> KetQua<T> thatBai(String lyDo) { return new ThatBai<>(lyDo); }
}
