package com.hrmspro.modules.settings.repository;

import com.hrmspro.modules.settings.domain.UserPreference;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPreferenceRepository extends JpaRepository<UserPreference, UUID> {
    Optional<UserPreference> findByUser_Id(UUID userId);
}
