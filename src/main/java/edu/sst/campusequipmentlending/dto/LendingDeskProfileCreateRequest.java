package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record LendingDeskProfileCreateRequest(String name, String email, String description, List<String> tags) {
}
