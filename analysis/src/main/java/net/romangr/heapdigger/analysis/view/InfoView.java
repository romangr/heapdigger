package net.romangr.heapdigger.analysis.view;

import net.romangr.heapdigger.analysis.Heap;
import net.romangr.heapdigger.analysis.Limits;
import net.romangr.heapdigger.analysis.ObjRef;
import net.romangr.heapdigger.analysis.Redaction;
import net.romangr.heapdigger.analysis.Size;
import net.romangr.heapdigger.engine.api.Cancel;
import net.romangr.heapdigger.engine.api.Progress;
import net.romangr.heapdigger.engine.api.SnapshotInfo;

import java.time.Instant;
import java.util.List;

/** Overview of a snapshot: sizes, counts and the biggest retainers / classes at a glance. */
public final class InfoView {

    public record Result(String engine, String dump, long objects, long classes, Size usedHeap, int identifierSize,
                         Boolean compressedOops, String jvm, String created, long threads,
                         List<ObjRef> topRetainers, List<HistogramView.Row> topClasses) {}

    private InfoView() {}

    public static Result summary(Heap heap, Redaction redaction, Cancel cancel) {
        SnapshotInfo i = heap.snapshot().info();
        var top = DominatorView.children(heap, net.romangr.heapdigger.engine.api.Snapshot.ROOT, false, Limits.first(5), redaction, cancel);
        var classes = HistogramView.compute(heap, HistogramView.By.CLASS, null, HistogramView.Sort.SHALLOW,
                Limits.first(5), Progress.NONE, cancel);
        long threads = heap.snapshot().threads().count();
        return new Result(i.engine(), i.dump().toString(), i.objectCount(), i.classCount(), Size.of(i.usedHeap()),
                i.identifierSize(), i.compressedOops(), i.jvmInfo(),
                i.creationEpochMillis() > 0 ? Instant.ofEpochMilli(i.creationEpochMillis()).toString() : null,
                threads, top.rows().items(), classes.rows().items());
    }
}
