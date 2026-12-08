package com.hrmspro.modules.payroll.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SalaryStructureRequest(
    @NotBlank @Size(max = 40) String code,
    @NotBlank @Size(max = 140) String name,
    @Size(max = 500) String description,
    boolean active,
    @NotEmpty @Valid List<SalaryStructureComponentRequest> components
) {
}
