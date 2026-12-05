package ua.bank;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;
import ua.bank.repository.SortOrder;

/**
 * Тести для лабораторної роботи №5: природний порядок, багаторівневі компаратори,
 * findAllSortedByIdentity, пошук, групування, агрегація (включно з порожнім репозиторієм),
 * TreeSet із неузгодженим компаратором та одноразовість Stream.
 */
class BankLab5Test {

    private GenericRepository<BankBranch> branchRepo;
    private BorrowerRepository borrowerRepo;
    private LoanContractRepository contractRepo;

    @BeforeEach
    void setUp() {
        branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        borrowerRepo = new BorrowerRepository();
        contractRepo = new LoanContractRepository();

        BankBranch kyiv1 = BankBranch.of("BR-02", "Київ");
        BankBranch kyiv2 = BankBranch.of("BR-01", "Київ");
        BankBranch lviv = BankBranch.of("BR-03", "Львів");

        branchRepo.add(kyiv1);
        branchRepo.add(kyiv2);
        branchRepo.add(lviv);

        Borrower olena = new Borrower("AA111222", "Олена Ковальчук", LocalDate.of(1995, 5, 14), 45000.0);
        Borrower taras = new Borrower("BB333444", "Тарас Бондар", LocalDate.of(1988, 9, 22), 65000.0);
        Borrower iryna = new Borrower("CC555666", "Ірина Мельник", LocalDate.of(1992, 3, 10), 65000.0);

        borrowerRepo.add(olena);
        borrowerRepo.add(taras);
        borrowerRepo.add(iryna);

        contractRepo.add(new LoanContract("LN-2026-03", olena, kyiv1, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 4, 10), 120));
        contractRepo.add(new LoanContract("LN-2026-01", taras, lviv, LoanType.AUTO, 450000.0, LocalDate.of(2026, 2, 15), 36));
        contractRepo.add(new LoanContract("LN-2026-02", iryna, kyiv2, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 5, 20), 60));
    }

    @Test
    @DisplayName("1. Природний порядок сортування LoanContract через Comparable")
    void shouldSortLoanContractsNaturally() {
        List<LoanContract> sorted = contractRepo.sortNaturally();
        assertEquals(List.of("LN-2026-01", "LN-2026-02", "LN-2026-03"),
                sorted.stream().map(LoanContract::contractId).toList());
    }

    @Test
    @DisplayName("2. Сортування за ідентифікатором через findAllSortedByIdentity(SortOrder)")
    void shouldSortByIdentityAscAndDesc() {
        assertEquals(List.of("BR-01", "BR-02", "BR-03"),
                branchRepo.findAllSortedByIdentity(SortOrder.ASC).stream().map(BankBranch::branchCode).toList());
        assertEquals(List.of("BR-03", "BR-02", "BR-01"),
                branchRepo.findAllSortedByIdentity(SortOrder.DESC).stream().map(BankBranch::branchCode).toList());
    }

    @Test
    @DisplayName("3. Багаторівневе та друге доменне сортування позичальників")
    void shouldSortBorrowersByDomainCriteria() {
        List<Borrower> byIncomeAndName = borrowerRepo.sortByIncomeDescThenNameAsc();
        assertEquals(
                List.of("Ірина Мельник", "Тарас Бондар", "Олена Ковальчук"),
                byIncomeAndName.stream().map(Borrower::getFullName).toList()
        );

        List<Borrower> byBirthDate = borrowerRepo.sortByBirthDateAsc();
        assertEquals(
                List.of("Тарас Бондар", "Ірина Мельник", "Олена Ковальчук"),
                byBirthDate.stream().map(Borrower::getFullName).toList()
        );
    }

    @Test
    @DisplayName("4. Багаторівневе та друге доменне сортування кредитних договорів")
    void shouldSortContractsByDomainCriteria() {
        List<LoanContract> byAmountAndTerm = contractRepo.sortByAmountDescThenTermAsc();
        assertEquals(
                List.of("LN-2026-02", "LN-2026-03", "LN-2026-01"),
                byAmountAndTerm.stream().map(LoanContract::contractId).toList()
        );

        List<LoanContract> byStartDate = contractRepo.sortByIssueDateAsc();
        assertEquals(
                List.of("LN-2026-01", "LN-2026-03", "LN-2026-02"),
                byStartDate.stream().map(LoanContract::contractId).toList()
        );
    }

    @Test
    @DisplayName("5. Текстовий пошук у BorrowerRepository та LoanContractRepository")
    void shouldSearchByTextInBothRepositories() {
        List<Borrower> foundBorrowers = borrowerRepo.findByNameContaining("бондар");
        assertEquals(1, foundBorrowers.size());
        assertEquals("BB333444", foundBorrowers.get(0).getPassportNum());

        List<LoanContract> foundByBorrower = contractRepo.findByBorrowerNameContaining("Ковальчук");
        assertEquals(1, foundByBorrower.size());
        assertEquals("LN-2026-03", foundByBorrower.get(0).contractId());

        List<LoanContract> foundByCity = contractRepo.findByBranchCity("Київ");
        assertEquals(2, foundByCity.size());
    }

    @Test
    @DisplayName("6. Пошук за діапазоном та кількома умовами одночасно")
    void shouldExecuteRangeAndCompoundSearches() {
        assertEquals(2, borrowerRepo.findByIncomeRange(60000.0, 70000.0).size());
        assertEquals(1, contractRepo.findByPrincipalRange(400000.0, 500000.0).size());

        List<Borrower> seniorHighEarners = borrowerRepo.findByMinIncomeAndBornBefore(60000.0, LocalDate.of(1990, 1, 1));
        assertEquals(1, seniorHighEarners.size());
        assertEquals("Тарас Бондар", seniorHighEarners.get(0).getFullName());

        List<LoanContract> bigMortgages = contractRepo.findByLoanTypeAndMinAmount(LoanType.MORTGAGE, 800000.0);
        assertEquals(2, bigMortgages.size());
    }

    @Test
    @DisplayName("7. Пошук першого елемента через Optional (findFirst) і порожній результат")
    void shouldFindFirstAndUnwrapOptional() {
        Optional<LoanContract> foundContract = contractRepo.findFirstByBranchCity("Київ");
        assertTrue(foundContract.isPresent());

        Optional<Borrower> missing = borrowerRepo.findFirstByNameContaining("Неіснуючий");
        assertTrue(missing.isEmpty());

        Borrower fallback = missing.orElseGet(() -> new Borrower("ZZ000000", "Default User", LocalDate.of(1990, 1, 1), 10000.0));
        assertEquals("ZZ000000", fallback.getPassportNum());
    }

    @Test
    @DisplayName("8. Групування та агрегація (включно з порожнім репозиторієм)")
    void shouldGroupAndAggregateIncludingEmptyRepository() {
        Map<LoanType, List<LoanContract>> grouped = contractRepo.groupByLoanType();
        assertEquals(2, grouped.get(LoanType.MORTGAGE).size());
        assertEquals(1, grouped.get(LoanType.AUTO).size());

        Map<LoanType, Long> counts = contractRepo.countByLoanType();
        assertEquals(2L, counts.get(LoanType.MORTGAGE));
        assertEquals(1L, counts.get(LoanType.AUTO));

        assertEquals(2250000.0, contractRepo.calculateTotalPrincipal(), 0.001);

        DoubleSummaryStatistics incomeStats = borrowerRepo.getIncomeStatistics();
        assertEquals(3, incomeStats.getCount());
        assertEquals(175000.0, incomeStats.getSum(), 0.001);

        // Перевірка на порожніх репозиторіях
        LoanContractRepository emptyContracts = new LoanContractRepository();
        BorrowerRepository emptyBorrowers = new BorrowerRepository();

        assertTrue(emptyContracts.groupByLoanType().isEmpty());
        assertTrue(emptyContracts.countByLoanType().isEmpty());
        assertEquals(0.0, emptyContracts.calculateTotalPrincipal(), 0.001);

        DoubleSummaryStatistics emptyStats = emptyBorrowers.getIncomeStatistics();
        assertEquals(0, emptyStats.getCount());
        assertEquals(0.0, emptyStats.getSum(), 0.001);
        assertEquals(0.0, emptyStats.getAverage(), 0.001);
    }

    @Test
    @DisplayName("9. TreeSet із компаратором, не узгодженим з equals (лише за доходом)")
    void shouldMergeDistinctBorrowersWithSameIncomeInTreeSet() {
        Borrower taras = borrowerRepo.findByIdentity("BB333444").orElseThrow();
        Borrower iryna = borrowerRepo.findByIdentity("CC555666").orElseThrow();
        assertNotEquals(taras, iryna);
        assertEquals(taras.getMonthlyIncome(), iryna.getMonthlyIncome(), 0.001);

        Set<Borrower> byIncomeOnly = new TreeSet<>(Comparator.comparingDouble(Borrower::getMonthlyIncome));
        byIncomeOnly.add(taras);
        byIncomeOnly.add(iryna);

        assertEquals(1, byIncomeOnly.size());
    }

    @Test
    @DisplayName("10. Викидання IllegalStateException при повторному використанні Stream")
    void shouldThrowIllegalStateExceptionOnStreamReuse() {
        Stream<Borrower> stream = borrowerRepo.stream();
        assertEquals(3, stream.count());
        assertThrows(IllegalStateException.class, stream::toList);
    }
}