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
import com.tse.erp.module.hr.dto.DesignationRequestDto;
import com.tse.erp.module.hr.dto.DesignationResponseDto;
import com.tse.erp.module.hr.entity.Designation;
import com.tse.erp.module.hr.repository.DeptDesigMapRepository;
import com.tse.erp.module.hr.repository.DesignationGroupRepository;
import com.tse.erp.module.hr.repository.DesignationRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.hr.service.DesignationService;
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
public class DesignationServiceImpl implements DesignationService {

    private final DesignationRepository designationRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final DesignationGroupRepository designationGroupRepository;
    private final DeptDesigMapRepository deptDesigMapRepository;

    @Override
    public List<DesignationResponseDto> getAllDesignations(
            Long bgId, Long buId, String designationName, String shortName, Integer status) {
        String cleanDesigName = (designationName != null && !designationName.trim().isEmpty())
                ? designationName.trim()
                : null;
        String cleanShortName = (shortName != null && !shortName.trim().isEmpty())
                ? shortName.trim()
                : null;
        return designationRepository.searchDesignations(bgId, buId, cleanDesigName, cleanShortName, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DesignationResponseDto getDesignationById(Long id) {
        return toResponse(findDesignation(id));
    }

    @Override
    public BigDecimal getNextSortOrder(Long buId) {
        Long effectiveBuId = buId != null ? buId : resolveSessionBuId(null);
        if (effectiveBuId == null) {
            return BigDecimal.ONE;
        }
        BigDecimal max = designationRepository.findMaxSortOrderByBuId(effectiveBuId);
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        return max.add(BigDecimal.ONE);
    }

    @Override
    @Transactional
    public DesignationResponseDto createDesignation(DesignationRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Designation data is required");
        }
        Long bgId = resolveSessionBgId(request.getBgId());
        Long buId = resolveSessionBuId(request.getBuId());
        validateParents(bgId, buId);

        String name = validateDesignationName(request.getDesignationName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        if (designationRepository.existsByBuIdAndDesignationNameIgnoreCase(buId, name)) {
            throw new DuplicateResourceException(
                    "Designation Name '" + name + "' already exists for this Business Unit");
        }
        if (shortName != null && designationRepository.existsByBuIdAndShortNameIgnoreCase(buId, shortName)) {
            throw new DuplicateResourceException(
                    "Short Name '" + shortName + "' already exists for this Business Unit");
        }

        BigDecimal sortOrder = request.getSortOrder();
        if (sortOrder == null) {
            sortOrder = getNextSortOrder(buId);
        }

        Designation entity = Designation.builder()
                .bgId(bgId)
                .buId(buId)
                .designationName(name)
                .shortName(shortName)
                .sortOrder(sortOrder)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(designationRepository.save(entity));
    }

    @Override
    @Transactional
    public List<DesignationResponseDto> createDesignationsBulk(List<DesignationRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Designation entry is required");
        }

        List<DesignationResponseDto> created = new ArrayList<>();
        Map<Long, Set<String>> seenNamesByBu = new HashMap<>();
        Map<Long, Set<String>> seenShortNamesByBu = new HashMap<>();
        Map<Long, BigDecimal> nextSortOrderByBu = new HashMap<>();

        for (int i = 0; i < requests.size(); i++) {
            DesignationRequestDto request = requests.get(i);
            int rowNum = i + 1;
            if (request == null) {
                throw new BadRequestException("Row #" + rowNum + ": Designation data is required");
            }

            Long bgId = resolveSessionBgId(request.getBgId());
            Long buId = resolveSessionBuId(request.getBuId());
            validateParents(bgId, buId);

            String name = validateDesignationName(request.getDesignationName(), rowNum);
            String shortName = normalizeAndValidateShortName(request.getShortName(), rowNum);
            ValidationUtil.validateSortOrder(request.getSortOrder());
            StatusUtil.validate(request.getStatus());

            Set<String> seenNames = seenNamesByBu.computeIfAbsent(buId, k -> new HashSet<>());
            if (!seenNames.add(name.toLowerCase())) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Duplicate Designation Name '" + name + "' in bulk entry");
            }
            if (designationRepository.existsByBuIdAndDesignationNameIgnoreCase(buId, name)) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Designation Name '" + name + "' already exists for this Business Unit");
            }

            if (shortName != null) {
                Set<String> seenShorts = seenShortNamesByBu.computeIfAbsent(buId, k -> new HashSet<>());
                if (!seenShorts.add(shortName.toLowerCase())) {
                    throw new DuplicateResourceException(
                            "Row #" + rowNum + ": Duplicate Short Name '" + shortName + "' in bulk entry");
                }
                if (designationRepository.existsByBuIdAndShortNameIgnoreCase(buId, shortName)) {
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

            Designation entity = Designation.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .designationName(name)
                    .shortName(shortName)
                    .sortOrder(sortOrder)
                    .build();
            entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            Designation saved = designationRepository.saveAndFlush(entity);
            created.add(toResponse(saved));
        }

        return created;
    }

    @Override
    @Transactional
    public DesignationResponseDto updateDesignation(Long id, DesignationRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Designation data is required");
        }
        Designation existing = findDesignation(id);

        Long bgId = existing.getBgId() != null && existing.getBgId() > 0
                ? existing.getBgId()
                : resolveSessionBgId(request.getBgId());
        Long buId = existing.getBuId() != null && existing.getBuId() > 0
                ? existing.getBuId()
                : resolveSessionBuId(request.getBuId());
        validateParents(bgId, buId);

        String name = validateDesignationName(request.getDesignationName(), null);
        String shortName = normalizeAndValidateShortName(request.getShortName(), null);
        ValidationUtil.validateSortOrder(request.getSortOrder());
        StatusUtil.validate(request.getStatus());

        Optional<Designation> byName = designationRepository
                .findFirstByBuIdAndDesignationNameIgnoreCase(buId, name);
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "Designation Name '" + name + "' already exists for this Business Unit");
        }

        if (shortName != null) {
            Optional<Designation> byShort = designationRepository
                    .findFirstByBuIdAndShortNameIgnoreCase(buId, shortName);
            if (byShort.isPresent() && !byShort.get().getId().equals(id)) {
                throw new DuplicateResourceException(
                        "Short Name '" + shortName + "' already exists for this Business Unit");
            }
        }

        existing.setBgId(bgId);
        existing.setBuId(buId);
        existing.setDesignationName(name);
        existing.setShortName(shortName);
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(designationRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteDesignation(Long id) {
        Designation existing = findDesignation(id);

        if (designationGroupRepository.existsByDesigId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Designation is mapped to Business Unit(s)");
        }

        if (deptDesigMapRepository.existsByDesigId(id)) {
            throw new BadRequestException(
                    "Cannot delete: Designation is used in Designation Mapping");
        }

        designationRepository.delete(existing);
    }

    private Designation findDesignation(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with id: " + id));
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

    private String validateDesignationName(String rawName, Integer rowNum) {
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new BadRequestException(prefix + "Designation Name is required");
        }
        String trimmed = rawName.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException(prefix + "Designation Name must be at least 2 characters");
        }
        if (trimmed.length() > 150) {
            throw new BadRequestException(prefix + "Designation Name cannot exceed 150 characters");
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

    private DesignationResponseDto toResponse(Designation entity) {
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

        return DesignationResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .designationName(entity.getDesignationName())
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
