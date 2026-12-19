package com.tse.erp.module.hr.controller;

import com.tse.erp.module.hr.dto.DesignationRequestDto;
import com.tse.erp.module.hr.dto.DesignationResponseDto;
import com.tse.erp.module.hr.service.DesignationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/designations", "/api/v1/designation"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DesignationController {

    private final DesignationService designationService;

    @GetMapping
    public ResponseEntity<List<DesignationResponseDto>> getAllDesignations(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String designationName,
            @RequestParam(required = false) String shortName,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                designationService.getAllDesignations(bgId, buId, designationName, shortName, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DesignationResponseDto> getDesignationById(@PathVariable Long id) {
        return ResponseEntity.ok(designationService.getDesignationById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, Object>> getNextSortOrder(@RequestParam(required = false) Long buId) {
        BigDecimal nextSortOrder = designationService.getNextSortOrder(buId);
        Map<String, Object> response = new HashMap<>();
        response.put("nextSortOrder", nextSortOrder);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<DesignationResponseDto> createDesignation(
            @RequestBody DesignationRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(designationService.createDesignation(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<DesignationResponseDto>> createDesignationsBulk(
            @RequestBody List<DesignationRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(designationService.createDesignationsBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DesignationResponseDto> updateDesignation(
            @PathVariable Long id,
            @RequestBody DesignationRequestDto request) {
        return ResponseEntity.ok(designationService.updateDesignation(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDesignation(@PathVariable Long id) {
        designationService.deleteDesignation(id);
        return ResponseEntity.noContent().build();
    }
}
