package ua.bank.repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;

/**
 * Specialized repository for LoanContract entities with domain sorting,
 * text/range/compound searches, grouping, and aggregation via Stream API.
 */
public class LoanContractRepository extends GenericRepository<LoanContract> {

    private static final Logger log = LoggerFactory.getLogger(LoanContractRepository.class);

    public LoanContractRepository() {
        super("LoanContract", LoanContract::contractId);
    }

    /**
     * Multi-level sorting: principal amount descending (reversed), then termMonths
     * ascending.
     */
    public List<LoanContract> sortByAmountDescThenTermAsc() {
        List<LoanContract> result = findAllSorted(
                Comparator.comparingDouble(LoanContract::principalAmount)
                        .reversed()
                        .thenComparingInt(LoanContract::termMonths));
        log.info("Sorted LoanContracts by principalAmount DESC then termMonths ASC: {} records", result.size());
        return result;
    }

    public List<LoanContract> sortByIssueDateAsc() {
        List<LoanContract> result = findAllSorted(
                Comparator.comparing(LoanContract::issueDate)
                        .thenComparing(LoanContract::contractId));
        log.info("Sorted LoanContracts by issueDate ASC: {} records", result.size());
        return result;
    }

    /**
     * Text search: finds contracts where borrower's full name contains the given
     * fragment (case-insensitive).
     */
    public List<LoanContract> findByBorrowerNameContaining(String nameFragment) {
        Objects.requireNonNull(nameFragment, "nameFragment must not be null");
        String query = nameFragment.trim().toLowerCase();
        List<LoanContract> result = stream()
                .filter(c -> c.borrower().getFullName().toLowerCase().contains(query))
                .toList();
        log.info("Search LoanContracts by borrower name containing '{}': found {} records", nameFragment,
                result.size());
        if (result.isEmpty()) {
            log.warn("No LoanContract found for borrower name containing '{}'", nameFragment);
        }
        return result;
    }

    /**
     * Text search by branch city (case-insensitive).
     */
    public List<LoanContract> findByBranchCity(String city) {
        Objects.requireNonNull(city, "city must not be null");
        String query = city.trim();
        List<LoanContract> result = stream()
                .filter(c -> c.branch().city().equalsIgnoreCase(query))
                .toList();
        log.info("Search LoanContracts by branch city='{}': found {} records", query, result.size());
        if (result.isEmpty()) {
            log.warn("No LoanContract found in branch city='{}'", query);
        }
        return result;
    }

    /**
     * Range search: finds contracts with principalAmount within [minAmount,
     * maxAmount].
     */
    public List<LoanContract> findByPrincipalRange(double minAmount, double maxAmount) {
        if (minAmount > maxAmount) {
            throw new IllegalArgumentException("minAmount must not exceed maxAmount");
        }
        List<LoanContract> result = stream()
                .filter(c -> c.principalAmount() >= minAmount && c.principalAmount() <= maxAmount)
                .toList();
        log.info("Search LoanContracts by principalAmount range [{}..{}]: found {} records",
                minAmount, maxAmount, result.size());
        if (result.isEmpty()) {
            log.warn("No LoanContract found in principal range [{}..{}]", minAmount, maxAmount);
        }
        return result;
    }

    /**
     * Compound search: finds contracts matching both LoanType and minimum
     * principalAmount.
     */
    public List<LoanContract> findByLoanTypeAndMinAmount(LoanType loanType, double minAmount) {
        Objects.requireNonNull(loanType, "loanType must not be null");
        List<LoanContract> result = stream()
                .filter(c -> c.loanType() == loanType && c.principalAmount() >= minAmount)
                .toList();
        log.info("Search LoanContracts by loanType={} and minAmount>={}: found {} records",
                loanType, minAmount, result.size());
        if (result.isEmpty()) {
            log.warn("No LoanContract found for loanType={} and minAmount>={}", loanType, minAmount);
        }
        return result;
    }

    /**
     * Finds the first contract issued in the specified branch city using
     * findFirst().
     */
    public Optional<LoanContract> findFirstByBranchCity(String city) {
        Objects.requireNonNull(city, "city must not be null");
        String query = city.trim();
        Optional<LoanContract> result = stream()
                .filter(c -> c.branch().city().equalsIgnoreCase(query))
                .findFirst();
        log.info("Search first LoanContract in branch city='{}': found={}", query, result.isPresent() ? 1 : 0);
        if (result.isEmpty()) {
            log.warn("No LoanContract found via findFirstByBranchCity('{}')", query);
        }
        return result;
    }

    /**
     * Returns distinct loan types present in the repository using map() and
     * distinct().
     */
    public List<LoanType> findDistinctLoanTypes() {
        List<LoanType> result = stream()
                .map(LoanContract::loanType)
                .distinct()
                .sorted(Comparator.comparing(Enum::name))
                .toList();
        log.info("Found {} distinct LoanTypes", result.size());
        return result;
    }

    /**
     * Returns top-N largest contract IDs using map(), distinct(), and limit().
     */
    public List<String> findTopContractIdsByAmount(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        List<String> result = sortByAmountDescThenTermAsc().stream()
                .map(LoanContract::contractId)
                .distinct()
                .limit(limit)
                .toList();
        log.info("Selected top-{} distinct contract IDs by amount: {} records", limit, result.size());
        return result;
    }

    /**
     * Grouping #1: groups contracts by LoanType into Map<LoanType,
     * List<LoanContract>>.
     */
    public Map<LoanType, List<LoanContract>> groupByLoanType() {
        Map<LoanType, List<LoanContract>> grouped = stream()
                .collect(Collectors.groupingBy(LoanContract::loanType));
        log.info("Grouped {} LoanContracts into {} loan types", size(), grouped.size());
        return grouped;
    }

    /**
     * Grouping #2: counts contracts per LoanType using Collectors.counting().
     */
    public Map<LoanType, Long> countByLoanType() {
        Map<LoanType, Long> counts = stream()
                .collect(Collectors.groupingBy(LoanContract::loanType, Collectors.counting()));
        log.info("Counted LoanContracts by LoanType: {}", counts);
        return counts;
    }

    /**
     * Aggregation #3: reduces all contract principal amounts into a single total
     * sum using reduce().
     */
    public double calculateTotalPrincipal() {
        double total = stream()
                .map(LoanContract::principalAmount)
                .reduce(0.0, Double::sum);
        log.info("Calculated total principal amount across {} contracts: {}", size(), total);
        return total;
    }
}