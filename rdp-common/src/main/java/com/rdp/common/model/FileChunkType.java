package com.rdp.common.model;

/**
 * Định nghĩa các giai đoạn phân mảnh của gói tin {@code FILE_TRANSFER} (0x0B).
 */
public enum FileChunkType {

    /**
     * Bắt đầu truyền file mới (chứa tên file và tổng dung lượng).
     */
    START((byte) 0x01),

    /**
     * Khối dữ liệu nhị phân của file (Chunk Data).
     */
    DATA((byte) 0x02),

    /**
     * Kết thúc quá trình truyền file (End of File).
     */
    EOF((byte) 0x03);

    private final byte code;

    FileChunkType(byte code) {
        this.code = code;
    }

    public byte getCode() {
        return code;
    }

    public static FileChunkType fromByte(byte code) {
        for (FileChunkType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Mã FileChunkType không hợp lệ: " + code);
    }
}

