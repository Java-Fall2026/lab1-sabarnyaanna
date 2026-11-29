package ua.bank.repository;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;


public class LoanContractRepository extends GenericRepository<LoanContract> {

    private static final Logger log = LoggerFactory.getLogger(LoanContractRepository.class);

    public LoanContractRepository() {
        super("LoanContract", LoanContract::contractId);
    }

    /**
     * Multi-level sorting: principal amount descending (reversed), then termMonths ascending.
     */
    public List<LoanContract> sortByAmountDescThenTermAsc() {
        return sortWith(
                Comparator.comparingDouble(LoanContract::principalAmount)
                        .reversed()
                        .thenComparingInt(LoanContract::termMonths)
        );
    }

    /**
     * Range search: finds contracts with principalAmount within [minAmount, maxAmount].
     */
    public List<LoanContract> findByPrincipalRange(double minAmount, double maxAmount) {
        if (minAmount > maxAmount) {
            throw new IllegalArgumentException("minAmount must not exceed maxAmount");
        }
        List<LoanContract> result = findAll().stream()
                .filter(c -> c.principalAmount() >= minAmount && c.principalAmount() <= maxAmount)
                .toList();
        if (result.isEmpty()) {
            log.warn("No LoanContract found in principal range [{}..{}]", minAmount, maxAmount);
        }
        return result;
    }

    /**
     * Compound search: finds contracts matching both LoanType and minimum principalAmount.
     */
    public List<LoanContract> findByLoanTypeAndMinAmount(LoanType loanType, double minAmount) {
        Objects.requireNonNull(loanType, "loanType must not be null");
        List<LoanContract> result = findAll().stream()
                .filter(c -> c.loanType() == loanType && c.principalAmount() >= minAmount)
                .toList();
        if (result.isEmpty()) {
            log.warn("No LoanContract found for loanType={} and minAmount>={}", loanType, minAmount);
        }
        return result;
    }

    /**
     * Finds the first contract issued in the specified branch city using findFirst().
     */
    public Optional<LoanContract> findFirstByBranchCity(String city) {
        Objects.requireNonNull(city, "city must not be null");
        Optional<LoanContract> result = findAll().stream()
                .filter(c -> c.branch().city().equalsIgnoreCase(city.trim()))
                .findFirst();
        if (result.isEmpty()) {
            log.warn("No LoanContract found via findFirstByBranchCity('{}')", city);
        }
        return result;
    }

    /**
     * Returns distinct loan types present in the repository using map() and distinct().
     */
    public List<LoanType> findDistinctLoanTypes() {
        return findAll().stream()
                .map(LoanContract::loanType)
                .distinct()
                .sorted(Comparator.comparing(Enum::name))
                .toList();
    }

    /**
     * Returns top-N largest contract IDs using map(), distinct(), and limit().
     */
    public List<String> findTopContractIdsByAmount(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        return sortByAmountDescThenTermAsc().stream()
                .map(LoanContract::contractId)
                .distinct()
                .limit(limit)
                .toList();
    }
}