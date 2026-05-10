package com.prismguard.seed;

import com.prismguard.entity.AuditAction;
import com.prismguard.entity.CheckResult;
import com.prismguard.entity.Role;
import com.prismguard.entity.SecurityCheck;
import com.prismguard.entity.SystemConfig;
import com.prismguard.entity.UserAccount;
import com.prismguard.repository.AuditLogRepository;
import com.prismguard.repository.SecurityCheckRepository;
import com.prismguard.repository.SystemConfigRepository;
import com.prismguard.repository.UserRepository;
import com.prismguard.entity.AuditLog;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SecurityCheckRepository securityCheckRepository;
    private final SystemConfigRepository systemConfigRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      SecurityCheckRepository securityCheckRepository,
                      SystemConfigRepository systemConfigRepository,
                      AuditLogRepository auditLogRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.securityCheckRepository = securityCheckRepository;
        this.systemConfigRepository = systemConfigRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            UserAccount admin = userRepository.save(UserAccount.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("Admin@123456"))
                    .role(Role.ADMIN)
                    .build());
            UserAccount operator = userRepository.save(UserAccount.builder()
                    .username("operator")
                    .password(passwordEncoder.encode("Operator@123456"))
                    .role(Role.OPERATOR)
                    .build());
            UserAccount auditor = userRepository.save(UserAccount.builder()
                    .username("auditor")
                    .password(passwordEncoder.encode("Auditor@123456"))
                    .role(Role.AUDITOR)
                    .build());

            systemConfigRepository.saveAll(List.of(
                    SystemConfig.builder().configKey("DEFAULT_LOCATION").configValue("1号安检通道").build(),
                    SystemConfig.builder().configKey("DEPARTMENT_NAME").configValue("棱镜安检中心").build(),
                    SystemConfig.builder().configKey("ID_CARD_REQUIRED").configValue("false").build()
            ));

            List<SecurityCheck> sample = List.of(
                    buildCheck("张三", "110101199001011234", "刀具", "1号安检通道", CheckResult.FAIL, operator, "发现小刀一把", -2),
                    buildCheck("李四", null, "液体", "1号安检通道", CheckResult.PASS, operator, "无异常", -1),
                    buildCheck("王五", "110101199209093456", "金属", "2号安检通道", CheckResult.WARNING, operator, "随身金属物较多", -3),
                    buildCheck("赵六", null, "电子设备", "3号安检通道", CheckResult.PASS, operator, "笔记本电脑", -4),
                    buildCheck("陈晨", "110101198812120011", "行李箱", "1号安检通道", CheckResult.PASS, operator, "正常放行", -5)
            );
            securityCheckRepository.saveAll(sample);

            auditLogRepository.saveAll(List.of(
                    AuditLog.builder().user(admin).action(AuditAction.CREATE).target("security_check:seed").ipAddress("127.0.0.1").build(),
                    AuditLog.builder().user(admin).action(AuditAction.UPDATE).target("system_config:DEFAULT_LOCATION").ipAddress("127.0.0.1").build(),
                    AuditLog.builder().user(auditor).action(AuditAction.LOGIN).target("login:auditor").ipAddress("127.0.0.1").build()
            ));
        }
    }

    private SecurityCheck buildCheck(String personName, String idNumber, String itemType, String location,
                                     CheckResult result, UserAccount operator, String remarks, int daysOffset) {
        return SecurityCheck.builder()
                .personName(personName)
                .idNumber(idNumber)
                .itemType(itemType)
                .checkTime(LocalDateTime.now().plusDays(daysOffset))
                .location(location)
                .result(result)
                .operator(operator)
                .remarks(remarks)
                .build();
    }
}

