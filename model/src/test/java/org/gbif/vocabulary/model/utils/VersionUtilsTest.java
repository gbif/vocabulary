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
package org.gbif.vocabulary.model.utils;

import static org.gbif.vocabulary.model.utils.VersionUtils.compareVersions;
import static org.gbif.vocabulary.model.utils.VersionUtils.isValidVersion;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests the {@link VersionUtils}. */
public class VersionUtilsTest {

  @Test
  public void isValidVersionTest() {
    assertTrue(isValidVersion("0.0.1"));
    assertTrue(isValidVersion("1.0.10"));
    assertTrue(isValidVersion("0.0.1-SNAPSHOT"));
    assertTrue(isValidVersion("1.0.999999999"));
    assertFalse(isValidVersion(null));
    assertFalse(isValidVersion("1.0"));
    assertFalse(isValidVersion("v2.0.0"));
    assertFalse(isValidVersion("1.2.3.4"));
    assertFalse(isValidVersion("01.0.0"));
    assertFalse(isValidVersion("1.0.3000000000"));
    assertFalse(isValidVersion("1.0.0-"));
  }

  @Test
  public void compareVersionsTest() {
    assertEquals(0, compareVersions("1.0.1", "1.0.1"));
    assertEquals(0, compareVersions("1.0.1-SNAPSHOT", "1.0.1-SNAPSHOT"));
    // a release is greater than its pre-releases
    assertTrue(compareVersions("1.1.1", "1.1.1-SNAPSHOT") > 0);
    assertTrue(compareVersions("1.1.1-SNAPSHOT", "1.1.1") < 0);
    assertTrue(compareVersions("1.1.1-SNAPSHOT", "1.1.0") > 0);
    assertTrue(compareVersions("1.1.1-beta", "1.1.1-alpha") > 0);
    // numeric comparison of the parts
    assertTrue(compareVersions("0.0.1", "0.0.2") < 0);
    assertTrue(compareVersions("1.0.10", "1.0.9") > 0);
    assertTrue(compareVersions("1.10.0", "1.9.9") > 0);
    assertTrue(compareVersions("2.0.0", "1.0.10") > 0);
    assertTrue(compareVersions("1.1.0", "1.0.11") > 0);
    assertTrue(compareVersions("10.0.0", "9.99.99") > 0);
    // invalid versions are treated as 0.0.0
    assertEquals(0, compareVersions("foo", "0.0.0"));
    assertEquals(0, compareVersions(null, "0.0.0"));
    assertTrue(compareVersions("0.0.1", null) > 0);
  }
}
