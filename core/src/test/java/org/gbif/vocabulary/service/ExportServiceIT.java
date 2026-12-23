/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.gbif.vocabulary.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import org.gbif.api.model.common.paging.PagingRequest;
import org.gbif.vocabulary.PostgresDBExtension;
import org.gbif.vocabulary.TestUtils;
import org.gbif.vocabulary.model.UserRoles;
import org.gbif.vocabulary.model.Vocabulary;
import org.gbif.vocabulary.model.VocabularyRelease;
import org.gbif.vocabulary.model.export.ExportParams;
import org.gbif.vocabulary.persistence.mappers.VocabularyMapper;
import org.gbif.vocabulary.persistence.mappers.VocabularyReleaseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/** Integration tests for the {@link ExportService}. */
@ExtendWith(SpringExtension.class)
@SpringBootTest
@ContextConfiguration(initializers = {ExportServiceIT.ContexInitializer.class})
@ActiveProfiles("test")
public class ExportServiceIT {

  @RegisterExtension static PostgresDBExtension database = new PostgresDBExtension();

  private final VocabularyReleaseMapper vocabularyReleaseMapper;
  private final ExportService exportService;
  private final VocabularyMapper vocabularyMapper;

  @Autowired
  ExportServiceIT(
      VocabularyReleaseMapper vocabularyReleaseMapper,
      ExportService exportService,
      VocabularyMapper vocabularyMapper) {
    this.vocabularyReleaseMapper = vocabularyReleaseMapper;
    this.exportService = exportService;
    this.vocabularyMapper = vocabularyMapper;
  }

  @Test
  public void listReleasesTest() {
    // create vocabulary
    Vocabulary vocabulary = new Vocabulary();
    vocabulary.setName(TestUtils.getRandomName());
    vocabulary.setCreatedBy("test");
    vocabulary.setModifiedBy("test");
    vocabularyMapper.create(vocabulary);

    // create releases
    VocabularyRelease vr1 = new VocabularyRelease();
    vr1.setVocabularyKey(vocabulary.getKey());
    vr1.setVersion("1.0");
    vr1.setCreatedBy("test");
    vr1.setExportUrl("dummy url");
    vr1.setComment("comment");
    vocabularyReleaseMapper.create(vr1);

    VocabularyRelease vr2 = new VocabularyRelease();
    vr2.setVocabularyKey(vocabulary.getKey());
    vr2.setVersion("2.0");
    vr2.setCreatedBy("test");
    vr2.setExportUrl("dummy url");
    vr2.setComment("comment");
    vocabularyReleaseMapper.create(vr2);

    VocabularyRelease vr3 = new VocabularyRelease();
    vr3.setVocabularyKey(vocabulary.getKey());
    vr3.setVersion("3.0");
    vr3.setCreatedBy("test");
    vr3.setExportUrl("dummy url");
    vr3.setComment("comment");
    vocabularyReleaseMapper.create(vr3);

    // test the list service
    assertEquals(
        3, exportService.listReleases(vocabulary.getName(), null, null).getResults().size());
    assertEquals(
        1,
        exportService
            .listReleases(vocabulary.getName(), null, new PagingRequest(0, 1))
            .getResults()
            .size());
    assertThrows(
        IllegalArgumentException.class,
        () -> exportService.listReleases("foo", null, null).getResults().size());
    assertEquals(
        0, exportService.listReleases(vocabulary.getName(), "foo", null).getResults().size());

    // specific version
    List<VocabularyRelease> releases =
        exportService.listReleases(vocabulary.getName(), vr1.getVersion(), null).getResults();
    assertEquals(1, releases.size());
    assertEquals(vr1.getKey(), releases.get(0).getKey());

    // latest version test
    releases = exportService.listReleases(vocabulary.getName(), "latest", null).getResults();
    assertEquals(1, releases.size());
    assertEquals(vr3.getKey(), releases.get(0).getKey());

    releases =
        exportService
            .listReleases(vocabulary.getName(), "LATEST", new PagingRequest(0, 3))
            .getResults();
    assertEquals(1, releases.size());
    assertEquals(vr3.getKey(), releases.get(0).getKey());
  }

  @WithMockUser(authorities = UserRoles.VOCABULARY_ADMIN)
  @Test
  public void releaseVocabularyTest() throws IOException {
    // create vocabulary
    Vocabulary vocabulary = new Vocabulary();
    vocabulary.setName(TestUtils.getRandomName());
    vocabulary.setCreatedBy("test");
    vocabulary.setModifiedBy("test");
    vocabularyMapper.create(vocabulary);

    ExportParams exportParams =
        ExportParams.builder()
            .vocabularyName(vocabulary.getName())
            .version("1.0.0")
            .user("user")
            .comment("comment")
            .build();

    VocabularyRelease release = exportService.releaseVocabulary(exportParams);

    assertNotNull(release.getKey());
    assertEquals(
        "https://test.com/vocabularies/" + vocabulary.getName() + "/releases/1.0.0/export",
        release.getExportUrl());
    assertEquals(exportParams.getComment(), release.getComment());
    assertEquals(exportParams.getVersion(), release.getVersion());
    assertEquals(exportParams.getUser(), release.getCreatedBy());
    assertEquals(vocabulary.getKey(), release.getVocabularyKey());
  }

