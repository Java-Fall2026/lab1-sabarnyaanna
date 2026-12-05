package ua.bank;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;
import ua.bank.repository.SortOrder;

/**
 * Точка входу для лабораторної роботи №5.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Запуск демонстрації лабораторної роботи №5");

        GenericRepository<BankBranch> branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        BorrowerRepository borrowerRepo = new BorrowerRepository();
        LoanContractRepository contractRepo = new LoanContractRepository();

        BankBranch kyivMain = BankBranch.of("BR-01", "Київ");
        BankBranch kyivPodil = BankBranch.of("BR-02", "Київ");
        BankBranch lviv = BankBranch.of("BR-03", "Львів");
        BankBranch odesa = BankBranch.of("BR-04", "Одеса");

        branchRepo.add(kyivMain);
        branchRepo.add(kyivPodil);
        branchRepo.add(lviv);
        branchRepo.add(odesa);

        Borrower olena = new Borrower("AA111222", "Олена Ковальчук", LocalDate.of(1995, 5, 14), 45000.0);
        Borrower taras = new Borrower("BB333444", "Тарас Бондар", LocalDate.of(1988, 9, 22), 65000.0);
        Borrower iryna = new Borrower("CC555666", "Ірина Мельник", LocalDate.of(1992, 3, 10), 65000.0);
        Borrower andriy = new Borrower("DD777888", "Андрій Шевченко", LocalDate.of(1984, 11, 3), 28000.0);

        borrowerRepo.add(olena);
        borrowerRepo.add(taras);
        borrowerRepo.add(iryna);
        borrowerRepo.add(andriy);

        contractRepo.add(new LoanContract("LN-2026-03", olena, kyivMain, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 4, 10), 120));
        contractRepo.add(new LoanContract("LN-2026-01", taras, lviv, LoanType.AUTO, 450000.0, LocalDate.of(2026, 2, 15), 36));
        contractRepo.add(new LoanContract("LN-2026-04", iryna, kyivPodil, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 5, 20), 60));
        contractRepo.add(new LoanContract("LN-2026-02", andriy, odesa, LoanType.CONSUMER, 120000.0, LocalDate.of(2026, 3, 1), 24));

        // 1. Природний порядок (Comparable)
        System.out.println("=== 1. Природний порядок сортування (Comparable) ===");
        borrowerRepo.sortNaturally().forEach(b -> System.out.println("  " + b));

        // 2. Сортування за ідентифікатором через SortOrder (ASC та DESC)
        System.out.println("\n=== 2. Сортування за ідентифікатором (SortOrder.ASC / SortOrder.DESC) ===");
        System.out.println("  За зростанням (ASC) : " + contractRepo.findAllSortedByIdentity(SortOrder.ASC)
                .stream().map(LoanContract::contractId).toList());
        System.out.println("  За спаданням (DESC) : " + contractRepo.findAllSortedByIdentity(SortOrder.DESC)
                .stream().map(LoanContract::contractId).toList());

        // 3. Багаторівневе та доменне сортування
        System.out.println("\n=== 3. Багаторівневе сортування позичальників (дохід DESC, ПІБ ASC) ===");
        borrowerRepo.sortByIncomeDescThenNameAsc()
                .forEach(b -> System.out.printf("  %.2f грн — %s%n", b.getMonthlyIncome(), b.getFullName()));

        System.out.println("\n=== 3б. Сортування договорів (сума DESC, термін ASC) ===");
        contractRepo.sortByAmountDescThenTermAsc()
                .forEach(c -> System.out.printf("  %s: %.2f грн, %d міс.%n",
                        c.contractId(), c.principalAmount(), c.termMonths()));

        System.out.println("\n=== 3в. Сортування відділень через findAllSorted (місто DESC, код ASC) ===");
        branchRepo.findAllSorted(Comparator.comparing(BankBranch::city).reversed().thenComparing(BankBranch::branchCode))
                .forEach(b -> System.out.println("  " + b.city() + " — " + b.branchCode()));

        // 4. Пошук за назвою, діапазоном та кількома умовами
        System.out.println("\n=== 4. Пошук за назвою, діапазоном та кількома критеріями ===");
        List<Borrower> byName = borrowerRepo.findByNameContaining("Бондар");
        System.out.println("  Позичальники з прізвищем 'Бондар': " + byName.size());

        List<LoanContract> contractsByBorrower = contractRepo.findByBorrowerNameContaining("Ковальчук");
        System.out.println("  Договори позичальника 'Ковальчук': " + contractsByBorrower.size());

        List<Borrower> midIncome = borrowerRepo.findByIncomeRange(40000.0, 70000.0);
        System.out.println("  Позичальники з доходом [40 000..70 000] грн: " + midIncome.size());

        List<LoanContract> bigMortgages = contractRepo.findByLoanTypeAndMinAmount(LoanType.MORTGAGE, 500000.0);
        System.out.println("  Іпотечні договори від 500 000 грн: " + bigMortgages.size());

        // 5. Проміжні операції Stream: map, distinct, limit
        System.out.println("\n=== 5. Проміжні операції Stream (map, distinct, limit) ===");
        List<String> distinctCities = branchRepo.stream()
                .map(BankBranch::city)
                .distinct()
                .sorted()
                .toList();
        System.out.println("  Унікальні міста відділень  : " + distinctCities);
        System.out.println("  Топ-2 позичальники за доходом: " + borrowerRepo.findTopEarnerNames(2));
        System.out.println("  Топ-2 найбільші договори     : " + contractRepo.findTopContractIdsByAmount(2));

        // 6. Групування та агрегація (groupingBy, counting, reduce / summaryStatistics)
        System.out.println("\n=== 6. Групування та агрегація ===");
        Map<LoanType, List<LoanContract>> groupedByType = contractRepo.groupByLoanType();
        groupedByType.forEach((type, list) ->
                System.out.println("  Тип кредиту " + type + ": " + list.size() + " шт."));

        Map<LoanType, Long> countsByType = contractRepo.countByLoanType();
        System.out.println("  Кількість договорів за типом (counting): " + countsByType);

        double totalPrincipal = contractRepo.calculateTotalPrincipal();
        DoubleSummaryStatistics incomeStats = borrowerRepo.getIncomeStatistics();
        System.out.printf("  Загальна сума кредитного портфеля (reduce): %.2f грн%n", totalPrincipal);
        System.out.printf("  Статистика доходів (summaryStatistics): середній=%.2f грн, макс=%.2f грн%n",
                incomeStats.getAverage(), incomeStats.getMax());

        // 7. Розгортання Optional через orElse / orElseGet (наявний і порожній результат)
        System.out.println("\n=== 7. Обробка Optional (orElse / orElseGet) ===");
        Borrower existing = borrowerRepo.findByIdentity("AA111222")
                .orElseGet(() -> new Borrower("ZZ000000", "Резервний клієнт", LocalDate.of(1990, 1, 1), 10000.0));
        System.out.println("  Знайдений позичальник за паспортом: " + existing.getFullName());

        Borrower missingBorrower = borrowerRepo.findFirstByNameContaining("Неіснуючий")
                .orElseGet(() -> new Borrower("ZZ999999", "Гість за замовчуванням", LocalDate.of(1990, 1, 1), 15000.0));
        System.out.println("  Порожній пошук (orElseGet): " + missingBorrower.getFullName());

        // 8. TreeSet із власним компаратором, не узгодженим з equals (лише за доходом)
        System.out.println("\n=== 8. TreeSet із власним компаратором (лише за доходом, не узгодженим з equals) ===");
        Set<Borrower> borrowersByIncomeOnly = new TreeSet<>(Comparator.comparingDouble(Borrower::getMonthlyIncome));
        borrowersByIncomeOnly.add(taras); // дохід 65 000.0
        borrowersByIncomeOnly.add(iryna); // інший паспорт, але теж дохід 65 000.0
        System.out.println("  Додано 2 різних позичальників з доходом 65 000 грн (Тарас та Ірина).");
        System.out.println("  Кількість елементів у TreeSet: " + borrowersByIncomeOnly.size()
                + " (залишився лише: " + borrowersByIncomeOnly.iterator().next().getFullName() + ")");

        // 9. Одноразовість Stream (IllegalStateException при повторному використанні)
        System.out.println("\n=== 9. Демонстрація одноразовості Stream ===");
        Stream<Borrower> borrowerStream = borrowerRepo.stream().filter(b -> b.getMonthlyIncome() > 30000.0);
        long highEarnersCount = borrowerStream.count();
        System.out.println("  Перша термінальна операція count(): " + highEarnersCount);
        try {
            borrowerStream.toList();
        } catch (IllegalStateException e) {
            System.out.println("  Очікуваний виняток при повторному використанні стріму: "
                    + e.getClass().getSimpleName() + " — " + e.getMessage());
        }

        log.info("Демонстрацію лабораторної роботи №5 успішно завершено");
    }
}