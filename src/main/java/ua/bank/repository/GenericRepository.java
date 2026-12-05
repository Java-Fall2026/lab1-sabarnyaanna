package ua.bank.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generic repository providing O(1) identity lookup, Stream API access,
 * natural and custom sorting, removal, and duplicate prevention.
 */
public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final String entityName;
    private final IdentityExtractor<T> identityExtractor;
    private final Map<String, T> storage = new LinkedHashMap<>();

    public GenericRepository(String entityName, IdentityExtractor<T> identityExtractor) {
        if (entityName == null || entityName.trim().isEmpty()) {
            throw new IllegalArgumentException("entityName must not be blank");
        }
        this.entityName = entityName.trim();
        this.identityExtractor = Objects.requireNonNull(identityExtractor, "identityExtractor must not be null");
    }

    public boolean add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        String id = identityExtractor.extractIdentity(item);
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("extracted identity must not be null or blank");
        }
        if (storage.containsKey(id)) {
            log.warn("Duplicate {} ignored for identity='{}'", entityName, id);
            return false;
        }
        storage.put(id, item);
        return true;
    }

    public boolean remove(T item) {
        if (item == null) {
            return false;
        }
        String id = identityExtractor.extractIdentity(item);
        return id != null && removeByIdentity(id);
    }

    public boolean removeByIdentity(String identity) {
        if (identity == null || identity.trim().isEmpty()) {
            return false;
        }
        T removed = storage.remove(identity.trim());
        if (removed == null) {
            log.warn("Cannot remove {}: identity='{}' not found", entityName, identity);
            return false;
        }
        return true;
    }

    public Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.trim().isEmpty()) {
            log.warn("Blank identity queried in {} repository", entityName);
            return Optional.empty();
        }
        String trimmed = identity.trim();
        Optional<T> found = Optional.ofNullable(storage.get(trimmed));
        log.info("Search {} by identity='{}': found={}", entityName, trimmed, found.isPresent() ? 1 : 0);
        if (found.isEmpty()) {
            log.warn("{} not found for identity='{}'", entityName, trimmed);
        }
        return found;
    }

    public List<T> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(storage.values()));
    }

    public List<T> findAll() {
        return getAll();
    }

    public Stream<T> stream() {
        return storage.values().stream();
    }

    public int size() {
        return storage.size();
    }

    public List<T> filter(Predicate<T> predicate) {
        Objects.requireNonNull(predicate, "predicate must not be null");
        List<T> result = storage.values().stream()
                .filter(predicate)
                .toList();
        log.info("Filter {} by predicate: found {} records", entityName, result.size());
        if (result.isEmpty()) {
            log.warn("Filter returned 0 records in {} repository", entityName);
        }
        return result;
    }

    public List<T> findAllSorted(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "comparator must not be null");
        List<T> result = storage.values().stream()
                .sorted(comparator)
                .toList();
        log.info("Sorted {} with custom comparator: {} records", entityName, result.size());
        return result;
    }

    public List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "order must not be null");
        Comparator<T> comparator = Comparator.comparing(identityExtractor::extractIdentity);
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }
        List<T> result = storage.values().stream()
                .sorted(comparator)
                .toList();
        log.info("Sorted {} by identity ({}): {} records", entityName, order, result.size());
        return result;
    }

    @SuppressWarnings("unchecked")
    public List<T> sortNaturally() {
        List<T> result = storage.values().stream()
                .sorted((a, b) -> ((Comparable<T>) a).compareTo(b))
                .toList();
        log.info("Sorted {} naturally (Comparable): {} records", entityName, result.size());
        return result;
    }
}