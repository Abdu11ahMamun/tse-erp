package com.tse.erp.module.asset.controller;

import com.tse.erp.module.asset.dto.AssetMovementDto;
import com.tse.erp.module.asset.service.AssetMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/asset-movements")
@RequiredArgsConstructor
public class AssetMovementController {

    private final AssetMovementService service;

    @GetMapping
    public ResponseEntity<List<AssetMovementDto>> getAll(
            @RequestParam(required = false) Long buId) {
        return ResponseEntity.ok(service.getAllAssetMovements(buId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AssetMovementDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getAssetMovementById(id));
    }

    @PostMapping
    public ResponseEntity<AssetMovementDto> create(@RequestBody AssetMovementDto dto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.createAssetMovement(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AssetMovementDto> update(
            @PathVariable Long id,
            @RequestBody AssetMovementDto dto) {
        return ResponseEntity.ok(service.updateAssetMovement(id, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AssetMovementDto> changeStatus(
            @PathVariable Long id,
            @RequestParam Integer status) {
        return ResponseEntity.ok(service.changeStatus(id, status));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<AssetMovementDto> approve(@PathVariable Long id) {
        return ResponseEntity.ok(service.approveAssetMovement(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteAssetMovement(id);
        return ResponseEntity.noContent().build();
    }
}
