package com.github.farzadsedaghatbin.shipflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.farzadsedaghatbin.shipflow.dto.CreateShareLinkRequest;
import com.github.farzadsedaghatbin.shipflow.dto.ShareLinkDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.User;
import com.github.farzadsedaghatbin.shipflow.entity.UserRole;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PitchStatus;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ShareLinkRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ShareLinkServiceTest {

  @Autowired private ShareLinkService service;
  @Autowired private ShareLinkRepository shareLinkRepository;
  @Autowired private ProjectRepository projectRepository;
  @Autowired private PitchRepository pitchRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private MockMvc mockMvc;

  private Pitch pitch;

  @BeforeEach
  void setUp() {
    userRepository.save(
        User.builder().username("share-admin").password("x").role(UserRole.ADMIN).isActive(true).build());
    userRepository.save(
        User.builder().username("share-outsider").password("x").role(UserRole.MANAGER).isActive(true).build());
    Project project =
        projectRepository.save(Project.builder().name("Shared").projectKey("SHR").isActive(true).build());
    pitch = pitchRepository.save(
        Pitch.builder().title("Checkout").problemStatement("Too slow").status(PitchStatus.SHAPED).project(project)
            .build());
  }

  private ShareLinkDTO link(ShareResourceType type) {
    return service.create(new CreateShareLinkRequest(type, pitch.getId(), null));
  }

  @Test
  @WithMockUser(username = "share-admin", roles = "ADMIN")
  void anonymousVisitorReadsThePitchAndNothingIsCached() throws Exception {
    ShareLinkDTO created = link(ShareResourceType.PITCH);

    mockMvc.perform(get("/api/public/share/" + created.token()))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", "no-store"))
        .andExpect(header().string("X-Robots-Tag", "noindex, nofollow"))
        .andExpect(jsonPath("$.pitch.title").value("Checkout"))
        .andExpect(jsonPath("$.pitch.problemStatement").value("Too slow"));
    // the token itself is not stored
    assertThat(shareLinkRepository.findByTokenHash(created.token())).isEmpty();
  }

  @Test
  @WithMockUser(username = "share-admin", roles = "ADMIN")
  void hillChartLinkDoesNotCarryThePitchText() {
    ShareLinkDTO created = link(ShareResourceType.HILL_CHART);

    assertThat(service.open(created.token())).get()
        .satisfies(view -> assertThat(view.pitch().problemStatement()).isNull());
  }

  @Test
  @WithMockUser(username = "share-admin", roles = "ADMIN")
  void revokedExpiredAndDeletedLinksAllLookUnknown() {
    ShareLinkDTO revoked = link(ShareResourceType.PITCH);
    ShareLinkDTO expired = link(ShareResourceType.PITCH);
    ShareLinkDTO deleted = link(ShareResourceType.PITCH);

    service.revoke(revoked.id());
    shareLinkRepository.findById(expired.id()).orElseThrow().setExpiresAt(OffsetDateTime.now().minusMinutes(1));

    assertThat(service.open(revoked.token())).isEmpty();
    assertThat(service.open(expired.token())).isEmpty();
    assertThat(service.open("not-a-token")).isEmpty();
    pitch.setDeletedAt(LocalDateTime.now());
    assertThat(service.open(deleted.token())).isEmpty();
  }

  @Test
  @WithMockUser(username = "share-admin", roles = "ADMIN")
  void saysWhatToDoWhenAPitchHasNoProjectYet() {
    pitch.setProject(null);

    assertThatThrownBy(() -> link(ShareResourceType.PITCH))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("no project yet");
  }

  @Test
  @WithMockUser(username = "share-outsider", roles = "MANAGER")
  void aManagerCannotPublishAnotherProjectsPitch() {
    assertThatThrownBy(() -> link(ShareResourceType.PITCH)).isInstanceOf(AccessDeniedException.class);
  }
}
