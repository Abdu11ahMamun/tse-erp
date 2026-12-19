package com.tse.erp.module.hr.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.hr.dto.DeptDesigMapRequestDto;
import com.tse.erp.module.hr.dto.DeptDesigMapResponseDto;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.entity.DeptDesigMap;
import com.tse.erp.module.hr.entity.Designation;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.DeptDesigMapRepository;
import com.tse.erp.module.hr.repository.DesignationRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.hr.service.DeptDesigMapService;
import com.tse.erp.security.AuthUser;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
public class DeptDesigMapServiceImpl implements DeptDesigMapService {

    private final DeptDesigMapRepository deptDesigMapRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;

    @Override
    public List<DeptDesigMapResponseDto> getAllMappings(
            Long bgId, Long buId, Long deptId, Long desigId, Integer status) {
        return deptDesigMapRepository.searchMappings(bgId, buId, deptId, desigId, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DeptDesigMapResponseDto getMappingById(Long id) {
        return toResponse(findMapping(id));
    }

    @Override
    @Transactional
    public DeptDesigMapResponseDto createMapping(DeptDesigMapRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Mapping data is required");
        }
        Long bgId = resolveSessionBgId(request.getBgId());
        Long buId = resolveSessionBuId(request.getBuId());
        validateReferences(bgId, buId, request.getDeptId(), request.getDesigId(), null);
        StatusUtil.validate(request.getStatus());

        if (deptDesigMapRepository.existsByBuIdAndDeptIdAndDesigId(buId, request.getDeptId(), request.getDesigId())) {
            throw new DuplicateResourceException(
                    "This Department and Designation mapping already exists for this Business Unit");
        }

        DeptDesigMap entity = DeptDesigMap.builder()
                .bgId(bgId)
                .buId(buId)
                .deptId(request.getDeptId())
                .desigId(request.getDesigId())
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(deptDesigMapRepository.save(entity));
    }

    @Override
    @Transactional
    public List<DeptDesigMapResponseDto> createMappingsBulk(List<DeptDesigMapRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Designation Department Mapping entry is required");
        }

        List<DeptDesigMapResponseDto> created = new ArrayList<>();
        Map<Long, Set<String>> seenPairsByBu = new HashMap<>();

        for (int i = 0; i < requests.size(); i++) {
            DeptDesigMapRequestDto request = requests.get(i);
            int rowNum = i + 1;
            if (request == null) {
                throw new BadRequestException("Row #" + rowNum + ": Mapping data is required");
            }

            Long bgId = resolveSessionBgId(request.getBgId());
            Long buId = resolveSessionBuId(request.getBuId());
            validateReferences(bgId, buId, request.getDeptId(), request.getDesigId(), rowNum);
            StatusUtil.validate(request.getStatus());

            Set<String> seenPairs = seenPairsByBu.computeIfAbsent(buId, k -> new HashSet<>());
            String pairKey = request.getDeptId() + ":" + request.getDesigId();
            if (!seenPairs.add(pairKey)) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": Duplicate Designation selected in bulk entry");
            }

            if (deptDesigMapRepository.existsByBuIdAndDeptIdAndDesigId(
                    buId, request.getDeptId(), request.getDesigId())) {
                throw new DuplicateResourceException(
                        "Row #" + rowNum + ": This Department and Designation mapping already exists for this Business Unit");
            }

            DeptDesigMap entity = DeptDesigMap.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .deptId(request.getDeptId())
                    .desigId(request.getDesigId())
                    .build();
            entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            DeptDesigMap saved = deptDesigMapRepository.saveAndFlush(entity);
            created.add(toResponse(saved));
        }

        return created;
    }

    @Override
    @Transactional
    public DeptDesigMapResponseDto updateMapping(Long id, DeptDesigMapRequestDto request) {
        if (request == null) {
            throw new BadRequestException("Mapping data is required");
        }
        DeptDesigMap existing = findMapping(id);

        Long bgId = existing.getBgId() != null && existing.getBgId() > 0
                ? existing.getBgId()
                : resolveSessionBgId(request.getBgId());
        Long buId = existing.getBuId() != null && existing.getBuId() > 0
                ? existing.getBuId()
                : resolveSessionBuId(request.getBuId());

        validateReferences(bgId, buId, request.getDeptId(), request.getDesigId(), null);
        StatusUtil.validate(request.getStatus());

        Optional<DeptDesigMap> dup = deptDesigMapRepository
                .findFirstByBuIdAndDeptIdAndDesigId(buId, request.getDeptId(), request.getDesigId());
        if (dup.isPresent() && !dup.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "This Department and Designation mapping already exists for this Business Unit");
        }

        existing.setBgId(bgId);
        existing.setBuId(buId);
        existing.setDeptId(request.getDeptId());
        existing.setDesigId(request.getDesigId());
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(deptDesigMapRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteMapping(Long id) {
        DeptDesigMap existing = findMapping(id);
        deptDesigMapRepository.delete(existing);
    }

    private DeptDesigMap findMapping(Long id) {
        return deptDesigMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mapping not found with id: " + id));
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

    private void validateReferences(Long bgId, Long buId, Long deptId, Long desigId, Integer rowNum) {
        String prefix = rowNum != null ? "Row #" + rowNum + ": " : "";
        if (bgId == null) {
            throw new BadRequestException(prefix + "Business Group ID is required");
        }
        if (buId == null) {
            throw new BadRequestException(prefix + "Business Unit ID is required");
        }
        if (deptId == null) {
            throw new BadRequestException(prefix + "Department is required");
        }
        if (desigId == null) {
            throw new BadRequestException(prefix + "Designation is required");
        }

        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("Business Group not found with id: " + bgId);
        }
        BusinessUnit bu = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException("Business Unit not found with id: " + buId));
        if (!Objects.equals(bu.getBgId(), bgId)) {
            throw new BadRequestException("Business Unit " + buId + " does not belong to Business Group " + bgId);
        }

        Department department = departmentRepository.findById(deptId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + deptId));
        if (!Integer.valueOf(1).equals(department.getStatus())) {
            throw new BadRequestException(prefix + "Selected Department is not active");
        }
        if (!Objects.equals(bgId, department.getBgId()) || !Objects.equals(buId, department.getBuId())) {
            throw new BadRequestException(prefix + "Selected Department does not belong to this Business Group and Business Unit");
        }

        Designation designation = designationRepository.findById(desigId)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with id: " + desigId));
        if (!Integer.valueOf(1).equals(designation.getStatus())) {
            throw new BadRequestException(prefix + "Selected Designation is not active");
        }
        if (!Objects.equals(bgId, designation.getBgId()) || !Objects.equals(buId, designation.getBuId())) {
            throw new BadRequestException(prefix + "Selected Designation does not belong to this Business Group and Business Unit");
        }
    }

    private DeptDesigMapResponseDto toResponse(DeptDesigMap entity) {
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

        String departmentName = entity.getDeptId() != null
                ? departmentRepository.findById(entity.getDeptId())
                        .map(Department::getDepartmentName)
                        .orElse(null)
                : null;

        String designationName = entity.getDesigId() != null
                ? designationRepository.findById(entity.getDesigId())
                        .map(Designation::getDesignationName)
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

        return DeptDesigMapResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .deptId(entity.getDeptId())
                .departmentName(departmentName)
                .desigId(entity.getDesigId())
                .designationName(designationName)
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
