package com.tse.erp.module.item.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.item.repository.ItemUomRepository;
import com.tse.erp.module.item.service.ItemUomService;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ItemUomServiceImpl implements ItemUomService {

    private final ItemUomRepository itemUomRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;

    @Override
    public List<ItemUom> getAllItemUoms(Long buId) {
        if (buId == null) {
            return itemUomRepository.findAllByOrderByIdDesc();
        }
        return itemUomRepository.findByBuIdOrderByIdDesc(buId);
    }

    @Override
    public ItemUom getItemUomById(Long id) {
        return itemUomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Item UOM not found with id: " + id));
    }

    @Override
    public ItemUom createItemUom(ItemUom itemUom) {
        validateParents(itemUom.getBgId(), itemUom.getBuId());
        validateUnitName(itemUom.getUnitName());
        validateSortOrder(itemUom.getSortOrder());
        StatusUtil.validate(itemUom.getStatus());

        String name = itemUom.getUnitName().trim();
        boolean exists = !itemUomRepository
                .findByBuIdAndUnitNameIgnoreCase(itemUom.getBuId(), name)
                .isEmpty();
        if (exists) {
            throw new DuplicateResourceException("Unit name already exists: " + name);
        }

        itemUom.setId(null);
        itemUom.setUnitName(name);
        return itemUomRepository.save(itemUom);
    }

    @Override
    public ItemUom updateItemUom(Long id, ItemUom itemUom) {
        ItemUom existing = getItemUomById(id);

        validateParents(itemUom.getBgId(), itemUom.getBuId());
        validateUnitName(itemUom.getUnitName());
        validateSortOrder(itemUom.getSortOrder());
        StatusUtil.validate(itemUom.getStatus());

        String name = itemUom.getUnitName().trim();
        boolean duplicateExists = itemUomRepository
                .findByBuIdAndUnitNameIgnoreCase(itemUom.getBuId(), name)
                .stream()
                .anyMatch(x -> !x.getId().equals(id));
        if (duplicateExists) {
            throw new DuplicateResourceException("Unit name already exists: " + name);
        }

        existing.setBgId(itemUom.getBgId());
        existing.setBuId(itemUom.getBuId());
        existing.setUnitName(name);
        existing.setSortOrder(itemUom.getSortOrder());
        if (itemUom.getStatus() != null) {
            existing.setStatus(itemUom.getStatus());
        }
        existing.setUpdatedDatetime(LocalDateTime.now());
        existing.setUpdatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            existing.setUpdatedUserId(u.userId());
            existing.setUpdatedEmpId(u.empId());
        });

        return itemUomRepository.save(existing);
    }

    @Override
    public void deleteItemUom(Long id) {
        ItemUom existing = getItemUomById(id);
        itemUomRepository.delete(existing);
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group id cannot be empty");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit id cannot be empty");
        }

        businessGroupRepository.findById(bgId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Business Group not found with id: " + bgId));

        BusinessUnit bu = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Business Unit not found with id: " + buId));

        if (!bgId.equals(bu.getBgId())) {
            throw new BadRequestException(
                    "Business Unit does not belong to selected Business Group");
        }
    }

    private void validateUnitName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BadRequestException("Unit name cannot be empty");
        }
        if (name.trim().length() < 2) {
            throw new BadRequestException("Unit name must be at least 2 characters");
        }
        if (name.trim().length() > 50) {
            throw new BadRequestException("Unit name cannot exceed 50 characters");
        }
    }

    private void validateSortOrder(Integer sortOrder) {
        if (sortOrder != null && sortOrder < 1) {
            throw new BadRequestException("Sort order must be greater than 0");
        }
    }
}
