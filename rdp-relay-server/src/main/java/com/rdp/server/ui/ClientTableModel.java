package com.rdp.server.ui;

import com.rdp.server.core.ClientHandler;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Model dữ liệu JavaFX cho Bảng 1: Danh sách Client đang Online trên Dashboard.
 */
public class ClientTableModel {

    private final StringProperty clientId;
    private final StringProperty remoteAddress;
    private final StringProperty state;
    private final StringProperty connectedTime;

    public ClientTableModel(ClientHandler handler) {
        this.clientId = new SimpleStringProperty(handler.getClientId());
        this.remoteAddress = new SimpleStringProperty(handler.getRemoteAddress());
        this.state = new SimpleStringProperty(handler.getState().getDisplayText());
        this.connectedTime = new SimpleStringProperty(handler.getFormattedConnectedTime());
    }

    public String getClientId() {
        return clientId.get();
    }

    public StringProperty clientIdProperty() {
        return clientId;
    }

    public String getRemoteAddress() {
        return remoteAddress.get();
    }

    public StringProperty remoteAddressProperty() {
        return remoteAddress;
    }

    public String getState() {
        return state.get();
    }

    public void setState(String value) {
        this.state.set(value);
    }

    public StringProperty stateProperty() {
        return state;
    }

    public String getConnectedTime() {
        return connectedTime.get();
    }

    public StringProperty connectedTimeProperty() {
        return connectedTime;
    }
}

