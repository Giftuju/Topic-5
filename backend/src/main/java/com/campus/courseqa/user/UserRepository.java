package com.campus.courseqa.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Database access for the users table. Spring Data JPA generates the SQL from the method names. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
