package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record EquipmentItemCreateRequest(String name, String description, List<String> tags, Long ownerId) {
}
