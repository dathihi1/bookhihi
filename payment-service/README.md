# Payment Service

Payment processing service for BookHiHi platform with support for multiple payment gateways.

## Features

- **Multiple Payment Gateways**: Stripe, VNPay, MoMo, PayPal
- **Secure Processing**: JWT authentication, webhook validation, PCI compliance
- **Flexible Payments**: One-time payments, subscriptions, refunds
- **Real-time Notifications**: Kafka-based event streaming
- **Analytics**: Payment tracking, revenue analytics
- **High Availability**: Rate limiting, circuit breakers
- **Scalable Architecture**: Microservices design, Redis caching

## Architecture

```
┌─────────────────┐
│  Payment Client │
└─────────┬───────┘
          │
┌─────────▼─────────┐
│   API Gateway      │
└─────────┬─────────┘
          │
┌─────────▼─────────┐
│  Payment Service  │
│  (Port 8092)    │
└─────────┬─────────┘
          │
    ┌─────┼─────┬─────┬─────┐
    │     │     │     │     │
┌───▼───┐ ┌─▼───┐ ┌─▼───┐ ┌─▼───┐
│  Stripe  │ │ VNPay │ │ MoMo │ │ PayPal│
└─────────┘ └────────┘ └────────┘ └────────┘
```

## Supported Payment Methods

### 🎯 **Stripe** (International)
- Credit Cards (Visa, MasterCard, Amex)
- Debit Cards
- Apple Pay
- Google Pay

### 💳 **VNPay** (Vietnam)
- Bank Accounts (Vietcombank, Techcombank, etc.)
- International Cards
- QR Payments

### 📱 **MoMo** (Vietnam)
- Mobile Wallet
- Bank Transfer
- QR Code Payments

### 🌍 **PayPal** (International)
- PayPal Balance
- Bank Accounts
- Credit Cards

## Quick Start

### 1. Prerequisites

- Java 17+
- Maven 3.6+
- PostgreSQL 13+
- Redis 6+
- Kafka 2.8+

### 2. Database Setup

```sql
-- Create payment database
CREATE DATABASE bookhihi_payments;

-- Create user (if not exists)
CREATE USER bookhihi_payment_user WITH PASSWORD 'payment_password_123';

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE bookhihi_payments TO bookhihi_payment_user;
```

### 3. Configuration

Copy `application.properties.template` to `application.properties` and update:

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/bookhihi_payments
spring.datasource.username=bookhihi_payment_user
spring.datasource.password=your_secure_password

# Payment Gateways
payment.gateways.stripe.secret-key=sk_live_your_stripe_secret_key
payment.gateways.vn-pay.tmn-code=your_vnpay_tmn_code
payment.gateways.momo.secret-key=your_momo_secret_key

# Security
app.security.jwt.secret=your_very_secure_jwt_secret_key_here
```

### 4. Build & Run

```bash
# Build
mvn clean package

# Run
java -jar target/payment-service-0.0.1-SNAPSHOT.jar

# With profile
java -jar target/payment-service-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

## API Documentation

### Payment Operations

#### Create Payment
```http
POST /api/v1/payments/pay
Content-Type: application/json
Authorization: Bearer <jwt_token>

{
  "paymentMethodId": "pm_1234567890",
  "gateway": "STRIPE",
  "amount": 9.99,
  "currency": "USD",
  "paymentType": "ONE_TIME_PAYMENT",
  "description": "Premium subscription"
}
```

#### Verify Payment
```http
GET /api/v1/payments/verify/pi_1234567890
Authorization: Bearer <jwt_token>
```

#### Process Refund
```http
POST /api/v1/payments/refund/12345
Authorization: Bearer <jwt_token>

{
  "amount": 9.99,
  "reason": "Customer requested refund"
}
```

#### Payment History
```http
GET /api/v1/payments/history?page=0&size=20
Authorization: Bearer <jwt_token>
```

### Payment Methods

#### Get Payment Methods
```http
GET /api/v1/payments/methods
Authorization: Bearer <jwt_token>
```

#### Add Payment Method
```http
POST /api/v1/payments/methods
Authorization: Bearer <jwt_token>

{
  "gateway": "STRIPE",
  "methodType": "CREDIT_CARD",
  "methodName": "Visa ending in 1234",
  "cardInfo": {
    "cardNumber": "4111111111111111",
    "cardHolderName": "John Doe",
    "expiryMonth": "12",
    "expiryYear": "2025",
    "cvv": "123"
  }
}
```

### Webhooks

#### Payment Success
```http
POST /api/v1/payments/success
```

#### Payment Failure
```http
POST /api/v1/payments/failure
```

#### Gateway Webhooks
```http
POST /api/v1/payments/webhook/stripe
X-Stripe-Signature: stripe_signature_here
```

```http
POST /api/v1/payments/webhook/vnpay
```

## Environment Configuration

### Development
```properties
# Enable all gateways in development
payment.gateways.stripe.enabled=true
payment.gateways.vn-pay.enabled=true
payment.gateways.momo.enabled=true
payment.gateways.paypal.enabled=true

# Use test URLs
payment.gateways.vn-pay.payment-url=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
payment.gateways.momo.api-url=https://test-payment.momo.vn/gw_payment/transactionProcessor
```

