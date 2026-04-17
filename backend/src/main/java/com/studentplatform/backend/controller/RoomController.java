package com.studentplatform.backend.controller;

import com.studentplatform.backend.model.ClassroomRoom;
import com.studentplatform.backend.model.StudentUser;
import com.studentplatform.backend.repository.ClassroomRoomRepository;
import com.studentplatform.backend.repository.StudentUserRepository;
import com.studentplatform.backend.security.StudentPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/classrooms")
public class RoomController {

    private final ClassroomRoomRepository classroomRoomRepository;
    private final StudentUserRepository studentUserRepository;
    private final PasswordEncoder passwordEncoder;

    public RoomController(
            ClassroomRoomRepository classroomRoomRepository,
            StudentUserRepository studentUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.classroomRoomRepository = classroomRoomRepository;
        this.studentUserRepository = studentUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<?> createRoom(@RequestBody Map<String, String> body, Authentication authentication) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        String roomId = normalizeRoom(body.getOrDefault("roomId", ""));
        String password = body.getOrDefault("password", "").trim();
        String folderPath = sanitizeRelativePath(body.getOrDefault("folderPath", ""));

        if (!StringUtils.hasText(roomId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room ID is required"));
        }

        if (password.length() < 4) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room password must be at least 4 characters"));
        }

        if (classroomRoomRepository.findByRoomId(roomId).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Room already exists"));
        }

        StudentUser user = studentUserRepository.findById(Objects.requireNonNull(principal.userId())).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "User not found"));
        }

        ClassroomRoom room = new ClassroomRoom();
        room.setRoomId(roomId);
        room.setOwnerId(principal.userId());
        room.setPasswordHash(passwordEncoder.encode(password));
        room.setSharedFolderPath(folderPath);
        room.setCreatedAt(Instant.now());
        classroomRoomRepository.save(room);

        if (!user.getJoinedRoomIds().contains(roomId)) {
            user.getJoinedRoomIds().add(roomId);
            studentUserRepository.save(user);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "roomId", roomId,
                "folderPath", folderPath,
                "message", "Room created"
        ));
    }

    @PostMapping("/join")
    public ResponseEntity<?> joinRoom(@RequestBody Map<String, String> body, Authentication authentication) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        String roomId = normalizeRoom(body.getOrDefault("roomId", ""));
        String password = body.getOrDefault("password", "").trim();

        if (!StringUtils.hasText(roomId) || !StringUtils.hasText(password)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room ID and password are required"));
        }

        ClassroomRoom room = classroomRoomRepository.findByRoomId(roomId).orElse(null);
        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Room not found"));
        }

        if (!passwordEncoder.matches(password, room.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid room password"));
        }

        StudentUser user = studentUserRepository.findById(Objects.requireNonNull(principal.userId())).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "User not found"));
        }

        if (user.getJoinedRoomIds() == null) {
            user.setJoinedRoomIds(new ArrayList<>());
        }

        if (!user.getJoinedRoomIds().contains(roomId)) {
            user.getJoinedRoomIds().add(roomId);
            studentUserRepository.save(user);
        }

        return ResponseEntity.ok(Map.of(
                "roomId", roomId,
                "folderPath", room.getSharedFolderPath() == null ? "" : room.getSharedFolderPath(),
                "message", "Joined room successfully"
        ));
    }

    private StudentPrincipal extractPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof StudentPrincipal principal)) {
            return null;
        }
        return principal;
    }

    private String normalizeRoom(String roomId) {
        String normalizedRoom = roomId == null
                ? ""
                : roomId.trim().replaceAll("[^a-zA-Z0-9_-]", "-").toLowerCase();
        return normalizedRoom;
    }

    private String sanitizeRelativePath(String value) {
        if (value == null) {
            return "";
        }

        String cleaned = value.trim().replace("\\", "/");
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1);
        }

        if (cleaned.contains("..")) {
            throw new IllegalArgumentException("Invalid path");
        }

        return cleaned;
    }
}
