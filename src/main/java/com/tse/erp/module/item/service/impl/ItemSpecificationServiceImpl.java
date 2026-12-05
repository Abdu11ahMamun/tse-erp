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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
            Long bgId, Long buId, String specName, Integer status) {
        return itemSpecificationRepository.searchItemSpecifications(bgId, buId, specName, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ItemSpecificationResponseDto getItemSpecificationById(Long id) {
        return toResponse(findSpecification(id));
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

        BigDecimal sortOrder = request.getSortOrder();
        if (sortOrder == null) {
            sortOrder = getNextSortOrder(request.getBuId());
        }

        StatusUtil.validate(request.getStatus());

        ItemSpecification entity = ItemSpecification.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .specName(specName)
                .sortOrder(sortOrder)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(itemSpecificationRepository.save(entity));
    }

    @Override
    @Transactional
    public List<ItemSpecificationResponseDto> createItemSpecificationsBulk(List<ItemSpecificationRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Item Specification entry is required");
        }

        List<ItemSpecificationResponseDto> created = new ArrayList<>();
        Map<Long, Set<String>> seenNamesByBu = new HashMap<>();
        Map<Long, BigDecimal> nextSortOrderByBu = new HashMap<>();

        for (int i = 0; i < requests.size(); i++) {
            ItemSpecificationRequestDto request = requests.get(i);
            int rowNum = i + 1;
            if (request == null) {
                throw new BadRequestException("Row #" + rowNum + ": Item Specification data is required");
            }
            validateParents(request.getBgId(), request.getBuId());

            if (request.getSpecName() == null || request.getSpecName().trim().isEmpty()) {
                throw new BadRequestException("Row #" + rowNum + ": Specification Name is required");
            }
            String specName = request.getSpecName().trim();
            if (specName.length() > 150) {
                throw new BadRequestException("Row #" + rowNum + ": Specification Name cannot exceed 150 characters");
            }

            Long buId = request.getBuId();
            Set<String> seenInBu = seenNamesByBu.computeIfAbsent(buId, k -> new HashSet<>());
            String normalizedName = specName.toLowerCase();
            if (!seenInBu.add(normalizedName)) {
                throw new DuplicateResourceException("Row #" + rowNum + ": Duplicate Specification Name '" + specName + "' in bulk entry");
            }

            if (itemSpecificationRepository.existsByBuIdAndSpecNameIgnoreCase(buId, specName)) {
                throw new DuplicateResourceException("Row #" + rowNum + ": Specification Name '" + specName + "' already exists for this Business Unit");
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

            StatusUtil.validate(request.getStatus());

            ItemSpecification entity = ItemSpecification.builder()
                    .bgId(request.getBgId())
                    .buId(buId)
                    .specName(specName)
                    .sortOrder(sortOrder)
                    .build();
            entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            ItemSpecification saved = itemSpecificationRepository.saveAndFlush(entity);
            created.add(toResponse(saved));
        }

        return created;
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

        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }

        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setSpecName(specName);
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

        return ItemSpecificationResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .specName(entity.getSpecName())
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
