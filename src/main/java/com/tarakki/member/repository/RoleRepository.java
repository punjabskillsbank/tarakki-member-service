package com.tarakki.member.repository;

import com.tarakki.common.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleId(Long roleId);

    Optional<Role> findByRoleName(String roleName);

    @Query(value = """
            SELECT p.permission_name
            FROM permissions p
            INNER JOIN role_permissions rp ON rp.permission_id = p.permission_id
            WHERE rp.role_id = :roleId
            """, nativeQuery = true)
    List<String> findPermissionNamesByRoleId(@Param("roleId") Long roleId);
}
