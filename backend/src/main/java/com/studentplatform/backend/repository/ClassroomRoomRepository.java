package com.studentplatform.backend.repository;

import com.studentplatform.backend.model.ClassroomRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClassroomRoomRepository extends JpaRepository<ClassroomRoom, String> {
    Optional<ClassroomRoom> findByRoomId(String roomId);
}
