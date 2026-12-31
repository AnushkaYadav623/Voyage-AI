package com.tripsync.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Registration Request DTO.
 *
 * WHAT THIS DOES:
 * Carries the data from the frontend's registration form to our AuthController.
 * Validation annotations ensure the data is valid BEFORE it reaches the service layer.
 *
 * EXAMPLE REQUEST BODY (JSON):
 * {
 *   "name": "Himanshu Thakur",
 *   "email": "himanshu@example.com",
 *   "password": "myPassword123"
 * }
 *
 * VALIDATION RULES:
 * - name: required, 2-100 characters
 * - email: required, must be valid email format, max 150 characters
 * - password: required, 6-100 characters
 *
 * If validation fails, GlobalExceptionHandler returns a 400 error
 * with the specific field errors.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
    private String password;
}
