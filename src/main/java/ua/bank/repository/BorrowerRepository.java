package ua.bank.repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
<<<<<<< HEAD
=======
import java.util.Optional;
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.Borrower;

/**
<<<<<<< HEAD
 * Specialized repository for Borrower entities providing Stream-based search,
 * custom sorting, and income statistics aggregation.
=======
 * Specialized repository for Borrower entities with multi-level sorting,
 * compound criteria filtering, and Stream transformations.
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
 */
public class BorrowerRepository extends GenericRepository<Borrower> {

    private static final Logger log = LoggerFactory.getLogger(BorrowerRepository.class);

    public BorrowerRepository() {
        super("Borrower", Borrower::getPassportNum);
    }

    /**
<<<<<<< HEAD
     * Finds borrowers whose monthly income falls within [minIncome, maxIncome] inclusive.
     */
    public List<Borrower> findByIncomeRange(double minIncome, double maxIncome) {
        if (minIncome < 0 || maxIncome < 0 || minIncome > maxIncome) {
            throw new IllegalArgumentException(
                    "Invalid income range: minIncome=" + minIncome + ", maxIncome=" + maxIncome
            );
        }
        List<Borrower> result = stream()
                .filter(b -> b.getMonthlyIncome() >= minIncome && b.getMonthlyIncome() <= maxIncome)
                .toList();

        if (result.isEmpty()) {
            log.warn("[{}] No borrowers found in income range [{}, {}]", getEntityName(), minIncome, maxIncome);
        } else {
            log.info("[{}] Found {} borrowers in income range [{}, {}]", getEntityName(), result.size(), minIncome, maxIncome);
        }
        return result;
    }

    /**
     * Performs case-insensitive substring search by borrower full name.
     */
    public List<Borrower> searchByNameContaining(String query) {
        if (query == null || query.trim().isEmpty()) {
            log.warn("[{}] Name search called with blank query", getEntityName());
            return List.of();
        }
        String lowerQuery = query.trim().toLowerCase();
        List<Borrower> result = stream()
                .filter(b -> b.getFullName().toLowerCase().contains(lowerQuery))
                .toList();

        if (result.isEmpty()) {
            log.warn("[{}] No borrowers found matching name '{}'", getEntityName(), query);
        } else {
            log.info("[{}] Found {} borrowers matching name '{}'", getEntityName(), result.size(), query);
        }
        return result;
    }

    /**
     * Returns all borrowers sorted by monthly income in the specified direction.
     */
    public List<Borrower> findAllSortedByIncome(SortOrder order) {
        Objects.requireNonNull(order, "SortOrder must not be null");
        Comparator<Borrower> comparator = Comparator.comparingDouble(Borrower::getMonthlyIncome);
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }
        return findAllSorted(comparator);
    }

    /**
     * Returns all borrowers sorted naturally (by passport number).
     */
    public List<Borrower> findAllSortedByNaturalOrder() {
        return findAllSorted(Comparator.naturalOrder());
    }

    /**
     * Calculates summary statistics (count, sum, min, average, max) of borrower monthly incomes.
     */
    public DoubleSummaryStatistics getIncomeStatistics() {
        DoubleSummaryStatistics stats = stream()
                .mapToDouble(Borrower::getMonthlyIncome)
                .summaryStatistics();
        log.info("[{}] Calculated income statistics: count={}, avg={}", getEntityName(), stats.getCount(), stats.getAverage());
        return stats;
=======
     * Multi-level sorting: monthly income descending (reversed), then full name ascending.
     */
    public List<Borrower> sortByIncomeDescThenNameAsc() {
        return sortWith(
                Comparator.comparingDouble(Borrower::getMonthlyIncome)
                        .reversed()
                        .thenComparing(Borrower::getFullName)
        );
    }

    /**
     * Range search: finds borrowers whose monthly income falls within [minIncome, maxIncome].
     */
    public List<Borrower> findByIncomeRange(double minIncome, double maxIncome) {
        if (minIncome > maxIncome) {
            throw new IllegalArgumentException("minIncome must not exceed maxIncome");
        }
        List<Borrower> result = findAll().stream()
                .filter(b -> b.getMonthlyIncome() >= minIncome && b.getMonthlyIncome() <= maxIncome)
                .toList();
        if (result.isEmpty()) {
            log.warn("No Borrower found in income range [{}..{}]", minIncome, maxIncome);
        }
        return result;
    }

    /**
     * Compound search: finds borrowers with income >= minIncome and born on or before maxBirthDate.
     */
    public List<Borrower> findByMinIncomeAndBornBefore(double minIncome, LocalDate maxBirthDate) {
        Objects.requireNonNull(maxBirthDate, "maxBirthDate must not be null");
        List<Borrower> result = findAll().stream()
                .filter(b -> b.getMonthlyIncome() >= minIncome && !b.getBirthDate().isAfter(maxBirthDate))
                .toList();
        if (result.isEmpty()) {
            log.warn("No Borrower found with minIncome>={} and bornBefore<={}", minIncome, maxBirthDate);
        }
        return result;
    }

    /**
     * Finds the first borrower whose full name contains the given fragment using findFirst().
     */
    public Optional<Borrower> findFirstByNameContaining(String fragment) {
        Objects.requireNonNull(fragment, "fragment must not be null");
        String query = fragment.trim().toLowerCase();
        Optional<Borrower> result = findAll().stream()
                .filter(b -> b.getFullName().toLowerCase().contains(query))
                .findFirst();
        if (result.isEmpty()) {
            log.warn("No Borrower found via findFirstByNameContaining('{}')", fragment);
        }
        return result;
    }

    /**
     * Returns top-N highest-earning borrower names using map(), distinct(), and limit().
     */
    public List<String> findTopEarnerNames(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        return sortByIncomeDescThenNameAsc().stream()
                .map(Borrower::getFullName)
                .distinct()
                .limit(limit)
                .toList();
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
    }
}