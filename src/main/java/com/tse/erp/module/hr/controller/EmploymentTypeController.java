package com.tse.erp.module.hr.controller;

import com.tse.erp.module.hr.dto.EmploymentTypeRequestDto;
import com.tse.erp.module.hr.dto.EmploymentTypeResponseDto;
import com.tse.erp.module.hr.service.EmploymentTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/employment-types", "/api/v1/employment-type"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmploymentTypeController {

    private final EmploymentTypeService employmentTypeService;

    @GetMapping
    public ResponseEntity<List<EmploymentTypeResponseDto>> getAllEmploymentTypes(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String typeName,
            @RequestParam(required = false) String shortName,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(employmentTypeService.getAllEmploymentTypes(
                bgId, buId, category, typeName, shortName, status, activeOnly));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmploymentTypeResponseDto> getEmploymentTypeById(@PathVariable Long id) {
        return ResponseEntity.ok(employmentTypeService.getEmploymentTypeById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, Object>> getNextSortOrder(
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String category) {
        BigDecimal nextSortOrder = employmentTypeService.getNextSortOrder(buId, category);
        Map<String, Object> response = new HashMap<>();
        response.put("nextSortOrder", nextSortOrder);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<EmploymentTypeResponseDto> createEmploymentType(
            @RequestBody EmploymentTypeRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employmentTypeService.createEmploymentType(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<EmploymentTypeResponseDto>> createEmploymentTypesBulk(
            @RequestBody List<EmploymentTypeRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employmentTypeService.createEmploymentTypesBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmploymentTypeResponseDto> updateEmploymentType(
            @PathVariable Long id,
            @RequestBody EmploymentTypeRequestDto request) {
        return ResponseEntity.ok(employmentTypeService.updateEmploymentType(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmploymentType(@PathVariable Long id) {
        employmentTypeService.deleteEmploymentType(id);
        return ResponseEntity.noContent().build();
    }
}
