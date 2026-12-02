package ext.getrag.thingworx;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import ext.getrag.impinj.ImpinJTagListener;

import org.joda.time.DateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.thingworx.communications.client.ConnectedThingClient;
import com.thingworx.communications.client.things.VirtualThing;
import com.thingworx.metadata.FieldDefinition;
import com.thingworx.metadata.annotations.ThingworxEventDefinition;
import com.thingworx.metadata.annotations.ThingworxEventDefinitions;
import com.thingworx.metadata.annotations.ThingworxPropertyDefinition;
import com.thingworx.metadata.annotations.ThingworxPropertyDefinitions;
import com.thingworx.metadata.annotations.ThingworxServiceDefinition;
import com.thingworx.metadata.annotations.ThingworxServiceResult;
import com.thingworx.metadata.collections.FieldDefinitionCollection;
import com.thingworx.types.BaseTypes;
import com.thingworx.types.InfoTable;
import com.thingworx.types.collections.ValueCollection;


import ext.getrag.impinj.ImpinJReaderConnector;
import ext.getrag.thingmagic.TMReaderConnector;

@ThingworxPropertyDefinitions(properties = { @ThingworxPropertyDefinition(aspects = {
		"isReadOnly:true" }, baseType = "BOOLEAN", category = "Status", description = "is Impinj connected", name = "isImpinjConnected"),
		@ThingworxPropertyDefinition(aspects = {
				"isReadOnly:true" }, baseType = "BOOLEAN", category = "Status", description = "is Impinj started", name = "isImpinjStarted") })
@ThingworxEventDefinitions(events = {
		@ThingworxEventDefinition(category = "RFID", dataShape = "RFIDTags", description = "ImpinJ Reader Receive Tags", isInvocable = true, isPropertyEvent = false, name = "ImpinJTagsReceive") })
public class RFIDThing extends VirtualThing implements Runnable {
	private ImpinJReaderConnector impinjConnector;
    private final AtomicLong rejectedTags = new AtomicLong();
    private final BlockingQueue<String> pendingTags = new ArrayBlockingQueue<>(1024);

	/* renamed from: ip */
	private String ip;
	private Thread _shutdownThread = null;
	private Set<String> checkSameSet = new HashSet();
	private InfoTable impinjTags = new InfoTable(getDataShapeDefinition("RFIDTags"));

	private static RFIDThing thingInstance = null;
	
	private static Logger logger = LoggerFactory.getLogger(RFIDThing.class);
	
	public static RFIDThing getInstance() {
		return thingInstance;
	}

	public static void setInstance(RFIDThing thing) {
		thingInstance = thing;
	}

