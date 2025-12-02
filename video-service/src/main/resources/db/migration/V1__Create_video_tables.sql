-- Videos Table
CREATE TABLE videos (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(500) NOT NULL,
    description TEXT,
    user_id VARCHAR(100) NOT NULL,
    category_id BIGINT,
    tags TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'UPLOADING',
    video_type VARCHAR(50) NOT NULL DEFAULT 'MOVIE',
    original_filename VARCHAR(500),
    file_path VARCHAR(1000),
    file_size BIGINT,
    file_format VARCHAR(20),
    mime_type VARCHAR(100),
    duration BIGINT,
    duration_formatted VARCHAR(20),
    width INTEGER,
    height INTEGER,
    aspect_ratio VARCHAR(20),
    frame_rate DECIMAL(8,2),
    bit_rate BIGINT,
    codec VARCHAR(50),
    audio_codec VARCHAR(50),
    sample_rate INTEGER,
    audio_bitrate INTEGER,
    thumbnail_url VARCHAR(1000),
    preview_url VARCHAR(1000),
    hls_url VARCHAR(1000),
    dash_url VARCHAR(1000),
    mp4_url VARCHAR(1000),
    drm_enabled BOOLEAN NOT NULL DEFAULT false,
    encryption_key_id VARCHAR(100),
    is_public BOOLEAN NOT NULL DEFAULT false,
    is_premium BOOLEAN NOT NULL DEFAULT false,
    is_featured BOOLEAN NOT NULL DEFAULT false,
    age_rating VARCHAR(10),
    language VARCHAR(10),
    available_languages TEXT,
    subtitle_languages TEXT,
    views BIGINT NOT NULL DEFAULT 0,
    unique_views BIGINT DEFAULT 0,
    likes BIGINT DEFAULT 0,
    dislikes BIGINT DEFAULT 0,
    shares BIGINT DEFAULT 0,
    downloads BIGINT DEFAULT 0,
    average_rating DECIMAL(3,2),
    total_ratings BIGINT NOT NULL DEFAULT 0,
    watch_time BIGINT NOT NULL DEFAULT 0,
    engagement_score DECIMAL(5,2),
    trending_score DECIMAL(10,2),
    relevance_score DECIMAL(5,2),
    published_at TIMESTAMP,
    scheduled_publish_at TIMESTAMP,
    expires_at TIMESTAMP,
    processing_started_at TIMESTAMP,
    processing_completed_at TIMESTAMP,
    processing_error TEXT,
    metadata_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Video Quality Profiles Table
CREATE TABLE video_quality_profiles (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    profile_name VARCHAR(50) NOT NULL,
    url VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(video_id, profile_name)
);

-- Video Subtitles Table
CREATE TABLE video_subtitles (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    language VARCHAR(10) NOT NULL,
    subtitle_url VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(video_id, language)
);

-- Video Categories Table
CREATE TABLE video_categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    parent_category_id BIGINT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (parent_category_id) REFERENCES video_categories(id)
);

-- Video Tags Table
CREATE TABLE video_tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    usage_count INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Video Views Table (for tracking individual view events)
CREATE TABLE video_views (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    user_id VARCHAR(100),
    session_id VARCHAR(100),
    ip_address INET,
    user_agent TEXT,
    watched_duration INTEGER,  -- seconds watched in this session
    total_video_duration INTEGER,  -- total video duration at time of view
    view_percentage DECIMAL(5,2),  -- percentage of video watched
    is_unique BOOLEAN NOT NULL DEFAULT false,
    is_mobile BOOLEAN,
    is_tablet BOOLEAN,
    is_desktop BOOLEAN,
    country VARCHAR(2),
    region VARCHAR(50),
    city VARCHAR(100),
    referrer VARCHAR(500),
    utm_source VARCHAR(100),
    utm_medium VARCHAR(100),
    utm_campaign VARCHAR(100),
    quality_watched VARCHAR(20),
    bandwidth_estimated BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE
);

