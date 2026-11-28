package com.rdp.common.model;

/**
 * Định nghĩa các loại thao tác chuột trong gói tin {@code MOUSE_EVENT}.
 */
public enum MouseActionType {

    MOVE((byte) 0x01),
    PRESS((byte) 0x02),
    RELEASE((byte) 0x03),
    WHEEL((byte) 0x04);

    private final byte code;

    MouseActionType(byte code) {
        this.code = code;
    }

    public byte getCode() {
        return code;
    }

    public static MouseActionType fromByte(byte code) {
        for (MouseActionType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Mã MouseActionType không hợp lệ: " + code);
    }
}

