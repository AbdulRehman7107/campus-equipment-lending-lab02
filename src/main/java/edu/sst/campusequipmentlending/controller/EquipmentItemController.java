package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class EquipmentItemController {
    private final EquipmentItemService service;

    public EquipmentItemController(EquipmentItemService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentItemResponse create(@RequestBody EquipmentItemCreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<EquipmentItemResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public EquipmentItemResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public EquipmentItemResponse replace(@PathVariable Long id, @RequestBody EquipmentItemReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public EquipmentItemResponse patch(@PathVariable Long id, @RequestBody EquipmentItemPatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public List<EquipmentItemResponse> searchByTag(@RequestParam String tag) {
        return service.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<EquipmentItemResponse> findByOwnerId(@PathVariable Long ownerId) {
        return service.findByOwnerId(ownerId);
    }
}
