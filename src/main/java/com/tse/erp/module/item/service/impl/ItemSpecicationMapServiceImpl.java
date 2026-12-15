package com.tse.erp.module.item.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.asset.entity.AssetLookupValue;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.dto.ItemSpecicationMapDto;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.entity.ItemSpecicationMap;
import com.tse.erp.module.item.entity.ItemSpecification;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemSpecicationMapRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.item.service.ItemSpecicationMapService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ItemSpecicationMapServiceImpl implements ItemSpecicationMapService {

    private final ItemSpecicationMapRepository itemSpecicationMapRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final AssetLookupValueRepository assetLookupValueRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<ItemSpecicationMapDto> getAllSpecificationMaps(Long buId, Long itemMasterId) {
        List<ItemSpecicationMap> list;
        if (itemMasterId != null) {
            list = itemSpecicationMapRepository.findByItemMasterIdOrderByIdAsc(itemMasterId);
        } else if (buId != null) {
            list = itemSpecicationMapRepository.findByBuId(buId);
        } else {
            list = itemSpecicationMapRepository.findAll();
        }
        return list.stream().map(this::toDto).toList();
    }

    @Override
    public ItemSpecicationMapDto getSpecificationMapById(Long id) {
        ItemSpecicationMap entity = itemSpecicationMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specification map not found with id: " + id));
        return toDto(entity);
    }

    @Override
    @Transactional
    public ItemSpecicationMapDto createSpecificationMap(ItemSpecicationMapDto request) {
        if (request.getItemMasterId() == null) {
            throw new BadRequestException("Item Master ID is required");
        }
        if (request.getItemSpecId() == null) {
            throw new BadRequestException("Item Specification ID is required");
        }
        ItemMaster itemMaster = itemMasterRepository.findById(request.getItemMasterId())
                .orElseThrow(() -> new ResourceNotFoundException("Item Master not found with id: " + request.getItemMasterId()));

        Long bgId = request.getBgId() != null ? request.getBgId() : itemMaster.getBgId();
        Long buId = request.getBuId() != null ? request.getBuId() : itemMaster.getBuId();

        StatusUtil.validate(request.getStatus());

        String isWarGuarApplicable = normalizeWarGuarApplicable(request.getIsWarGuarApplicable());
        boolean isApplicable = !"None".equals(isWarGuarApplicable);
        String warGuarDetails = isApplicable && request.getWarGuarDetails() != null
                && !request.getWarGuarDetails().isBlank()
                ? request.getWarGuarDetails().trim()
                : null;
        Integer warGuarNoOfDays = isApplicable ? request.getWarGuarNoOfDays() : null;

        ItemSpecicationMap entity = ItemSpecicationMap.builder()
                .bgId(bgId)
                .buId(buId)
                .itemMasterId(request.getItemMasterId())
                .itemSpecId(request.getItemSpecId())
                .sortOrder(request.getSortOrder())
                .isWarGuarApplicable(isWarGuarApplicable)
                .warGuarDetails(warGuarDetails)
                .warGuarNoOfDays(warGuarNoOfDays)
                .build();
        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toDto(itemSpecicationMapRepository.save(entity));
    }

    @Override
    @Transactional
    public ItemSpecicationMapDto updateSpecificationMap(Long id, ItemSpecicationMapDto request) {
        ItemSpecicationMap existing = itemSpecicationMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specification map not found with id: " + id));

        if (request.getItemMasterId() != null) {
            existing.setItemMasterId(request.getItemMasterId());
        }
        if (request.getItemSpecId() != null) {
            existing.setItemSpecId(request.getItemSpecId());
        }
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        if (request.getIsWarGuarApplicable() != null) {
            String applicable = normalizeWarGuarApplicable(request.getIsWarGuarApplicable());
            existing.setIsWarGuarApplicable(applicable);
            if ("None".equals(applicable)) {
                existing.setWarGuarDetails(null);
                existing.setWarGuarNoOfDays(null);
            }
        }
        if (!"None".equals(normalizeWarGuarApplicable(existing.getIsWarGuarApplicable()))) {
            if (request.getWarGuarDetails() != null) {
                existing.setWarGuarDetails(request.getWarGuarDetails().isBlank()
                        ? null
                        : request.getWarGuarDetails().trim());
            }
            if (request.getWarGuarNoOfDays() != null) {
                existing.setWarGuarNoOfDays(request.getWarGuarNoOfDays());
            }
        }
        if (request.getBgId() != null) {
            existing.setBgId(request.getBgId());
        }
        if (request.getBuId() != null) {
            existing.setBuId(request.getBuId());
        }
        if (request.getStatus() != null) {
            StatusUtil.validate(request.getStatus());
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toDto(itemSpecicationMapRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteSpecificationMap(Long id) {
        ItemSpecicationMap existing = itemSpecicationMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specification map not found with id: " + id));
        itemSpecicationMapRepository.delete(existing);
    }

    private ItemSpecicationMapDto toDto(ItemSpecicationMap entity) {
        String specName = itemSpecificationRepository.findById(entity.getItemSpecId())
                .map(ItemSpecification::getSpecName)
                .orElseGet(() -> assetLookupValueRepository.findById(entity.getItemSpecId())
                        .map(AssetLookupValue::getValue)
                        .orElse(null));

        String cUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String cEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;
        String uUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String uEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        return ItemSpecicationMapDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .buId(entity.getBuId())
                .itemMasterId(entity.getItemMasterId())
                .itemSpecId(entity.getItemSpecId())
                .itemSpecName(specName)
                .sortOrder(entity.getSortOrder())
                .isWarGuarApplicable(
                        entity.getIsWarGuarApplicable() == null || entity.getIsWarGuarApplicable().isBlank()
                                ? "None"
                                : entity.getIsWarGuarApplicable())
                .warGuarDetails(entity.getWarGuarDetails())
                .warGuarNoOfDays(entity.getWarGuarNoOfDays())
                .status(entity.getStatus())
                .createdUserId(entity.getCreatedUserId())
                .createdUserName(cUserName)
                .createdEmpId(entity.getCreatedEmpId())
                .createdEmpName(cEmpName)
                .createdDatetime(entity.getCreatedDatetime())
                .createdApp(entity.getCreatedApp())
                .updatedUserId(entity.getUpdatedUserId())
                .updatedUserName(uUserName)
                .updatedEmpId(entity.getUpdatedEmpId())
                .updatedEmpName(uEmpName)
                .updatedDatetime(entity.getUpdatedDatetime())
                .updatedApp(entity.getUpdatedApp())
                .build();
    }

    private String normalizeWarGuarApplicable(String value) {
        if (value == null) return "None";
        String trimmed = value.trim();
        if ("Warranty".equalsIgnoreCase(trimmed)) return "Warranty";
        if ("Guarantee".equalsIgnoreCase(trimmed)) return "Guarantee";
        if ("None".equalsIgnoreCase(trimmed) || trimmed.isEmpty()) return "None";
        throw new BadRequestException("isWarGuarApplicable must be Warranty, Guarantee, or None");
    }
}
