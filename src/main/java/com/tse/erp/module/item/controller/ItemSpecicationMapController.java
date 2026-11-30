package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemSpecicationMapDto;
import com.tse.erp.module.item.service.ItemSpecicationMapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/item-specication-maps", "/api/v1/item-specification-maps"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemSpecicationMapController {

    private final ItemSpecicationMapService itemSpecicationMapService;

    @GetMapping
    public ResponseEntity<List<ItemSpecicationMapDto>> getAll(
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) Long itemMasterId) {
        return ResponseEntity.ok(itemSpecicationMapService.getAllSpecificationMaps(buId, itemMasterId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemSpecicationMapDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(itemSpecicationMapService.getSpecificationMapById(id));
    }

    @PostMapping
    public ResponseEntity<ItemSpecicationMapDto> create(@RequestBody ItemSpecicationMapDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemSpecicationMapService.createSpecificationMap(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemSpecicationMapDto> update(
            @PathVariable Long id,
            @RequestBody ItemSpecicationMapDto request) {
        return ResponseEntity.ok(itemSpecicationMapService.updateSpecificationMap(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        itemSpecicationMapService.deleteSpecificationMap(id);
        return ResponseEntity.noContent().build();
    }
}