	public RFIDThing(String name, String description, String identifier, String ip, ConnectedThingClient client)
			throws Exception {
		super(name, description, identifier, client);
		this.impinjConnector = null;
		this.ip = ip;
		
		FieldDefinitionCollection impinjRFIDFields = new FieldDefinitionCollection();
		impinjRFIDFields.addFieldDefinition(new FieldDefinition("EPC", BaseTypes.STRING));
		impinjRFIDFields.addFieldDefinition(new FieldDefinition("IP", BaseTypes.STRING));
		defineDataShapeDefinition("RFIDTags", impinjRFIDFields);
		logger.info("Begin to new Infotable ImpinJTags-----------------");
		
		try {
			ImpinJReaderConnector impinJReaderConnector = new ImpinJReaderConnector(new ImpinJTagListener(this::enqueueTag));
			impinJReaderConnector.setIp(ip);
			this.impinjConnector = impinJReaderConnector;
			
//			if (!this.impinjConnector.isConnected()) {
//				this.impinjConnector.connectAndStart();
//				System.out.println("Auto connect impinj gateway ip[" + ip + "]");
//			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		logger.info("after connection-----------------");
		super.initializeFromAnnotations();
	}

	@Override // com.thingworx.communications.client.things.VirtualThing
	public void synchronizeState() {
		super.synchronizeState();
		super.syncProperties();
	}

	@Override // com.thingworx.communications.client.things.VirtualThing
	public void processScanRequest() throws Exception {
		super.processScanRequest();
		scanDevice();
	}

	public void scanDevice() throws Exception {
		// System.out.println("----------------\u5f00\u59cb\u8bfb\u5199\u6216\u91cd\u65b0\u8fde\u63a5-----------------");
		try {
			ImpinJReaderConnector impinJReaderConnector = this.impinjConnector;
			if (impinJReaderConnector != null) {

				if (!this.impinjConnector.isConnected() || !this.impinjConnector.isStart()) {
//					this.impinjConnector.setIp(this.ip);
//					if (!this.impinjConnector.isConnected()) {
//						this.impinjConnector.connectAndStart();
//						System.out.println("Auto connect impinj gateway ip[" + this.ip + "]");
//					}
					logger.info("感应门未连接，等待牵引车拣料：" + this.ip);
					super.setProperty("isImpinjConnected", Boolean.valueOf(impinJReaderConnector.isConnected()));
					super.setProperty("isImpinjStarted", Boolean.valueOf(this.impinjConnector.isStart()));

				} else {
					logger.info("感应门已连接，等待牵引车出库：" + this.ip);
					super.setProperty("isImpinjConnected", Boolean.valueOf(impinJReaderConnector.isConnected()));
					super.setProperty("isImpinjStarted", Boolean.valueOf(this.impinjConnector.isStart()));
//					super.setProperty("isImpinjConnected", true);
//					super.setProperty("isImpinjStarted", true);
//					Set<String> tags = this.impinjConnector.getTagsFor1S();
//					System.out.println("Reader[" + this.ip + "] tags : " + tags);
//					this.impinjTags.removeAllRows();
//					for (String tag : tags) {
//						if (tag != null && tag.trim().length() > 0) {
//							ValueCollection entry = new ValueCollection();
//							entry.SetStringValue("EPC", tag.replaceAll("\\s*", ""));
//							entry.SetStringValue("IP", this.ip);
//							this.impinjTags.addRow(entry);
//						}
//					}
//					if (tags != null && !tags.isEmpty() && !tags.equals(this.checkSameSet)) {
//						this.checkSameSet = tags;
//						ValueCollection eventInfo = new ValueCollection();
//						eventInfo.put("EPC", new StringPrimitive(tags.toString()));
//						eventInfo.put("IP", new StringPrimitive(this.ip));
//						super.queueEvent("ImpinJTagsReceive", DateTime.now(), eventInfo);
//					}
//					tags.clear();
				}
			} else {
//				ImpinJReaderConnector impinJReaderConnector2 = new ImpinJReaderConnector();
//				this.impinjConnector = impinJReaderConnector2;
//				impinJReaderConnector2.setIp(this.ip);
//				if (!this.impinjConnector.isConnected()) {
//					this.impinjConnector.connectAndStart();
//					System.out.println("Auto connect impinj gateway ip[" + this.ip + "]");
//				}
				impinJReaderConnector = new ImpinJReaderConnector(new ImpinJTagListener(this::enqueueTag));
				impinJReaderConnector.setIp(ip);
                this.impinjConnector = impinJReaderConnector;
			}
		} catch (Exception e) {
			logger.info("failed:" + e.getMessage());
			e.printStackTrace();
		}
        drainTagEvents();
		super.updateSubscribedProperties(15000);
		super.updateSubscribedEvents(60000);
	}

    // Called by the reader callback: no network operations here.
    public boolean enqueueTag(String epc) {
        boolean accepted = pendingTags.offer(epc);
        if (!accepted) {
            rejectedTags.incrementAndGet();
        } else {
            logger.debug("RFID tag accepted into local queue: IP={}, EPC={}", this.ip, epc);
        }
        return accepted;
    }

    public void tagReceived(String epc) {
        enqueueTag(epc);
    }

    private synchronized void drainTagEvents() {
        long rejected = rejectedTags.getAndSet(0);
        if (rejected > 0) {
            logger.warn("RFID event queue full: {} reports rejected; retry on next observation", rejected);
        }
        for (int i = 0; i < 100; i++) {
            String epc = pendingTags.peek();
            if (epc == null) {
                return;
            }
            try {
                ValueCollection eventInfo = new ValueCollection();
                eventInfo.SetStringValue("EPC", epc);
                eventInfo.SetStringValue("IP", this.ip);
                this.queueEvent("ImpinJTagsReceive", DateTime.now(), eventInfo);
                pendingTags.poll();
                logger.info("感应到标签，事件已加入ThingWorx队列: IP={}, EPC={}", this.ip, epc);
            } catch (Exception e) {
                logger.error("Unable to queue RFID event for " + epc, e);
                return; // Retain the head for the next scan.
            }
        }
    }

	@ThingworxServiceResult(baseType = "STRING", description = "Result", name = "result")
	@ThingworxServiceDefinition(description = "Connect And Start ImpinJ Reader", name = "ConnectAndStartImpinJReader")
	public String ConnectAndStartImpinJReader() {
		try {
			ImpinJReaderConnector impinJReaderConnector = this.impinjConnector;
			if (impinJReaderConnector == null) {
				return "连接为空!";
			}
			this.impinjConnector.connectAndStart();
			logger.info("连接感应门成功:" + this.ip);
			return "成功!";
		} catch (Exception e) {
			e.printStackTrace();
			return "失败!";
		}
	}

	@ThingworxServiceResult(baseType = "STRING", description = "Result", name = "result")
	@ThingworxServiceDefinition(description = "Close ImpinJ Reader", name = "CloseImpinJReader")
	public String CloseImpinJReader() throws Exception {
		try {
			ImpinJReaderConnector impinJReaderConnector = this.impinjConnector;
			if (impinJReaderConnector == null) {
				return "未获取到连接";
			}
			impinJReaderConnector.stopAndDisconnect();
			logger.info("关闭感应门成功:" + this.ip);
			return "成功!";
		} catch (Exception e) {
			e.printStackTrace();
			return "失败!";
		}
	}

	@ThingworxServiceResult(aspects = {
			"dataShape:RFIDTags" }, baseType = "INFOTABLE", description = "Result", name = "result")
	@ThingworxServiceDefinition(description = "Get ImpinJ Reader Receive Tags", name = "GetImpinJTags")
	public InfoTable GetImpinJTags() throws Exception {
		if (!this.impinjConnector.isConnected()) {
			throw new Exception("ImpinJ Reader on IP[" + this.impinjConnector.getIp() + "] is not connected!!!!");
		} else if (this.impinjConnector.isStart()) {
			return this.impinjTags;
		} else {
			throw new Exception("ImpinJ Reader on IP[" + this.impinjConnector.getIp() + "] is not started!!!!");
		}
	}

	@ThingworxServiceResult(aspects = {
			"dataShape:RFIDTags" }, baseType = "INFOTABLE", description = "Result", name = "result")
	@ThingworxServiceDefinition(description = "Get ThingMagic Reader Receive Tags", name = "GetThingMagicReaderTags")
	public InfoTable GetThingMagicReaderTags() throws Exception {
		InfoTable tmTags = new InfoTable(getDataShapeDefinition("RFIDTags"));
		Set<String> tags = new TMReaderConnector().getTags();
		System.out.println("tags from ThingMagic Reader : " + tags);
		for (String tag : tags) {
			if (tag != null && tag.trim().length() > 0) {
				ValueCollection entry = new ValueCollection();
				entry.SetStringValue("EPC", tag.replaceAll("\\s*", ""));
				tmTags.addRow(entry);
			}
		}
		return tmTags;
	}

	@ThingworxServiceResult(baseType = "STRING", description = "", name = "result")
	@ThingworxServiceDefinition(description = "Shutdown the client", name = "Shutdown")
	public synchronized String Shutdown() throws Exception {
		if (this._shutdownThread == null) {
			Thread thread = new Thread(this);
			this._shutdownThread = thread;
			thread.start();
		}
		this.impinjConnector.stopAndDisconnect();
		return "成功!";
	}

	@Override // java.lang.Runnable
	public void run() {
		try {
			Thread.sleep(1000);
			getClient().shutdown();
		} catch (Exception e) {
		}
	}

}
