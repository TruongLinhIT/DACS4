package com.rdp.server.ui;

import com.rdp.server.model.RelaySession;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Model dữ liệu JavaFX cho Bảng 2: Các phiên ghép cặp hoạt động trên Dashboard.
 */
public class SessionTableModel {

    private final StringProperty sessionId;
    private final StringProperty controllerId;
    private final StringProperty hostId;
    private final StringProperty startTime;
    private final StringProperty formattedTraffic;
    private final LongProperty rawBytes;

    public SessionTableModel(RelaySession session) {
        this.sessionId = new SimpleStringProperty(session.getSessionId());
        this.controllerId = new SimpleStringProperty(session.getControllerId());
        this.hostId = new SimpleStringProperty(session.getHostId());
        this.startTime = new SimpleStringProperty(session.getFormattedStartTime());
        this.formattedTraffic = new SimpleStringProperty(session.getFormattedTraffic());
        this.rawBytes = new SimpleLongProperty(session.getTotalRelayedBytes());
    }

    public void updateTraffic(long bytes) {
        this.rawBytes.set(bytes);
        this.formattedTraffic.set(RelaySession.formatBytes(bytes));
    }

    public String getSessionId() {
        return sessionId.get();
    }

    public StringProperty sessionIdProperty() {
        return sessionId;
    }

    public String getControllerId() {
        return controllerId.get();
    }

    public StringProperty controllerIdProperty() {
        return controllerId;
    }

    public String getHostId() {
        return hostId.get();
    }

    public StringProperty hostIdProperty() {
        return hostId;
    }

    public String getStartTime() {
        return startTime.get();
    }

    public StringProperty startTimeProperty() {
        return startTime;
    }

    public String getFormattedTraffic() {
        return formattedTraffic.get();
    }

    public StringProperty formattedTrafficProperty() {
        return formattedTraffic;
    }

    public long getRawBytes() {
        return rawBytes.get();
    }

    public LongProperty rawBytesProperty() {
        return rawBytes;
    }
}

