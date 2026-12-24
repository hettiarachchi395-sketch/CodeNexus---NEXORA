package lk.nexora.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record InstructorRegistrationRequest(

    @NotBlank
    @Size(max = 100)
    String fullName,

    @NotBlank
    @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}")
    String username,

    @NotBlank
    @Size(min = 15, max = 72)
    String password,

    @NotBlank
    @Size(max = 150)
    String specialization

) {}
