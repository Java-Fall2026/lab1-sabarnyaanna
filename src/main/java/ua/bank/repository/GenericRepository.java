package ua.bank.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generic repository providing O(1) identity lookup, Stream filtering,
 * natural and custom sorting, removal, and duplicate prevention.
 */
public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final String entityName;
    private final Function<T, String> identityExtractor;
    private final Map<String, T> storage = new LinkedHashMap<>();

    public GenericRepository(String entityName, Function<T, String> identityExtractor) {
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
        String id = identityExtractor.apply(item);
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
        String id = identityExtractor.apply(item);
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
        Optional<T> found = Optional.ofNullable(storage.get(identity.trim()));
        if (found.isEmpty()) {
            log.warn("{} not found for identity='{}'", entityName, identity);
        }
        return found;
    }

    public List<T> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(storage.values()));
    }

    public List<T> findAll() {
        return getAll();
    }

    public int size() {
        return storage.size();
    }

    public List<T> filter(Predicate<T> predicate) {
        Objects.requireNonNull(predicate, "predicate must not be null");
        List<T> result = storage.values().stream()
                .filter(predicate)
                .toList();
        if (result.isEmpty()) {
            log.warn("Filter returned 0 records in {} repository", entityName);
        }
        return result;
    }

    public List<T> sortWith(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "comparator must not be null");
        return storage.values().stream()
                .sorted(comparator)
                .toList();
    }

    @SuppressWarnings("unchecked")
    public List<T> sortNaturally() {
        return storage.values().stream()
                .sorted((a, b) -> ((Comparable<T>) a).compareTo(b))
                .toList();
    }

    public List<T> sortByIdentity() {
        return sortWith(Comparator.comparing(identityExtractor));
    }

    public List<T> sortByIdentityDesc() {
        return sortWith(Comparator.comparing(identityExtractor).reversed());
    }
}