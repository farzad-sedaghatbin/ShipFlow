package com.github.farzadsedaghatbin.shipflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.farzadsedaghatbin.shipflow.dto.CloneProjectRequest;
import com.github.farzadsedaghatbin.shipflow.dto.CreatePitchRequest;
import com.github.farzadsedaghatbin.shipflow.dto.PitchDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Epic;
import com.github.farzadsedaghatbin.shipflow.repository.EpicRepository;
import com.github.farzadsedaghatbin.shipflow.dto.PitchTemplateDTO;
import com.github.farzadsedaghatbin.shipflow.dto.ProjectDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.Task;
import com.github.farzadsedaghatbin.shipflow.entity.User;
import com.github.farzadsedaghatbin.shipflow.entity.UserRole;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PitchStatus;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskCategory;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskPriority;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskStatus;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProjectCloneServiceTest {

  @Autowired private ProjectCloneService cloneService;
  @Autowired private PitchTemplateService templateService;
  @Autowired private ProjectRepository projectRepository;
  @Autowired private PitchRepository pitchRepository;
  @Autowired private TaskRepository taskRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private EpicRepository epicRepository;
  @Autowired private PitchService pitchService;

  private Project source;

  @BeforeEach
  void setUp() {
    userRepository.save(User.builder().username("clone-admin").password("x").role(UserRole.ADMIN).isActive(true)
        .build());
    userRepository.save(User.builder().username("clone-manager").password("x").role(UserRole.MANAGER).isActive(true)
        .build());
    source = projectRepository.save(Project.builder().name("Source").projectKey("SRC").isActive(true).build());
  }

  private Pitch pitch(String title, PitchStatus status) {
    return pitchRepository.save(Pitch.builder().title(title).status(status).project(source).build());
  }

  private Task task(String title, TaskStatus status, Pitch pitch, Task parent) {
    return taskRepository.save(Task.builder().title(title).status(status).priority(TaskPriority.HIGH)
        .category(TaskCategory.PITCH_SCOPE).project(source).pitch(pitch).parentTask(parent)
        .dueDate(LocalDate.now()).build());
  }

  private CloneProjectRequest request(String key) {
    return CloneProjectRequest.builder().name("Copy").projectKey(key).build();
  }

  @Test
  @WithMockUser(username = "clone-admin", roles = "ADMIN")
  void copiesThePlanAndResetsProgress() {
    Pitch done = pitch("Shipped", PitchStatus.DONE);
    pitch("Dropped", PitchStatus.CANCELLED);
    Task root = task("Root", TaskStatus.DONE, done, null);
    task("Child", TaskStatus.IN_PROGRESS, done, root);
    task("Cancelled", TaskStatus.CANCELLED, done, null);

    ProjectDTO copy = cloneService.cloneProject(source.getId(), request("cpy"));

    assertThat(copy.getProjectKey()).isEqualTo("CPY");
    List<Pitch> pitches = pitchRepository.findByProjectIdNotDeleted(copy.getId());
    assertThat(pitches).extracting(Pitch::getTitle).containsExactly("Shipped");
    assertThat(pitches.get(0).getStatus()).isEqualTo(PitchStatus.SHAPED);

    List<Task> tasks = taskRepository.findByProjectIdNotDeleted(copy.getId());
    assertThat(tasks).extracting(Task::getTitle).containsExactlyInAnyOrder("Root", "Child");
    assertThat(tasks).allSatisfy(t -> {
      assertThat(t.getStatus()).isEqualTo(TaskStatus.BACKLOG);
      assertThat(t.getDueDate()).isNull();
      assertThat(t.getPitch().getId()).isEqualTo(pitches.get(0).getId());
    });
    Task child = tasks.stream().filter(t -> t.getTitle().equals("Child")).findFirst().orElseThrow();
    assertThat(child.getParentTask().getTitle()).isEqualTo("Root");
    assertThat(child.getParentTask().getId()).isNotEqualTo(root.getId());
  }

  /** How a pitch looks before it is bet, when it was only filed under an epic. */
  @Test
  @WithMockUser(username = "clone-admin", roles = "ADMIN")
  void copiesPitchesThatReachTheProjectOnlyThroughAnEpic() {
    Epic epic = epicRepository.save(Epic.builder().name("Checkout").project(source).build());
    pitchRepository.save(Pitch.builder().title("Via epic").status(PitchStatus.SHAPED).epic(epic).build());

    ProjectDTO copy = cloneService.cloneProject(source.getId(), request("EPIC"));

    assertThat(pitchRepository.findByOwningProjectId(copy.getId())).extracting(Pitch::getTitle)
        .containsExactly("Via epic");
  }

  @Test
  @WithMockUser(username = "clone-admin", roles = "ADMIN")
  void aNewPitchKeepsTheProjectItWasCreatedIn() {
    PitchDTO created = pitchService.createPitch(
        CreatePitchRequest.builder().title("Fresh").projectId(source.getId()).build());

    assertThat(created.getProjectId()).isEqualTo(source.getId());
  }

  @Test
  @WithMockUser(username = "clone-admin", roles = "ADMIN")
  void canLeaveTasksAndPitchesBehind() {
    task("Root", TaskStatus.TODO, pitch("P", PitchStatus.SHAPED), null);
    CloneProjectRequest request = request("BARE");
    request.setIncludePitches(false);
    request.setIncludeTasks(false);

    ProjectDTO copy = cloneService.cloneProject(source.getId(), request);

    assertThat(pitchRepository.findByProjectIdNotDeleted(copy.getId())).isEmpty();
    assertThat(taskRepository.findByProjectIdNotDeleted(copy.getId())).isEmpty();
  }

  @Test
  @WithMockUser(username = "clone-manager", roles = "MANAGER")
  void refusesASourceTheCallerCannotSee() {
    assertThatThrownBy(() -> cloneService.cloneProject(source.getId(), request("NOPE")))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @WithMockUser(username = "clone-manager", roles = "MANAGER")
  void onlyAdminsChangeTemplatesSharedByAllProjects() {
    assertThatThrownBy(() -> templateService.create(PitchTemplateDTO.builder().name("Global").build()))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @WithMockUser(username = "clone-admin", roles = "ADMIN")
  void listsSharedAndProjectTemplatesUntilDeleted() {
    PitchTemplateDTO shared = templateService.create(PitchTemplateDTO.builder().name("Shared").build());
    templateService.create(PitchTemplateDTO.builder().name("Local").projectId(source.getId()).build());

    assertThat(templateService.list(source.getId())).extracting(PitchTemplateDTO::getName)
        .contains("Local", "Shared");
    assertThat(templateService.list(null)).extracting(PitchTemplateDTO::getName).contains("Shared")
        .doesNotContain("Local");

    templateService.delete(shared.getId());
    assertThat(templateService.list(null)).extracting(PitchTemplateDTO::getName).doesNotContain("Shared");
  }
}
