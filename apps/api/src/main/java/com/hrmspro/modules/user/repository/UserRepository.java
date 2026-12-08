package com.hrmspro.modules.user.repository;

import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByEmployeeIdIgnoreCase(String employeeId);

    boolean existsByEmployeeIdIgnoreCaseAndIdNot(String employeeId, UUID id);

    long countByDepartmentIgnoreCase(String department);

    List<User> findByDepartmentIgnoreCaseOrderByFirstNameAscLastNameAsc(String department);

    List<User> findByRoleInAndStatus(Collection<Role> roles, AccountStatus status);

    @Query("SELECT LOWER(u.department), COUNT(u) FROM User u GROUP BY LOWER(u.department)")
    List<Object[]> countUsersGroupedByDepartment();

    @Modifying
    @Query("UPDATE User u SET u.department = :newDepartment WHERE LOWER(u.department) = LOWER(:oldDepartment)")
    int updateDepartmentNameIgnoreCase(@Param("oldDepartment") String oldDepartment, @Param("newDepartment") String newDepartment);
}

