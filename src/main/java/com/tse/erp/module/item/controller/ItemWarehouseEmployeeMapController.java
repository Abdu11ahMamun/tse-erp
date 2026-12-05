package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.AssignItemWarehouseEmployeesRequestDto;
import com.tse.erp.module.item.dto.ItemWarehouseEmployeeMapDto;
import com.tse.erp.module.item.service.ItemWarehouseEmployeeMapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/item-warehouse-employee-maps", "/api/v1/warehouse-employee-maps"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemWarehouseEmployeeMapController {

    private final ItemWarehouseEmployeeMapService warehouseEmployeeMapService;

    @GetMapping
    public ResponseEntity<List<ItemWarehouseEmployeeMapDto>> getEmployeesByWarehouseId(
            @RequestParam(required = false) Long warehouseId) {
        if (warehouseId == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(warehouseEmployeeMapService.getEmployeesByWarehouseId(warehouseId));
    }

    @GetMapping("/warehouse/{warehouseId}")
    public ResponseEntity<List<ItemWarehouseEmployeeMapDto>> getEmployeesByWarehouseIdPath(
            @PathVariable Long warehouseId) {
        return ResponseEntity.ok(warehouseEmployeeMapService.getEmployeesByWarehouseId(warehouseId));
    }

    @PostMapping
    public ResponseEntity<List<ItemWarehouseEmployeeMapDto>> assignEmployeesToWarehouse(
            @RequestBody AssignItemWarehouseEmployeesRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(warehouseEmployeeMapService.assignEmployeesToWarehouse(request));
    }

    @PostMapping("/assign")
    public ResponseEntity<List<ItemWarehouseEmployeeMapDto>> assignEmployeesToWarehouseSubpath(
            @RequestBody AssignItemWarehouseEmployeesRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(warehouseEmployeeMapService.assignEmployeesToWarehouse(request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployeeMap(@PathVariable Long id) {
        warehouseEmployeeMapService.deleteEmployeeMap(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/warehouse/{warehouseId}/employee/{employeeId}")
    public ResponseEntity<Void> removeEmployeeFromWarehouse(
            @PathVariable Long warehouseId,
            @PathVariable Long employeeId) {
        warehouseEmployeeMapService.removeEmployeeFromWarehouse(warehouseId, employeeId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ItemWarehouseEmployeeMapDto> updateMapStatus(
            @PathVariable Long id,
            @RequestParam(required = false) Integer status,
            @RequestBody(required = false) Map<String, Object> body) {
        Integer resolvedStatus = status;
        if (resolvedStatus == null && body != null && body.containsKey("status")) {
            Object val = body.get("status");
            if (val instanceof Number n) {
                resolvedStatus = n.intValue();
            } else if (val != null) {
                try {
                    resolvedStatus = Integer.parseInt(val.toString().trim());
                } catch (NumberFormatException ignored) {}
            }
        }
        if (resolvedStatus == null) {
            resolvedStatus = 1;
        }
        return ResponseEntity.ok(warehouseEmployeeMapService.updateMapStatus(id, resolvedStatus));
    }
}
