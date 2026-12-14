package com.github.farzadsedaghatbin.shipflow.controller;

import com.github.farzadsedaghatbin.shipflow.dto.SharedViewDTO;
import com.github.farzadsedaghatbin.shipflow.service.ShareLinkService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Anonymous, read-only access to what a share link points at. The token is the only credential. */
@RestController
@RequestMapping("/api/public/share")
@RequiredArgsConstructor
@Tag(name = "Public share")
public class PublicShareController {

  private final ShareLinkService shareLinkService;

  @GetMapping("/{token}")
  public ResponseEntity<SharedViewDTO> open(@PathVariable String token) {
    // Never cached (revoking must take effect at once) and never indexed
    return shareLinkService.open(token)
        .map(view -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Robots-Tag", "noindex, nofollow")
            .body(view))
        .orElseGet(() -> ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build());
  }
}
