package com.omnistock.shared.service;

import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.domain.User;
import com.omnistock.shared.dto.CreateUserRequest;
import com.omnistock.shared.dto.UserResponse;
import com.omnistock.shared.exception.EmailAlreadyExistsException;
import com.omnistock.shared.exception.OutletNotFoundException;
import com.omnistock.shared.exception.UserNotFoundException;
import com.omnistock.shared.mapper.UserMapper;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.OutletRepository;
import com.omnistock.shared.repository.UserRepository;
import com.omnistock.shared.security.TokenBlacklistService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final OutletRepository outletRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditRecordRepository auditRecordRepository;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserMapper userMapper;

    public UserManagementService(UserRepository userRepository,
                                 OutletRepository outletRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuditRecordRepository auditRecordRepository,
                                 TokenBlacklistService tokenBlacklistService,
                                 UserMapper userMapper) {
        this.userRepository = userRepository;
        this.outletRepository = outletRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditRecordRepository = auditRecordRepository;
        this.tokenBlacklistService = tokenBlacklistService;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = new User(request.email(), passwordEncoder.encode(request.password()), request.fullName());
        if (request.roles() != null && !request.roles().isEmpty()) {
            user.setRoles(request.roles());
        }

        if (request.outletIds() != null) {
            for (UUID outletId : request.outletIds()) {
                Outlet outlet = outletRepository.findById(outletId)
                        .orElseThrow(() -> new OutletNotFoundException(outletId));
                user.assignOutlet(outlet);
            }
        }

        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.CREATE, "User", user.getId());
        auditRecordRepository.save(audit);

        return userMapper.toResponse(user);
    }

    @Transactional
    public void assignUserToOutlets(UUID userId, Set<UUID> outletIds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        for (UUID outletId : outletIds) {
            Outlet outlet = outletRepository.findById(outletId)
                    .orElseThrow(() -> new OutletNotFoundException(outletId));
            if (!user.isAssignedToOutlet(outlet)) {
                user.assignOutlet(outlet);
            }
        }
        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.UPDATE, "User", userId);
        auditRecordRepository.save(audit);

        tokenBlacklistService.incrementTokenVersion(user.getEmail());
    }

    @Transactional
    public void revokeUserFromOutlet(UUID userId, UUID outletId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Outlet outlet = outletRepository.findById(outletId)
                .orElseThrow(() -> new OutletNotFoundException(outletId));

        user.revokeOutlet(outlet);
        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.UPDATE, "User", userId);
        auditRecordRepository.save(audit);

        tokenBlacklistService.incrementTokenVersion(user.getEmail());
    }

    @Transactional
    public void updateUserRoles(UUID userId, Set<com.omnistock.shared.domain.Role> roles) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        user.setRoles(roles);
        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.UPDATE, "User", userId);
        auditRecordRepository.save(audit);

        tokenBlacklistService.incrementTokenVersion(user.getEmail());
    }

    @Transactional
    public void deactivateUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        user.setActive(false);
        user.incrementTokenVersion();
        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.UPDATE, "User", userId);
        auditRecordRepository.save(audit);

        tokenBlacklistService.incrementTokenVersion(user.getEmail());
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(userMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toResponse(user);
    }
}
