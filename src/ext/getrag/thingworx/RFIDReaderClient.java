package ext.getrag.thingworx;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.thingworx.communications.client.ClientConfigurator;
import com.thingworx.communications.client.ConnectedThingClient;
import com.thingworx.communications.client.things.VirtualThing;
import ext.getrag.util.RFIDConstants;

public class RFIDReaderClient extends ConnectedThingClient {
	
	private static Logger logger = LoggerFactory.getLogger(RFIDReaderClient.class);

	public RFIDReaderClient(ClientConfigurator config) throws Exception {
		super(config);
	}

	public static void main(String[] args) throws Exception {
		
		logger.info("bb");
		
		if (args.length < 3) {
			System.out.println("Required arguments not found!");
			System.out.println("URI AppKey ScanRate <StartSensor> <Number Of Sensors>");
			System.out.println("Example:");
			System.out.println("ws://localhost:80/Thingworx/WS xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx 1000 1 10");
			return;
		}
		
		String appKey = args[1];
		String ip = args[2];
		// Set the required configuration information
        ClientConfigurator config = new ClientConfigurator();
        config.setUri(args[0]);
        config.setReconnectInterval(15);
        
        config.setSecurityClaims(new SamplePasswordCallback(appKey));
		
        config.setName("ImpinJGateway_" + ip);
//        config.setAsSDKType();
        config.ignoreSSLErrors(true);
		
		int scanRate = RFIDConstants.ScanRate;

		// Create the client passing in the configuration from above
		RFIDReaderClient client = new RFIDReaderClient(config);



		try {
			if(ip != null && ip.trim().length() > 0) {
				RFIDThing rfidThing = new RFIDThing("LabelBinding_" + ip, "LabelBinding_" + ip, "LabelBinding_" + ip, ip, client);
				RFIDThing.setInstance(rfidThing);
				client.bindThing(rfidThing);
				// Start the client
				client.start();
				System.out.println("start thing");
			}else {
				System.out.println("bind thing failed: no ip " + ip);
				
			}
			
		} catch (Exception eStart) {
			System.out.println("Initial Start Failed : " + eStart.getMessage());
		}

		// As long as the client has not been shutdown, continue
		while (!client.isShutdown()) {
			// Only process the Virtual Things if the client is connected
			if (client.isConnected()) {
				// Loop over all the Virtual Things and process them
				for (VirtualThing thing : client.getThings().values()) {
					try {
						thing.processScanRequest();
					} catch (Exception eProcessing) {
						System.out.println("Error Processing Scan Request for [" + thing.getName() + "] : "
								+ eProcessing.getMessage());
					}
				}
			}
			// Suspend processing at the scan rate interval
			Thread.sleep(scanRate);
		}
	}

}
