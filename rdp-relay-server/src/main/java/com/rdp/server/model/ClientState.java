package com.rdp.server.model;

/**
 * Trạng thái hoạt động hiện tại của một Client đang kết nối tới Central Relay Server.
 */
public enum ClientState {

    IDLE("Đang rảnh"),
    CONTROLLING("Đang điều khiển"),
    BEING_CONTROLLED("Đang bị điều khiển");

    private final String displayText;

    ClientState(String displayText) {
        this.displayText = displayText;
    }

    public String getDisplayText() {
        return displayText;
    }

    @Override
    public String toString() {
        return displayText;
    }
}

