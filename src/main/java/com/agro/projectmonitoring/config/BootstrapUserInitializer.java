package com.agro.projectmonitoring.config;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.util.MobileNumberUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapUserInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final BootstrapUserProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            log.info("Bootstrap user creation is disabled");
            return;
        }

        createCmdIfRequired();
        createDeveloperAdminIfRequired();
    }

    private void createCmdIfRequired() {
        BootstrapUserProperties.BootstrapUser cmd =
                properties.cmd();

        validateConfiguration(cmd, "CMD");

        if (userRepository.existsByRole(Role.CMD)) {
            log.info("CMD user already exists. Bootstrap skipped.");
            return;
        }

        String mobileNumber =
                MobileNumberUtil.normalize(cmd.mobile());

        validateDuplicateData(
                mobileNumber,
                cmd.employeeCode()
        );

        User user = User.createBootstrapUser(
                cmd.name().trim(),
                mobileNumber,
                cmd.employeeCode().trim().toUpperCase(),
                Role.CMD
        );

        userRepository.save(user);

        log.info(
                "Initial CMD user created with employee code: {}",
                cmd.employeeCode()
        );
    }

    private void createDeveloperAdminIfRequired() {
        BootstrapUserProperties.BootstrapUser developerAdmin =
                properties.developerAdmin();

        validateConfiguration(
                developerAdmin,
                "DEVELOPER_ADMIN"
        );

        if (userRepository.existsByRole(Role.DEVELOPER_ADMIN)) {
            log.info(
                    "Developer Admin already exists. Bootstrap skipped."
            );
            return;
        }

        String mobileNumber =
                MobileNumberUtil.normalize(
                        developerAdmin.mobile()
                );

        validateDuplicateData(
                mobileNumber,
                developerAdmin.employeeCode()
        );

        User user = User.createBootstrapUser(
                developerAdmin.name().trim(),
                mobileNumber,
                developerAdmin.employeeCode()
                        .trim()
                        .toUpperCase(),
                Role.DEVELOPER_ADMIN
        );

        userRepository.save(user);

        log.info(
                "Initial Developer Admin created with employee code: {}",
                developerAdmin.employeeCode()
        );
    }

    private void validateConfiguration(
            BootstrapUserProperties.BootstrapUser user,
            String roleName
    ) {
        if (user == null) {
            throw new IllegalStateException(
                    roleName + " bootstrap configuration is missing"
            );
        }

        if (user.name() == null || user.name().isBlank()) {
            throw new IllegalStateException(
                    roleName + " name is required"
            );
        }

        if (user.mobile() == null || user.mobile().isBlank()) {
            throw new IllegalStateException(
                    roleName + " mobile number is required"
            );
        }

        if (
                user.employeeCode() == null
                        || user.employeeCode().isBlank()
        ) {
            throw new IllegalStateException(
                    roleName + " employee code is required"
            );
        }
    }

    private void validateDuplicateData(
            String mobileNumber,
            String employeeCode
    ) {
        if (userRepository.existsByMobileNumber(mobileNumber)) {
            throw new IllegalStateException(
                    "Mobile number is already registered: "
                            + mobileNumber
            );
        }

        if (
                userRepository.existsByEmployeeCode(
                        employeeCode.trim().toUpperCase()
                )
        ) {
            throw new IllegalStateException(
                    "Employee code is already registered: "
                            + employeeCode
            );
        }
    }
}