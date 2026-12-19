package com.tse.erp.module.hr.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.common.ValidationUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.hr.dto.EmploymentTypeRequestDto;
import com.tse.erp.module.hr.dto.EmploymentTypeResponseDto;
import com.tse.erp.module.hr.entity.EmploymentType;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.hr.repository.EmploymentTypeRepository;
import com.tse.erp.module.hr.service.EmploymentTypeService;
import com.tse.erp.security.AuthUser;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EmploymentTypeServiceImpl implements EmploymentTypeService {

    private static final Set<String> CATEGORIES = Set.of("ET", "WS", "PS", "ES");

    private final EmploymentTypeRepository employmentTypeRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<EmploymentTypeResponseDto> getAllEmploymentTypes(
            Long bgId,
            Long buId,
            String category,
            String typeName,
            String shortName,
            Integer status,
            boolean activeOnly) {
        Long effectiveBgId = bgId != null
                ? bgId
                : CurrentUser.get().map(AuthUser::bgId).orElse(null);

        String cat = (category == null || category.isBlank())
                ? null
                : normalizeCategory(category, null);
        String cleanTypeName = (typeName != null && !typeName.trim().isEmpty())
                ? typeName.trim()
                : null;
        String cleanShortName = (shortName != null && !shortName.trim().isEmpty())
                ? shortName.trim()
                : null;
        Integer effectiveStatus = activeOnly ? Integer.valueOf(1) : status;

        return employmentTypeRepository
                .searchEmploymentTypes(
                        effectiveBgId, buId, cat, cleanTypeName, cleanShortName, effectiveStatus)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public EmploymentTypeResponseDto getEmploymentTypeById(Long id) {
        return toResponse(findEmploymentType(id));
    }

    @Override
    public BigDecimal getNextSortOrder(Long buId, String category) {
        Long effectiveBuId = buId != null ? buId : resolveSessionBuId(null);
        if (effectiveBuId == null) {
            return BigDecimal.ONE;
        }
        String cat = (category != null && !category.isBlank())
                ? normalizeCategory(category, null)
                : null;
        BigDecimal max = cat != null
                ? employmentTypeRepository.findMaxSortOrderByBuIdAndCategory(effectiveBuId, cat)
                : employmentTypeRepository.findMaxSortOrderByBuId(effectiveBuId);
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        return max.add(BigDecimal.ONE);
    }

    @Override
    @Transactional
    public EmploymentTypeResponseDto createEmploymentType(EmploymentTypeRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Employment Type data is required");
        }
        Long bgId = resolveSessionBgId(request.getBgId());
        Long buId = resolveSessionBuId(request.getBuId());
        validateParents(bgId, buId);

        String category = normalizeCategory(request.getCategory(), null);
        String typeName = validateTypeName(request.getTypeName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        boolean dateRequired = Boolean.TRUE.equals(request.getIsDateFieldRequired());
        String dateFieldLabel = validateDateFieldLabel(dateRequired, request.getDateFieldLabel(), null);

        if (employmentTypeRepository.existsByBuIdAndCategoryAndTypeNameIgnoreCase(buId, category, typeName)) {
            throw new DuplicateResourceException(
                    "Type Name '" + typeName + "' already exists in this category for this Business Unit");
        }
        if (shortName != null
                && employmentTypeRepository.existsByBuIdAndCategoryAndShortNameIgnoreCase(buId, category, shortName)) {
            throw new DuplicateResourceException(
                    "Short Name '" + shortName + "' already exists in this category for this Business Unit");
        }

        BigDecimal sortOrder = request.getSortOrder() != null
                ? request.getSortOrder()
                : getNextSortOrder(buId, null);

        EmploymentType entity = EmploymentType.builder()
                .bgId(bgId)
                .buId(buId)
                .category(category)
                .typeName(typeName)
                .shortName(shortName)
                .sortOrder(sortOrder)
                .isDateFieldRequired(dateRequired)
                .dateFieldLabel(dateFieldLabel)
                .build();
        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(employmentTypeRepository.save(entity));
    }

    @Override
    @Transactional
    public List<EmploymentTypeResponseDto> createEmploymentTypesBulk(List<EmploymentTypeRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Employment Type row is required for bulk creation");
        }

        List<EmploymentTypeResponseDto> created = new ArrayList<>();
        Map<String, Set<String>> seenNamesByBuAndCat = new HashMap<>();
        Map<String, Set<String>> seenShortNamesByBuAndCat = new HashMap<>();
        Map<Long, BigDecimal> nextSortOrderByBu = new HashMap<>();

        for (int i = 0; i < requests.size(); i++) {
            int rowNum = i + 1;
            EmploymentTypeRequestDto request = requests.get(i);
            if (request == null) {
                throw new BadRequestException("Row #" + rowNum + ": Employment Type data is required");
            }

            Long bgId = resolveSessionBgId(request.getBgId());
            Long buId = resolveSessionBuId(request.getBuId());
            validateParents(bgId, buId);

            String category = normalizeCategory(request.getCategory(), rowNum);
            String typeName = validateTypeName(request.getTypeName(), rowNum);
            String shortName = normalizeAndValidateShortName(request.getShortName(), rowNum);
            ValidationUtil.validateSortOrder(request.getSortOrder());
            StatusUtil.validate(request.getStatus());

            boolean dateRequired = Boolean.TRUE.equals(request.getIsDateFieldRequired());
            String dateFieldLabel = validateDateFieldLabel(dateRequired, request.getDateFieldLabel(), rowNum);

            String scopeKey = buId + ":" + category;
            Set<String> seenNames = seenNamesByBuAndCat.computeIfAbsent(scopeKey, k -> new HashSet<>());
            if (!seenNames.add(typeName.toLowerCase())) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Duplicate Type Name '" + typeName + "' in category " + category);
            }
            if (employmentTypeRepository.existsByBuIdAndCategoryAndTypeNameIgnoreCase(buId, category, typeName)) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Type Name '" + typeName + "' already exists in category " + category);
            }

            if (shortName != null) {
                Set<String> seenShorts = seenShortNamesByBuAndCat.computeIfAbsent(scopeKey, k -> new HashSet<>());
                if (!seenShorts.add(shortName.toLowerCase())) {
                    throw new DuplicateResourceException(
                            "Row #" + rowNum + ": Duplicate Short Name '" + shortName + "' in category " + category);
                }
                if (employmentTypeRepository.existsByBuIdAndCategoryAndShortNameIgnoreCase(buId, category, shortName)) {
                    throw new DuplicateResourceException(
                            "Row #" + rowNum + ": Short Name '" + shortName + "' already exists in category " + category);
                }
            }

            BigDecimal sortOrder = request.getSortOrder();
            if (sortOrder == null) {
                BigDecimal nextOrder = nextSortOrderByBu.computeIfAbsent(buId, id -> getNextSortOrder(id, null));
                sortOrder = nextOrder;
                nextSortOrderByBu.put(buId, nextOrder.add(BigDecimal.ONE));
            } else {
                BigDecimal currentNext = nextSortOrderByBu.get(buId);
                if (currentNext == null || sortOrder.compareTo(currentNext) >= 0) {
                    nextSortOrderByBu.put(buId, sortOrder.add(BigDecimal.ONE));
                }
            }

            EmploymentType entity = EmploymentType.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .category(category)
                    .typeName(typeName)
                    .shortName(shortName)
                    .sortOrder(sortOrder)
                    .isDateFieldRequired(dateRequired)
                    .dateFieldLabel(dateFieldLabel)
                    .build();
            entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            EmploymentType saved = employmentTypeRepository.saveAndFlush(entity);
            created.add(toResponse(saved));
        }

        return created;
    }

    @Override
    @Transactional
    public EmploymentTypeResponseDto updateEmploymentType(Long id, EmploymentTypeRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Employment Type data is required");
        }
        EmploymentType existing = findEmploymentType(id);

        Long bgId = resolveSessionBgId(request.getBgId() != null ? request.getBgId() : existing.getBgId());
        Long buId = resolveSessionBuId(request.getBuId() != null ? request.getBuId() : existing.getBuId());
        validateParents(bgId, buId);

        String category = normalizeCategory(request.getCategory(), null);
        if (existing.getCategory() != null
                && !existing.getCategory().equalsIgnoreCase(category)
                && isUsedByEmployees(id)) {
            throw new BadRequestException("Category cannot be changed because employees use this record");
        }

        String typeName = validateTypeName(request.getTypeName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        boolean dateRequired = Boolean.TRUE.equals(request.getIsDateFieldRequired());
        String dateFieldLabel = validateDateFieldLabel(dateRequired, request.getDateFieldLabel(), null);

        Optional<EmploymentType> byName = employmentTypeRepository
                .findFirstByBuIdAndCategoryAndTypeNameIgnoreCase(buId, category, typeName);
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "Type Name '" + typeName + "' already exists in this category for this Business Unit");
        }

        if (shortName != null) {
            Optional<EmploymentType> byShort = employmentTypeRepository
                    .findFirstByBuIdAndCategoryAndShortNameIgnoreCase(buId, category, shortName);
            if (byShort.isPresent() && !byShort.get().getId().equals(id)) {
                throw new DuplicateResourceException(
                        "Short Name '" + shortName + "' already exists in this category for this Business Unit");
            }
        }

        existing.setBgId(bgId);
        existing.setBuId(buId);
        existing.setCategory(category);
        existing.setTypeName(typeName);
        existing.setShortName(shortName);
        existing.setIsDateFieldRequired(dateRequired);
        existing.setDateFieldLabel(dateFieldLabel);
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(employmentTypeRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteEmploymentType(Long id) {
        EmploymentType existing = findEmploymentType(id);

        if (isUsedByEmployees(id)) {
            throw new BadRequestException("Cannot delete: Employees use this record");
        }
        employmentTypeRepository.delete(existing);
    }

    private boolean isUsedByEmployees(Long id) {
        return employeeRepository.existsByEmploymentTypeId(id)
                || employeeRepository.existsByWorkScheduleId(id)
                || employeeRepository.existsByProbationStatusId(id)
                || employeeRepository.existsByEmployeeStatusId(id);
    }

    private EmploymentType findEmploymentType(Long id) {
        return employmentTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employment Type not found with id: " + id));
    }

    private Long resolveSessionBgId(Long requested) {
        return CurrentUser.get()
                .map(AuthUser::bgId)
                .filter(id -> id != null && id > 0)
                .orElse(requested);
    }

    private Long resolveSessionBuId(Long requested) {
        return CurrentUser.get()
                .map(AuthUser::buId)
                .filter(id -> id != null && id > 0)
                .orElse(requested);
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group ID is required");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("Business Group not found with id: " + bgId);
        }
        BusinessUnit bu = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException("Business Unit not found with id: " + buId));
        if (!Objects.equals(bu.getBgId(), bgId)) {
            throw new BadRequestException("Business Unit " + buId + " does not belong to Business Group " + bgId);
        }
    }

    private String normalizeCategory(String rawCategory, Integer rowNum) {
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (rawCategory == null || rawCategory.trim().isEmpty()) {
            throw new BadRequestException(prefix + "Category is required");
        }
        String value = rawCategory.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(value)) {
            throw new BadRequestException(prefix + "Category must be one of ET, WS, PS, ES");
        }
        return value;
    }

    private String validateTypeName(String rawName, Integer rowNum) {
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new BadRequestException(prefix + "Type Name is required");
        }
        String trimmed = rawName.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException(prefix + "Type Name must be at least 2 characters");
        }
        if (trimmed.length() > 150) {
            throw new BadRequestException(prefix + "Type Name cannot exceed 150 characters");
        }
        return trimmed;
    }

    private String normalizeAndValidateShortName(String rawShortName, Integer rowNum) {
        if (rawShortName == null || rawShortName.trim().isEmpty()) {
            return null;
        }
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        String trimmed = rawShortName.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException(prefix + "Short Name must be at least 2 characters");
        }
        if (trimmed.length() > 100) {
            throw new BadRequestException(prefix + "Short Name cannot exceed 100 characters");
        }
        return trimmed;
    }

    private String validateDateFieldLabel(boolean dateRequired, String rawLabel, Integer rowNum) {
        if (!dateRequired) {
            return null;
        }
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (rawLabel == null || rawLabel.trim().isEmpty()) {
            throw new BadRequestException(prefix + "Date Field Label is required when Date Field Required is enabled");
        }
        String label = rawLabel.trim();
        if (label.length() < 2 || label.length() > 100) {
            throw new BadRequestException(prefix + "Date Field Label must be between 2 and 100 characters");
        }
        if (label.indexOf('<') >= 0 || label.indexOf('>') >= 0) {
            throw new BadRequestException(prefix + "Date Field Label contains unsupported characters");
        }
        return label;
    }

    private EmploymentTypeResponseDto toResponse(EmploymentType entity) {
        String groupName = entity.getBgId() != null
                ? businessGroupRepository.findById(entity.getBgId())
                        .map(BusinessGroup::getGroupName)
                        .orElse(null)
                : null;

        String businessUnitName = entity.getBuId() != null
                ? businessUnitRepository.findById(entity.getBuId())
                        .map(BusinessUnit::getBusinessUnit)
                        .orElse(null)
                : null;

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId())
                        .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank()
                                ? e.getEmployeeCode() + ": "
                                : "") + e.getEmployeeName())
                        .orElse(null)
                : null;

        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId())
                        .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank()
                                ? e.getEmployeeCode() + ": "
                                : "") + e.getEmployeeName())
                        .orElse(null)
                : null;

        return EmploymentTypeResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .category(entity.getCategory())
                .typeName(entity.getTypeName())
                .shortName(entity.getShortName())
                .sortOrder(entity.getSortOrder())
                .isDateFieldRequired(entity.getIsDateFieldRequired())
                .dateFieldLabel(entity.getDateFieldLabel())
                .status(entity.getStatus())
                .createdUserId(entity.getCreatedUserId())
                .createdUserName(createdUserName)
                .createdEmpId(entity.getCreatedEmpId())
                .createdEmpName(createdEmpName)
                .createdDatetime(entity.getCreatedDatetime())
                .createdApp(entity.getCreatedApp())
                .updatedUserId(entity.getUpdatedUserId())
                .updatedUserName(updatedUserName)
                .updatedEmpId(entity.getUpdatedEmpId())
                .updatedEmpName(updatedEmpName)
                .updatedDatetime(entity.getUpdatedDatetime())
                .updatedApp(entity.getUpdatedApp())
                .build();
    }
}
