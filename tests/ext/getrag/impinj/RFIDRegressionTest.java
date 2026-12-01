package ext.getrag.impinj;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import com.impinj.octanesdk.ImpinjReader;
import com.impinj.octanesdk.OctaneSdkException;
import com.impinj.octanesdk.Settings;

// Standalone regression checks; no reader or ThingWorx server required.
public class RFIDRegressionTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        AtomicLong time = new AtomicLong();
        List<String> events = new ArrayList<>();
        boolean[] accepting = {true};
        ImpinJTagListener listener = new ImpinJTagListener(epc -> {
            if (!accepting[0]) return false;
            events.add(epc);
            return true;
        }, time::get, 3000);
        listener.acceptEpc("AB CD");
        for (int i = 1; i <= 10; i++) {
            time.set(i * 1000000000L);
            listener.acceptEpc("ABCD");
        }
        check(events.size() == 1, "Continuous presence must trigger only once");
        check(events.get(0).equals("ABCD"), "Normalize EPC whitespace");
        listener.clearTags();
        listener.acceptEpc("ABCD");
        check(events.size() == 1, "Collection reset must preserve deduplication");
        time.addAndGet(3000000000L);
        listener.acceptEpc("ABCD");
        check(events.size() == 2, "Re-entry after absence must trigger");
        accepting[0] = false;
        listener.acceptEpc("OTHER");
        accepting[0] = true;
        listener.acceptEpc("OTHER");
        check(events.size() == 3, "Rejected enqueue must be retried");
        listener.getTags().clear();
        check(!listener.getTags().isEmpty(), "Return a defensive snapshot");

        TestConnector connector = new TestConnector(listener);
        connector.setIp("test-reader");
        connector.connectAndStart();
        FakeReader first = connector.latest;
        check(connector.isStart(), "Start must publish running state");
        first.failStop = true;
        connector.connectAndStart();
        check(first.disconnected, "Disconnect even when stop throws");
        check(first.getTagReportListener() == null, "Detach stale callback");
        check(connector.latest != first && connector.isStart(),
                "Explicit start must recover an already connected reader");
        connector.stopAndDisconnect();
        check(!connector.isStart() && !connector.isConnected(), "Clear stopped state");
        connector.stopAndDisconnect();
        connector.connectAndStart();
        FakeReader removalFailure = connector.latest;
        removalFailure.failRemoval = true;
        connector.stopAndDisconnect();
        check(removalFailure.disconnected, "Listener removal failure must not prevent disconnect");

        connector.connectAndStart();
        FakeReader disconnectFailure = connector.latest;
        disconnectFailure.failDisconnect = true;
        try {
            connector.stopAndDisconnect();
            throw new AssertionError("Disconnect failure must be reported");
        } catch (IllegalStateException expected) {
            check(!connector.isStart() && !connector.isConnected(),
                    "Failed disconnect must invalidate active reader");
        }
        connector.connectAndStart();
        check(disconnectFailure.disconnected, "Retry pending disconnect before reconnecting");
        connector.stopAndDisconnect();
        connector.failNextStart = true;
        try {
            connector.connectAndStart();
            throw new AssertionError("Start failure must propagate");
        } catch (OctaneSdkException expected) {
            check(connector.latest.disconnected && !connector.isStart(),
                    "Failed startup must clean up connection and state");
        }
        connector.failNextDisconnect = true;
        try {
            connector.connectAndStart();
            throw new AssertionError("Start failure must propagate despite cleanup failure");
        } catch (OctaneSdkException expected) {
            check(expected.getSuppressed().length == 1,
                    "Preserve startup error and attach cleanup error");
        }
        connector.stopAndDisconnect();
        System.out.println("RFID regression checks passed");
    }

    static class TestConnector extends ImpinJReaderConnector {
        FakeReader latest;
        boolean failNextStart;
        boolean failNextDisconnect;
        TestConnector(ImpinJTagListener listener) { super(listener); }
        @Override ImpinjReader createReader() {
            latest = new FakeReader();
            latest.failStart = failNextStart;
            latest.failDisconnect = failNextDisconnect;
            return latest;
        }
    }

    static class FakeReader extends ImpinjReader {
        boolean connected, disconnected, failStop, failStart, failRemoval, failDisconnect;
        @Override public void connect(String address) { connected = true; }
        @Override public boolean isConnected() { return connected; }
        @Override public Settings queryDefaultSettings() {
            Settings settings = super.queryDefaultSettings();
            ArrayList<com.impinj.octanesdk.AntennaConfig> antennas = new ArrayList<>();
            for (short id = 1; id <= 4; id++) {
                antennas.add(new com.impinj.octanesdk.AntennaConfig(id));
            }
            settings.getAntennas().setAntennaConfigs(antennas);
            return settings;
        }
        @Override public void applySettings(Settings settings) { }
        @Override public void start() throws OctaneSdkException {
            if (failStart) throw new TestException();
        }
        @Override public void stop() throws OctaneSdkException {
            if (failStop) throw new TestException();
        }
        @Override public void removeTagReportListener() {
            if (failRemoval) {
                failRemoval = false;
                throw new IllegalStateException("Simulated listener removal failure");
            }
            super.removeTagReportListener();
        }
        @Override public void disconnect() {
            if (failDisconnect) {
                failDisconnect = false;
                throw new IllegalStateException("Simulated disconnect failure");
            }
            connected = false;
            disconnected = true;
        }
    }

    static class TestException extends OctaneSdkException {
        TestException() { super("Simulated SDK failure"); }
    }
}
