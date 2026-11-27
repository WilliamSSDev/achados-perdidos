package com.academic.lostandfound.presentation.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.academic.lostandfound.domain.model.LocalEntity;
import com.academic.lostandfound.domain.repository.LocalRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/locals")
@RequiredArgsConstructor
public class LocalController {

    private final LocalRepository localRepository;

    @GetMapping
    public List<LocalDTO> getLocals() {
        return localRepository.findAll().stream()
            .map(local -> new LocalDTO(
                local.getId(),
                local.getName(),
                local.getAddress(),
                local.getLatitude(),
                local.getLongitude()
            ))
            .toList();
    }

    @PostMapping("/ensure")
    public ResponseEntity<LocalDTO> ensureLocal(@RequestBody LocalRequestDTO request) {
        String name=Inputs.text(request.name(), "Local", 120);
        LocalEntity local = localRepository.findByNameIgnoreCase(name)
            .orElseGet(() -> {
                LocalEntity newLocal = new LocalEntity();
                newLocal.setName(name);
                newLocal.setAddress(request.address() == null ? name : request.address());
                newLocal.setLatitude(request.latitude() == null ? 0.0 : request.latitude());
                newLocal.setLongitude(request.longitude() == null ? 0.0 : request.longitude());
                return localRepository.save(newLocal);
            });

        return ResponseEntity.ok(new LocalDTO(
            local.getId(),
            local.getName(),
            local.getAddress(),
            local.getLatitude(),
            local.getLongitude()
        ));
    }
}
