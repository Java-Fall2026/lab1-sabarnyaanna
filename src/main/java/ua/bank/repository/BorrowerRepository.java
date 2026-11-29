package ua.bank.repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.Borrower;

/**
 * Specialized repository for Borrower entities with multi-level sorting,
 * compound criteria filtering, and Stream transformations.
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
    }
}