-- Video Ratings Table
CREATE TABLE video_ratings (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    review TEXT,
    is_helpful_count INTEGER DEFAULT 0,
    is_not_helpful_count INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(video_id, user_id)
);

-- Video Playlists Table
CREATE TABLE video_playlists (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    user_id VARCHAR(100) NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT false,
    cover_image_url VARCHAR(1000),
    video_count INTEGER NOT NULL DEFAULT 0,
    total_duration BIGINT DEFAULT 0,
    is_collaborative BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Video Playlist Items Table
CREATE TABLE video_playlist_items (
    id BIGSERIAL PRIMARY KEY,
    playlist_id BIGINT NOT NULL,
    video_id BIGINT NOT NULL,
    position INTEGER NOT NULL,
    added_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    added_by VARCHAR(100),
    FOREIGN KEY (playlist_id) REFERENCES video_playlists(id) ON DELETE CASCADE,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(playlist_id, video_id)
);

-- Video Watch History Table
CREATE TABLE video_watch_history (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    video_id BIGINT NOT NULL,
    watched_duration INTEGER NOT NULL DEFAULT 0,
    total_duration INTEGER,
    watch_percentage DECIMAL(5,2),
    last_position INTEGER NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT false,
    quality VARCHAR(20),
    watched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(user_id, video_id)
);

-- Video Processing Jobs Table
CREATE TABLE video_processing_jobs (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    job_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    input_file_path VARCHAR(1000),
    output_file_path VARCHAR(1000),
    parameters TEXT,
    progress INTEGER DEFAULT 0,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    max_retries INTEGER DEFAULT 3,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE
);

-- Video Analytics Table (for aggregated metrics)
CREATE TABLE video_analytics (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    date DATE NOT NULL,
    total_views INTEGER DEFAULT 0,
    unique_views INTEGER DEFAULT 0,
    total_watch_time BIGINT DEFAULT 0,
    average_watch_percentage DECIMAL(5,2),
    likes INTEGER DEFAULT 0,
    dislikes INTEGER DEFAULT 0,
    shares INTEGER DEFAULT 0,
    downloads INTEGER DEFAULT 0,
    comments INTEGER DEFAULT 0,
    revenue DECIMAL(10,2) DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(video_id, date)
);

-- Video Comments Table
CREATE TABLE video_comments (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    parent_comment_id BIGINT,
    comment_text TEXT NOT NULL,
    is_edited BOOLEAN NOT NULL DEFAULT false,
    like_count INTEGER DEFAULT 0,
    dislike_count INTEGER DEFAULT 0,
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    FOREIGN KEY (parent_comment_id) REFERENCES video_comments(id) ON DELETE CASCADE
);

-- Video Likes/Dislikes Table
CREATE TABLE video_likes (
    id BIGSERIAL PRIMARY KEY,
    video_id BIGINT NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    like_type VARCHAR(10) NOT NULL CHECK (like_type IN ('LIKE', 'DISLIKE')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
    UNIQUE(video_id, user_id)
);

-- Create Indexes for Performance
CREATE INDEX idx_videos_user_id ON videos(user_id);
CREATE INDEX idx_videos_status ON videos(status);
CREATE INDEX idx_videos_category_id ON videos(category_id);
CREATE INDEX idx_videos_published_at ON videos(published_at);
CREATE INDEX idx_videos_views ON videos(views);
CREATE INDEX idx_videos_created_at ON videos(created_at);
CREATE INDEX idx_videos_video_type ON videos(video_type);
CREATE INDEX idx_videos_is_public ON videos(is_public);
CREATE INDEX idx_videos_is_premium ON videos(is_premium);
CREATE INDEX idx_videos_title_gin ON videos USING gin(to_tsvector('english', title));
CREATE INDEX idx_videos_description_gin ON videos USING gin(to_tsvector('english', description));

CREATE INDEX idx_video_views_video_id ON video_views(video_id);
CREATE INDEX idx_video_views_user_id ON video_views(user_id);
CREATE INDEX idx_video_views_created_at ON video_views(created_at);
CREATE INDEX idx_video_views_session_id ON video_views(session_id);

CREATE INDEX idx_video_ratings_video_id ON video_ratings(video_id);
CREATE INDEX idx_video_ratings_user_id ON video_ratings(user_id);
CREATE INDEX idx_video_ratings_rating ON video_ratings(rating);

CREATE INDEX idx_video_watch_history_user_id ON video_watch_history(user_id);
CREATE INDEX idx_video_watch_history_video_id ON video_watch_history(video_id);
CREATE INDEX idx_video_watch_history_watched_at ON video_watch_history(watched_at);

CREATE INDEX idx_video_processing_jobs_video_id ON video_processing_jobs(video_id);
CREATE INDEX idx_video_processing_jobs_status ON video_processing_jobs(status);
CREATE INDEX idx_video_processing_jobs_job_type ON video_processing_jobs(job_type);

CREATE INDEX idx_video_analytics_video_id ON video_analytics(video_id);
CREATE INDEX idx_video_analytics_date ON video_analytics(date);

CREATE INDEX idx_video_comments_video_id ON video_comments(video_id);
CREATE INDEX idx_video_comments_user_id ON video_comments(user_id);
CREATE INDEX idx_video_comments_parent_comment_id ON video_comments(parent_comment_id);
CREATE INDEX idx_video_comments_created_at ON video_comments(created_at);

CREATE INDEX idx_video_likes_video_id ON video_likes(video_id);
CREATE INDEX idx_video_likes_user_id ON video_likes(user_id);
CREATE INDEX idx_video_likes_like_type ON video_likes(like_type);

-- Insert Default Categories
INSERT INTO video_categories (name, description, display_order) VALUES
('Movies', 'Full-length movies and feature films', 1),
('Series', 'TV series and episodic content', 2),
('Documentaries', 'Documentary films and educational content', 3),
('Short Films', 'Short-form movies and content', 4),
('Trailers', 'Movie and series trailers', 5),
('Educational', 'Educational content and tutorials', 6),
('Music Videos', 'Official music videos and performances', 7),
('Live Events', 'Live streams and events', 8),
('News', 'News content and journalism', 9),
('Entertainment', 'Entertainment shows and variety content', 10),
('User Generated', 'Content created by users', 11);

-- Insert Default Tags
INSERT INTO video_tags (name, description) VALUES
('drama', 'Drama films and series'),
('comedy', 'Comedy content'),
('action', 'Action and adventure'),
('thriller', 'Thriller and suspense'),
('horror', 'Horror content'),
('romance', 'Romantic content'),
('scifi', 'Science fiction'),
('fantasy', 'Fantasy content'),
('mystery', 'Mystery and detective content'),
('animation', 'Animated content'),
('documentary', 'Documentary style content'),
('tutorial', 'How-to and educational'),
('interview', 'Interview content'),
('behind the scenes', 'Behind the scenes footage'),
('bloopers', 'Bloopers and outtakes'),
('trailer', 'Official trailers'),
('preview', 'Preview content'),
('exclusive', 'Exclusive content'),
('4k', '4K Ultra HD content'),
('hd', 'High definition content');

-- Create Triggers for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_videos_updated_at
    BEFORE UPDATE ON videos
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_categories_updated_at
    BEFORE UPDATE ON video_categories
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_ratings_updated_at
    BEFORE UPDATE ON video_ratings
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_playlists_updated_at
    BEFORE UPDATE ON video_playlists
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_watch_history_updated_at
    BEFORE UPDATE ON video_watch_history
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_processing_jobs_updated_at
    BEFORE UPDATE ON video_processing_jobs
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_analytics_updated_at
    BEFORE UPDATE ON video_analytics
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_video_comments_updated_at
    BEFORE UPDATE ON video_comments
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Create Functions for Automatic Statistics Updates
CREATE OR REPLACE FUNCTION update_video_statistics()
RETURNS TRIGGER AS $$
BEGIN
    -- Update video views count
    IF TG_OP = 'INSERT' THEN
        UPDATE videos SET
            views = views + 1,
            unique_views = CASE WHEN NEW.is_unique THEN unique_views + 1 ELSE unique_views END,
            watch_time = watch_time + COALESCE(NEW.watched_duration, 0),
            updated_at = CURRENT_TIMESTAMP
        WHERE id = NEW.video_id;

        RETURN NEW;
    END IF;

    RETURN NULL;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_video_statistics_trigger
    AFTER INSERT ON video_views
    FOR EACH ROW EXECUTE FUNCTION update_video_statistics();

CREATE OR REPLACE FUNCTION update_video_rating_statistics()
RETURNS TRIGGER AS $$
BEGIN
    -- Update video average rating
    IF TG_OP = 'INSERT' THEN
        UPDATE videos SET
            total_ratings = (
                SELECT COUNT(*) FROM video_ratings WHERE video_id = NEW.video_id
            ),
            average_rating = (
                SELECT ROUND(AVG(rating)::numeric, 2) FROM video_ratings WHERE video_id = NEW.video_id
            ),
            updated_at = CURRENT_TIMESTAMP
        WHERE id = NEW.video_id;
    ELSIF TG_OP = 'UPDATE' OR TG_OP = 'DELETE' THEN
        UPDATE videos SET
            total_ratings = (
                SELECT COUNT(*) FROM video_ratings WHERE video_id = OLD.video_id
            ),
            average_rating = (
                SELECT ROUND(AVG(rating)::numeric, 2) FROM video_ratings WHERE video_id = OLD.video_id
            ),
            updated_at = CURRENT_TIMESTAMP
        WHERE id = OLD.video_id;
    END IF;

    RETURN COALESCE(NEW, OLD);
END;
$$ language 'plpgsql';

CREATE TRIGGER update_video_rating_statistics_trigger
    AFTER INSERT OR UPDATE OR DELETE ON video_ratings
    FOR EACH ROW EXECUTE FUNCTION update_video_rating_statistics();

CREATE OR REPLACE FUNCTION update_video_like_statistics()
RETURNS TRIGGER AS $$
BEGIN
    -- Update video likes/dislikes count
    IF TG_OP = 'INSERT' THEN
        IF NEW.like_type = 'LIKE' THEN
            UPDATE videos SET likes = likes + 1, updated_at = CURRENT_TIMESTAMP WHERE id = NEW.video_id;
        ELSIF NEW.like_type = 'DISLIKE' THEN
            UPDATE videos SET dislikes = dislikes + 1, updated_at = CURRENT_TIMESTAMP WHERE id = NEW.video_id;
        END IF;
    ELSIF TG_OP = 'UPDATE' THEN
        IF NEW.like_type != OLD.like_type THEN
            CASE
                WHEN NEW.like_type = 'LIKE' AND OLD.like_type = 'DISLIKE' THEN
                    UPDATE videos SET likes = likes + 1, dislikes = dislikes - 1, updated_at = CURRENT_TIMESTAMP WHERE id = NEW.video_id;
                WHEN NEW.like_type = 'DISLIKE' AND OLD.like_type = 'LIKE' THEN
                    UPDATE videos SET likes = likes - 1, dislikes = dislikes + 1, updated_at = CURRENT_TIMESTAMP WHERE id = NEW.video_id;
            END CASE;
        END IF;
    ELSIF TG_OP = 'DELETE' THEN
        IF OLD.like_type = 'LIKE' THEN
            UPDATE videos SET likes = likes - 1, updated_at = CURRENT_TIMESTAMP WHERE id = OLD.video_id;
        ELSIF OLD.like_type = 'DISLIKE' THEN
            UPDATE videos SET dislikes = dislikes - 1, updated_at = CURRENT_TIMESTAMP WHERE id = OLD.video_id;
        END IF;
    END IF;

    RETURN COALESCE(NEW, OLD);
END;
$$ language 'plpgsql';

CREATE TRIGGER update_video_like_statistics_trigger
    AFTER INSERT OR UPDATE OR DELETE ON video_likes
    FOR EACH ROW EXECUTE FUNCTION update_video_like_statistics();