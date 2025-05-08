package com.team109.javara.global.common.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static io.netty.util.internal.StringUtil.escapeCsv;

@Component
@Slf4j
@Profile({"prod"}) //서버에서 실행할때만 nohup java -jar "$JAR_FILE" --spring.profiles.active="prod" > "$LOG_FILE" 2>&1 &
public class DatabaseBackupScheduler {

    @Value("${spring.datasource.url}")
    private String dbUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${app.backup.directory:/tmp/db_backups}")
    private String backupDirectory;

    @Value("${app.backup.mysqldump.path:mysqldump}")
    private String mysqldumpPath;

    @Value("${app.backup.retention.days:30}")
    private int retentionDays;

    // 매주 일요일 새벽 1시에 실행
    @Scheduled(cron = "${app.backup.schedule:0 0 1 * * 0}")
    public void backupDatabase() {
        log.info("Starting scheduled database backup process");

        String dbName = extractDbNameFromUrl(dbUrl);
        if (dbName == null) {
            log.error("Could not extract database name from URL: {}", dbUrl);
            return;
        }

        // 백업 파일명 생성 (날짜 포함)
        String dateSuffix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String backupFileName = dbName + "_backup_" + dateSuffix + ".sql";
        String fullBackupPath = backupDirectory + File.separator + backupFileName;

        // 백업 디렉토리 생성
        createBackupDirectory();

        // 백업 실행
        performBackup(dbName, fullBackupPath);

        // 오래된 백업 파일 정리
        cleanupOldBackups();
    }

    private void createBackupDirectory() {
        File dir = new File(backupDirectory);
        if (!dir.exists()) {
            if (!dir.mkdirs()) {
                log.error("Failed to create backup directory: {}", backupDirectory);
            } else {
                log.info("Created backup directory: {}", backupDirectory);
            }
        }
    }

    private void performBackup(String dbName, String fullBackupPath) {
        // mysqldump 명령어 구성 - .my.cnf 파일 활용 권장
        String command = String.format("%s -u%s %s", mysqldumpPath, dbUsername, dbName);
        log.info("Starting database backup for {} to {}", dbName, fullBackupPath);

        ProcessBuilder processBuilder = new ProcessBuilder();

        // OS에 따라 명령어 구성 (Windows vs Linux/Mac)
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            processBuilder.command("cmd.exe", "/c", command + " > \"" + fullBackupPath + "\"");
        } else {
            processBuilder.command("/bin/sh", "-c", command + " > " + fullBackupPath);
        }

        try {
            Process process = processBuilder.start();

            // 오류 스트림 읽기 (중요: 에러 메시지 캡처)
            StringBuilder errorOutput = new StringBuilder();
            try (BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = errorReader.readLine()) != null) {
                    errorOutput.append(line).append("\n");
                }
            }

            // 프로세스 완료 대기 (타임아웃 설정)
            boolean finished = process.waitFor(10, TimeUnit.MINUTES);

            if (finished && process.exitValue() == 0) {
                File backupFile = new File(fullBackupPath);
                if (backupFile.exists() && backupFile.length() > 0) {
                    log.info("Database backup created successfully: {} (Size: {} bytes)",
                            fullBackupPath, backupFile.length());
                } else {
                    log.warn("Backup process completed but file is empty or missing: {}", fullBackupPath);
                }
            } else {
                log.error("Error occurred during database backup. Exit code: {}, Error: {}",
                        finished ? process.exitValue() : "Timeout", errorOutput);
            }
        } catch (IOException | InterruptedException e) {
            log.error("Exception occurred during backup process for " + dbName, e);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void cleanupOldBackups() {
        File dir = new File(backupDirectory);
        if (!dir.exists() || !dir.isDirectory()) {
            return;
        }

        LocalDate cutoffDate = LocalDate.now().minusDays(retentionDays);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));

        if (files != null) {
            for (File file : files) {
                try {
                    // 파일명에서 날짜 추출 (예: dbname_backup_20240501.sql)
                    String fileName = file.getName();
                    int dateStartIndex = fileName.lastIndexOf("_") + 1;
                    int dateEndIndex = fileName.lastIndexOf(".");

                    if (dateStartIndex > 0 && dateEndIndex > dateStartIndex) {
                        String dateStr = fileName.substring(dateStartIndex, dateEndIndex);
                        LocalDate fileDate = LocalDate.parse(dateStr,
                                DateTimeFormatter.ofPattern("yyyyMMdd"));

                        if (fileDate.isBefore(cutoffDate)) {
                            if (file.delete()) {
                                log.info("Deleted old backup file: {}", fileName);
                            } else {
                                log.warn("Failed to delete old backup file: {}", fileName);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Error while processing backup file: {}", file.getName(), e);
                }
            }
        }
    }

    // JDBC URL에서 DB 이름 추출
    private String extractDbNameFromUrl(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }

        try {
            // 예: jdbc:mariadb://localhost:3306/dbname?options
            int lastSlash = url.lastIndexOf('/');
            if (lastSlash == -1 || lastSlash == url.length() - 1) {
                return null;
            }

            String dbNameAndParams = url.substring(lastSlash + 1);
            int questionMark = dbNameAndParams.indexOf('?');

            if (questionMark != -1) {
                return dbNameAndParams.substring(0, questionMark);
            }
            return dbNameAndParams;
        } catch (Exception e) {
            log.warn("Failed to parse DB name from URL: {}", url, e);
            return null;
        }
    }
}