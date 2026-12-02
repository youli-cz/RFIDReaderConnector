package ext.getrag.impinj;

import java.util.HashSet;
import java.util.Set;

import com.impinj.octanesdk.AntennaConfigGroup;
import com.impinj.octanesdk.ImpinjReader;
import com.impinj.octanesdk.OctaneSdkException;
import com.impinj.octanesdk.ReaderMode;
import com.impinj.octanesdk.ReportConfig;
import com.impinj.octanesdk.ReportMode;
import com.impinj.octanesdk.SearchMode;
import com.impinj.octanesdk.Settings;

import ext.getrag.util.RFIDConstants;

public class ImpinJReaderConnector {
	private short[] ids;

	private String ip;
	private volatile boolean isStart = false;
	private ImpinJTagListener listener;
	private volatile ImpinjReader reader;
    // Accessed only under the connector lifecycle lock.
    private ImpinjReader pendingDisconnect;
    // Octane 1.20 disconnect does not terminate its message handler thread.
    private ImpinjReader reusableReader;

	public String getIp() {
		return this.ip;
	}

	public void setIp(String ip) {
		this.ip = ip;
	}

	public short[] getIds() {
		return this.ids;
	}

    public ImpinJReaderConnector() {
        this(new ImpinJTagListener());
    }

    public ImpinJReaderConnector(ImpinJTagListener listener) {
        this.listener = listener;
    }

    // An explicit start reconnects and reapplies configuration even if still connected.
    public synchronized void connectAndStart() throws Exception {
        startReader(this.ip, RFIDConstants.AntennaIDs);
    }

    public synchronized void connectAndStart(String ip, short[] antennaIDs) {
        try {
            startReader(ip, antennaIDs);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to start reader " + ip, e);
        }
    }

    ImpinjReader createReader() {
        return new ImpinjReader();
    }

    private void startReader(String address, short[] antennaIDs) throws Exception {
        if (address == null || address.trim().isEmpty()
                || antennaIDs == null || antennaIDs.length == 0) {
            throw new IllegalArgumentException("Reader address and antennas are required");
        }
        stopAndDisconnect();
        this.ip = address;
        this.ids = antennaIDs.clone();
        if (this.reusableReader == null) {
            this.reusableReader = createReader();
        }
        final ImpinjReader candidate = this.reusableReader;
        this.reader = candidate;
        candidate.setConnectionLostListener(source -> {
            if (this.reader == source) {
                this.isStart = false;
            }
        });
        candidate.setReaderStopListener((source, event) -> {
            if (this.reader == source) {
                this.isStart = false;
            }
        });
        try {
            candidate.connect(address);
            Settings settings = candidate.queryDefaultSettings();
            ReportConfig report = settings.getReport();
            report.setIncludeAntennaPortNumber(true);
            report.setMode(ReportMode.Individual);
            AntennaConfigGroup antennas = settings.getAntennas();
            antennas.disableAll();
            antennas.enableById(this.ids);
            for (short antennaID : this.ids) {
                antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxRxSensitivity(true);
                antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxTxPower(true);
            }
            settings.setSearchMode(SearchMode.DualTarget);
            settings.setReaderMode(ReaderMode.AutoSetDenseReader);
            candidate.setTagReportListener((source, tags) -> {
                if (this.reader == source) {
                    this.listener.onTagReported(source, tags);
                }
            });
            candidate.applySettings(settings);
            candidate.start();
            this.isStart = candidate.isConnected();
        } catch (Exception e) {
            try {
                stopAndDisconnect();
            } catch (RuntimeException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    public synchronized void stopAndDisconnect() {
        ImpinjReader previous = this.reader != null ? this.reader : this.pendingDisconnect;
        // Invalidate callbacks before making SDK calls. Do not clear event deduplication.
        this.reader = null;
        this.isStart = false;
        if (previous == null) {
            return;
        }
        this.pendingDisconnect = previous;
        Exception preparationFailure = null;
        try {
            previous.removeTagReportListener();
        } catch (RuntimeException e) {
            preparationFailure = e;
        }
        try {
            // The local started flag may be stale; stop any connected reader.
            if (previous.isConnected()) {
                previous.stop();
            }
        } catch (OctaneSdkException | RuntimeException e) {
            if (preparationFailure == null) {
                preparationFailure = e;
            } else {
                preparationFailure.addSuppressed(e);
            }
        } finally {
            try {
                // Attempt even if listener removal, connection check or stop failed.
                previous.disconnect();
                this.pendingDisconnect = null;
            } catch (RuntimeException e) {
                if (preparationFailure != null) {
                    e.addSuppressed(preparationFailure);
                }
                // Keep the old object for retry; never expose it as the active reader.
                throw new IllegalStateException("Unable to disconnect reader " + this.ip, e);
            }
        }
        if (preparationFailure != null) {
            org.slf4j.LoggerFactory.getLogger(ImpinJReaderConnector.class)
                    .warn("Reader stop encountered an error; connection disconnected: " + this.ip,
                            preparationFailure);
        }
    }

	public Set<String> getTagsOnce() {
		Set<String> tags = new HashSet<>();
		ImpinJTagListener impinJTagListener = this.listener;
		if (impinJTagListener != null) {
			impinJTagListener.clearTags();
			for (int i = 0; i < 10; i++) {
				tags.addAll(this.listener.getTags());
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		} else {
			this.listener = new ImpinJTagListener();
		}
		return tags;
	}

	public boolean isStart() {
		return this.isStart && isConnected();
	}

	public boolean isConnected() {
		ImpinjReader impinjReader = this.reader;
		if (impinjReader != null) {
			return impinjReader.isConnected();
		}
		return false;
	}

	public Set<String> getTagsFor1S() {
		Set<String> tags = new HashSet<>();
		ImpinJTagListener impinJTagListener = this.listener;

		if (impinJTagListener != null) {
			impinJTagListener.clearTags();
			for (int i = 0; i < 10; i++) {
				tags.addAll(this.listener.getTags());
				try {
					Thread.sleep(100);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		} else {
			this.listener = new ImpinJTagListener();
		}
		return tags;
	}

	public Set<String> getTags() {
		return this.listener.getTags();
	}

}
