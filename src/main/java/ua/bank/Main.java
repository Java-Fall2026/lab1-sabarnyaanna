package ua.bank;

import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.config.AppConfig;
import ua.bank.io.DataLoader;
import ua.bank.io.DataLoader.LoadReport;
import ua.bank.model.BankBranch;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;
import ua.bank.web.ApiServer;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        log.info("Starting application (Lab 7: Servlets and REST API)");

        AppConfig config = AppConfig.loadFromClasspath("app.properties");
        int serverPort = config.getRequiredInt("server.port");
        Path borrowersInput = config.getRequiredPath("data.borrowers.file");
        Path contractsInput = config.getRequiredPath("data.contracts.file");
        Path borrowersOutput = config.getRequiredPath("data.output.borrowers.file");
        Path contractsOutput = config.getRequiredPath("data.output.contracts.file");

        GenericRepository<BankBranch> branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        BorrowerRepository borrowerRepo = new BorrowerRepository();
        LoanContractRepository contractRepo = new LoanContractRepository();

        DataLoader loader = new DataLoader();
        LoadReport jsonReport = loader.loadJson(borrowersInput, branchRepo, borrowerRepo, contractRepo);
        LoadReport yamlReport = loader.loadYaml(contractsInput, branchRepo, borrowerRepo, contractRepo);

        System.out.printf("JSON завантажено: записів=%d, відхилено=%d%n",
                jsonReport.loadedCount(), jsonReport.rejectedEntries().size());
        System.out.printf("YAML завантажено: записів=%d, відхилено=%d%n",
                yamlReport.loadedCount(), yamlReport.rejectedEntries().size());
        System.out.printf("У репозиторіях: відділень=%d, позичальників=%d, договорів=%d%n",
                branchRepo.findAll().size(), borrowerRepo.findAll().size(), contractRepo.findAll().size());

        ApiServer server = new ApiServer(serverPort, borrowerRepo, contractRepo);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.stop();
                loader.saveJson(borrowersOutput, branchRepo, borrowerRepo, contractRepo);
                loader.saveYaml(contractsOutput, branchRepo, borrowerRepo, contractRepo);
                log.info("Repositories saved on shutdown to '{}' and '{}'", borrowersOutput, contractsOutput);
            } catch (Exception e) {
                log.error("Error during server shutdown and save: {}", e.getMessage(), e);
            }
        }));

        server.start();
        System.out.println("REST API сервер запущено за адресою: http://localhost:" + server.port());
        System.out.println("Натисніть Enter у консолі або Ctrl+C для зупинки сервера та збереження даних...");

        System.in.read();
        System.exit(0);
    }
}