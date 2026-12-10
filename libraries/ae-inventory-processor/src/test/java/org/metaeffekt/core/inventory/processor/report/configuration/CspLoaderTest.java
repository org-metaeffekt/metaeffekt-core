/*
 * Copyright 2009-2026 the original author or authors.
 *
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
package org.metaeffekt.core.inventory.processor.report.configuration;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;
import org.metaeffekt.core.security.cvss.processor.CvssSelectionResult;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CspLoaderTest {
    private final static File RESOURCE_DIR = new File("src/test/resources/security-policy/CspLoaderTest");

    // SECTION: entry resolution and file formats

    @Test
    public void initialTest() throws IOException {
        final CspLoader loader = new CspLoader();
        loader.setFile(new File(RESOURCE_DIR, "initialTest/file-a.json")); // test via single file property
        loader.addFile(new File(RESOURCE_DIR, "initialTest/file-b.json")); // and via file list property

        loader.setActiveIds(Arrays.asList("config d", "config a"));
        final CentralSecurityPolicyConfiguration resultPolicy1 = loader.loadConfiguration();

        Assertions.assertEquals(Collections.singletonList("notice"), getFilterAdvisoryTypes(resultPolicy1));
        Assertions.assertTrue(resultPolicy1.getFilter().getVulnerability().getCvssScoreCriterion(resultPolicy1.getScoring().getCvss().getSeverityRanges()).matches(5.0));
        Assertions.assertFalse(resultPolicy1.getFilter().getVulnerability().getCvssScoreCriterion(resultPolicy1.getScoring().getCvss().getSeverityRanges()).matches(4.9));
        Assertions.assertEquals(7.8, resultPolicy1.getAssessment().getInsignificantThreshold(), 0.01);
        Assertions.assertEquals(Collections.singletonList(CvssSelectionResult.CvssScoreVersionSelectionPolicy.HIGHEST), resultPolicy1.getScoring().getCvss().getVersionSelectionPolicy());
        Assertions.assertEquals(CentralSecurityPolicyConfiguration.JsonSchemaValidationErrorsHandling.LENIENT, resultPolicy1.getJsonSchemaValidationErrorsHandling());

        loader.setActiveIds(Arrays.asList("config a", "config d"));
        final CentralSecurityPolicyConfiguration resultPolicy2 = loader.loadConfiguration();

        Assertions.assertEquals(Collections.singletonList("alert"), getFilterAdvisoryTypes(resultPolicy2));
        Assertions.assertTrue(resultPolicy2.getFilter().getVulnerability().getCvssScoreCriterion(resultPolicy2.getScoring().getCvss().getSeverityRanges()).matches(5.0));
        Assertions.assertFalse(resultPolicy2.getFilter().getVulnerability().getCvssScoreCriterion(resultPolicy2.getScoring().getCvss().getSeverityRanges()).matches(4.9));
        Assertions.assertEquals(7.8, resultPolicy2.getAssessment().getInsignificantThreshold(), 0.01);
        Assertions.assertEquals(Collections.singletonList(CvssSelectionResult.CvssScoreVersionSelectionPolicy.HIGHEST), resultPolicy2.getScoring().getCvss().getVersionSelectionPolicy());
        Assertions.assertEquals(CentralSecurityPolicyConfiguration.JsonSchemaValidationErrorsHandling.LENIENT, resultPolicy2.getJsonSchemaValidationErrorsHandling());
    }

    @Test
    public void invalidKeysTest() {
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "invalidTest/keys-1.json"));
            loader.loadConfiguration();
        });
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "invalidTest/keys-2.json"));
            loader.loadConfiguration();
        });
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "invalidTest/keys-3.json"));
            loader.loadConfiguration();
        });
    }

    @Test
    public void emptyWrapperContentTest() {
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "emptyWrapperContentTest/file-a.json"));
            Assertions.assertEquals(2.34, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "emptyWrapperContentTest/file-b.json"));
            Assertions.assertEquals(2.34, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
    }

    @Test
    public void noJsonContentTest() {
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "noJsonContentTest/file-a.json"));
            loader.loadConfiguration();
        });
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "noJsonContentTest/file-b.json"));
            loader.loadConfiguration();
        });
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "noJsonContentTest/file-c.json"));
            Assertions.assertEquals(2.34, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
    }

    @Test
    public void wrapperStructureTest() {
        Assertions.assertThrows(RuntimeException.class, () -> {
            // Key 'configurations' is in an invalid format
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-d.json"));
            loader.loadConfiguration();
        });
        Assertions.assertThrows(RuntimeException.class, () -> {
            // Unknown key in configuration wrapper 'author'
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-e.json"));
            loader.loadConfiguration();
        });
    }

    @Test
    public void metadataOnlyFileTest(@TempDir File tempDir) throws IOException {
        // without 'configurations' the file is a plain policy, the metadata keys set no policy values
        final CspLoader loader = new CspLoader();
        loader.addFile(writeJsonFile(tempDir, "metadata.json", new JSONObject().put("id", "policy").put("name", "Policy").put("version", "2")));

        final CentralSecurityPolicyConfiguration policy = loader.loadConfiguration();

        Assertions.assertEquals(CentralSecurityPolicyConfiguration.DEFAULT.getAssessment().getInsignificantThreshold(), policy.getAssessment().getInsignificantThreshold(), 0.001);
    }

    @Test
    public void defaultValidationTest() {
        new CentralSecurityPolicyConfiguration().assertNoMisconfigurations();
    }

    // SECTION: merging

    @Test
    public void mergeTest(@TempDir File tempDir) throws IOException {
        final JSONObject base = new JSONObject()
                .put("scoring", new JSONObject().put("cvss", new JSONObject()
                        .put("severityRanges", CvssSeverityRanges.CVSS_2_SEVERITY_RANGES.toString())
                        .put("versionSelectionPolicy", new JSONArray().put("HIGHEST"))))
                .put("assessment", new JSONObject().put("insignificantThreshold", 3.0))
                .put("filter", new JSONObject().put("advisory", new JSONObject().put("types", new JSONArray().put("alert"))));
        final JSONObject overlay = new JSONObject()
                .put("scoring", new JSONObject().put("cvss", new JSONObject()
                        .put("versionSelectionPolicy", JSONObject.NULL)))
                .put("filter", new JSONObject().put("advisory", new JSONObject().put("types", new JSONArray().put("notice"))));

        final CspLoader loader = new CspLoader();
        loader.addFile(writeJsonFile(tempDir, "entries.json", new JSONArray()
                .put(defaultActiveEntry("base", base))
                .put(defaultActiveEntry("overlay", overlay))));

        final CentralSecurityPolicyConfiguration policy = loader.loadConfiguration();

        Assertions.assertEquals(CvssSeverityRanges.CVSS_2_SEVERITY_RANGES.toString(), policy.getScoring().getCvss().getSeverityRanges().toString(), "sibling value of an overlaid object must be kept");
        Assertions.assertEquals(Collections.singletonList(CvssSelectionResult.CvssScoreVersionSelectionPolicy.LATEST), policy.getScoring().getCvss().getVersionSelectionPolicy(), "null must reset to the default");
        Assertions.assertEquals(3.0, policy.getAssessment().getInsignificantThreshold(), 0.001, "untouched node must be kept");
        Assertions.assertEquals(Collections.singletonList("notice"), getFilterAdvisoryTypes(policy), "arrays must be replaced, not appended");
    }

    @Test
    public void atomicMergePathTest(@TempDir File tempDir) throws IOException {
        final JSONObject base = new JSONObject().put("scoring", new JSONObject().put("priority", new JSONObject()
                .put("contributors", new JSONObject().put("epss", new JSONObject().put("active", false)))));
        final JSONObject overlay = new JSONObject().put("scoring", new JSONObject().put("priority", new JSONObject()
                .put("contributors", new JSONObject().put("cvss", new JSONObject().put("active", false)))));

        final CspLoader loader = new CspLoader();
        loader.addFile(writeJsonFile(tempDir, "entries.json", new JSONArray()
                .put(defaultActiveEntry("base", base))
                .put(defaultActiveEntry("overlay", overlay))));

        final CentralSecurityPolicyConfiguration policy = loader.loadConfiguration();

        Assertions.assertFalse(policy.getScoring().getPriority().getContributors().getCvss().isActive());
        Assertions.assertTrue(policy.getScoring().getPriority().getContributors().getEpss().isActive(), "contributors must be replaced as a whole, the base value must not survive");
    }

    @Test
    public void nullInsideNewObjectTest(@TempDir File tempDir) throws IOException {
        final CspLoader loader = new CspLoader();
        loader.addFile(writeJsonFile(tempDir, "policy.json", new JSONObject()
                .put("filter", new JSONObject().put("vulnerability", new JSONObject().put("cvssScore", JSONObject.NULL)))));

        final CentralSecurityPolicyConfiguration policy = loader.loadConfiguration();

        Assertions.assertFalse(policy.getFilter().getVulnerability().getCvssScoreCriterion(policy.getScoring().getCvss().getSeverityRanges()).isActive(), "null must keep the default, not reach the model");
    }

    // SECTION: versions and migration

    @Test
    public void wrapperVersionTest() {
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-a.json"));
            loader.setActiveIds(Collections.singletonList("config a"));
            Assertions.assertEquals(Collections.singletonList("notice"), getFilterAdvisoryTypes(loader.loadConfiguration()), "version 1 wrapper must be migrated");
        }
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-b.json"));
            Assertions.assertEquals(Collections.singletonList("notice"), getFilterAdvisoryTypes(loader.loadConfiguration()), "version 2 wrapper must load as is");
        }
        Assertions.assertThrows(RuntimeException.class, () -> {
            // Unknown security policy version [3]
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-f.json"));
            loader.loadConfiguration();
        });
    }

    @Test
    public void everyRouteIsMigratedTest(@TempDir File tempDir) throws IOException {
        writeJsonFile(tempDir, "nested.json", new JSONObject().put("sourceAssessmentContextPattern", "$[pattern]"));

        final CspLoader loader = new CspLoader();
        loader.addFile(writeJsonFile(tempDir, "plain.json", new JSONObject().put("insignificantThreshold", 1.5)));
        loader.addFile(writeJsonFile(tempDir, "array.json", new JSONArray()
                .put(defaultActiveEntry("array entry", new JSONObject().put("assessmentReviewPeriod", "2 weeks")))));
        loader.addFile(writeJsonFile(tempDir, "wrapper.json", new JSONObject()
                .put("version", "2")
                .put("configurations", new JSONArray().put(defaultActiveEntry("nested entry", "nested.json")))));
        loader.setInlineOverwriteJson(new JSONObject().put("vulnerabilityStatusDisplayMapperName", "abstracted").toString());

        final CentralSecurityPolicyConfiguration policy = loader.loadConfiguration();

        Assertions.assertEquals(1.5, policy.getAssessment().getInsignificantThreshold(), 0.001, "plain policy file");
        Assertions.assertEquals("2 weeks", policy.getAssessment().getReviewPeriod(), "top-level array file");
        Assertions.assertEquals("$[pattern]", policy.getAssessment().getSourceContextPattern(), "nested file must not inherit the wrapper version");
        Assertions.assertEquals("abstracted", policy.getReport().getVulnerabilityStatusMapper().getName(), "inline overwrite");
    }

    @Test
    public void versionPrecedenceTest(@TempDir File tempDir) throws IOException {
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(writeJsonFile(tempDir, "own-version-wins.json", new JSONObject()
                    .put("version", "1")
                    .put("configurations", new JSONArray().put(defaultActiveEntry("entry", new JSONObject()
                            .put("version", "2")
                            .put("assessment", new JSONObject().put("insignificantThreshold", 2.5)))))));
            Assertions.assertEquals(2.5, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
        {
            // a wrongly declared version is the maintainer's responsibility, the version 1 key is not migrated and has no effect
            final CspLoader loader = new CspLoader();
            loader.addFile(writeJsonFile(tempDir, "declared-version-trusted.json", new JSONObject()
                    .put("version", "2")
                    .put("configurations", new JSONArray().put(defaultActiveEntry("entry", new JSONObject()
                            .put("insignificantThreshold", 2.5))))));
            Assertions.assertEquals(CentralSecurityPolicyConfiguration.DEFAULT.getAssessment().getInsignificantThreshold(), loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
    }

    @Test
    public void failOnVersionIncompatibilityTest(@TempDir File tempDir) throws IOException {
        final File file = writeJsonFile(tempDir, "incompatible.json", new JSONObject()
                .put("version", "1")
                .put("configurations", new JSONArray()
                        .put(defaultActiveEntry("compatible", new JSONObject().put("insignificantThreshold", 1.0)))
                        .put(new JSONObject()
                                .put("id", "incompatible")
                                .put("configuration", new JSONObject().put("someRemovedParameter", true)))));

        {
            // only active entries are migrated, an inactive incompatible entry has no effect
            final CspLoader loader = new CspLoader();
            loader.addFile(file);
            Assertions.assertEquals(1.0, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
        Assertions.assertThrows(RuntimeException.class, () -> {
            final CspLoader loader = new CspLoader();
            loader.addFile(file);
            loader.setActiveIds(Collections.singletonList("incompatible"));
            loader.loadConfiguration();
        });
        {
            final CspLoader loader = new CspLoader();
            loader.setFailOnVersionIncompatibility(false);
            loader.addFile(file);
            loader.setActiveIds(Collections.singletonList("incompatible"));
            Assertions.assertEquals(1.0, loader.loadConfiguration().getAssessment().getInsignificantThreshold(), 0.001);
        }
    }

    @Test
    public void failOnMissingVersionTest(@TempDir File tempDir) throws IOException {
        {
            final CspLoader loader = new CspLoader();
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-c.json"));
            loader.setInlineOverwriteJson("{}");
            loader.loadConfiguration();
        }
        Assertions.assertThrows(RuntimeException.class, () -> {
            // 'failOnMissingVersion' is active and the entries of the file specify no version
            final CspLoader loader = new CspLoader();
            loader.setFailOnMissingVersion(true);
            loader.addFile(new File(RESOURCE_DIR, "versionComparisonTest/file-c.json"));
            loader.setActiveIds(Collections.singletonList("config a"));
            loader.loadConfiguration();
        });

        final File versionedWrapper = writeJsonFile(tempDir, "versioned-wrapper.json", new JSONObject()
                .put("version", "2")
                .put("configurations", new JSONArray().put(defaultActiveEntry("entry", new JSONObject()))));
        final File ownVersion = writeJsonFile(tempDir, "own-version.json", new JSONObject().put("version", "2"));
        {
            final CspLoader loader = new CspLoader();
            loader.setFailOnMissingVersion(true);
            loader.addFile(versionedWrapper);
            loader.addFile(ownVersion);
            loader.setInlineOverwriteJson(new JSONObject().put("version", "2").toString());
            loader.loadConfiguration();
        }
        Assertions.assertThrows(RuntimeException.class, () -> {
            // the inline overwrite follows the same rule as the files
            final CspLoader loader = new CspLoader();
            loader.setFailOnMissingVersion(true);
            loader.addFile(versionedWrapper);
            loader.setInlineOverwriteJson("{}");
            loader.loadConfiguration();
        });
    }

    // SECTION: utilities

    private static List<Object> getFilterAdvisoryTypes(CentralSecurityPolicyConfiguration policy) {
        return new JSONArray(policy.getFilter().getAdvisory().getTypes()).toList();
    }

    private static JSONObject defaultActiveEntry(String id, Object configuration) {
        return new JSONObject().put("id", id).put("activeByDefault", true).put("configuration", configuration);
    }

    private static File writeJsonFile(File directory, String name, Object json) throws IOException {
        final File file = new File(directory, name);
        Files.write(file.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
