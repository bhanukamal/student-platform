package com.studentplatform.backend.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "student_users")
public class StudentUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String email;

    private String name;
    private String passwordHash;
    private Instant createdAt;
    private Boolean googleDriveConnected;
    private String googleDriveEmail;
    private String googleDriveRefreshToken;
    private String googleDriveAccessToken;
    private Instant googleDriveAccessTokenExpiresAt;
    private String googleDriveRootFolderId;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "student_user_joined_rooms", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "room_id")
    private List<String> joinedRoomIds = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getGoogleDriveConnected() {
        return googleDriveConnected;
    }

    public void setGoogleDriveConnected(Boolean googleDriveConnected) {
        this.googleDriveConnected = googleDriveConnected;
    }

    public String getGoogleDriveEmail() {
        return googleDriveEmail;
    }

    public void setGoogleDriveEmail(String googleDriveEmail) {
        this.googleDriveEmail = googleDriveEmail;
    }

    public String getGoogleDriveRefreshToken() {
        return googleDriveRefreshToken;
    }

    public void setGoogleDriveRefreshToken(String googleDriveRefreshToken) {
        this.googleDriveRefreshToken = googleDriveRefreshToken;
    }

    public String getGoogleDriveAccessToken() {
        return googleDriveAccessToken;
    }

    public void setGoogleDriveAccessToken(String googleDriveAccessToken) {
        this.googleDriveAccessToken = googleDriveAccessToken;
    }

    public Instant getGoogleDriveAccessTokenExpiresAt() {
        return googleDriveAccessTokenExpiresAt;
    }

    public void setGoogleDriveAccessTokenExpiresAt(Instant googleDriveAccessTokenExpiresAt) {
        this.googleDriveAccessTokenExpiresAt = googleDriveAccessTokenExpiresAt;
    }

    public String getGoogleDriveRootFolderId() {
        return googleDriveRootFolderId;
    }

    public void setGoogleDriveRootFolderId(String googleDriveRootFolderId) {
        this.googleDriveRootFolderId = googleDriveRootFolderId;
    }

    public List<String> getJoinedRoomIds() {
        if (joinedRoomIds == null) {
            joinedRoomIds = new ArrayList<>();
        }
        return joinedRoomIds;
    }

    public void setJoinedRoomIds(List<String> joinedRoomIds) {
        this.joinedRoomIds = joinedRoomIds;
    }
}
