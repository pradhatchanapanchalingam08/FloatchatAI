package com.floatchat.backend.service;

import com.floatchat.backend.dto.CreateUserRequest;
import com.floatchat.backend.dto.UserSummaryDTO;
import com.floatchat.backend.exception.DuplicateResourceException;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.AuditLog;
import com.floatchat.backend.model.QueryLog;
import com.floatchat.backend.model.Role;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Admin-only operations: users, usage analytics, audit trail. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository userRepository;
    private final ArgoFloatRepository floatRepository;
    private final DatasetRepository datasetRepository;
    private final QueryLogRepository queryLogRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public List<UserSummaryDTO> listUsers() {
        return userRepository.findAll().stream().map(AdminService::toDto).toList();
    }

    @Transactional
    public UserSummaryDTO createUser(CreateUserRequest req, String actor) {
        String email = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) throw new DuplicateResourceException("An account with this email already exists.");
        User u = userRepository.save(User.builder().fullName(req.getFullName().trim()).email(email)
                .passwordHash(passwordEncoder.encode(req.getPassword())).role(req.getRole()).preferredLang("en").active(true).build());
        audit.record(actor, "CREATE_USER", email + " as " + req.getRole());
        return toDto(u);
    }

    @Transactional
    public UserSummaryDTO updateUserRole(Long id, Role role, User actor) {
        User u = find(id);
        guardLastAdmin(u, actor, role != Role.ADMIN, "demote");
        u.setRole(role);
        audit.record(actor.getEmail(), "UPDATE_USER_ROLE", u.getEmail() + " -> " + role);
        return toDto(userRepository.save(u));
    }

    @Transactional
    public UserSummaryDTO setUserActive(Long id, boolean active, User actor) {
        User u = find(id);
        guardLastAdmin(u, actor, !active, "deactivate");
        u.setActive(active);
        audit.record(actor.getEmail(), active ? "ACTIVATE_USER" : "DEACTIVATE_USER", u.getEmail());
        return toDto(userRepository.save(u));
    }

    /** Prevents an admin from locking everyone out (acting on themselves) or removing the last admin. */
    private void guardLastAdmin(User target, User actor, boolean removesAdmin, String verb) {
        if (target.getRole() != Role.ADMIN || !removesAdmin) return;
        if (target.getId().equals(actor.getId())) throw new IllegalArgumentException("You cannot " + verb + " your own admin account.");
        long activeAdmins = userRepository.findByRole(Role.ADMIN).stream().filter(User::isActive).count();
        if (activeAdmins <= 1) throw new IllegalArgumentException("Cannot " + verb + " the last active administrator.");
    }

    public Map<String, Object> analytics() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalUsers", userRepository.count());
        out.put("totalFloats", floatRepository.count());
        out.put("totalDatasets", datasetRepository.count());
        out.put("totalQueries", queryLogRepository.count());

        Map<String, Long> byRole = new LinkedHashMap<>();
        for (Role r : Role.values()) byRole.put(r.name(), (long) userRepository.findByRole(r).size());
        out.put("usersByRole", byRole);

        Map<String, Long> byIntent = new LinkedHashMap<>();
        for (Object[] row : queryLogRepository.countByIntent()) byIntent.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        out.put("queriesByIntent", byIntent);

        LocalDate today = LocalDate.now();
        Map<String, Long> perDay = new LinkedHashMap<>();
        for (int i = 13; i >= 0; i--) perDay.put(today.minusDays(i).toString(), 0L);
        for (QueryLog q : queryLogRepository.findByCreatedAtAfter(today.minusDays(13).atStartOfDay())) {
            perDay.computeIfPresent(q.getCreatedAt().toLocalDate().toString(), (k, v) -> v + 1);
        }
        out.put("queriesPerDay", perDay);
        return out;
    }

    public List<AuditLog> recentLogs(int limit) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, Math.min(Math.max(limit, 1), 500)));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private static UserSummaryDTO toDto(User u) {
        return UserSummaryDTO.builder().id(u.getId()).fullName(u.getFullName()).email(u.getEmail())
                .role(u.getRole().name()).active(u.isActive()).createdAt(u.getCreatedAt()).build();
    }
}
