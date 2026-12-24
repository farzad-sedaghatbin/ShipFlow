package com.github.farzadsedaghatbin.shipflow.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.farzadsedaghatbin.shipflow.dto.CreateGuestRequest;
import com.github.farzadsedaghatbin.shipflow.dto.GuestDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.User;
import com.github.farzadsedaghatbin.shipflow.entity.UserRole;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PitchStatus;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ProjectRole;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import com.github.farzadsedaghatbin.shipflow.service.GuestService;
import com.github.farzadsedaghatbin.shipflow.service.ProjectService;
import com.github.farzadsedaghatbin.shipflow.service.UserService;
import com.github.farzadsedaghatbin.shipflow.service.email.EmailRecipientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** A real token through the real filter chain: what a guest can and cannot reach. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GuestAccessTest {

  @Autowired private WebApplicationContext context;
  @Autowired private JwtTokenProvider tokens;
  @Autowired private GuestService guestService;
  @Autowired private ProjectService projectService;
  @Autowired private UserService userService;
  @Autowired private EmailRecipientService emailRecipients;
  @Autowired private UserRepository userRepository;
  @Autowired private ProjectRepository projectRepository;
  @Autowired private PitchRepository pitchRepository;

  private MockMvc mockMvc;
  private Project mine;
  private Project other;
  private Pitch shaped;
  private Pitch idea;
  private Pitch foreign;

  @BeforeEach
  void setUp() {
    // The test profile does not register the security filter chain; put the real one in front here
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(SecurityMockMvcConfigurers.springSecurity())
        .build();
    userRepository.save(
        User.builder().username("guest-host").password("x").role(UserRole.ADMIN).isActive(true).build());
    mine = projectRepository.save(Project.builder().name("Mine").projectKey("MINE").isActive(true).build());
    other = projectRepository.save(Project.builder().name("Other").projectKey("OTHR").isActive(true).build());
    shaped = pitch("Shaped", PitchStatus.SHAPED, mine);
    idea = pitch("Raw idea", PitchStatus.IDEA, mine);
    foreign = pitch("Theirs", PitchStatus.SHAPED, other);
  }

  private Pitch pitch(String title, PitchStatus status, Project project) {
    return pitchRepository.save(Pitch.builder().title(title).status(status).project(project).build());
  }

  private GuestDTO invite() {
    return guestService.create(mine.getId(), new CreateGuestRequest("visitor", "visitor@client.org", "long-enough"));
  }

  private String bearer() {
    return "Bearer " + tokens.generateTokenFromUsername("visitor");
  }

  @Test
  @WithMockUser(username = "guest-host", roles = "ADMIN")
  void seesShapedPitchesOfTheirOwnProjectOnly() throws Exception {
    invite();
    String bearer = bearer();
    org.springframework.security.core.context.SecurityContextHolder.clearContext();

    mockMvc.perform(get("/api/guest/project").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pitches.length()").value(1))
        .andExpect(jsonPath("$.pitches[0].title").value("Shaped"));
    mockMvc.perform(get("/api/guest/pitches/" + shaped.getId()).header("Authorization", bearer))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/guest/pitches/" + idea.getId()).header("Authorization", bearer))
        .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/guest/pitches/" + foreign.getId()).header("Authorization", bearer))
        .andExpect(status().isNotFound());
  }

  @ParameterizedTest
  @ValueSource(strings = {"/api/projects/my-projects", "/api/users", "/api/pitches", "/api/tasks",
      "/api/comments", "/api/notifications/stream", "/api/search?q=a", "/api/pitch-templates",
      "/api/v1/plugins/ui/menu", "/api/people", "/api/projects/1/guests"})
  void isRefusedEverywhereElse(String path) throws Exception {
    userRepository.save(
        User.builder().username("visitor").password("x").role(UserRole.GUEST).isActive(true).build());

    mockMvc.perform(get(path).header("Authorization", bearer())).andExpect(status().isForbidden());
  }

  @Test
  void cannotUseThePublicRegisterEndpointEither() throws Exception {
    userRepository.save(
        User.builder().username("visitor").password("x").role(UserRole.GUEST).isActive(true).build());

    mockMvc.perform(post("/api/auth/register").header("Authorization", bearer())).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "guest-host", roles = "ADMIN")
  void cannotBeGivenASecondProjectOrMadeFromAnExistingAccount() {
    GuestDTO guest = invite();
    Long hostId = userRepository.findByUsername("guest-host").orElseThrow().getId();

    assertThatThrownBy(() -> projectService.grantProjectAccess(other.getId(), guest.id(), ProjectRole.VIEWER))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> userService.updateRole(hostId, UserRole.GUEST))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  @WithMockUser(username = "guest-host", roles = "ADMIN")
  void getsNoNotificationMailAndLosesAccessWhenRemoved() {
    GuestDTO guest = invite();
    assertThat(emailRecipients.forUserId(guest.id())).isEmpty();

    guestService.remove(mine.getId(), guest.id());

    assertThat(guestService.list(mine.getId())).isEmpty();
    assertThat(userRepository.findById(guest.id()).orElseThrow().getIsActive()).isFalse();
  }

  @Test
  void theAllowListIsExact() {
    assertThat(GuestAccessFilter.isAllowed("GET", "/api/guest/pitches/7")).isTrue();
    assertThat(GuestAccessFilter.isAllowed("DELETE", "/api/guest/pitches/7")).isFalse();
    assertThat(GuestAccessFilter.isAllowed("GET", "/api/guest/pitches/7/tasks")).isFalse();
    assertThat(GuestAccessFilter.isAllowed("GET", "/api/%75sers")).isFalse();
  }
}
