package ua.bank;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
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

/**
 * Comprehensive unit tests for Lab 5 covering natural and multi-level comparators,
 * compound repository searches, Optional findFirst, Stream pipelines, TreeSet, and Stream reuse.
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
    @DisplayName("1. Should sort LoanContracts naturally via Comparable across all fields")
    void shouldSortLoanContractsNaturally() {
        List<LoanContract> sorted = contractRepo.sortNaturally();
        assertEquals(List.of("LN-2026-01", "LN-2026-02", "LN-2026-03"),
                sorted.stream().map(LoanContract::contractId).toList());
    }

    @Test
    @DisplayName("2. Should sort entities by identity ascending and descending")
    void shouldSortByIdentityAscAndDesc() {
        assertEquals(List.of("BR-01", "BR-02", "BR-03"),
                branchRepo.sortByIdentity().stream().map(BankBranch::branchCode).toList());
        assertEquals(List.of("BR-03", "BR-02", "BR-01"),
                branchRepo.sortByIdentityDesc().stream().map(BankBranch::branchCode).toList());
    }

    @Test
    @DisplayName("3. Should sort Borrowers by income DESC (reversed) then fullName ASC (thenComparing)")
    void shouldSortBorrowersMultiLevel() {
        List<Borrower> sorted = borrowerRepo.sortByIncomeDescThenNameAsc();
        assertEquals(
                List.of("Ірина Мельник", "Тарас Бондар", "Олена Ковальчук"),
                sorted.stream().map(Borrower::getFullName).toList()
        );
    }

    @Test
    @DisplayName("4. Should sort LoanContracts by principalAmount DESC then termMonths ASC")
    void shouldSortContractsMultiLevel() {
        List<LoanContract> sorted = contractRepo.sortByAmountDescThenTermAsc();
        assertEquals(
                List.of("LN-2026-02", "LN-2026-03", "LN-2026-01"),
                sorted.stream().map(LoanContract::contractId).toList()
        );
    }

    @Test
    @DisplayName("5. Should sort BankBranches by city DESC then branchCode ASC via multi-level comparator")
    void shouldSortBranchesMultiLevel() {
        List<BankBranch> sorted = branchRepo.sortWith(
                Comparator.comparing(BankBranch::city).reversed().thenComparing(BankBranch::branchCode)
        );
        assertEquals(
                List.of("BR-03", "BR-01", "BR-02"),
                sorted.stream().map(BankBranch::branchCode).toList()
        );
    }

    @Test
    @DisplayName("6. Should execute compound two-condition searches in repositories")
    void shouldExecuteCompoundSearchesInRepositories() {
        List<Borrower> seniorHighEarners = borrowerRepo.findByMinIncomeAndBornBefore(60000.0, LocalDate.of(1990, 1, 1));
        assertEquals(1, seniorHighEarners.size());
        assertEquals("Тарас Бондар", seniorHighEarners.get(0).getFullName());

        List<LoanContract> bigMortgages = contractRepo.findByLoanTypeAndMinAmount(LoanType.MORTGAGE, 800000.0);
        assertEquals(2, bigMortgages.size());
    }

    @Test
    @DisplayName("7. Should find records within numeric range")
    void shouldFindByRange() {
        assertEquals(2, borrowerRepo.findByIncomeRange(60000.0, 70000.0).size());
        assertEquals(1, contractRepo.findByPrincipalRange(400000.0, 500000.0).size());
    }

    @Test
    @DisplayName("8. Should return Optional via findFirst and support orElse / orElseGet unwrapping")
    void shouldFindFirstAndUnwrapOptional() {
        Optional<LoanContract> foundContract = contractRepo.findFirstByBranchCity("Київ");
        assertTrue(foundContract.isPresent());

        LoanContract fallbackContract = contractRepo.findFirstByBranchCity("Харків")
                .orElseGet(() -> contractRepo.findByIdentity("LN-2026-01").orElseThrow());
        assertEquals("LN-2026-01", fallbackContract.contractId());

        Borrower fallbackBorrower = borrowerRepo.findFirstByNameContaining("Неіснуючий")
                .orElse(new Borrower("ZZ000000", "Default User", LocalDate.of(1990, 1, 1), 10000.0));
        assertEquals("ZZ000000", fallbackBorrower.getPassportNum());
    }

    @Test
    @DisplayName("9. Should transform streams with map, distinct, and limit")
    void shouldTransformStreamsWithMapDistinctLimit() {
        List<String> distinctCities = branchRepo.findAll().stream()
                .map(BankBranch::city)
                .distinct()
                .sorted()
                .toList();
        assertEquals(List.of("Київ", "Львів"), distinctCities);
        assertEquals(List.of("Ірина Мельник", "Тарас Бондар"), borrowerRepo.findTopEarnerNames(2));
        assertEquals(List.of("LN-2026-02", "LN-2026-03"), contractRepo.findTopContractIdsByAmount(2));
        assertEquals(List.of(LoanType.AUTO, LoanType.MORTGAGE), contractRepo.findDistinctLoanTypes());
    }

    @Test
    @DisplayName("10. Should maintain natural order in TreeSet without duplicates")
    void shouldOrderEntitiesInTreeSet() {
        Set<LoanContract> treeSet = new TreeSet<>(contractRepo.findAll());
        treeSet.add(contractRepo.findByIdentity("LN-2026-01").orElseThrow());

        assertEquals(3, treeSet.size());
        assertEquals(
                List.of("LN-2026-01", "LN-2026-02", "LN-2026-03"),
                treeSet.stream().map(LoanContract::contractId).toList()
        );
    }

    @Test
    @DisplayName("11. Should throw IllegalStateException when reusing a consumed Stream")
    void shouldThrowIllegalStateExceptionOnStreamReuse() {
        Stream<Borrower> stream = borrowerRepo.findAll().stream();
        assertEquals(3, stream.count());
        assertThrows(IllegalStateException.class, stream::toList);
    }
}