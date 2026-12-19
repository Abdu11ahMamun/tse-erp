package com.tse.erp.module.hr.controller;

import com.tse.erp.module.hr.dto.DeptDesigMapRequestDto;
import com.tse.erp.module.hr.dto.DeptDesigMapResponseDto;
import com.tse.erp.module.hr.service.DeptDesigMapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/dept-desig-maps", "/api/v1/dept-desig-map"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DeptDesigMapController {

    private final DeptDesigMapService deptDesigMapService;

    @GetMapping
    public ResponseEntity<List<DeptDesigMapResponseDto>> getAllMappings(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) Long desigId,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                deptDesigMapService.getAllMappings(bgId, buId, deptId, desigId, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeptDesigMapResponseDto> getMappingById(@PathVariable Long id) {
        return ResponseEntity.ok(deptDesigMapService.getMappingById(id));
    }

    @PostMapping
    public ResponseEntity<DeptDesigMapResponseDto> createMapping(
            @RequestBody DeptDesigMapRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(deptDesigMapService.createMapping(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<DeptDesigMapResponseDto>> createMappingsBulk(
            @RequestBody List<DeptDesigMapRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(deptDesigMapService.createMappingsBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeptDesigMapResponseDto> updateMapping(
            @PathVariable Long id,
            @RequestBody DeptDesigMapRequestDto request) {
        return ResponseEntity.ok(deptDesigMapService.updateMapping(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMapping(@PathVariable Long id) {
        deptDesigMapService.deleteMapping(id);
        return ResponseEntity.noContent().build();
    }
}
