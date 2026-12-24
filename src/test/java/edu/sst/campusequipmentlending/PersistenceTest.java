package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:campus_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PersistenceTest {
    @Autowired
    private LendingDeskProfileService profiles;

    @Autowired
    private EquipmentItemService items;

    @Test
    void savesAndFindsEquipmentByItsOwner() {
        var profile = profiles.create(new LendingDeskProfileCreateRequest(
                "Media Lab Lending Desk", "media-desk@example.test",
                "Camera and audio equipment", List.of("media")));
        var item = items.create(new EquipmentItemCreateRequest(
                "Camera CAM-014", "Mirrorless camera kit with battery and bag",
                List.of("camera", "CAMERA"), profile.id()));

        assertEquals(profile.id(), item.ownerId());
        assertEquals(item.id(), items.findByOwnerId(profile.id()).get(0).id());
        assertEquals(1, items.searchByTag("CaMeRa").size());
        assertTrue(items.searchByTag("cam").isEmpty());
        assertEquals(profile.id(), profiles.searchByTag("MEDIA").get(0).id());

        var updated = items.patch(item.id(), new EquipmentItemPatchRequest(
                null, "New description", null, null));
        assertEquals(item.name(), updated.name());
        assertEquals(item.ownerId(), updated.ownerId());
        assertEquals(item.tags(), updated.tags());

        var conflict = assertThrows(ResponseStatusException.class,
                () -> profiles.create(new LendingDeskProfileCreateRequest(
                        "Another desk", "MEDIA-DESK@example.test", "Other equipment", List.of("other"))));
        assertEquals(409, conflict.getStatusCode().value());
    }
}
