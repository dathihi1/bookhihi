package com.dathihi.identity.constant;

import lombok.Getter;

@Getter
public enum PredefinedPermission {
    // Book permissions
    BOOK_CREATE("BOOK_CREATE", "Create books"),
    BOOK_UPDATE("BOOK_UPDATE", "Update books"),
    BOOK_DELETE("BOOK_DELETE", "Delete books"),
    BOOK_READ("BOOK_READ", "Read books"),

    // Chapter permissions
    CHAPTER_CREATE("CHAPTER_CREATE", "Create chapters"),
    CHAPTER_UPDATE("CHAPTER_UPDATE", "Update chapters"),
    CHAPTER_DELETE("CHAPTER_DELETE", "Delete chapters"),
    CHAPTER_READ("CHAPTER_READ", "Read chapters"),

    // Comment permissions
    COMMENT_CREATE("COMMENT_CREATE", "Create comments"),
    COMMENT_UPDATE("COMMENT_UPDATE", "Update own comments"),
    COMMENT_DELETE("COMMENT_DELETE", "Delete own comments"),
    COMMENT_MODERATE("COMMENT_MODERATE", "Moderate all comments"),

    // User management permissions
    USER_CREATE("USER_CREATE", "Create users"),
    USER_UPDATE("USER_UPDATE", "Update user profiles"),
    USER_DELETE("USER_DELETE", "Delete users"),
    USER_READ("USER_READ", "Read user information"),

    // Role management permissions (admin only)
    ROLE_CREATE("ROLE_CREATE", "Create roles"),
    ROLE_UPDATE("ROLE_UPDATE", "Update roles"),
    ROLE_DELETE("ROLE_DELETE", "Delete roles"),
    ROLE_READ("ROLE_READ", "Read roles"),

    // Permission management (admin only)
    PERMISSION_MANAGE("PERMISSION_MANAGE", "Manage permissions");

    private final String name;
    private final String description;

    PredefinedPermission(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
