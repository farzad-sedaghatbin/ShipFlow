package com.github.farzadsedaghatbin.shipflow.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.farzadsedaghatbin.shipflow.repository.CycleRepository;
import com.github.farzadsedaghatbin.shipflow.repository.OrganizationSettingsRepository;
import com.github.farzadsedaghatbin.shipflow.repository.PersonRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.StorageConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.annotation.Order;

/** Which installs the sample data seeder touches, and in what order the seeders run. */
@ExtendWith(MockitoExtension.class)
class SampleDataInitializerTest {

  @Mock private ProjectRepository projectRepository;
  @Mock private CycleRepository cycleRepository;
  @Mock private PersonRepository personRepository;
  @Mock private OrganizationSettingsRepository organizationSettingsRepository;
  @Mock private StorageConfigRepository storageConfigRepository;

  @InjectMocks private SampleDataInitializer initializer;

  @Test
  void leavesAnInstallWithProjectsButNoCyclesAlone() {
    when(projectRepository.count()).thenReturn(1L);
    when(projectRepository.existsByProjectKeyNotDeleted("MAS")).thenReturn(true);

    initializer.run();

    verify(personRepository, never()).save(any());
    verify(projectRepository, never()).save(any());
  }

  /** The other seeders read the pitches this one creates, so they must run after it. */
  @Test
  void runsBeforeTheSeedersThatDependOnIt() {
    assertThat(order(SampleDataInitializer.class)).isLessThan(order(QASampleDataInitializer.class));
    assertThat(order(QASampleDataInitializer.class)).isLessThan(order(KnowledgeSeeder.class));
  }

  private static int order(Class<?> type) {
    return type.getAnnotation(Order.class).value();
  }
}
