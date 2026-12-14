package com.github.farzadsedaghatbin.shipflow.controller;

import com.github.farzadsedaghatbin.shipflow.dto.CreateShareLinkRequest;
import com.github.farzadsedaghatbin.shipflow.dto.ShareLinkDTO;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import com.github.farzadsedaghatbin.shipflow.service.ShareLinkService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Managing public links. Publishing content outside the organisation is a manager's decision. */
@RestController
@RequestMapping("/api/share-links")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@Tag(name = "Share links")
public class ShareLinkController {

  private final ShareLinkService shareLinkService;

  @PostMapping
  public ResponseEntity<ShareLinkDTO> create(@Valid @RequestBody CreateShareLinkRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(shareLinkService.create(request));
  }

  @GetMapping
  public ResponseEntity<List<ShareLinkDTO>> list(@RequestParam ShareResourceType resourceType,
      @RequestParam Long resourceId) {
    return ResponseEntity.ok(shareLinkService.list(resourceType, resourceId));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> revoke(@PathVariable Long id) {
    shareLinkService.revoke(id);
    return ResponseEntity.noContent().build();
  }
}
