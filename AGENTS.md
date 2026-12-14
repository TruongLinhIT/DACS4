# PROJECT RULES: VKU Remote Desktop (Central Relay Server)

## 1. Tech Stack & Environment
- **Language**: Java 21 (Use Virtual Threads `Executors.newVirtualThreadPerTaskExecutor()` and `Thread.ofVirtual()` for server/network concurrency).
- **Build Tool**: Maven Multi-Module (`rdp-common`, `rdp-relay-server`, `rdp-client-agent`) with UTF-8 encoding.
- **GUI Framework**: JavaFX 21 (`javafx-controls`, `javafx-fxml`, `javafx-swing`). **DO NOT** use Swing (`JFrame`/`JPanel`) for UI windows; **ONLY** use `java.awt.Robot`, `java.awt.Toolkit`, and `java.awt.image.BufferedImage` for screen capture and mouse/keyboard injection.
- **Networking**: Pure Java TCP Sockets (`ServerSocket`, `Socket`, `DataInputStream`, `DataOutputStream` wrapped in `BufferedInputStream`/`BufferedOutputStream`). Always set `socket.setTcpNoDelay(true)` and `socket.setKeepAlive(true)`.

---

## 2. Module & Package Architecture
1. **`rdp-common`** (Pure Core Java only - NO external or JavaFX dependencies):
   - `com.rdp.common.protocol`:
     - `PacketType`: Enum defining packet type codes (`0x01` to `0x0E`: `REGISTER_REQ`, `REGISTER_RES`, `CONNECT_REQ`, `CONNECT_RES`, `SCREEN_FRAME`, `MOUSE_EVENT`, `KEY_EVENT`, `DISCONNECT`, `CHAT_MESSAGE`, `CLIPBOARD_SYNC`, `FILE_TRANSFER`, `SESSION_PERMISSION`, `SYSTEM_INFO_REQ`, `SYSTEM_INFO_RES`).
     - `Packet`: Immutable framed packet (`HEADER_SIZE = 5`, `MAX_PAYLOAD_SIZE = 16 MB`).
     - `PacketReader`: Reads 1-byte type + 4-byte length + `readFully(payload)`.
     - `PacketWriter`: Thread-safe (`synchronized`) writer to `DataOutputStream`.
     - `ProtocolConstants`: Default host `127.0.0.1`, port `9000`, 6-digit Client ID, 4-digit Password.
   - `com.rdp.common.model`: Binary-serializable payload classes (`RegisterRequestPayload`, `RegisterResponsePayload`, `ConnectRequestPayload`, `ConnectResponsePayload`, `ScreenFramePayload`, `MouseEventPayload`, `MouseActionType`, `KeyEventPayload`, `KeyActionType`, `DisconnectPayload`, `ChatMessagePayload`, `ClipboardPayload`, `FileChunkType`, `FileTransferPayload`, `SessionPermissionPayload`, `DiskDriveInfo`, `SystemInfoResponsePayload`).
2. **`rdp-relay-server`** (Depends on `rdp-common` + JavaFX 21):
   - `com.rdp.server.ServerLauncher`: Entry point supporting GUI mode (default) and headless console mode (`--nogui [--port=9000]`) for Linux VPS deployment.
   - `com.rdp.server.core`: `RelayServer`, `ClientHandler`, `RelayServerListener`.
   - `com.rdp.server.model`: `ClientState` (`IDLE`, `CONTROLLING`, `BEING_CONTROLLED`), `RelaySession`.
   - `com.rdp.server.ui`: `ServerDashboardApp`, `ClientTableModel`, `SessionTableModel`, and stylesheet `/com/rdp/server/ui/dashboard.css`.
3. **`rdp-client-agent`** (Unified Host & Controller Agent, depends on `rdp-common` + JavaFX 21):
   - `com.rdp.client`: `ClientLauncher` (non-Application entry point) and `ClientApp`.
   - `com.rdp.client.network`: `RelayNetworkClient`, `RelayClientListener`.
   - `com.rdp.client.host`: `ScreenCaptureTask` (daemon screen capture thread), `HostInputExecutor` (`java.awt.Robot` mouse/key executor), `HostSystemInfoCollector` (hardware/OS diagnostics collector).
   - `com.rdp.client.util`: `RecentPartnerStore` (persists recent 6-digit partner IDs in `~/.rdp_recent_partners.txt`).
   - `com.rdp.client.ui`: `MainStage` (2-card main dashboard), `HostConsentDialogStage` (15s countdown consent dialog), `HostOverlayStage` (bottom-right floating overlay when being controlled), `RemoteSessionStage` (remote viewer & input capture window), `RemoteSystemInfoStage` (remote hardware/OS/disk report dialog), and stylesheet `/com/rdp/client/ui/client.css`.

