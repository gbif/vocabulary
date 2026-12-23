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

import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Utilities to validate and compare vocabulary release versions. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class VersionUtils {

  /**
   * major.minor.patch with an optional suffix (e.g. -SNAPSHOT). Parts have no leading zeros (as in
   * semver) and are limited to 9 digits so they always parse as a long.
   */
  public static final Pattern VERSION_PATTERN =
      Pattern.compile("(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})(-.+)?");

  /** Checks if the whole version matches {@link #VERSION_PATTERN}. */
  public static boolean isValidVersion(String version) {
    return version != null && VERSION_PATTERN.matcher(version).matches();
  }

  /**
   * Compares two versions by their numeric major.minor.patch parts. If those are equal, a version
   * without suffix is greater than one with a suffix (e.g. 1.1.1 > 1.1.1-SNAPSHOT), and two
   * suffixes are compared as text. Versions that don't match {@link #VERSION_PATTERN} are treated
   * as 0.0.0 without suffix.
   *
   * @return a negative number, zero or a positive number if v1 is lower than, equal to or greater
   *     than v2
   */
  public static int compareVersions(String v1, String v2) {
    return VERSION_ORDER.compare(parse(v1), parse(v2));
  }

  private record Version(long major, long minor, long patch, String suffix) {}

  private static final Version ZERO = new Version(0, 0, 0, null);

  private static final Comparator<Version> VERSION_ORDER =
      Comparator.comparingLong(Version::major)
          .thenComparingLong(Version::minor)
          .thenComparingLong(Version::patch)
          // a null suffix goes last, so 1.1.1 > 1.1.1-SNAPSHOT
          .thenComparing(Version::suffix, Comparator.nullsLast(Comparator.naturalOrder()));

  private static Version parse(String version) {
    if (version == null) {
      return ZERO;
    }
    Matcher m = VERSION_PATTERN.matcher(version);
    if (!m.matches()) {
      return ZERO;
    }
    return new Version(
        Long.parseLong(m.group(1)),
        Long.parseLong(m.group(2)),
        Long.parseLong(m.group(3)),
        m.group(4));
  }
}
