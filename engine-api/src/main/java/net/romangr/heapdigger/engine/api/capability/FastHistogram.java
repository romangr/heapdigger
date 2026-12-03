package net.romangr.heapdigger.engine.api.capability;

import net.romangr.heapdigger.engine.api.Cancel;
import net.romangr.heapdigger.engine.api.Capability;

import java.util.List;

/** Native per-class histogram (count and shallow size per class). */
public interface FastHistogram extends Capability {

    List<Row> histogram(Cancel cancel);

    record Row(long classAddress, String className, long loaderAddress, long count, long shallow) {}
}