---

## 3. Strict Architecture & Threading Laws
- **Packet Framing**: Every TCP message MUST strictly follow `[1 byte: PacketType] + [4 bytes: Payload Length (int)] + [N bytes: Payload]`. Always use `readFully()` when reading payload bytes.
- **Zero-Parsing Relay**: `rdp-relay-server` (`ClientHandler`) must **NOT** decode or deserialize `SCREEN_FRAME`, `MOUSE_EVENT`, or `KEY_EVENT` payloads. It only reads the 5-byte header + raw `byte[]` payload from the sender's `InputStream` and forwards the raw bytes directly to the paired partner's `OutputStream`, while accumulating transferred bytes in `RelaySession`.
- **Thread-Safe Socket Writing**: Multiple threads may send packets over the same Socket concurrently. `PacketWriter.writePacket()` MUST remain `synchronized` on its internal lock (`writeLock`).
- **JavaFX UI Thread Safety**:
  - **NEVER** update JavaFX UI components (`ImageView`, `TableView`, `ObservableList`, `Label`, `Stage`) directly from a network or background thread. **ALWAYS** wrap UI updates inside `Platform.runLater(() -> ...)`.
  - When receiving `SCREEN_FRAME` on the Controller, decode the `byte[]` JPEG into `javafx.scene.image.Image` on the background network thread *first*, and only call `Platform.runLater()` to set the decoded image onto the `ImageView`.
  - Throttle high-frequency updates (e.g., server bandwidth table updates at ~120ms, mouse move events at ~16ms / 60Hz) to avoid flooding the JavaFX Application Thread or network socket.
- **AWT & JavaFX Interoperability**:
  - Any entry point using `java.awt.Robot` alongside JavaFX (`ClientLauncher`, `ClientApp`) MUST set `System.setProperty("java.awt.headless", "false");` as the first line in `main()`.
  - In `ScreenCaptureTask`, always convert screenshots from `Robot.createScreenCapture()` to `BufferedImage.TYPE_INT_RGB` (stripping any alpha channel) and configure compression via `jpegWriter.getDefaultWriteParam()` (`MODE_EXPLICIT`, quality `0.6f`). Never call `setOptimizeHuffmanTables(true)` on a standalone `new JPEGImageWriteParam(null)`.
  - Preserve the Input Control / View-Only toggle (`inputControlToggle`) in `RemoteSessionStage` so developers can test both Host and Controller on a single computer without causing a physical mouse cursor feedback loop.

---

## 4. Coding Standards & Commands
- **No Placeholders**: Never leave `// TODO` or `// Implement later` comments. Always write complete, compilable, production-ready code.
- **Language & Comments**: Keep UI labels, logs, and Javadoc comments in clear Vietnamese consistent with the existing codebase.
- **MANDATORY Self-Verification Loop (CRITICAL)**:
  - After creating or modifying ANY `.java`, `.css`, or `pom.xml` file, you **MUST AUTOMATICALLY execute** `mvn clean compile` in the terminal BEFORE reporting back to the user.
  - Do **NOT** ask the user to run the build command for you.
  - If `mvn clean compile` fails with any compilation, syntax, or missing import errors, you **MUST** read the terminal error output, fix the code immediately, and re-run `mvn clean compile` until the terminal outputs `BUILD SUCCESS`. Only finish your response once the build succeeds.
- **Reference Run Commands**:
  - Compile entire project: `mvn clean compile`
  - Run Relay Server (JavaFX Dashboard): `mvn -pl rdp-relay-server javafx:run`
  - Run Relay Server (Headless Console for VPS): `java -cp "rdp-relay-server/target/classes;rdp-common/target/classes" com.rdp.server.ServerLauncher --nogui --port=9000`
  - Run Client Agent (Host / Controller): `mvn -pl rdp-client-agent javafx:run`


ssh root@180.93.196.133


ufw allow 22/tcp
ufw allow 9000/tcp
ufw --force enable
ufw status

git clone https://github.com/TruongLinhIT/DACS4.git
cd DACS4
mvn clean compile -DskipTests

tmux new -s rdp-server
java -cp "rdp-relay-server/target/classes:rdp-common/target/classes" com.rdp.server.ServerLauncher --nogui --port=9000


tmux attach -t rdp-server