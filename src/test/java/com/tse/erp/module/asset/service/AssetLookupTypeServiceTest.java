package com.tse.erp.module.asset.service;

import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.dto.AssetLookupTypeRequestDto;
import com.tse.erp.module.asset.dto.AssetLookupTypeResponseDto;
import com.tse.erp.module.asset.dto.AssetLookupValueRowDto;
import com.tse.erp.module.asset.entity.AssetLookupType;
import com.tse.erp.module.asset.entity.AssetLookupValue;
import com.tse.erp.module.asset.repository.AssetLookupTypeRepository;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.asset.service.impl.AssetLookupTypeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssetLookupTypeServiceTest {

    @Mock
    private AssetLookupTypeRepository lookupTypeRepository;
    @Mock
    private AssetLookupValueRepository lookupValueRepository;
    @Mock
    private BusinessGroupRepository businessGroupRepository;
    @Mock
    private BusinessUnitRepository businessUnitRepository;

    @InjectMocks
    private AssetLookupTypeServiceImpl lookupTypeService;

    private BusinessGroup group;
    private BusinessUnit unit;

    @BeforeEach
    void setUp() {
        group = new BusinessGroup();
        group.setId(1L);
        group.setGroupName("Test Group");

        unit = new BusinessUnit();
        unit.setId(10L);
        unit.setBgId(1L);
        unit.setBusinessUnit("Test Unit");
    }

    @Test
    void createLookupType_withValues_persistsMasterAndDetails() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(unit));
        when(lookupTypeRepository.findByBuIdAndTypeNameIgnoreCase(10L, "Payment Terms")).thenReturn(Collections.emptyList());
        when(lookupTypeRepository.findByBuIdAndTypeCodeIgnoreCase(10L, "PTR001")).thenReturn(Collections.emptyList());

        AssetLookupType savedType = AssetLookupType.builder()
                .id(100L)
                .bgId(1L)
                .buId(10L)
                .typeName("Payment Terms")
                .typeCode("PTR001")
                .build();
        savedType.setStatus(1);

        when(lookupTypeRepository.save(any(AssetLookupType.class))).thenReturn(savedType);
        when(lookupValueRepository.findByTypeIdOrderBySortOrderAscIdAsc(100L)).thenReturn(Collections.emptyList());

        AssetLookupTypeRequestDto request = AssetLookupTypeRequestDto.builder()
                .bgId(1L)
                .buId(10L)
                .typeName("Payment Terms")
                .typeCode("PTR001")
                .status(1)
                .lookupValues(List.of(
                        AssetLookupValueRowDto.builder()
                                .value("Cash in Advance")
                                .valueCode("CIA")
                                .note("Advance payment")
                                .sortOrder(BigDecimal.ONE)
                                .status(1)
                                .build()
                ))
                .build();

        AssetLookupTypeResponseDto response = lookupTypeService.createLookupType(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getTypeName()).isEqualTo("Payment Terms");
        verify(lookupValueRepository).saveAll(anyList());
    }

    @Test
    void deleteLookupType_deletesChildValuesAndType() {
        AssetLookupType existing = AssetLookupType.builder().id(50L).build();
        when(lookupTypeRepository.findById(50L)).thenReturn(Optional.of(existing));

        AssetLookupValue childVal = AssetLookupValue.builder().id(501L).typeId(50L).build();
        when(lookupValueRepository.findByTypeIdOrderBySortOrderAscIdAsc(50L)).thenReturn(List.of(childVal));

        lookupTypeService.deleteLookupType(50L);

        verify(lookupValueRepository).deleteAll(anyList());
        verify(lookupTypeRepository).deleteById(50L);
    }
}
