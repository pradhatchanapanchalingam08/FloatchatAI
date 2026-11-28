package com.floatchat.backend.service;

import com.floatchat.backend.dto.SavedDashboardDTO;
import com.floatchat.backend.exception.ResourceNotFoundException;
import com.floatchat.backend.model.SavedDashboard;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.SavedDashboardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** "Saved dashboards" innovation feature: users pin a filter/chart configuration for quick recall. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SavedDashboardService {

    private final SavedDashboardRepository repository;

    public List<SavedDashboardDTO> listForUser(Long userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(d -> SavedDashboardDTO.builder().id(d.getId()).name(d.getName()).configJson(d.getConfigJson()).build())
                .toList();
    }

    @Transactional
    public SavedDashboardDTO save(SavedDashboardDTO dto, User user) {
        SavedDashboard entity = SavedDashboard.builder()
                .user(user)
                .name(dto.getName())
                .configJson(dto.getConfigJson())
                .build();
        SavedDashboard saved = repository.save(entity);
        return SavedDashboardDTO.builder().id(saved.getId()).name(saved.getName()).configJson(saved.getConfigJson()).build();
    }

    @Transactional
    public void delete(Long id, Long userId) {
        SavedDashboard d = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saved dashboard not found: " + id));
        if (!d.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Saved dashboard not found: " + id);
        }
        repository.delete(d);
    }
}
