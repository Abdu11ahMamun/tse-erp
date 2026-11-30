package com.tse.erp.module.item.service.impl;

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
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.dto.ItemSpecificationRequestDto;
import com.tse.erp.module.item.dto.ItemSpecificationResponseDto;
import com.tse.erp.module.item.entity.ItemSpecification;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.item.service.ItemSpecificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ItemSpecificationServiceImpl implements ItemSpecificationService {

    private final ItemSpecificationRepository itemSpecificationRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<ItemSpecificationResponseDto> getAllItemSpecifications(
            Long bgId, Long buId, String specName, String specCode, Integer status) {
        return itemSpecificationRepository.searchItemSpecifications(bgId, buId, specName, specCode, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ItemSpecificationResponseDto getItemSpecificationById(Long id) {
        return toResponse(findSpecification(id));
    }

    @Override
    public String generateNextSpecificationCode(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next Specification Code");
        }
        long count = itemSpecificationRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("SPEC-%05d", next);
        while (itemSpecificationRepository.existsByBuIdAndSpecCodeIgnoreCase(buId, code)
                || itemSpecificationRepository.existsByBuIdAndSpacCodeIgnoreCase(buId, code)) {
            next++;
            code = String.format("SPEC-%05d", next);
        }
        return code;
    }

    @Override
    public BigDecimal getNextSortOrder(Long buId) {
        if (buId == null) {
            return BigDecimal.ONE;
        }
        BigDecimal max = itemSpecificationRepository.findMaxSortOrderByBuId(buId);
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        return max.add(BigDecimal.ONE);
    }

    @Override
    @Transactional
    public ItemSpecificationResponseDto createItemSpecification(ItemSpecificationRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        if (request.getSpecName() == null || request.getSpecName().trim().isEmpty()) {
            throw new BadRequestException("Specification Name is required");
        }
        String specName = request.getSpecName().trim();
        if (specName.length() > 150) {
            throw new BadRequestException("Specification Name cannot exceed 150 characters");
        }

        if (itemSpecificationRepository.existsByBuIdAndSpecNameIgnoreCase(request.getBuId(), specName)) {
            throw new DuplicateResourceException("Specification Name '" + specName + "' already exists for this Business Unit");
        }

        String inputCode = request.getSpecCode() != null && !request.getSpecCode().trim().isEmpty()
                ? request.getSpecCode().trim()
                : (request.getSpacCode() != null && !request.getSpacCode().trim().isEmpty()
                        ? request.getSpacCode().trim()
                        : null);

        String specCode;
        if (inputCode == null) {
            specCode = generateNextSpecificationCode(request.getBuId());
        } else {
            specCode = inputCode;
            if (specCode.length() > 50) {
                throw new BadRequestException("Specification Code cannot exceed 50 characters");
            }
            if (itemSpecificationRepository.existsByBuIdAndSpecCodeIgnoreCase(request.getBuId(), specCode)
                    || itemSpecificationRepository.existsByBuIdAndSpacCodeIgnoreCase(request.getBuId(), specCode)) {
                throw new DuplicateResourceException("Specification Code '" + specCode + "' already exists for this Business Unit");
            }
        }

        BigDecimal sortOrder = request.getSortOrder();
        if (sortOrder == null) {
            sortOrder = getNextSortOrder(request.getBuId());
        }

        StatusUtil.validate(request.getStatus());

        ItemSpecification entity = ItemSpecification.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .specName(specName)
                .specCode(specCode)
                .spacCode(specCode)
                .sortOrder(sortOrder)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(itemSpecificationRepository.save(entity));
    }

    @Override
    @Transactional
    public ItemSpecificationResponseDto updateItemSpecification(Long id, ItemSpecificationRequestDto request) {
        ItemSpecification existing = findSpecification(id);

        validateParents(request.getBgId(), request.getBuId());

        if (request.getSpecName() == null || request.getSpecName().trim().isEmpty()) {
            throw new BadRequestException("Specification Name is required");
        }
        String specName = request.getSpecName().trim();
        if (specName.length() > 150) {
            throw new BadRequestException("Specification Name cannot exceed 150 characters");
        }

        Optional<ItemSpecification> byName = itemSpecificationRepository
                .findByBuIdAndSpecNameIgnoreCase(request.getBuId(), specName);
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new DuplicateResourceException("Specification Name '" + specName + "' already exists for this Business Unit");
        }

        String inputCode = request.getSpecCode() != null && !request.getSpecCode().trim().isEmpty()
                ? request.getSpecCode().trim()
                : (request.getSpacCode() != null && !request.getSpacCode().trim().isEmpty()
                        ? request.getSpacCode().trim()
                        : null);

        String specCode;
        if (inputCode == null) {
            specCode = existing.getSpecCode() != null ? existing.getSpecCode() : generateNextSpecificationCode(request.getBuId());
        } else {
            specCode = inputCode;
            if (specCode.length() > 50) {
                throw new BadRequestException("Specification Code cannot exceed 50 characters");
            }
            Optional<ItemSpecification> byCode = itemSpecificationRepository
                    .findByBuIdAndSpecCodeIgnoreCase(request.getBuId(), specCode);
            if (byCode.isPresent() && !byCode.get().getId().equals(id)) {
                throw new DuplicateResourceException("Specification Code '" + specCode + "' already exists for this Business Unit");
            }
            Optional<ItemSpecification> bySpacCode = itemSpecificationRepository
                    .findByBuIdAndSpacCodeIgnoreCase(request.getBuId(), specCode);
            if (bySpacCode.isPresent() && !bySpacCode.get().getId().equals(id)) {
                throw new DuplicateResourceException("Specification Code '" + specCode + "' already exists for this Business Unit");
            }
        }

        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }

        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setSpecName(specName);
        existing.setSpecCode(specCode);
        existing.setSpacCode(specCode);
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(itemSpecificationRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteItemSpecification(Long id) {
        ItemSpecification existing = findSpecification(id);
        itemSpecificationRepository.delete(existing);
    }

    private ItemSpecification findSpecification(Long id) {
        return itemSpecificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item Specification not found with id: " + id));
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
        if (!bu.getBgId().equals(bgId)) {
            throw new BadRequestException("Business Unit " + buId + " does not belong to Business Group " + bgId);
        }
    }

    private ItemSpecificationResponseDto toResponse(ItemSpecification entity) {
        String groupName = businessGroupRepository.findById(entity.getBgId())
                .map(BusinessGroup::getGroupName)
                .orElse(null);

        String businessUnitName = businessUnitRepository.findById(entity.getBuId())
                .map(BusinessUnit::getBusinessUnit)
                .orElse(null);

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        String code = entity.getSpecCode() != null ? entity.getSpecCode() : entity.getSpacCode();

        return ItemSpecificationResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .specName(entity.getSpecName())
                .specCode(code)
                .spacCode(code)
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
