package net.romangr.heapdigger.engine.api.capability;

import net.romangr.heapdigger.engine.api.Cancel;
import net.romangr.heapdigger.engine.api.Capability;

/** Exact retained size of a set of objects (what would be freed if all of them were gone). */
public interface RetainedSetSize extends Capability {

    long retainedSize(long[] addresses, Cancel cancel);
}
