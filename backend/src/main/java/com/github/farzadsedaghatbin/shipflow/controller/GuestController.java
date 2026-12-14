package com.github.farzadsedaghatbin.shipflow.controller;

import com.github.farzadsedaghatbin.shipflow.dto.ChangePasswordRequest;
import com.github.farzadsedaghatbin.shipflow.dto.CreateGuestRequest;
import com.github.farzadsedaghatbin.shipflow.dto.GuestDTO;
import com.github.farzadsedaghatbin.shipflow.dto.GuestProjectDTO;
import com.github.farzadsedaghatbin.shipflow.dto.SharedViewDTO;
import com.github.farzadsedaghatbin.shipflow.service.GuestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Inviting guests (managers), and the guest portal itself (guests). */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Guests")
public class GuestController {

  private final GuestService guestService;

  @GetMapping("/projects/{projectId}/guests")
  @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
  public ResponseEntity<List<GuestDTO>> list(@PathVariable Long projectId) {
    return ResponseEntity.ok(guestService.list(projectId));
  }

  @PostMapping("/projects/{projectId}/guests")
  @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
  public ResponseEntity<GuestDTO> create(@PathVariable Long projectId,
      @Valid @RequestBody CreateGuestRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(guestService.create(projectId, request));
  }

  @DeleteMapping("/projects/{projectId}/guests/{userId}")
  @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
  public ResponseEntity<Void> remove(@PathVariable Long projectId, @PathVariable Long userId) {
    guestService.remove(projectId, userId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/guest/project")
  @PreAuthorize("hasRole('GUEST')")
  public ResponseEntity<GuestProjectDTO> myProject() {
    return ResponseEntity.ok(guestService.myProject());
  }

  @GetMapping("/guest/roadmap")
  @PreAuthorize("hasRole('GUEST')")
  public ResponseEntity<SharedViewDTO> myRoadmap() {
    return ResponseEntity.ok(guestService.myRoadmap());
  }

  @GetMapping("/guest/pitches/{id}")
  @PreAuthorize("hasRole('GUEST')")
  public ResponseEntity<SharedViewDTO> myPitch(@PathVariable Long id) {
    return ResponseEntity.ok(guestService.myPitch(id));
  }

  @PutMapping("/guest/password")
  @PreAuthorize("hasRole('GUEST')")
  public ResponseEntity<Void> changeMyPassword(@Valid @RequestBody ChangePasswordRequest request) {
    guestService.changeMyPassword(request);
    return ResponseEntity.ok().build();
  }
}
