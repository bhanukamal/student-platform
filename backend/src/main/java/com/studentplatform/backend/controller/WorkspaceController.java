package com.studentplatform.backend.controller;

import com.studentplatform.backend.model.ClassroomRoom;
import com.studentplatform.backend.model.StudentUser;
import com.studentplatform.backend.repository.ClassroomRoomRepository;
import com.studentplatform.backend.repository.StudentUserRepository;
import com.studentplatform.backend.security.StudentPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    @Value("${app.ide.base-url:http://localhost:3001}")
    private String ideBaseUrl;

    @Value("${app.ide.workspace-root:/mnt/c/Users/ggowt/Documents/student-platform/.classrooms}")
    private String ideWorkspaceRoot;

    @Value("${app.workspace.host-root:C:/Users/ggowt/Documents/student-platform/.classrooms}")
    private String hostWorkspaceRoot;

    private final StudentUserRepository studentUserRepository;
    private final ClassroomRoomRepository classroomRoomRepository;

    public WorkspaceController(
            StudentUserRepository studentUserRepository,
            ClassroomRoomRepository classroomRoomRepository
    ) {
        this.studentUserRepository = studentUserRepository;
        this.classroomRoomRepository = classroomRoomRepository;
    }

    @GetMapping("/files")
    public ResponseEntity<?> listFiles(
            @RequestParam String roomId,
            Authentication authentication
    ) {
        if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Access denied for this room"));
        }

        try {
            Path roomRoot = resolveSharedRoot(roomId);

            if (!Files.exists(roomRoot)) {
                return ResponseEntity.ok(Map.of(
                        "roomId", normalizeRoom(roomId),
                        "files", List.of()
                ));
            }

            List<String> files = Files.walk(roomRoot)
                    .filter(Files::isRegularFile)
                    .map(path -> roomRoot.relativize(path).toString().replace("\\", "/"))
                    .sorted(Comparator.naturalOrder())
                    .limit(500)
                    .toList();

            return ResponseEntity.ok(Map.of(
                    "roomId", normalizeRoom(roomId),
                    "files", files
            ));
        } catch (IOException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unable to list files"));
        }
    }

    @PostMapping("/folders")
    public ResponseEntity<?> createFolder(
            @RequestBody Map<String, String> body,
            Authentication authentication
    ) {
        try {
            String roomId = body.getOrDefault("roomId", "classroom-room");
            if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Access denied for this room"));
            }

            String relativePath = sanitizeRelativePath(body.getOrDefault("path", ""));

            if (relativePath.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Folder path is required"));
            }

            Path roomRoot = resolveSharedRoot(roomId);
            Path folder = safeResolve(roomRoot, relativePath);
            Files.createDirectories(folder);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "Folder created",
                    "path", relativePath,
                    "roomId", normalizeRoom(roomId)
            ));
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Unable to create folder"));
        }
    }

    @PostMapping("/files")
    public ResponseEntity<?> createFile(
            @RequestBody Map<String, String> body,
            Authentication authentication
    ) {
        try {
            String roomId = body.getOrDefault("roomId", "classroom-room");
            if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Access denied for this room"));
            }

            String relativePath = sanitizeRelativePath(body.getOrDefault("path", ""));
            String content = body.getOrDefault("content", "");

            if (relativePath.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "File path is required"));
            }

            Path roomRoot = resolveSharedRoot(roomId);
            Path filePath = safeResolve(roomRoot, relativePath);
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, content, StandardCharsets.UTF_8);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "File created",
                    "path", relativePath,
                    "roomId", normalizeRoom(roomId)
            ));
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Unable to create file"));
        }
    }

    @PostMapping("/upload-folder")
    public ResponseEntity<?> uploadFolder(
            @RequestParam String roomId,
            @RequestParam("files") List<MultipartFile> files,
            Authentication authentication
    ) {
        if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied for this room"));
        }

        if (files == null || files.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No files were uploaded"));
        }

        int uploadedCount = 0;
        Set<String> uploadedFolders = new LinkedHashSet<>();

        try {
            Path roomRoot = resolveSharedRoot(roomId);
            Files.createDirectories(roomRoot);

            for (MultipartFile multipartFile : files) {
                if (multipartFile == null || multipartFile.isEmpty()) {
                    continue;
                }

                String originalName = multipartFile.getOriginalFilename();
                String relativePath = sanitizeRelativePath(originalName == null ? "" : originalName);
                if (relativePath.isBlank()) {
                    continue;
                }

                int slashIndex = relativePath.indexOf('/');
                if (slashIndex > 0) {
                    uploadedFolders.add(relativePath.substring(0, slashIndex));
                }

                Path targetFile = safeResolve(roomRoot, relativePath);
                Files.createDirectories(targetFile.getParent());

                try (InputStream inputStream = multipartFile.getInputStream()) {
                    Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
                }

                uploadedCount++;
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "Folder uploaded",
                    "uploadedFiles", uploadedCount,
                    "roomId", normalizeRoom(roomId),
                    "uploadedFolders", uploadedFolders.stream().sorted().toList()
            ));
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Unable to upload folder"));
        }
    }

    @GetMapping("/url")
    public ResponseEntity<?> getWorkspaceUrl(
            @RequestParam String roomId,
            Authentication authentication
    ) {
        if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied for this room"));
        }

        String safeRoom = normalizeRoom(roomId);

        try {
            Files.createDirectories(resolveRoomRoot(roomId));
        } catch (IOException ignored) {
        }

        String workspacePath = resolveWorkspacePath(ideWorkspaceRoot, roomId);
        String url = buildWorkspaceUrl(ideBaseUrl, workspacePath);

        return ResponseEntity.ok(Map.of(
                "url", url,
                "roomId", safeRoom
        ));
    }

    @GetMapping("/open-url")
        public ResponseEntity<?> getOpenFileUrl(
            @RequestParam String roomId,
            @RequestParam String path,
            Authentication authentication
    ) {
        if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Access denied for this room"));
        }

        String safeRoom = normalizeRoom(roomId);
        String cleanPath = sanitizeRelativePath(path);

        String workspacePath = resolveWorkspacePath(ideWorkspaceRoot, roomId);
        String filePath = workspacePath + "/" + cleanPath;

        String encodedWorkspace = URLEncoder.encode(workspacePath, StandardCharsets.UTF_8);
        String encodedFile = URLEncoder.encode(filePath, StandardCharsets.UTF_8);
        String url = ideBaseUrl + "/?folder=" + encodedWorkspace + "&file=" + encodedFile;

        return ResponseEntity.ok(Map.of(
                "url", url,
                "roomId", safeRoom,
                "path", cleanPath
        ));
    }

    @GetMapping("/folder-url")
    public ResponseEntity<?> getOpenFolderUrl(
            @RequestParam String roomId,
            @RequestParam String path,
            Authentication authentication
    ) {
        if (!canAccessRoom(authentication, roomId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied for this room"));
        }

        String safeRoom = normalizeRoom(roomId);
        String cleanPath = sanitizeRelativePath(path);
        if (cleanPath.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Folder path is required"));
        }

        String workspacePath = resolveWorkspacePath(ideWorkspaceRoot, roomId) + "/" + cleanPath;
        String encodedWorkspace = URLEncoder.encode(workspacePath, StandardCharsets.UTF_8);
        String url = ideBaseUrl + "/?folder=" + encodedWorkspace;

        return ResponseEntity.ok(Map.of(
                "url", url,
                "roomId", safeRoom,
                "path", cleanPath
        ));
    }

    private Path resolveRoomRoot(String roomId) {
        Path hostRoot = Paths.get(hostWorkspaceRoot).normalize();
        Path roomRoot = hostRoot.resolve(normalizeRoom(roomId)).normalize();

        if (!roomRoot.startsWith(hostRoot)) {
            throw new IllegalArgumentException("Invalid room path");
        }

        return roomRoot;
    }

    private Path resolveSharedRoot(String roomId) {
        Path roomRoot = resolveRoomRoot(roomId);
        Optional<ClassroomRoom> roomOptional = classroomRoomRepository.findByRoomId(normalizeRoom(roomId));

        if (roomOptional.isEmpty()) {
            return roomRoot;
        }

        String sharedFolderPath = sanitizeRelativePath(roomOptional.get().getSharedFolderPath());
        if (sharedFolderPath.isBlank()) {
            return roomRoot;
        }

        return safeResolve(roomRoot, sharedFolderPath);
    }

    private String resolveWorkspacePath(String workspaceRoot, String roomId) {
        String safeRoom = normalizeRoom(roomId);
        Optional<ClassroomRoom> roomOptional = classroomRoomRepository.findByRoomId(safeRoom);

        if (roomOptional.isEmpty()) {
            return workspaceRoot + "/" + safeRoom;
        }

        String sharedFolderPath = sanitizeRelativePath(roomOptional.get().getSharedFolderPath());
        if (sharedFolderPath.isBlank()) {
            return workspaceRoot + "/" + safeRoom;
        }

        return workspaceRoot + "/" + safeRoom + "/" + sharedFolderPath;
    }

    private String buildWorkspaceUrl(String baseUrl, String workspacePath) {
        String encodedWorkspace = URLEncoder.encode(workspacePath, StandardCharsets.UTF_8);
        return baseUrl + "/?folder=" + encodedWorkspace;
    }

    private boolean canAccessRoom(Authentication authentication, String roomId) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null || principal.userId() == null) {
            return false;
        }

        String safeRoom = normalizeRoom(roomId);
        StudentUser user = studentUserRepository.findById(Objects.requireNonNull(principal.userId())).orElse(null);
        if (user == null) {
            return false;
        }

        Optional<ClassroomRoom> roomOptional = classroomRoomRepository.findByRoomId(safeRoom);
        if (roomOptional.isPresent()) {
            ClassroomRoom room = roomOptional.get();
            if (principal.userId().equals(room.getOwnerId())) {
                return true;
            }

            return user.getJoinedRoomIds() != null && user.getJoinedRoomIds().contains(safeRoom);
        }

        // If no protected room exists for this id, allow normal workspace usage.
        return true;
    }

    private StudentPrincipal extractPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof StudentPrincipal principal)) {
            return null;
        }
        return principal;
    }

    private Path safeResolve(Path base, String relativePath) {
        Path candidate = base.resolve(relativePath).normalize();
        if (!candidate.startsWith(base)) {
            throw new IllegalArgumentException("Invalid path");
        }
        return candidate;
    }

    private String normalizeRoom(String roomId) {
        String normalizedRoom = roomId == null
                ? ""
                : roomId.replaceAll("[^a-zA-Z0-9_-]", "-").toLowerCase();
        return normalizedRoom.isBlank() ? "classroom-room" : normalizedRoom;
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
