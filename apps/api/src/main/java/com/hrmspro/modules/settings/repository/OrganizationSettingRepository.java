package com.hrmspro.modules.settings.repository;

import com.hrmspro.modules.settings.domain.OrganizationSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationSettingRepository extends JpaRepository<OrganizationSetting, UUID> {
    Optional<OrganizationSetting> findBySettingKey(String settingKey);
}
