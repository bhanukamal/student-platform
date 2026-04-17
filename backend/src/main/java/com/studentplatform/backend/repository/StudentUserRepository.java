package com.studentplatform.backend.repository;

import com.studentplatform.backend.model.StudentUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentUserRepository extends JpaRepository<StudentUser, String> {
    Optional<StudentUser> findByEmail(String email);
}
