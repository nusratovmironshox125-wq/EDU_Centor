package uz.educentor.media.progress.buffer;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Collects the 10-second player reports (BR-11) until the minute flush writes them to the database.
 */
public interface ProgressBuffer {

    /** Stores the report, marks the minute as watched and the entry as waiting for the flush. */
    void record(ProgressKey key, int positionSec, int durationSec, java.time.Instant watchedAt);

    /** Latest buffered state; the entry outlives the flush so the resume position stays current. */
    Optional<ProgressSnapshot> snapshot(ProgressKey key);

    /** Takes up to {@code limit} entries that wait for the flush. Each is returned to one caller only. */
    List<ProgressKey> takeDirty(int limit);

    /** Takes the minutes watched since the last flush. */
    Set<Integer> takeMinutes(ProgressKey key);

    /** Puts an entry and its minutes back after a failed flush. */
    void restore(ProgressKey key, Set<Integer> minutes);
}
