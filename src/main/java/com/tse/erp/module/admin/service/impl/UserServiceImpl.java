package com.tse.erp.module.admin.service.impl;

import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.entity.UserBuMap;
import com.tse.erp.module.admin.entity.UserEmplMap;
import com.tse.erp.module.admin.repository.*;
import com.tse.erp.module.admin.service.UserService;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String PASSWORD_REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employeeRepository;
    private final UserEmplMapRepository userEmplMapRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserTypeRepository userTypeRepository;
    private final UserBuMapRepository userBuMapRepository;

    @Override
    public List<User> getAllUsers() {
        List<User> list = userRepository.findAllByOrderByIdDesc();
        attachEmployeeIds(list);
        Map<Long, String> codes = new HashMap<>();
        userTypeRepository.findAll()
                .forEach(t -> codes.put(t.getId(), t.getUserTypeCode()));
        list.forEach(u -> u.setUserTypeCode(codes.get(u.getUserTypeId())));
        return list;
    }

    @Override
    public List<Map<String, Object>> getActiveEmployeeAssignments() {
        List<UserEmplMap> activeMaps = userEmplMapRepository.findByStatus(1);
        Map<Long, User> usersById = userRepository.findAllById(
                        activeMaps.stream().map(UserEmplMap::getUserId).toList())
                .stream()
                .collect(java.util.stream.Collectors.toMap(User::getId, u -> u));

        return activeMaps.stream().map(m -> {
            Map<String, Object> item = new HashMap<>();
            User u = usersById.get(m.getUserId());
            item.put("userId", m.getUserId());
            item.put("employeeId", m.getEmplId());
            item.put("userName", u != null ? u.getUserName() : null);
            item.put("fullName", u != null ? u.getFullName() : null);
            return item;
        }).toList();
    }

    @Override
    public User getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));
        attachEmployeeId(user);
        return user;
    }

    @Override
    @Transactional
    public User createUser(User user) {

        validateUserName(user.getUserName());
        validateFullName(user.getFullName());
        String email = normalizeEmail(user.getEmail());
        String mobile = normalizeMobile(user.getMobileNo());
        validatePassword(user.getPassword());
        validateDates(user);
        StatusUtil.validate(user.getStatus());

        // Employee optional. Dile BG/BU/Dept/Desig oi employee theke, na dile request theke
        Employee employee = null;
        if (user.getEmployeeId() != null) {
            employee = requireAssignableEmployee(user.getEmployeeId());
        } else {
            if (user.getBgId() == null) {
                throw new BadRequestException(
                        "Business Group id cannot be empty");
            }
            if (user.getBuId() == null) {
                throw new BadRequestException(
                        "Business Unit id cannot be empty");
            }
            validateOrg(user.getBgId(), user.getBuId());
        }

        String userName = user.getUserName().trim();

        if (!userRepository.findByUserNameIgnoreCase(userName).isEmpty()) {
            throw new DuplicateResourceException(
                    "Username already exists: " + userName);
        }

        if (email != null && !userRepository
                .findByEmailIgnoreCase(email).isEmpty()) {
            throw new DuplicateResourceException(
                    "Email already exists: " + email);
        }

        user.setId(null);
        user.setUserName(userName);
        user.setFullName(user.getFullName().trim());
        user.setEmail(email);
        user.setMobileNo(mobile);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        if (employee != null) {
            user.setBgId(employee.getBgId());
            user.setBuId(employee.getBuId());
            user.setDeptId(employee.getDeptId());
            user.setDesigId(employee.getDesigId());
        }
        // validFromDate, validToDate request theke jemon ashe temon save hoy

        User saved = userRepository.save(user);
        ensureUnitMapped(saved);

        if (employee != null) {
            UserEmplMap map = new UserEmplMap();
            map.setBgId(employee.getBgId());
            map.setBuId(employee.getBuId());
            map.setUserId(saved.getId());
            map.setEmplId(employee.getId());
            map.setValidFromDate(saved.getValidFromDate());
            map.setValidToDate(saved.getValidToDate());
            map.setStatus(1);
            userEmplMapRepository.save(map);
            saved.setEmployeeId(employee.getId());
        }
        return saved;
    }

    @Override
    @Transactional
    public User updateUser(Long id, User user) {

        User existing = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));

        validateUserName(user.getUserName());
        validateFullName(user.getFullName());
        String email = normalizeEmail(user.getEmail());
        String mobile = normalizeMobile(user.getMobileNo());
        validateDates(user);
        validateOrg(user.getBgId(), user.getBuId());
        StatusUtil.validate(user.getStatus());



        String userName = user.getUserName().trim();

        boolean usernameDuplicate = userRepository
                .findByUserNameIgnoreCase(userName).stream()
                .anyMatch(u -> !u.getId().equals(id));
        if (usernameDuplicate) {
            throw new DuplicateResourceException(
                    "Username already exists: " + userName);
        }

        if (email != null) {
            boolean emailDuplicate = userRepository
                    .findByEmailIgnoreCase(email).stream()
                    .anyMatch(u -> !u.getId().equals(id));
            if (emailDuplicate) {
                throw new DuplicateResourceException(
                        "Email already exists: " + email);
            }
        }

        // Employee assignment on update: persist admin_users_empl_map when changed/assigned
        Employee assignedEmployee = null;
        if (user.getEmployeeId() != null) {
            assignedEmployee = employeeRepository.findById(user.getEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Employee not found with id: " + user.getEmployeeId()));
            if (!Integer.valueOf(1).equals(assignedEmployee.getStatus())) {
                throw new BadRequestException("Selected Employee is not active");
            }
            boolean assignedElsewhere = userEmplMapRepository
                    .findByEmplIdAndStatus(user.getEmployeeId(), 1).stream()
                    .anyMatch(m -> !id.equals(m.getUserId()));
            if (assignedElsewhere) {
                throw new DuplicateResourceException(
                        "Employee is already assigned to another user");
            }
            existing.setBgId(assignedEmployee.getBgId());
            existing.setBuId(assignedEmployee.getBuId());
            existing.setDeptId(assignedEmployee.getDeptId());
            existing.setDesigId(assignedEmployee.getDesigId());
        } else {
            // Org data: request-e value thakle tobei bodlay (null hole purono thake)
            if (user.getBgId() != null) {
                existing.setBgId(user.getBgId());
            }
            if (user.getBuId() != null) {
                existing.setBuId(user.getBuId());
            }
            if (user.getDeptId() != null) {
                existing.setDeptId(user.getDeptId());
            }
            if (user.getDesigId() != null) {
                existing.setDesigId(user.getDesigId());
            }
        }

        existing.setUserName(userName);
        existing.setFullName(user.getFullName().trim());
        existing.setEmail(email);
        existing.setMobileNo(mobile);
        existing.setRoleId(user.getRoleId());
        existing.setUserTypeId(user.getUserTypeId());
        existing.setValidFromDate(user.getValidFromDate());
        existing.setValidToDate(user.getValidToDate());
        existing.setIsAndroidFixed(user.getIsAndroidFixed());
        existing.setAndroidId(user.getAndroidId());
        if (user.getStatus() != null) {
            existing.setStatus(user.getStatus());
        }

        // Password change korte chaile
        if (user.getPassword() != null
                && !user.getPassword().trim().isEmpty()) {
            validatePassword(user.getPassword());
            existing.setPassword(passwordEncoder.encode(user.getPassword()));
        }

        User saved = userRepository.save(existing);
        ensureUnitMapped(saved);
        syncEmployeeMapping(saved, assignedEmployee);
        attachEmployeeId(saved);
        return saved;
    }

    @Override
    @Transactional
    public User changeStatus(Long id, Integer status) {
        if (status == null) {
            throw new BadRequestException("Status cannot be empty");
        }
        StatusUtil.validate(status);

        User existing = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));

        // Nijeke inactive kora jabe na
        if (status == 0) {
            CurrentUser.get().ifPresent(u -> {
                if (u.userId().equals(id)) {
                    throw new BadRequestException(
                            "You cannot deactivate your own account");
                }
            });
        }
        existing.setStatus(status);
        User saved = userRepository.save(existing);
        attachEmployeeId(saved);
        return saved;
    }

    @Override
    public void deleteUser(Long id) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));
        userRepository.delete(existing);
    }

    // =========================================
    // EMPLOYEE HELPERS
    // =========================================
    private Employee requireAssignableEmployee(Long employeeId) {
        if (employeeId == null) {
            throw new BadRequestException(
                    "Employee is required to create a user");
        }
        Employee e = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + employeeId));
        if (!Integer.valueOf(1).equals(e.getStatus())) {
            throw new BadRequestException("Selected Employee is not active");
        }
        if (!userEmplMapRepository
                .findByEmplIdAndStatus(employeeId, 1).isEmpty()) {
            throw new DuplicateResourceException(
                    "Employee is already assigned to another user");
        }
        return e;
    }

    private void requireEmployeeLinked(Long userId) {
        boolean linked = userEmplMapRepository
                .findByUserIdOrderByIdAsc(userId).stream()
                .anyMatch(m -> Integer.valueOf(1).equals(m.getStatus()));
        if (!linked) {
            throw new BadRequestException(
                    "Assign an Employee to this user before activating it");
        }
    }

    private void attachEmployeeId(User user) {
        user.setEmployeeId(userEmplMapRepository
                .findByUserIdOrderByIdAsc(user.getId()).stream()
                .filter(m -> Integer.valueOf(1).equals(m.getStatus()))
                .map(UserEmplMap::getEmplId)
                .findFirst()
                .orElse(null));
    }

    // List-er jonno ekbar-i query (N+1 na)
    private void attachEmployeeIds(List<User> users) {
        Map<Long, Long> byUser = new HashMap<>();
        for (UserEmplMap m : userEmplMapRepository.findByStatus(1)) {
            byUser.putIfAbsent(m.getUserId(), m.getEmplId());
        }
        users.forEach(u -> u.setEmployeeId(byUser.get(u.getId())));
    }

    // =========================================
    // VALIDATION HELPERS
    // =========================================
    private void validateUserName(String v) {
        if (v == null || v.trim().isEmpty()) {
            throw new BadRequestException("Username cannot be empty");
        }
        if (v.trim().length() < 2) {
            throw new BadRequestException(
                    "Username must be at least 2 characters");
        }
        if (v.trim().length() > 20) {
            throw new BadRequestException(
                    "Username cannot exceed 20 characters");
        }
    }

    private void validateFullName(String v) {
        if (v == null || v.trim().isEmpty()) {
            throw new BadRequestException("Full name cannot be empty");
        }
        if (v.trim().length() < 2) {
            throw new BadRequestException(
                    "Full name must be at least 2 characters");
        }
        if (v.trim().length() > 100) {
            throw new BadRequestException(
                    "Full name cannot exceed 100 characters");
        }
    }

    // Email optional
    private String normalizeEmail(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        String e = v.trim();
        if (e.length() > 100) {
            throw new BadRequestException(
                    "Email cannot exceed 100 characters");
        }
        if (!e.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new BadRequestException("Invalid email format");
        }
        return e;
    }

    // Mobile optional, BD format
    private String normalizeMobile(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        String m = v.trim();
        if (!m.matches("^01[0-9]{9}$")) {
            throw new BadRequestException(
                    "Invalid mobile number. Must be 11 digits starting with 01");
        }
        return m;
    }

    private void validatePassword(String v) {
        if (v == null || v.trim().isEmpty()) {
            throw new BadRequestException("Password cannot be empty");
        }
        if (!v.matches(PASSWORD_REGEX)) {
            throw new BadRequestException(
                    "Password must be 8-64 characters and contain an uppercase letter, "
                            + "a lowercase letter, a number and a special character");
        }
    }

    private void validateDates(User user) {
        if (user.getValidFromDate() != null && user.getValidToDate() != null
                && !user.getValidFromDate().isBefore(user.getValidToDate())) {
            throw new BadRequestException(
                    "Validate From Date must be before Validate To Date");
        }
    }

    /**
     * users.bu_id is the user's current unit and must always be one of the units in
     * admin_users_bu_map. Add (or re-activate) the map row so the two never disagree.
     */
    private void ensureUnitMapped(User user) {
        if (user.getId() == null || user.getBuId() == null) {
            return;
        }
        UserBuMap row = userBuMapRepository
                .findByUserIdOrderByIdAsc(user.getId()).stream()
                .filter(r -> user.getBuId().equals(r.getBuId()))
                .findFirst()
                .orElse(null);
        if (row == null) {
            row = new UserBuMap();
            row.setUserId(user.getId());
            row.setBuId(user.getBuId());
        }
        row.setStatus(1);
        userBuMapRepository.save(row);
    }

    private void syncEmployeeMapping(User user, Employee assignedEmployee) {
        if (user.getId() == null) {
            return;
        }
        List<UserEmplMap> existingMaps = userEmplMapRepository.findByUserIdOrderByIdAsc(user.getId());
        if (assignedEmployee == null) {
            for (UserEmplMap map : existingMaps) {
                if (Integer.valueOf(1).equals(map.getStatus())) {
                    map.setStatus(0);
                    userEmplMapRepository.save(map);
                }
            }
            return;
        }

        // Check if the assigned employee is ALREADY the active row (if unchanged, update active row only)
        UserEmplMap activeSameMap = null;
        for (UserEmplMap map : existingMaps) {
            boolean isMapActive = Integer.valueOf(1).equals(map.getStatus());
            if (isMapActive && assignedEmployee.getId().equals(map.getEmplId()) && activeSameMap == null) {
                activeSameMap = map;
            } else if (isMapActive) {
                map.setStatus(0);
                userEmplMapRepository.save(map);
            }
        }

        if (activeSameMap != null) {
            activeSameMap.setBgId(assignedEmployee.getBgId());
            activeSameMap.setBuId(assignedEmployee.getBuId());
            activeSameMap.setValidFromDate(user.getValidFromDate());
            activeSameMap.setValidToDate(user.getValidToDate());
            activeSameMap.setStatus(1);
            userEmplMapRepository.save(activeSameMap);
        } else {
            UserEmplMap nextMap = new UserEmplMap();
            nextMap.setBgId(assignedEmployee.getBgId());
            nextMap.setBuId(assignedEmployee.getBuId());
            nextMap.setUserId(user.getId());
            nextMap.setEmplId(assignedEmployee.getId());
            nextMap.setValidFromDate(user.getValidFromDate());
            nextMap.setValidToDate(user.getValidToDate());
            nextMap.setStatus(1);
            userEmplMapRepository.save(nextMap);
        }
    }

    // bgId/buId dile exist ar match kore kina check
    private void validateOrg(Long bgId, Long buId) {
        if (bgId != null) {
            businessGroupRepository.findById(bgId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Business Group not found with id: " + bgId));
        }
        if (buId != null) {
            BusinessUnit bu = businessUnitRepository.findById(buId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Business Unit not found with id: " + buId));
            if (bgId != null && !bgId.equals(bu.getBgId())) {
                throw new BadRequestException(
                        "Business Unit does not belong to selected Business Group");
            }
        }
    }

    private void attachUserTypeCode(User u) {
        if (u.getUserTypeId() == null) {
            return;
        }
        userTypeRepository.findById(u.getUserTypeId())
                .ifPresent(t -> u.setUserTypeCode(t.getUserTypeCode()));
    }
}