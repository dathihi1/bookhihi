-- Subscription Plans Table
CREATE TABLE subscription_plans (
    id BIGSERIAL PRIMARY KEY,
    plan_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    duration_days INTEGER NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_trial_available BOOLEAN NOT NULL DEFAULT false,
    trial_days INTEGER NOT NULL DEFAULT 0,
    max_renewal_cycles INTEGER,
    is_popular BOOLEAN NOT NULL DEFAULT false,
    display_order INTEGER NOT NULL DEFAULT 0,
    content_limit INTEGER,
    concurrent_devices INTEGER,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Subscription Plan Features Table
CREATE TABLE subscription_plan_features (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    feature VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES subscription_plans(id) ON DELETE CASCADE,
    UNIQUE(plan_id, feature)
);

-- User Subscriptions Table
CREATE TABLE user_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    plan_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    started_at TIMESTAMP,
    expires_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    auto_renewal BOOLEAN NOT NULL DEFAULT true,
    payment_method_id VARCHAR(100),
    last_payment_at TIMESTAMP,
    last_amount DECIMAL(10,2),
    next_billing_at TIMESTAMP,
    trial_started_at TIMESTAMP,
    trial_ends_at TIMESTAMP,
    is_trial BOOLEAN NOT NULL DEFAULT false,
    renewal_count INTEGER NOT NULL DEFAULT 0,
    grace_period_ends_at TIMESTAMP,
    cancellation_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES subscription_plans(id)
);

-- Indexes for User Subscriptions
CREATE INDEX idx_user_subscriptions_user_id ON user_subscriptions(user_id);
CREATE INDEX idx_user_subscriptions_status ON user_subscriptions(status);
CREATE INDEX idx_user_subscriptions_plan_id ON user_subscriptions(plan_id);
CREATE INDEX idx_user_subscriptions_expires_at ON user_subscriptions(expires_at);
CREATE INDEX idx_user_subscriptions_next_billing_at ON user_subscriptions(next_billing_at);
CREATE INDEX idx_user_subscriptions_trial_ends_at ON user_subscriptions(trial_ends_at);
CREATE INDEX idx_user_subscriptions_grace_period_ends_at ON user_subscriptions(grace_period_ends_at);

-- Insert Default Subscription Plans
INSERT INTO subscription_plans (plan_code, name, price, duration_days, description, is_active, is_trial_available, trial_days, max_renewal_cycles, is_popular, display_order, content_limit, concurrent_devices) VALUES
('FREE', 'Free Plan', 0.00, 36500, 'Basic access with limited content', true, false, 0, null, false, 1, 50, 1),
('BASIC', 'Basic Plan', 9.99, 30, 'Access to premium content with standard features', true, true, 7, null, false, 2, 200, 2),
('PREMIUM', 'Premium Plan', 19.99, 30, 'Full access with HD streaming and early access', true, true, 7, null, true, 3, 1000, 4),
('VIP', 'VIP Plan', 29.99, 30, 'Ultimate access with exclusive content and priority support', true, true, 7, null, false, 4, -1, 10);

-- Insert Features for Each Plan
-- Free Plan Features
INSERT INTO subscription_plan_features (plan_id, feature) VALUES
((SELECT id FROM subscription_plans WHERE plan_code = 'FREE'), 'basic_book_access'),
((SELECT id FROM subscription_plans WHERE plan_code = 'FREE'), 'limited_search'),
((SELECT id FROM subscription_plans WHERE plan_code = 'FREE'), 'basic_support');

-- Basic Plan Features
INSERT INTO subscription_plan_features (plan_id, feature) VALUES
((SELECT id FROM subscription_plans WHERE plan_code = 'BASIC'), 'unlimited_books'),
((SELECT id FROM subscription_plans WHERE plan_code = 'BASIC'), 'premium_search'),
((SELECT id FROM subscription_plans WHERE plan_code = 'BASIC'), 'offline_download'),
((SELECT id FROM subscription_plans WHERE plan_code = 'BASIC'), 'sd_streaming'),
((SELECT id FROM subscription_plans WHERE plan_code = 'BASIC'), 'email_support');

-- Premium Plan Features
INSERT INTO subscription_plan_features (plan_id, feature) VALUES
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'unlimited_books'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'premium_search'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'offline_download'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'hd_streaming'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'early_access'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'email_support'),
((SELECT id FROM subscription_plans WHERE plan_code = 'PREMIUM'), 'priority_support');

-- VIP Plan Features
INSERT INTO subscription_plan_features (plan_id, feature) VALUES
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'unlimited_books'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'premium_search'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'offline_download'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'hd_streaming'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), '4k_streaming'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'early_access'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'exclusive_content'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'priority_support'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), '24_7_support'),
((SELECT id FROM subscription_plans WHERE plan_code = 'VIP'), 'personal_manager');

-- Create Triggers for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_subscription_plans_updated_at
    BEFORE UPDATE ON subscription_plans
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_user_subscriptions_updated_at
    BEFORE UPDATE ON user_subscriptions
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();