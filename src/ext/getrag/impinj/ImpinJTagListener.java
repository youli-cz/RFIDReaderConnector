package ext.getrag.impinj;

import java.util.HashSet;
import java.util.Set;

import com.impinj.octanesdk.ImpinjReader;
import com.impinj.octanesdk.Tag;
import com.impinj.octanesdk.TagReport;
import com.impinj.octanesdk.TagReportListener;
import ext.getrag.thingworx.RFIDThing;

public class ImpinJTagListener implements TagReportListener{
	

	private Set<String> tags = new HashSet();

    public Set<String> getTags() {
        return this.tags;
    }

    public void clearTags() {
        this.tags.clear();
    }

    @Override // com.impinj.octane.TagReportListener
    public void onTagReported(ImpinjReader reader, TagReport report) {
        //this.tags = new HashSet();
        for (Tag t : report.getTags()) {
            //this.tags.add(t.getEpc().toString());
//            if (tag != null && tag.trim().length() > 0) {
			RFIDThing.getInstance().tagReceived(t.getEpc().toString().replaceAll("\\s*", ""));
//				this.impinjTags.addRow(entry);
//			}
            
            
        }
    }


}
