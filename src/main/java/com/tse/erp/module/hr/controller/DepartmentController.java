package com.tse.erp.module.hr.controller;

import com.tse.erp.module.hr.dto.DepartmentRequestDto;
import com.tse.erp.module.hr.dto.DepartmentResponseDto;
import com.tse.erp.module.hr.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/departments", "/api/v1/department"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    public ResponseEntity<List<DepartmentResponseDto>> getAllDepartments(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String departmentName,
            @RequestParam(required = false) String shortName,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                departmentService.getAllDepartments(bgId, buId, departmentName, shortName, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponseDto> getDepartmentById(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, Object>> getNextSortOrder(@RequestParam(required = false) Long buId) {
        BigDecimal nextSortOrder = departmentService.getNextSortOrder(buId);
        Map<String, Object> response = new HashMap<>();
        response.put("nextSortOrder", nextSortOrder);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<DepartmentResponseDto> createDepartment(
            @RequestBody DepartmentRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(departmentService.createDepartment(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<DepartmentResponseDto>> createDepartmentsBulk(
            @RequestBody List<DepartmentRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(departmentService.createDepartmentsBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponseDto> updateDepartment(
            @PathVariable Long id,
            @RequestBody DepartmentRequestDto request) {
        return ResponseEntity.ok(departmentService.updateDepartment(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