### Production
```properties
# Enable specific gateways based on market
payment.gateways.stripe.enabled=true
payment.gateways.vn-pay.enabled=true
payment.gateways.momo.enabled=false
payment.gateways.paypal.enabled=true

# Use production URLs
payment.gateways.vn-pay.payment-url=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
```

## Security

### 🔐 **Payment Security**
- PCI DSS Level 1 compliance (for card handling)
- End-to-end encryption
- Webhook signature verification
- IP whitelisting for webhooks
- Rate limiting (10 payments/minute)
- Request size limits

### 🛡 **API Security**
- JWT-based authentication
- Role-based access control (USER, ADMIN)
- HTTPS enforcement
- CORS configuration
- SQL injection prevention
- Input validation and sanitization

### 🔍 **Monitoring**
- Payment transaction logs
- Failed attempt tracking
- Revenue analytics
- Gateway health checks
- Performance metrics (Prometheus)

## Monitoring & Metrics

### Health Checks
```http
GET /actuator/health
```

### Metrics
```http
GET /actuator/metrics
GET /actuator/prometheus
```

### Key Metrics
- `payment_transactions_total`: Total payment transactions
- `payment_revenue_total`: Total revenue
- `payment_success_rate`: Success percentage by gateway
- `payment_processing_duration`: Processing time metrics
- `payment_failure_total`: Failed payment count

## Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn test -P integration-tests
```

### Payment Gateway Testing
```bash
# Stripe (test mode)
export STRIPE_SECRET_KEY=sk_test_1234567890

# VNPay (sandbox)
export VNPAY_TMN_CODE=12345678
export VNPAY_HASH_SECRET=1234567890

# MoMo (test)
export MOMO_PARTNER_CODE=MOMO123456789
export MOMO_ACCESS_KEY=12345678901234567890
```

## Troubleshooting

### Common Issues

1. **Database Connection**
   ```
   Error: Cannot connect to PostgreSQL
   Solution: Check database URL, credentials, and network connectivity
   ```

2. **Payment Gateway Errors**
   ```
   Error: Stripe API key invalid
   Solution: Verify API key is correct and not expired
   ```

3. **Webhook Issues**
   ```
   Error: Invalid webhook signature
   Solution: Check webhook secret and signature verification
   ```

4. **JWT Token Issues**
   ```
   Error: Token expired
   Solution: Implement token refresh mechanism
   ```

### Logs
```bash
# View application logs
tail -f logs/payment-service.log

# View specific logs
grep "ERROR" logs/payment-service.log
grep "payment.*failed" logs/payment-service.log
```

## Performance

### Optimization
- Connection pooling (HikariCP)
- Redis caching for payment sessions
- Kafka for async processing
- Database indexing on user_id, gateway_transaction_id

### Scalability
- Horizontal scaling with Kubernetes
- Database read replicas
- Redis cluster for session storage
- Kafka topic partitioning

## Deployment

### Docker
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/payment-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8092
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### Kubernetes
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: payment-service
  template:
    metadata:
      labels:
        app: payment-service
    spec:
      containers:
      - name: payment-service
        image: bookhihi/payment-service:latest
        ports:
        - containerPort: 8092
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "prod"
```

## Integration Guide

### 1. API Gateway Integration

Add to your API Gateway configuration:

```yaml
- id: payment_service
  uri: lb://payment-service
  predicates:
    - Path=/api/v1/payments/**
  filters:
    - StripPrefix=2
    - name: RequestRateLimiter
      args:
        key: payment-creation
        replenishRate: 10
        burstCapacity: 20
    - name: CircuitBreaker
      args:
        name: payment-circuit-breaker
        fallbackUri: forward:/fallback
```

### 2. Frontend Integration

```javascript
// Payment creation
const paymentResponse = await fetch('/api/v1/payments/pay', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${jwtToken}`
  },
  body: JSON.stringify(paymentRequest)
});

// Payment status polling
const checkPaymentStatus = async (transactionId) => {
  const status = await fetch(`/api/v1/payments/verify/${transactionId}`);
  if (status === 'COMPLETED') {
    // Redirect to success page
  }
};
```

### 3. Event Handling

```java
// Kafka event listener
@KafkaListener(topics = "payment.events")
public void handlePaymentEvent(Map<String, Object> event) {
    String eventType = (String) event.get("eventType");
    Payment payment = (Payment) event.get("payment");

    switch (eventType) {
        case "payment.completed":
            // Update user subscription
            break;
        case "payment.failed":
            // Send notification to user
            break;
        case "payment.refunded":
            // Process refund logic
            break;
    }
}
```

## Support

### 📞 **Help & Support**
- Email: support@bookhihi.vn
- Documentation: https://docs.bookhihi.vn/payment-service
- Monitoring: https://metrics.bookhihi.vn/payment-service

### 📋 **Roadmap**
- [ ] PayPal integration
- [ ] ZaloPay integration
- [ ] Buy now, pay later options
- [ ] Advanced fraud detection
- [ ] Multi-currency support
- [ ] Subscription management UI
- [ ] International payment methods expansion

---

**Payment Service** - Powered by BookHiHi Platform 🚀

Built with ❤️ for the BookHiHi community
```