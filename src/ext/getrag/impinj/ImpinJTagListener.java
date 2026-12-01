package ext.getrag.impinj;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

import com.impinj.octanesdk.ImpinjReader;
import com.impinj.octanesdk.Tag;
import com.impinj.octanesdk.TagReport;
import com.impinj.octanesdk.TagReportListener;
import ext.getrag.thingworx.RFIDThing;
import ext.getrag.util.RFIDConstants;

public class ImpinJTagListener implements TagReportListener {
    private final Map<String, Long> lastSeen = new HashMap<>();
    private final Set<String> tags = new HashSet<>();
    private final Predicate<String> enqueue;
    private final LongSupplier clock;
    private final long absenceNanos;

    public ImpinJTagListener() {
        this(epc -> {
            RFIDThing thing = RFIDThing.getInstance();
            return thing != null && thing.enqueueTag(epc);
        });
    }

    public ImpinJTagListener(Predicate<String> enqueue) {
        this(enqueue, System::nanoTime, RFIDConstants.TagAbsenceMillis);
    }

    ImpinJTagListener(Predicate<String> enqueue, LongSupplier clock, long absenceMillis) {
        if (absenceMillis <= 0) {
            throw new IllegalArgumentException("Tag absence interval must be positive");
        }
        this.enqueue = enqueue;
        this.clock = clock;
        this.absenceNanos = TimeUnit.MILLISECONDS.toNanos(absenceMillis);
    }

    public synchronized Set<String> getTags() {
        return new HashSet<>(this.tags);
    }

    public synchronized void clearTags() {
        this.tags.clear(); // Collection windows must not reset event deduplication.
    }

    synchronized void acceptEpc(String rawEpc) {
        String epc = rawEpc.replaceAll("\\s+", "");
        if (epc.isEmpty()) {
            return;
        }
        long now = clock.getAsLong();
        // Expire absent tags on every report so the cache does not grow forever.
        lastSeen.entrySet().removeIf(entry -> now - entry.getValue() >= absenceNanos);
        tags.retainAll(lastSeen.keySet());
        tags.add(epc);
        Long previous = lastSeen.get(epc);
        if (previous != null) {
            lastSeen.put(epc, now);
        } else if (enqueue.test(epc)) {
            // A full queue must not suppress the next attempt.
            lastSeen.put(epc, now);
        }
    }

    @Override
    public void onTagReported(ImpinjReader reader, TagReport report) {
        for (Tag tag : report.getTags()) {
            if (tag != null && tag.getEpc() != null) {
                acceptEpc(tag.getEpc().toString());
            }
        }
    }
}
