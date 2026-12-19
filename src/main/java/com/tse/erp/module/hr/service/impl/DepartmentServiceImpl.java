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
import com.tse.erp.module.asset.repository.AssetGroupRepository;
import com.tse.erp.module.asset.repository.AssetLocationRepository;
import com.tse.erp.module.hr.dto.DepartmentRequestDto;
import com.tse.erp.module.hr.dto.DepartmentResponseDto;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.repository.DepartmentGroupRepository;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.DeptDesigMapRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.hr.service.DepartmentService;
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
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final AssetGroupRepository assetGroupRepository;
    private final DepartmentGroupRepository departmentGroupRepository;
    private final DeptDesigMapRepository deptDesigMapRepository;
    private final AssetLocationRepository assetLocationRepository;

    @Override
    public List<DepartmentResponseDto> getAllDepartments(
            Long bgId, Long buId, String departmentName, String shortName, Integer status) {
        String cleanDeptName = (departmentName != null && !departmentName.trim().isEmpty())
                ? departmentName.trim()
                : null;
        String cleanShortName = (shortName != null && !shortName.trim().isEmpty())
                ? shortName.trim()
                : null;
        return departmentRepository.searchDepartments(bgId, buId, cleanDeptName, cleanShortName, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DepartmentResponseDto getDepartmentById(Long id) {
        return toResponse(findDepartment(id));
    }

    @Override
    public BigDecimal getNextSortOrder(Long buId) {
        Long effectiveBuId = buId != null ? buId : resolveSessionBuId(null);
        if (effectiveBuId == null) {
            return BigDecimal.ONE;
        }
        BigDecimal max = departmentRepository.findMaxSortOrderByBuId(effectiveBuId);
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        return max.add(BigDecimal.ONE);
    }

    @Override
    @Transactional
    public DepartmentResponseDto createDepartment(DepartmentRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Department data is required");
        }
        Long bgId = resolveSessionBgId(request.getBgId());
        Long buId = resolveSessionBuId(request.getBuId());
        validateParents(bgId, buId);

        String name = validateDepartmentName(request.getDepartmentName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        if (departmentRepository.existsByBuIdAndDepartmentNameIgnoreCase(buId, name)) {
            throw new DuplicateResourceException(
                    "Department Name '" + name + "' already exists for this Business Unit");
        }
        if (shortName != null && departmentRepository.existsByBuIdAndShortNameIgnoreCase(buId, shortName)) {
            throw new DuplicateResourceException(
                    "Short Name '" + shortName + "' already exists for this Business Unit");
        }

        BigDecimal sortOrder = request.getSortOrder();
        if (sortOrder == null) {
            sortOrder = getNextSortOrder(buId);
        }

        Department entity = Department.builder()
                .bgId(bgId)
                .buId(buId)
                .departmentName(name)
                .shortName(shortName)
                .sortOrder(sortOrder)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(departmentRepository.save(entity));
    }

    @Override
    @Transactional
    public List<DepartmentResponseDto> createDepartmentsBulk(List<DepartmentRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Department entry is required");
        }

        List<DepartmentResponseDto> created = new ArrayList<>();
        Map<Long, Set<String>> seenNamesByBu = new HashMap<>();
        Map<Long, Set<String>> seenShortNamesByBu = new HashMap<>();
        Map<Long, BigDecimal> nextSortOrderByBu = new HashMap<>();

        for (int i = 0; i < requests.size(); i++) {
            DepartmentRequestDto request = requests.get(i);
            int rowNum = i + 1;
            if (request == null) {
                throw new BadRequestException("Row #" + rowNum + ": Department data is required");
            }

            Long bgId = resolveSessionBgId(request.getBgId());
            Long buId = resolveSessionBuId(request.getBuId());
            validateParents(bgId, buId);

            String name = validateDepartmentName(request.getDepartmentName(), rowNum);
            String shortName = normalizeAndValidateShortName(request.getShortName(), rowNum);
            ValidationUtil.validateSortOrder(request.getSortOrder());
            StatusUtil.validate(request.getStatus());

            Set<String> seenNames = seenNamesByBu.computeIfAbsent(buId, k -> new HashSet<>());
            if (!seenNames.add(name.toLowerCase())) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Duplicate Department Name '" + name + "' in bulk entry");
            }
            if (departmentRepository.existsByBuIdAndDepartmentNameIgnoreCase(buId, name)) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Department Name '" + name + "' already exists for this Business Unit");
            }

            if (shortName != null) {
                Set<String> seenShorts = seenShortNamesByBu.computeIfAbsent(buId, k -> new HashSet<>());
                if (!seenShorts.add(shortName.toLowerCase())) {
                    throw new DuplicateResourceException(
                            "Row #" + rowNum + ": Duplicate Short Name '" + shortName + "' in bulk entry");
                }
                if (departmentRepository.existsByBuIdAndShortNameIgnoreCase(buId, shortName)) {
                    throw new DuplicateResourceException(
                            "Row #" + rowNum + ": Short Name '" + shortName + "' already exists for this Business Unit");
                }
            }

            BigDecimal sortOrder = request.getSortOrder();
            if (sortOrder == null) {
                BigDecimal nextOrder = nextSortOrderByBu.computeIfAbsent(buId, this::getNextSortOrder);
                sortOrder = nextOrder;
                nextSortOrderByBu.put(buId, nextOrder.add(BigDecimal.ONE));
            } else {
                BigDecimal currentNext = nextSortOrderByBu.get(buId);
                if (currentNext == null || sortOrder.compareTo(currentNext) >= 0) {
                    nextSortOrderByBu.put(buId, sortOrder.add(BigDecimal.ONE));
                }
            }

            Department entity = Department.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .departmentName(name)
                    .shortName(shortName)
                    .sortOrder(sortOrder)
                    .build();
            entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            Department saved = departmentRepository.saveAndFlush(entity);
            created.add(toResponse(saved));
        }

        return created;
    }

    @Override
    @Transactional
    public DepartmentResponseDto updateDepartment(Long id, DepartmentRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Department data is required");
        }
        Department existing = findDepartment(id);

        Long bgId = existing.getBgId() != null && existing.getBgId() > 0
                ? existing.getBgId()
                : resolveSessionBgId(request.getBgId());
        Long buId = existing.getBuId() != null && existing.getBuId() > 0
                ? existing.getBuId()
                : resolveSessionBuId(request.getBuId());
        validateParents(bgId, buId);

        String name = validateDepartmentName(request.getDepartmentName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        Optional<Department> byName = departmentRepository
                .findFirstByBuIdAndDepartmentNameIgnoreCase(buId, name);
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "Department Name '" + name + "' already exists for this Business Unit");
        }

        if (shortName != null) {
            Optional<Department> byShort = departmentRepository
                    .findFirstByBuIdAndShortNameIgnoreCase(buId, shortName);
            if (byShort.isPresent() && !byShort.get().getId().equals(id)) {
                throw new DuplicateResourceException(
                        "Short Name '" + shortName + "' already exists for this Business Unit");
            }
        }

        existing.setBgId(bgId);
        existing.setBuId(buId);
        existing.setDepartmentName(name);
        existing.setShortName(shortName);
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(departmentRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteDepartment(Long id) {
        Department existing = findDepartment(id);

        if (assetGroupRepository.existsByAssetOwnerId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Asset Groups use this Department as owner");
        }

        if (departmentGroupRepository.existsByDeptId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Department is mapped to Business Unit(s)");
        }

        if (deptDesigMapRepository.existsByDeptId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Department is used in Designation Mapping");
        }

        if (assetLocationRepository.existsByDeptId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Asset Locations use this Department");
        }

        departmentRepository.delete(existing);
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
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

    private String validateDepartmentName(String rawName, Integer rowNum) {
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new BadRequestException(prefix + "Department Name is required");
        }
        String trimmed = rawName.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException(prefix + "Department Name must be at least 2 characters");
        }
        if (trimmed.length() > 150) {
            throw new BadRequestException(prefix + "Department Name cannot exceed 150 characters");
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

    private DepartmentResponseDto toResponse(Department entity) {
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

        return DepartmentResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .departmentName(entity.getDepartmentName())
                .shortName(entity.getShortName())
                .sortOrder(entity.getSortOrder())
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
