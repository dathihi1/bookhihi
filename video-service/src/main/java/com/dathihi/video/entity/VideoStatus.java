package com.dathihi.video.entity;

public enum VideoStatus {
    // Upload states
    UPLOADING("Uploading"),
    UPLOAD_COMPLETE("Upload Complete"),
    UPLOAD_FAILED("Upload Failed"),

    // Processing states
    PENDING("Pending Processing"),
    PROCESSING("Processing"),
    TRANSCODING("Transcoding"),
    THUMBNAIL_GENERATING("Generating Thumbnails"),
    PREVIEW_GENERATING("Generating Preview"),
    METADATA_EXTRACTING("Extracting Metadata"),
    DRM_PROCESSING("Applying DRM"),

    // Completion states
    COMPLETED("Processing Complete"),
    PUBLISHED("Published"),
    SCHEDULED("Scheduled for Publish"),

    // Error states
    FAILED("Processing Failed"),
    TRANSCODE_FAILED("Transcode Failed"),
    ENCRYPTION_FAILED("Encryption Failed"),
    VALIDATION_FAILED("Validation Failed"),

    // Management states
    DRAFT("Draft"),
    REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    PUBLISHED_WITH_RESTRICTIONS("Published with Restrictions"),

    // Archive states
    ARCHIVED("Archived"),
    DELETED("Deleted"),
    EXPIRED("Expired"),
    RESTRICTED("Restricted"),

    // Live streaming states
    LIVE_SCHEDULED("Live Stream Scheduled"),
    LIVE_STARTING("Live Stream Starting"),
    LIVE_ACTIVE("Live Stream Active"),
    LIVE_ENDED("Live Stream Ended"),
    LIVE_FAILED("Live Stream Failed");

    private final String displayName;

    VideoStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isUploadState() {
        return this == UPLOADING || this == UPLOAD_COMPLETE || this == UPLOAD_FAILED;
    }

    public boolean isProcessingState() {
        return this == PENDING || this == PROCESSING || this == TRANSCODING ||
               this == THUMBNAIL_GENERATING || this == PREVIEW_GENERATING ||
               this == METADATA_EXTRACTING || this == DRM_PROCESSING;
    }

    public boolean isCompletedState() {
        return this == COMPLETED || this == PUBLISHED || this == SCHEDULED;
    }

    public boolean isErrorState() {
        return this == FAILED || this == TRANSCODE_FAILED || this == ENCRYPTION_FAILED ||
               this == VALIDATION_FAILED || this == LIVE_FAILED;
    }

    public boolean isManagementState() {
        return this == DRAFT || this == REVIEW || this == APPROVED || this == REJECTED ||
               this == PUBLISHED_WITH_RESTRICTIONS;
    }

    public boolean isArchiveState() {
        return this == ARCHIVED || this == DELETED || this == EXPIRED || this == RESTRICTED;
    }

    public boolean isLiveStreamState() {
        return this == LIVE_SCHEDULED || this == LIVE_STARTING || this == LIVE_ACTIVE ||
               this == LIVE_ENDED || this == LIVE_FAILED;
    }

    public boolean isActiveState() {
        return isProcessingState() || isCompletedState() || isLiveStreamState();
    }

    public boolean isPublicState() {
        return this == PUBLISHED || this == PUBLISHED_WITH_RESTRICTIONS;
    }

    public boolean isAccessibleState() {
        return this == PUBLISHED || this == PUBLISHED_WITH_RESTRICTIONS || this == LIVE_ACTIVE;
    }

    public boolean requiresAction() {
        return this == PENDING || this == FAILED || this == REJECTED ||
               this == REVIEW || this == SCHEDULED || this == LIVE_SCHEDULED;
    }

    public boolean canTransitionTo(VideoStatus newStatus) {
        // Upload states can transition to processing or failed
        if (isUploadState()) {
            return newStatus == PENDING || newStatus == FAILED || newStatus == DELETED;
        }

        // Pending can transition to any processing state
        if (this == PENDING) {
            return newStatus == PROCESSING || newStatus == FAILED || newStatus == DELETED;
        }

        // Processing states can transition to other processing states or completion
        if (isProcessingState()) {
            return newStatus.isProcessingState() || newStatus.isCompletedState() || newStatus.isErrorState();
        }

        // Completed states can transition to published or archived
        if (this == COMPLETED) {
            return newStatus == PUBLISHED || newStatus == ARCHIVED || newStatus == DELETED;
        }

        // Published states can transition to archived, expired, or restricted
        if (isPublicState()) {
            return newStatus == ARCHIVED || newStatus == EXPIRED || newStatus == RESTRICTED || newStatus == DELETED;
        }

        // Error states can transition back to processing or to deleted
        if (isErrorState()) {
            return newStatus == PENDING || newStatus == DELETED;
        }

        // Draft can transition to review or deleted
        if (this == DRAFT) {
            return newStatus == REVIEW || newStatus == APPROVED || newStatus == DELETED;
        }

        // Review can transition to approved, rejected, or back to draft
        if (this == REVIEW) {
            return newStatus == APPROVED || newStatus == REJECTED || newStatus == DRAFT;
        }

        // Approved can transition to published
        if (this == APPROVED) {
            return newStatus == PUBLISHED || newStatus == DELETED;
        }

        // Rejected can go back to draft or be deleted
        if (this == REJECTED) {
            return newStatus == DRAFT || newStatus == DELETED;
        }

        // Live stream state transitions
        if (this == LIVE_SCHEDULED) {
            return newStatus == LIVE_STARTING || newStatus == LIVE_FAILED || newStatus == DELETED;
        }

        if (this == LIVE_STARTING) {
            return newStatus == LIVE_ACTIVE || newStatus == LIVE_FAILED;
        }

        if (this == LIVE_ACTIVE) {
            return newStatus == LIVE_ENDED || newStatus == LIVE_FAILED;
        }

        if (this == LIVE_ENDED) {
            return newStatus == ARCHIVED || newStatus == DELETED;
        }

        // Archive states are terminal
        if (isArchiveState()) {
            return newStatus == DELETED;
        }

        return false;
    }
}