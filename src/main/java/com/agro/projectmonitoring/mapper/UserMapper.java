package com.agro.projectmonitoring.mapper;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.entity.Department;
import com.agro.projectmonitoring.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        Department department = user.getDepartment();

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getMobileNumber(),
                user.getEmployeeCode(),
                user.getRole(),
                user.getStatus(),

                department != null
                        ? department.getId()
                        : null,

                department != null
                        ? department.getCode()
                        : null,

                department != null
                        ? department.getName()
                        : null,

                user.isMobileVerified(),
                user.getCreatedByUserId(),
                user.getCreatedAt()
        );
    }
}