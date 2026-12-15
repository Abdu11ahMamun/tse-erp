package com.tse.erp.module.purchase.service.impl;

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
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondResponseDto;
import com.tse.erp.module.purchase.entity.PurchaseOrderTermsCond;
import com.tse.erp.module.purchase.repository.PurchaseOrderTermsCondRepository;
import com.tse.erp.module.purchase.service.PurchaseOrderTermsCondService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PurchaseOrderTermsCondServiceImpl implements PurchaseOrderTermsCondService {

    private final PurchaseOrderTermsCondRepository repository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<PurchaseOrderTermsCondResponseDto> getAllTermsCond(
            Long bgId,
            Long buId,
            String code,
            String termCondition,
            Integer status) {
        String cleanCode = (code != null && !code.trim().isEmpty()) ? code.trim() : null;
        String cleanTerm = (termCondition != null && !termCondition.trim().isEmpty()) ? termCondition.trim() : null;
        return repository
                .searchTermsCond(bgId, buId, cleanCode, cleanTerm, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PurchaseOrderTermsCondResponseDto getTermsCondById(Long id) {
        return toResponse(findById(id));
    }

    @Override
    public Integer getNextSortOrder(Long buId) {
        if (buId == null) {
            return 1;
        }
        Integer max = repository.findMaxSortOrderByBuId(buId);
        return (max != null ? max : 0) + 1;
    }

    @Override
    public String generateNextCode(Long buId) {
        if (buId == null) {
            return "POTC0001";
        }
        List<PurchaseOrderTermsCond> list = repository.searchTermsCond(null, buId, null, null, null);
        long maxNum = 0;
        for (PurchaseOrderTermsCond t : list) {
            String c = t.getTermConditionCode();
            if (c != null) {
                String trimmed = c.trim().toUpperCase();
                if (trimmed.startsWith("POTC")) {
                    String numPart = trimmed.substring(4).replaceAll("[^0-9]", "");
                    if (!numPart.isEmpty()) {
                        try {
                            long n = Long.parseLong(numPart);
                            if (n > maxNum) {
                                maxNum = n;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        long next = maxNum + 1;
        String code = String.format("POTC%04d", next);
        while (repository.existsByBuIdAndTermConditionCodeIgnoreCase(buId, code)) {
            next++;
            code = String.format("POTC%04d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public PurchaseOrderTermsCondResponseDto createTermsCond(PurchaseOrderTermsCondRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());
        String code = validateCode(request.getTermConditionCode());
        String term = validateTerm(request.getTermCondition());

        if (repository.existsByBuIdAndTermConditionCodeIgnoreCase(request.getBuId(), code)) {
            throw new DuplicateResourceException(
                    "Terms & Condition Code '" + code + "' already exists for this Business Unit");
        }

        StatusUtil.validate(request.getStatus());
        Integer sortOrder = request.getSortOrder() != null ? request.getSortOrder() : getNextSortOrder(request.getBuId());

        PurchaseOrderTermsCond entity = PurchaseOrderTermsCond.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .sortOrder(sortOrder)
                .termConditionCode(code)
                .termCondition(term)
                .build();
        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toResponse(repository.save(entity));
    }

    @Override
    @Transactional
    public List<PurchaseOrderTermsCondResponseDto> createTermsCondBulk(List<PurchaseOrderTermsCondRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one Terms & Condition entry is required");
        }

        Set<String> seenCodes = new HashSet<>();
        List<PurchaseOrderTermsCondResponseDto> created = new ArrayList<>();
        Integer runningSortOrder = null;

        for (PurchaseOrderTermsCondRequestDto req : requests) {
            validateParents(req.getBgId(), req.getBuId());
            String code = validateCode(req.getTermConditionCode());
            String term = validateTerm(req.getTermCondition());
            String key = req.getBuId() + "::" + code.toLowerCase();

            if (!seenCodes.add(key)) {
                throw new DuplicateResourceException("Duplicate Terms & Condition Code '" + code + "' in bulk request");
            }
            if (repository.existsByBuIdAndTermConditionCodeIgnoreCase(req.getBuId(), code)) {
                throw new DuplicateResourceException(
                        "Terms & Condition Code '" + code + "' already exists for this Business Unit");
            }

            StatusUtil.validate(req.getStatus());

            Integer sortOrder = req.getSortOrder();
            if (sortOrder == null) {
                if (runningSortOrder == null) {
                    runningSortOrder = getNextSortOrder(req.getBuId());
                }
                sortOrder = runningSortOrder++;
            }

            PurchaseOrderTermsCond entity = PurchaseOrderTermsCond.builder()
                    .bgId(req.getBgId())
                    .buId(req.getBuId())
                    .sortOrder(sortOrder)
                    .termConditionCode(code)
                    .termCondition(term)
                    .build();
            entity.setStatus(req.getStatus() != null ? req.getStatus() : 1);
            entity.setCreatedApp(AppConstants.APP_NAME);

            created.add(toResponse(repository.save(entity)));
        }

        return created;
    }

    @Override
    @Transactional
    public PurchaseOrderTermsCondResponseDto updateTermsCond(Long id, PurchaseOrderTermsCondRequestDto request) {
        PurchaseOrderTermsCond existing = findById(id);
        validateParents(request.getBgId(), request.getBuId());
        String code = validateCode(request.getTermConditionCode());
        String term = validateTerm(request.getTermCondition());

        Optional<PurchaseOrderTermsCond> byCode =
                repository.findByBuIdAndTermConditionCodeIgnoreCase(request.getBuId(), code);
        if (byCode.isPresent() && !byCode.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "Terms & Condition Code '" + code + "' already exists for this Business Unit");
        }

        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : existing.getSortOrder());
        existing.setTermConditionCode(code);
        existing.setTermCondition(term);
        existing.setStatus(request.getStatus() != null ? request.getStatus() : existing.getStatus());
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toResponse(repository.save(existing));
    }

    @Override
    @Transactional
    public void deleteTermsCond(Long id) {
        PurchaseOrderTermsCond existing = findById(id);
        repository.delete(existing);
    }

    private PurchaseOrderTermsCond findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderTermsCond not found with id: " + id));
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group ID is required");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("BusinessGroup not found with id: " + bgId);
        }
        if (!businessUnitRepository.existsById(buId)) {
            throw new ResourceNotFoundException("BusinessUnit not found with id: " + buId);
        }
    }

    private String validateCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new BadRequestException("Terms & Condition Code is required");
        }
        String trimmed = code.trim();
        if (trimmed.length() > 100) {
            throw new BadRequestException("Terms & Condition Code cannot exceed 100 characters");
        }
        return trimmed;
    }

    private String validateTerm(String term) {
        if (term == null || term.trim().isEmpty()) {
            throw new BadRequestException("Terms & Condition is required");
        }
        return term.trim();
    }

    private String formatEmployeeName(Employee e) {
        if (e == null) return null;
        String code = e.getEmployeeCode() != null ? e.getEmployeeCode().trim() : "";
        String name = e.getEmployeeName() != null ? e.getEmployeeName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) return code + ": " + name;
        return !name.isEmpty() ? name : (!code.isEmpty() ? code : String.valueOf(e.getId()));
    }

    private PurchaseOrderTermsCondResponseDto toResponse(PurchaseOrderTermsCond entity) {
        String groupName = entity.getBgId() != null
                ? businessGroupRepository.findById(entity.getBgId()).map(BusinessGroup::getGroupName).orElse(null)
                : null;
        String buName = entity.getBuId() != null
                ? businessUnitRepository.findById(entity.getBuId()).map(BusinessUnit::getBusinessUnit).orElse(null)
                : null;
        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId()).map(this::formatEmployeeName).orElse(null)
                : null;
        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId()).map(this::formatEmployeeName).orElse(null)
                : null;

        return PurchaseOrderTermsCondResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(buName)
                .sortOrder(entity.getSortOrder())
                .termConditionCode(entity.getTermConditionCode())
                .termCondition(entity.getTermCondition())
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
