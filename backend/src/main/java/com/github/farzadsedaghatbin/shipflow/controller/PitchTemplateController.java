package com.github.farzadsedaghatbin.shipflow.controller;

import com.github.farzadsedaghatbin.shipflow.dto.PitchTemplateDTO;
import com.github.farzadsedaghatbin.shipflow.service.PitchTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pitch-templates")
@RequiredArgsConstructor
@Tag(name = "Pitch templates")
public class PitchTemplateController {

  private final PitchTemplateService templateService;

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  @Operation(summary = "List pitch templates usable in a project")
  public ResponseEntity<List<PitchTemplateDTO>> list(@RequestParam(required = false) Long projectId) {
    return ResponseEntity.ok(templateService.list(projectId));
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
  @Operation(summary = "Save a pitch template")
  public ResponseEntity<PitchTemplateDTO> create(@Valid @RequestBody PitchTemplateDTO request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(templateService.create(request));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
  @Operation(summary = "Delete a pitch template")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    templateService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
