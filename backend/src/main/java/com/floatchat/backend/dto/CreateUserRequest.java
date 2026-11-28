package com.floatchat.backend.dto;

import com.floatchat.backend.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Admin-provisioned account (the only way to create another ADMIN). */
@Data
public class CreateUserRequest {
    @NotBlank @Size(max = 120) private String fullName;
    @NotBlank @Email @Size(max = 160) private String email;
    @NotBlank @Size(min = 8, max = 100)
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password must contain a letter and a digit")
    private String password;
    @NotNull private Role role;
}
