package uz.educentor.media.progress.buffer;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis layout:
 * <ul>
 *     <li>{@code media:progress:{video}:{student}} hash: position, furthest, duration, watchedAt (kept 7 days)</li>
 *     <li>{@code media:progress:{video}:{student}:minutes} set of minute indexes watched since the last flush</li>
 *     <li>{@code media:progress:dirty} set of entries waiting for the flush</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class RedisProgressBuffer implements ProgressBuffer {

    static final String DIRTY = "media:progress:dirty";
    private static final String PREFIX = "media:progress:";
    private static final Duration ENTRY_TTL = Duration.ofDays(7);
    private static final int ALL = Integer.MAX_VALUE;

    /** Atomic: keeps the furthest position, so a report that arrives late can not move it back. */
    private static final RedisScript<Long> RECORD = new DefaultRedisScript<>("""
            local furthest = tonumber(redis.call('HGET', KEYS[1], 'furthest') or '-1')
            local position = tonumber(ARGV[1])
            redis.call('HSET', KEYS[1], 'position', ARGV[1], 'duration', ARGV[2], 'watchedAt', ARGV[3])
            if position > furthest then redis.call('HSET', KEYS[1], 'furthest', ARGV[1]) end
            redis.call('EXPIRE', KEYS[1], ARGV[6])
            redis.call('SADD', KEYS[2], ARGV[4])
            redis.call('EXPIRE', KEYS[2], ARGV[6])
            redis.call('SADD', KEYS[3], ARGV[5])
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;

    @Override
    public void record(ProgressKey key, int positionSec, int durationSec, Instant watchedAt) {
        redis.execute(RECORD, List.of(hash(key), minutes(key), DIRTY),
                String.valueOf(positionSec), String.valueOf(durationSec), String.valueOf(watchedAt.toEpochMilli()),
                String.valueOf(positionSec / 60), key.encode(), String.valueOf(ENTRY_TTL.toSeconds()));
    }

    @Override
    public Optional<ProgressSnapshot> snapshot(ProgressKey key) {
        Map<Object, Object> values = redis.opsForHash().entries(hash(key));
        if (values.isEmpty() || !values.containsKey("position")) {
            return Optional.empty();
        }
        int position = intValue(values.get("position"));
        int furthest = values.containsKey("furthest") ? intValue(values.get("furthest")) : position;
        return Optional.of(new ProgressSnapshot(position, furthest, intValue(values.get("duration")),
                Instant.ofEpochMilli(Long.parseLong(String.valueOf(values.get("watchedAt"))))));
    }

    @Override
    public List<ProgressKey> takeDirty(int limit) {
        List<String> popped = redis.opsForSet().pop(DIRTY, limit);
        return popped == null ? List.of() : popped.stream().map(ProgressKey::decode).toList();
    }

    @Override
    public Set<Integer> takeMinutes(ProgressKey key) {
        List<String> popped = redis.opsForSet().pop(minutes(key), ALL);
        return popped == null ? Set.of() : popped.stream().map(Integer::valueOf).collect(Collectors.toSet());
    }

    @Override
    public void restore(ProgressKey key, Set<Integer> minuteIndexes) {
        if (!minuteIndexes.isEmpty()) {
            redis.opsForSet().add(minutes(key), toStrings(minuteIndexes));
        }
        redis.opsForSet().add(DIRTY, key.encode());
    }

    private static String[] toStrings(Collection<Integer> values) {
        return values.stream().map(String::valueOf).toArray(String[]::new);
    }

    private static int intValue(Object value) {
        return value == null ? 0 : Integer.parseInt(String.valueOf(value));
    }

    private static String hash(ProgressKey key) {
        return PREFIX + key.encode();
    }

    private static String minutes(ProgressKey key) {
        return PREFIX + key.encode() + ":minutes";
    }
}
