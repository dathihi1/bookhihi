package com.dathihi.identity.service;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.dathihi.identity.dto.request.AuthenticationRequest;
import com.dathihi.identity.dto.request.IntrospectRequest;
import com.dathihi.identity.dto.response.AuthenticationResponse;
import com.dathihi.identity.dto.response.IntrospectResponse;
import com.dathihi.identity.entity.User;
import com.dathihi.identity.exception.AppException;
import com.dathihi.identity.exception.ErrorCode;
import com.dathihi.identity.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    UserRepository userRepository;
    RedisTemplate<String, String> redisTemplate;

    @NonFinal
    @Value("${jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${jwt.valid-duration}")
    protected long VALID_DURATION;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    protected long REFRESHABLE_DURATION;

    public IntrospectResponse introspect(IntrospectRequest request) {
        boolean isValid;
        try {
            isValid = verifyToken(request.getToken());
        } catch (JOSEException | ParseException e) {
            isValid = false;
        }

        return IntrospectResponse.builder().valid(isValid).build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
        var user = userRepository
                .findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        boolean authenticated = passwordEncoder.matches(request.getPassword(), user.getPassword());

        if (!authenticated) throw new AppException(ErrorCode.UNAUTHENTICATED);

        var token = generateToken(user);

        return AuthenticationResponse.builder().accessToken(token).build();
    }

    public void logout(String token) throws ParseException {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWTClaimsSet jwtClaimsSet = signedJWT.getJWTClaimsSet();
            String jwtId = jwtClaimsSet.getJWTID();
            Date expiryTime = jwtClaimsSet.getExpirationTime();

            if (expiryTime.before(new Date())) {
                throw new AppException(ErrorCode.INVALID_TOKEN);
            }

            // Calculate TTL in seconds
            long ttlSeconds = (expiryTime.getTime() - System.currentTimeMillis()) / 1000;
            if (ttlSeconds <= 0) {
                return;
            }

            // Store: key=jwtId, value=token, with TTL
            redisTemplate.opsForValue().set(jwtId, token, ttlSeconds, TimeUnit.SECONDS);
        } catch (AppException exception) {
            throw new AppException(ErrorCode.INVALID_TOKEN);
        }
    }

    public AuthenticationResponse refreshToken(String token) throws ParseException {
        SignedJWT signedJWT = SignedJWT.parse(token);
        JWTClaimsSet jwtClaimsSet = signedJWT.getJWTClaimsSet();
        String jwtId = jwtClaimsSet.getJWTID();
        Date expiryTime = jwtClaimsSet.getExpirationTime();

        if (expiryTime.before(new Date())) throw new AppException(ErrorCode.INVALID_TOKEN);

        if (Boolean.TRUE.equals(redisTemplate.hasKey(jwtId))) throw new AppException(ErrorCode.INVALID_TOKEN);

        String newToken = generateToken(userRepository
                .findByUsername(jwtClaimsSet.getSubject())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED)));

        return AuthenticationResponse.builder().accessToken(newToken).build();
    }

    private String generateToken(User user) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername())
                .claim("userId", user.getId())
                .claim("scope", buildScope(user))
                .claim("permissions", buildPermissionList(user))
                .issuer("dathihi.com")
                .issueTime(new Date())
                .expirationTime(new Date(
                        Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli()))
                .jwtID(UUID.randomUUID().toString())
                .build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(header, payload);

        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            log.error("Cannot create token", e);
            throw new RuntimeException(e);
        }
    }

    public boolean verifyToken(String token) throws JOSEException, ParseException {
        SignedJWT signedJWT = SignedJWT.parse(token);
        Date expirationTime = signedJWT.getJWTClaimsSet().getExpirationTime();
        String jwtId = signedJWT.getJWTClaimsSet().getJWTID();

        // Check if token is expired first (more efficient)
        if (expirationTime.before(new Date())) {
            return false; // Token has expired
        }

        // Check if token is blacklisted (logged out) - with fallback if Redis is
        // unavailable
        try {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(jwtId))) {
                return false; // Token has been blacklisted
            }
        } catch (Exception e) {
            log.warn("Redis unavailable, skipping blacklist check: {}", e.getMessage());
            // Continue without blacklist check if Redis is unavailable
        }

        // Verify token signature
        boolean signatureValid = signedJWT.verify(new MACVerifier(SIGNER_KEY.getBytes()));
        if (!signatureValid) {
            return false;
        }
        return signatureValid;
    }

    private String buildScope(User user) {
        StringJoiner stringJoiner = new StringJoiner(" ");

        if (!CollectionUtils.isEmpty(user.getRoles()))
            user.getRoles().forEach(role -> {
                stringJoiner.add("ROLE_" + role.getName());
                if (!CollectionUtils.isEmpty(role.getPermissions()))
                    role.getPermissions().forEach(permission -> stringJoiner.add(permission.getName()));
            });

        return stringJoiner.toString();
    }

    private java.util.List<String> buildPermissionList(User user) {
        java.util.Set<String> permissions = new java.util.HashSet<>();
        if (!CollectionUtils.isEmpty(user.getRoles())) {
            user.getRoles().forEach(role -> {
                if (!CollectionUtils.isEmpty(role.getPermissions())) {
                    role.getPermissions().forEach(p -> permissions.add(p.getName()));
                }
            });
        }
        return new java.util.ArrayList<>(permissions);
    }
}
