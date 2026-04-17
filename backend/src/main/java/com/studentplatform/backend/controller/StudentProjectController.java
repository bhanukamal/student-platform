package com.studentplatform.backend.controller;

import com.studentplatform.backend.model.StudentProject;
import com.studentplatform.backend.repository.StudentProjectRepository;
import com.studentplatform.backend.security.StudentPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StudentProjectController {

    private final StudentProjectRepository studentProjectRepository;

    public StudentProjectController(StudentProjectRepository studentProjectRepository) {
        this.studentProjectRepository = studentProjectRepository;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "ok", true,
                "service", "student-platform-backend",
                "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/projects")
    public List<StudentProject> getProjects(Authentication authentication) {
        StudentPrincipal principal = (StudentPrincipal) authentication.getPrincipal();
        return studentProjectRepository.findByOwnerIdOrderByUpdatedAtDesc(principal.userId());
    }

    @PostMapping("/projects")
    public ResponseEntity<StudentProject> createProject(
            @Valid @RequestBody StudentProject project,
            Authentication authentication
    ) {
        StudentPrincipal principal = (StudentPrincipal) authentication.getPrincipal();
        Instant now = Instant.now();
        project.setOwnerId(principal.userId());
        project.setCreatedAt(now);
        project.setUpdatedAt(now);
        StudentProject savedProject = studentProjectRepository.save(project);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedProject);
    }
}
