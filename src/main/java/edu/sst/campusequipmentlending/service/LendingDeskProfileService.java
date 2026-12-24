package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LendingDeskProfileService {
    private final LendingDeskProfileRepository repository;

    public LendingDeskProfileService(LendingDeskProfileRepository repository) {
        this.repository = repository;
    }

    private LendingDeskProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    private void setEmail(LendingDeskProfile profile, String value) {
        String email = InputChecks.email(value);
        repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(profile.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
            }
        });
        profile.setEmail(email);
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getDescription(), new ArrayList<>(profile.getTags()));
    }

    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // The database also protects the unique email during simultaneous writes.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists", ex);
        }
    }

    private void apply(LendingDeskProfile profile, String name, String email, String description, List<String> tags) {
        String validName = InputChecks.required(name, "name", 150);
        String validDescription = InputChecks.required(description, "description", 1000);
        Set<String> validTags = InputChecks.tags(tags);
        setEmail(profile, email);
        profile.setName(validName);
        profile.setDescription(validDescription);
        profile.setTags(validTags);
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        LendingDeskProfile profile = new LendingDeskProfile();
        apply(profile, request.name(), request.email(), request.description(), request.tags());
        return save(profile);
    }

    public List<LendingDeskProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfile(id);
        apply(profile, request.name(), request.email(), request.description(), request.tags());
        return save(profile);
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfile(id);
        if (request.email() != null) setEmail(profile, request.email());
        if (request.name() != null) profile.setName(InputChecks.required(request.name(), "name", 150));
        if (request.description() != null) profile.setDescription(InputChecks.required(request.description(), "description", 1000));
        if (request.tags() != null) profile.setTags(InputChecks.tags(request.tags()));
        return save(profile);
    }

    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(InputChecks.required(tag, "tag", 100))
                .stream().map(this::toResponse).toList();
    }
}
