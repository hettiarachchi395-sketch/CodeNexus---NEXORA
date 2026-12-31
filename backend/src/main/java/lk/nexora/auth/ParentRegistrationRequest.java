package lk.nexora.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParentRegistrationRequest(

    @NotBlank
    @Size(max = 100)
    String parentName,

    @NotBlank
    @Size(max = 32)
    String nic,

    @NotBlank
    @Size(min = 8, max = 72)
    String password

) {}