  @WithMockUser(authorities = UserRoles.VOCABULARY_ADMIN)
  @Test
  public void releaseVersionOrderingTest() {
    // create vocabulary
    Vocabulary vocabulary = new Vocabulary();
    vocabulary.setName(TestUtils.getRandomName());
    vocabulary.setCreatedBy("test");
    vocabulary.setModifiedBy("test");
    vocabularyMapper.create(vocabulary);

    for (String version : List.of("1.0.8", "1.0.9", "1.0.10", "1.1.0", "1.10.0")) {
      exportService.releaseVocabulary(
          ExportParams.builder()
              .vocabularyName(vocabulary.getName())
              .version(version)
              .user("user")
              .comment("comment")
              .build());
    }

    // releases are listed in numeric version order
    List<String> versions =
        exportService.listReleases(vocabulary.getName(), null, null).getResults().stream()
            .map(VocabularyRelease::getVersion)
            .toList();
    assertEquals(List.of("1.10.0", "1.1.0", "1.0.10", "1.0.9", "1.0.8"), versions);

    // latest is the highest version
    assertEquals(
        "1.10.0",
        exportService.listReleases(vocabulary.getName(), "latest", null).getResults().get(0)
            .getVersion());

    // a new release has to be greater than the highest version, not the last one as text
    for (String version : List.of("1.9.0", "1.10.0", "1.2.0")) {
      assertThrows(
          IllegalArgumentException.class,
          () ->
              exportService.releaseVocabulary(
                  ExportParams.builder()
                      .vocabularyName(vocabulary.getName())
                      .version(version)
                      .user("user")
                      .comment("comment")
                      .build()));
    }
  }

  @WithMockUser(authorities = UserRoles.VOCABULARY_ADMIN)
  @Test
  public void releasePreReleaseOrderingTest() {
    // create vocabulary
    Vocabulary vocabulary = new Vocabulary();
    vocabulary.setName(TestUtils.getRandomName());
    vocabulary.setCreatedBy("test");
    vocabulary.setModifiedBy("test");
    vocabularyMapper.create(vocabulary);

    Function<String, ExportParams> params =
        version ->
            ExportParams.builder()
                .vocabularyName(vocabulary.getName())
                .version(version)
                .user("user")
                .comment("comment")
                .build();

    // a release can follow its pre-release
    exportService.releaseVocabulary(params.apply("1.1.1-SNAPSHOT"));
    exportService.releaseVocabulary(params.apply("1.1.1"));

    // but not the other way round
    assertThrows(
        IllegalArgumentException.class,
        () -> exportService.releaseVocabulary(params.apply("1.1.1-SNAPSHOT")));

    // the release is the latest one and goes before its pre-release
    List<String> versions =
        exportService.listReleases(vocabulary.getName(), null, null).getResults().stream()
            .map(VocabularyRelease::getVersion)
            .toList();
    assertEquals(List.of("1.1.1", "1.1.1-SNAPSHOT"), versions);
    assertEquals(
        "1.1.1",
        exportService.listReleases(vocabulary.getName(), "latest", null).getResults().get(0)
            .getVersion());
  }

  @Test
  public void getExportFileLatestTest() {
    // create vocabulary
    Vocabulary vocabulary = new Vocabulary();
    vocabulary.setName(TestUtils.getRandomName());
    vocabulary.setCreatedBy("test");
    vocabulary.setModifiedBy("test");
    vocabularyMapper.create(vocabulary);

    // no releases yet
    assertNull(exportService.getExportFile(vocabulary.getName(), "latest"));

    // create releases
    byte[] export1 = "export 1.0".getBytes(StandardCharsets.UTF_8);
    VocabularyRelease vr1 = new VocabularyRelease();
    vr1.setVocabularyKey(vocabulary.getKey());
    vr1.setVersion("1.0");
    vr1.setCreatedBy("test");
    vr1.setExportUrl("dummy url");
    vr1.setComment("comment");
    vr1.setExportFile(export1);
    vocabularyReleaseMapper.create(vr1);

    byte[] export2 = "export 2.0".getBytes(StandardCharsets.UTF_8);
    VocabularyRelease vr2 = new VocabularyRelease();
    vr2.setVocabularyKey(vocabulary.getKey());
    vr2.setVersion("2.0");
    vr2.setCreatedBy("test");
    vr2.setExportUrl("dummy url");
    vr2.setComment("comment");
    vr2.setExportFile(export2);
    vocabularyReleaseMapper.create(vr2);

    // latest version, case insensitive
    assertArrayEquals(export2, exportService.getExportFile(vocabulary.getName(), "latest"));
    assertArrayEquals(export2, exportService.getExportFile(vocabulary.getName(), "LATEST"));

    // specific version
    assertArrayEquals(export1, exportService.getExportFile(vocabulary.getName(), "1.0"));

    // unknown version
    assertNull(exportService.getExportFile(vocabulary.getName(), "3.0"));
  }

  static class ContexInitializer
      implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    public void initialize(ConfigurableApplicationContext configurableApplicationContext) {
      TestPropertyValues.of(
              "spring.datasource.url=" + database.getPostgresContainer().getJdbcUrl(),
              "spring.datasource.username=" + database.getPostgresContainer().getUsername(),
              "spring.datasource.password=" + database.getPostgresContainer().getPassword())
          .applyTo(configurableApplicationContext.getEnvironment());
    }
  }
}
