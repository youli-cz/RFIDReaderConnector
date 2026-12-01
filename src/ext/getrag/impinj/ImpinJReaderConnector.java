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
	private boolean isStart = false;
	private ImpinJTagListener listener;
	private ImpinjReader reader;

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

		this.reader = null;
		this.listener = null;
		this.reader = new ImpinjReader();
		this.listener = new ImpinJTagListener();
	}

	public void connectAndStart() throws Exception {
		this.ids = RFIDConstants.AntennaIDs;
		if (!this.reader.isConnected()) {
			this.reader.connect(this.ip);
			if (this.reader.isConnected()) {
				Settings settings = this.reader.queryDefaultSettings();
				ReportConfig report = settings.getReport();
				report.setIncludeAntennaPortNumber(true);
				report.setMode(ReportMode.Individual);
				AntennaConfigGroup antennas = settings.getAntennas();
				antennas.disableAll();
				antennas.enableById(this.ids);
				short[] sArr = this.ids;
				for (short antennaID : sArr) {
					antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxRxSensitivity(true);
					antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxTxPower(true);
				}
				settings.setSearchMode(SearchMode.DualTarget);
				settings.setReaderMode(ReaderMode.AutoSetDenseReader);
				this.reader.setTagReportListener(this.listener);
				this.reader.applySettings(settings);
				this.reader.start();
				this.isStart = true;
			}
		}
	}

	public void connectAndStart(String ip, short[] antennaIDs) {
		try {
			if (!this.reader.isConnected()) {
				this.reader.connect(ip);
				if (this.reader.isConnected()) {
					Settings settings = this.reader.queryDefaultSettings();
					ReportConfig report = settings.getReport();
					report.setIncludeAntennaPortNumber(true);
					report.setMode(ReportMode.Individual);
					AntennaConfigGroup antennas = settings.getAntennas();
					antennas.disableAll();
					antennas.enableById(antennaIDs);
					for (short antennaID : antennaIDs) {
						antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxRxSensitivity(true);
						antennas.getAntenna(Short.valueOf(antennaID)).setIsMaxTxPower(true);
					}
					settings.setSearchMode(SearchMode.DualTarget);
					settings.setReaderMode(ReaderMode.AutoSetDenseReader);
					this.reader.setTagReportListener(this.listener);
					this.reader.applySettings(settings);
					this.reader.start();
					this.isStart = true;
				}
			}
		} catch (OctaneSdkException e) {
			e.printStackTrace();
		}
	}

	public void stopAndDisconnect() {
		try {
			ImpinjReader impinjReader = this.reader;
			if (impinjReader != null) {
				if (this.isStart) {
					impinjReader.removeTagReportListener();
					impinjReader.stop();
					this.isStart = false;
				}
				if (this.reader.isConnected()) {
					this.reader.disconnect();
				}
			}
		} catch (OctaneSdkException e) {
			e.printStackTrace();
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
		return this.isStart;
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
