package com.rdp.common.model;

/**
 * Định nghĩa các loại thao tác bàn phím trong gói tin {@code KEY_EVENT}.
 */
public enum KeyActionType {

    PRESS((byte) 0x01),
    RELEASE((byte) 0x02);

    private final byte code;

    KeyActionType(byte code) {
        this.code = code;
    }

    public byte getCode() {
        return code;
    }

    public static KeyActionType fromByte(byte code) {
        for (KeyActionType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Mã KeyActionType không hợp lệ: " + code);
    }
}

