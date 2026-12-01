package ext.getrag.thingmagic;

import java.util.Set;

public class TMReaderConnector {
//	private Reader reader;
	private Set<String> tags;

	public TMReaderConnector() {
//		try {
//			this.reader = null;
//			this.tags = new HashSet();
//			try {
//				String com2 = RFIDConstants.COM;
//				if (com2 != null && com2.trim().length() > 0) {
//					System.out.println("com : tmr:///" + com2);
//					Reader create = Reader.create("tmr:///" + com2);
//					this.reader = create;
//					create.connect();
//					if (Reader.Region.UNSPEC == ((Reader.Region) this.reader.paramGet("/reader/region/id"))) {
//						Reader.Region[] supportedRegions = (Reader.Region[]) this.reader
//								.paramGet("/reader/region/supportedRegions");
//						if (supportedRegions.length >= 1) {
//							this.reader.paramSet("/reader/region/id", supportedRegions[0]);
//						} else {
//							throw new Exception("Reader doesn't support any regions");
//						}
//					}
//					if (this.reader.getClass().getName() == "com.thingmagic.SerialReader") {
//						this.reader.paramSet("/reader/metadata", EnumSet.of(TagReadData.TagMetadataFlag.ALL));
//					}
//					for (TagReadData tr : this.reader.read(500)) {
//						this.tags.add(tr.epcString());
//					}
//				}
//			} catch (Exception e) {
//				e.printStackTrace();
//			}
//		} finally {
//			this.reader.destroy();
//		}
	}

	public Set<String> getTags() {
		return this.tags;
	}

}
