package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EquipmentItemService {
    private final EquipmentItemRepository repository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository repository, LendingDeskProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    private EquipmentItem getItem(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
    }

    private LendingDeskProfile getOwner(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ownerId");
        }
        return profileRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(item.getId(), item.getName(), item.getDescription(),
                new ArrayList<>(item.getTags()), item.getOwner().getId());
    }

    private void apply(EquipmentItem item, String name, String description, List<String> tags, Long ownerId) {
        item.setName(InputChecks.required(name, "name", 150));
        item.setDescription(InputChecks.required(description, "description", 1000));
        item.setTags(InputChecks.tags(tags));
        item.setOwner(getOwner(ownerId));
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem item = new EquipmentItem();
        apply(item, request.name(), request.description(), request.tags(), request.ownerId());
        return toResponse(repository.save(item));
    }

    public List<EquipmentItemResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItem(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItem(id);
        apply(item, request.name(), request.description(), request.tags(), request.ownerId());
        return toResponse(repository.save(item));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItem(id);
        if (request.name() != null) item.setName(InputChecks.required(request.name(), "name", 150));
        if (request.description() != null) item.setDescription(InputChecks.required(request.description(), "description", 1000));
        if (request.tags() != null) item.setTags(InputChecks.tags(request.tags()));
        if (request.ownerId() != null) item.setOwner(getOwner(request.ownerId()));
        return toResponse(repository.save(item));
    }

    public List<EquipmentItemResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(InputChecks.required(tag, "tag", 100))
                .stream().map(this::toResponse).toList();
    }

    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return repository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }
}
