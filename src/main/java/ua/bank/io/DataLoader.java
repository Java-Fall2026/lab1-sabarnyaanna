package ua.bank.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;

public class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public record LoadReport(int loadedCount, List<String> rejectedEntries) {
        public LoadReport {
            rejectedEntries = Collections.unmodifiableList(new ArrayList<>(rejectedEntries));
        }
    }

    public record BankDataSnapshot(
            List<BankBranch> branches,
            List<Borrower> borrowers,
            List<LoanContract> contracts
    ) {
        public BankDataSnapshot {
            branches = branches == null ? List.of() : List.copyOf(branches);
            borrowers = borrowers == null ? List.of() : List.copyOf(borrowers);
            contracts = contracts == null ? List.of() : List.copyOf(contracts);
        }
    }

    public DataLoader() {
        this.jsonMapper = configureMapper(new ObjectMapper());
        this.yamlMapper = configureMapper(new ObjectMapper(new YAMLFactory()));
    }

    private ObjectMapper configureMapper(ObjectMapper mapper) {
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    public LoadReport loadJson(
            Path filePath,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) {
        return loadFromFile(filePath, jsonMapper, "JSON", branchRepo, borrowerRepo, contractRepo);
    }

    public LoadReport loadYaml(
            Path filePath,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) {
        return loadFromFile(filePath, yamlMapper, "YAML", branchRepo, borrowerRepo, contractRepo);
    }

    private LoadReport loadFromFile(
            Path filePath,
            ObjectMapper mapper,
            String format,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) {
        Objects.requireNonNull(branchRepo, "branchRepo must not be null");
        Objects.requireNonNull(borrowerRepo, "borrowerRepo must not be null");
        Objects.requireNonNull(contractRepo, "contractRepo must not be null");

        List<String> rejected = new ArrayList<>();
        if (filePath == null || !Files.exists(filePath)) {
            String msg = "File not found [" + format + "]: " + filePath;
            log.warn(msg);
            rejected.add(msg);
            return new LoadReport(0, rejected);
        }

        BankDataSnapshot snapshot;
        try {
            snapshot = mapper.readValue(filePath.toFile(), BankDataSnapshot.class);
        } catch (IOException | RuntimeException e) {
            String msg = "Corrupted or unreadable " + format + " file '" + filePath.getFileName() + "': " + e.getMessage();
            log.warn(msg);
            rejected.add(msg);
            return new LoadReport(0, rejected);
        }

        if (snapshot == null) {
            String msg = "Empty " + format + " snapshot in file: " + filePath.getFileName();
            log.warn(msg);
            rejected.add(msg);
            return new LoadReport(0, rejected);
        }

        int loaded = 0;

        for (BankBranch branch : snapshot.branches()) {
            try {
                if (branch != null && branchRepo.findByIdentity(branch.branchCode()).isPresent()) {
                    rejected.add("Duplicate BankBranch: " + branch.branchCode());
                } else {
                    branchRepo.add(branch);
                    loaded++;
                }
            } catch (RuntimeException e) {
                log.warn("Rejected BankBranch record: {}", e.getMessage());
                rejected.add("Invalid BankBranch: " + e.getMessage());
            }
        }

        for (Borrower borrower : snapshot.borrowers()) {
            try {
                if (borrower != null && borrowerRepo.findByIdentity(borrower.getPassportNum()).isPresent()) {
                    rejected.add("Duplicate Borrower: " + borrower.getPassportNum());
                } else {
                    borrowerRepo.add(borrower);
                    loaded++;
                }
            } catch (RuntimeException e) {
                log.warn("Rejected Borrower record: {}", e.getMessage());
                rejected.add("Invalid Borrower: " + e.getMessage());
            }
        }

        for (LoanContract contract : snapshot.contracts()) {
            try {
                if (contract != null && contractRepo.findByIdentity(contract.contractId()).isPresent()) {
                    rejected.add("Duplicate LoanContract: " + contract.contractId());
                } else {
                    contractRepo.add(contract);
                    loaded++;
                }
            } catch (RuntimeException e) {
                log.warn("Rejected LoanContract record: {}", e.getMessage());
                rejected.add("Invalid LoanContract: " + e.getMessage());
            }
        }

        log.info("Loaded {} records from {} ({}), rejected: {}", loaded, filePath.getFileName(), format, rejected.size());
        return new LoadReport(loaded, rejected);
    }

    public void saveJson(
            Path filePath,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) throws IOException {
        saveToFile(filePath, jsonMapper, "JSON", branchRepo, borrowerRepo, contractRepo);
    }

    public void saveYaml(
            Path filePath,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) throws IOException {
        saveToFile(filePath, yamlMapper, "YAML", branchRepo, borrowerRepo, contractRepo);
    }

    private void saveToFile(
            Path filePath,
            ObjectMapper mapper,
            String format,
            GenericRepository<BankBranch> branchRepo,
            BorrowerRepository borrowerRepo,
            LoanContractRepository contractRepo
    ) throws IOException {
        Objects.requireNonNull(filePath, "filePath must not be null");
        if (filePath.getParent() != null) {
            Files.createDirectories(filePath.getParent());
        }
        BankDataSnapshot snapshot = new BankDataSnapshot(
                branchRepo.findAll(),
                borrowerRepo.findAll(),
                contractRepo.findAll()
        );
        mapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), snapshot);
        log.info("Saved snapshot to {} ({})", filePath, format);
    }
}