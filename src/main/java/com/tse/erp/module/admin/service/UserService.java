package com.tse.erp.module.admin.service;

import com.tse.erp.module.admin.entity.User;
import java.util.List;
import java.util.Map;

public interface UserService {

    List<User> getAllUsers();

    List<Map<String, Object>> getActiveEmployeeAssignments();

    User getUserById(Long id);

    User createUser(User user);

    User updateUser(Long id, User user);

    void deleteUser(Long id);

    User changeStatus(Long id, Integer status);
}