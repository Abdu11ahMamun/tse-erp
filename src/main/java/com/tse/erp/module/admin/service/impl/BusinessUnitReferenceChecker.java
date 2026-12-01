package com.tse.erp.module.admin.service.impl;

import com.tse.erp.module.admin.entity.BusinessUnit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Table;
import jakarta.persistence.metamodel.EntityType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds every table that still points at a Business Unit through a {@code buId}
 * attribute (users, user-unit map, HR, asset, accounts, inventory ...).
 * It reads the JPA metamodel, so a new entity with {@code buId} is covered
 * automatically and nobody has to remember to add a check here.
 */
@Component
public class BusinessUnitReferenceChecker {

    @PersistenceContext
    private EntityManager entityManager;

    /** Names of the tables that still reference the unit (empty when it is unused). */
    public List<String> findReferencingTables(Long buId) {
        List<String> used = new ArrayList<>();
        for (EntityType<?> type : entityManager.getMetamodel().getEntities()) {
            Class<?> javaType = type.getJavaType();
            if (javaType == BusinessUnit.class || !hasBuId(type)) {
                continue;
            }
            Long count = entityManager
                    .createQuery("select count(e) from " + type.getName()
                            + " e where e.buId = :buId", Long.class)
                    .setParameter("buId", buId)
                    .getSingleResult();
            if (count != null && count > 0) {
                Table table = javaType.getAnnotation(Table.class);
                used.add(table != null ? table.name() : type.getName());
            }
        }
        return used;
    }

    private boolean hasBuId(EntityType<?> type) {
        try {
            type.getAttribute("buId");
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
