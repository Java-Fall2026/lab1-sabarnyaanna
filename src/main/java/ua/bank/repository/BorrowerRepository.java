package ua.bank.repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.Borrower;

/**
 * Specialized repository for Borrower entities with domain sorting,
 * criteria filtering, grouping, and aggregation via Stream API.
 */
public class BorrowerRepository extends GenericRepository<Borrower> {

    private static final Logger log = LoggerFactory.getLogger(BorrowerRepository.class);

    public BorrowerRepository() {
        super("Borrower", Borrower::getPassportNum);
    }

    /**
     * Multi-level sorting: monthly income descending (reversed), then full name ascending.
     */
    public List<Borrower> sortByIncomeDescThenNameAsc() {
        List<Borrower> result = findAllSorted(
                Comparator.comparingDouble(Borrower::getMonthlyIncome)
                        .reversed()
                        .thenComparing(Borrower::getFullName)
        );
        log.info("Sorted Borrowers by income DESC then fullName ASC: {} records", result.size());
        return result;
    }

    /**
     * Domain sorting #2: birth date ascending (oldest borrowers first).
     */
    public List<Borrower> sortByBirthDateAsc() {
        List<Borrower> result = findAllSorted(Comparator.comparing(Borrower::getBirthDate));
        log.info("Sorted Borrowers by birthDate ASC: {} records", result.size());
        return result;
    }

    /**
     * Text search by borrower full name fragment (case-insensitive).
     */
    public List<Borrower> findByNameContaining(String fragment) {
        Objects.requireNonNull(fragment, "fragment must not be null");
        String query = fragment.trim().toLowerCase();
        List<Borrower> result = stream()
                .filter(b -> b.getFullName().toLowerCase().contains(query))
                .toList();
        log.info("Search Borrowers by fullName containing '{}': found {} records", fragment, result.size());
        if (result.isEmpty()) {
            log.warn("No Borrower found with fullName containing '{}'", fragment);
        }
        return result;
    }

    /**
     * Range search: finds borrowers whose monthly income falls within [minIncome, maxIncome].
     */
    public List<Borrower> findByIncomeRange(double minIncome, double maxIncome) {
        if (minIncome > maxIncome) {
            throw new IllegalArgumentException("minIncome must not exceed maxIncome");
        }
        List<Borrower> result = stream()
                .filter(b -> b.getMonthlyIncome() >= minIncome && b.getMonthlyIncome() <= maxIncome)
                .toList();
        log.info("Search Borrowers by income range [{}..{}]: found {} records", minIncome, maxIncome, result.size());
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
        List<Borrower> result = stream()
                .filter(b -> b.getMonthlyIncome() >= minIncome && !b.getBirthDate().isAfter(maxBirthDate))
                .toList();
        log.info("Search Borrowers by minIncome>={} and bornBefore<={}: found {} records",
                minIncome, maxBirthDate, result.size());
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
        Optional<Borrower> result = stream()
                .filter(b -> b.getFullName().toLowerCase().contains(query))
                .findFirst();
        log.info("Search first Borrower containing '{}': found={}", fragment, result.isPresent() ? 1 : 0);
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
        List<String> result = sortByIncomeDescThenNameAsc().stream()
                .map(Borrower::getFullName)
                .distinct()
                .limit(limit)
                .toList();
        log.info("Selected top-{} distinct earner names: {} records", limit, result.size());
        return result;
    }

    /**
     * Grouping #1: groups borrowers by income category into Map<String, List<Borrower>>.
     */
    public Map<String, List<Borrower>> groupByIncomeCategory() {
        Map<String, List<Borrower>> grouped = stream()
                .collect(Collectors.groupingBy(this::classifyIncome));
        log.info("Grouped {} Borrowers into {} income categories", size(), grouped.size());
        return grouped;
    }

    /**
     * Grouping #2: counts borrowers per income category using Collectors.counting().
     */
    public Map<String, Long> countByIncomeCategory() {
        Map<String, Long> counts = stream()
                .collect(Collectors.groupingBy(this::classifyIncome, Collectors.counting()));
        log.info("Counted Borrowers by income category: {}", counts);
        return counts;
    }

    /**
     * Aggregation #3: computes DoubleSummaryStatistics (count, sum, min, average, max) for monthly income.
     */
    public DoubleSummaryStatistics getIncomeStatistics() {
        DoubleSummaryStatistics stats = stream()
                .mapToDouble(Borrower::getMonthlyIncome)
                .summaryStatistics();
        log.info("Calculated Borrower income statistics: count={}, sum={}, avg={}",
                stats.getCount(), stats.getSum(), stats.getAverage());
        return stats;
    }

    private String classifyIncome(Borrower borrower) {
        double income = borrower.getMonthlyIncome();
        if (income < 35000.0) {
            return "Базовий (< 35 000)";
        }
        if (income < 60000.0) {
            return "Середній (35 000 - 59 999)";
        }
        return "Високий (>= 60 000)";
    }
}