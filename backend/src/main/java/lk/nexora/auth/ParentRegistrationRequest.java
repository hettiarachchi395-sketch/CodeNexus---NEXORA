package lk.nexora.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record ParentRegistrationRequest(

    @NotBlank
    @Size(max = 100)
    String parentName,

    @NotBlank
    @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}")
    String username,

    @NotBlank
    @Size(min = 8, max = 72)
    String password,

    @NotBlank
    @Size(max = 100)
    String childName

) {}