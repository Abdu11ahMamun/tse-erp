package com.tse.erp.module.hr.service.impl;

import com.tse.erp.common.StatusUtil;
import com.tse.erp.common.ValidationUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.repository.AssetGroupRepository;
import com.tse.erp.module.asset.repository.AssetLocationRepository;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.repository.DepartmentGroupRepository;
import com.tse.erp.module.hr.repository.DeptDesigMapRepository;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.service.DepartmentService;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final AssetGroupRepository assetGroupRepository;
    private final DepartmentGroupRepository departmentGroupRepository;
    private final DeptDesigMapRepository deptDesigMapRepository;
    private final AssetLocationRepository assetLocationRepository;

    @Override
    public List<Department> getAllDepartments(Long bgId, Long buId) {
        if (bgId != null && buId != null) {
            return departmentRepository.findByBgIdAndBuIdOrderByIdDesc(bgId, buId);
        }
        if (buId != null) {
            return departmentRepository.findByBuIdOrderByIdDesc(buId);
        }
        if (bgId != null) {
            return departmentRepository.findByBgIdOrderByIdDesc(bgId);
        }
        return departmentRepository.findAllByOrderByIdDesc();
    }

    @Override
    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + id));
    }

    @Override
    public Department createDepartment(Department department) {
        // The unit comes from the logged-in user's token, not from the form.
        department.setBuId(resolveBuId(department.getBuId(), null));
        validateGroup(department.getBgId());
        validateUnit(department.getBgId(), department.getBuId());
        validateDepartmentName(department.getDepartmentName());
        validateShortName(department.getShortName());
        validateSortOrder(department.getSortOrder());
        StatusUtil.validate(department.getStatus());

        String name = department.getDepartmentName().trim();
        String shortName = normalizeShortName(department.getShortName());

        boolean nameExists = !departmentRepository
                .findByBuIdAndDepartmentNameIgnoreCase(
                        department.getBuId(), name)
                .isEmpty();
        if (nameExists) {
            throw new DuplicateResourceException(
                    "Department already exists: " + name);
        }

        if (shortName != null) {
            boolean shortExists = !departmentRepository
                    .findByBuIdAndShortNameIgnoreCase(
                            department.getBuId(), shortName)
                    .isEmpty();
            if (shortExists) {
                throw new DuplicateResourceException(
                        "Short name already exists: " + shortName);
            }
        }

        department.setId(null);
        department.setDepartmentName(name);
        department.setShortName(shortName);

        return departmentRepository.save(department);
    }

    @Override
    public Department updateDepartment(Long id, Department department) {
        Department existing = getDepartmentById(id);

        department.setBuId(resolveBuId(department.getBuId(), existing.getBuId()));
        validateGroup(department.getBgId());
        validateUnit(department.getBgId(), department.getBuId());
        validateDepartmentName(department.getDepartmentName());
        validateShortName(department.getShortName());
        validateSortOrder(department.getSortOrder());
        StatusUtil.validate(department.getStatus());

        String name = department.getDepartmentName().trim();
        String shortName = normalizeShortName(department.getShortName());

        boolean nameDuplicate = departmentRepository
                .findByBuIdAndDepartmentNameIgnoreCase(
                        department.getBuId(), name)
                .stream()
                .anyMatch(x -> !x.getId().equals(id));
        if (nameDuplicate) {
            throw new DuplicateResourceException(
                    "Department already exists: " + name);
        }

        if (shortName != null) {
            boolean shortDuplicate = departmentRepository
                    .findByBuIdAndShortNameIgnoreCase(
                            department.getBuId(), shortName)
                    .stream()
                    .anyMatch(x -> !x.getId().equals(id));
            if (shortDuplicate) {
                throw new DuplicateResourceException(
                        "Short name already exists: " + shortName);
            }
        }

        existing.setBgId(department.getBgId());
        existing.setBuId(department.getBuId());
        existing.setDepartmentName(name);
        existing.setShortName(shortName);
        existing.setSortOrder(department.getSortOrder());
        if (department.getStatus() != null) {
            existing.setStatus(department.getStatus());
        }

        return departmentRepository.save(existing);
    }

    @Override
    public void deleteDepartment(Long id) {
        Department existing = getDepartmentById(id);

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

    /**
     * Business Unit of the record: an existing unit is kept on update; otherwise it
     * is taken from the logged-in user's token. The request value is only a fallback
     * for users without a unit (e.g. group-level admins).
     */
    private Long resolveBuId(Long requested, Long existing) {
        if (existing != null && existing > 0) {
            return existing;
        }
        return CurrentUser.get()
                .map(user -> user.buId())
                .filter(id -> id != null && id > 0)
                .orElse(requested);
    }

    private void validateUnit(Long bgId, Long buId) {
        if (buId == null) {
            throw new BadRequestException(
                    "Business Unit id cannot be empty");
        }
        BusinessUnit unit = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Business Unit not found with id: " + buId));
        if (!java.util.Objects.equals(unit.getBgId(), bgId)) {
            throw new BadRequestException(
                    "Business Unit does not belong to the Business Group");
        }
    }

    private void validateGroup(Long bgId) {
        if (bgId == null) {
            throw new BadRequestException(
                    "Business Group id cannot be empty");
        }
        businessGroupRepository.findById(bgId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Business Group not found with id: " + bgId));
    }

    private void validateDepartmentName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BadRequestException(
                    "Department name cannot be empty");
        }
        if (name.trim().length() < 2) {
            throw new BadRequestException(
                    "Department name must be at least 2 characters");
        }
        if (name.trim().length() > 50) {
            throw new BadRequestException(
                    "Department name cannot exceed 50 characters");
        }
    }

    private void validateShortName(String shortName) {
        if (shortName == null || shortName.trim().isEmpty()) {
            return;
        }
        if (shortName.trim().length() < 2) {
            throw new BadRequestException(
                    "Short name must be at least 2 characters");
        }
        if (shortName.trim().length() > 100) {
            throw new BadRequestException(
                    "Short name cannot exceed 100 characters");
        }
    }

    private String normalizeShortName(String shortName) {
        if (shortName == null || shortName.trim().isEmpty()) {
            return null;
        }
        return shortName.trim();
    }

    private void validateSortOrder(java.math.BigDecimal sortOrder) {
        ValidationUtil.validateSortOrder(sortOrder);
    }
}
