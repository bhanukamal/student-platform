package com.studentplatform.backend.repository;

import com.studentplatform.backend.model.StudentProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentProjectRepository extends JpaRepository<StudentProject, String> {
	List<StudentProject> findByOwnerIdOrderByUpdatedAtDesc(String ownerId);
}
