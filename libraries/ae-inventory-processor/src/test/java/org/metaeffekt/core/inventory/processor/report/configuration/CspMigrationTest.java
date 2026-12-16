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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CspMigrationTest {

    // SECTION: version selection

    @Test
    public void versionPrecedenceTest() {
        final JSONObject ownVersionWins = new JSONObject().put("version", "2").put("insignificantThreshold", 1.0);
        final CspMigration.Result ownVersionResult = CspMigration.migrate(ownVersionWins, "1");
        Assertions.assertEquals("2", ownVersionResult.getSourceVersion());
        Assertions.assertTrue(ownVersionResult.getConfiguration().has("insignificantThreshold"), "own version 2 must not be migrated as version 1");

        final JSONObject declaredVersionWins = new JSONObject().put("insignificantThreshold", 1.0);
        final CspMigration.Result declaredVersionResult = CspMigration.migrate(declaredVersionWins, "2");
        Assertions.assertEquals("2", declaredVersionResult.getSourceVersion());
        Assertions.assertTrue(declaredVersionResult.getConfiguration().has("insignificantThreshold"), "declared version 2 must not be migrated as version 1");

        final JSONObject structureDecides = new JSONObject().put("insignificantThreshold", 1.0);
        final CspMigration.Result structureResult = CspMigration.migrate(structureDecides, null);
        Assertions.assertEquals("1", structureResult.getSourceVersion());
        Assertions.assertEquals(1.0, ((Number) getValueAtDotSeparatedPath(structureResult.getConfiguration(), "assessment.insignificantThreshold")).doubleValue(), 0.0001);

        final CspMigration.Result emptyDeclaredResult = CspMigration.migrate(new JSONObject().put("insignificantThreshold", 1.0), "");
        Assertions.assertEquals("1", emptyDeclaredResult.getSourceVersion(), "an empty declared version must be treated as not declared");

        final CspMigration.Result emptyOwnResult = CspMigration.migrate(new JSONObject().put("version", "").put("insignificantThreshold", 1.0), "2");
        Assertions.assertEquals("2", emptyOwnResult.getSourceVersion(), "an empty own version must be treated as not given");
    }

    @Test
    public void detectVersionFromStructureTest() {
        Assertions.assertEquals("1", CspMigration.detectVersionFromStructure(new JSONObject().put("includeAdvisoryTypes", new JSONArray())));
        Assertions.assertEquals("2", CspMigration.detectVersionFromStructure(new JSONObject().put("filter", new JSONObject())));
        Assertions.assertEquals("2", CspMigration.detectVersionFromStructure(new JSONObject()), "an empty configuration is a valid latest fragment");
        Assertions.assertEquals("2", CspMigration.detectVersionFromStructure(new JSONObject()
                .put("$type", "CentralSecurityPolicyConfiguration")
                .put("id", "some-id")
                .put("jsonSchemaValidationErrorsHandling", "LENIENT")), "neutral keys must not decide the version");
        Assertions.assertEquals("2", CspMigration.detectVersionFromStructure(new JSONObject().put("version", "1")), "the version key is not part of the structural detection");

        Assertions.assertThrows(IllegalArgumentException.class, () -> CspMigration.detectVersionFromStructure(new JSONObject()
                .put("includeAdvisoryTypes", new JSONArray())
                .put("filter", new JSONObject())));
    }

    @Test
    public void unknownVersionTest() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> CspMigration.migrate(new JSONObject(), "7"));
        Assertions.assertThrows(IllegalArgumentException.class, () -> CspMigration.migrate(new JSONObject().put("version", "0"), null));
    }

    @Test
    public void latestVersionUnchangedTest() {
        final JSONObject v2 = new JSONObject()
                .put("version", "2")
                .put("assessment", new JSONObject().put("insignificantThreshold", 3.0))
                .put("filter", new JSONObject().put("advisory", new JSONObject().put("types", new JSONArray().put("alert"))));

        final CspMigration.Result result = CspMigration.migrate(v2, null);

        Assertions.assertEquals("2", result.getSourceVersion());
        Assertions.assertFalse(result.hasIncompatibilities());
        assertSimilar(v2, result.getConfiguration());
    }

    @Test
    public void inputNotModifiedTest() {
        final JSONObject v1 = new JSONObject()
                .put("insignificantThreshold", 1.0)
                .put("includeAdvisoryTypes", new JSONArray().put("all"));
        final String before = v1.toString();

        final CspMigration.Result result = CspMigration.migrate(v1, null);

        Assertions.assertEquals(before, v1.toString());
        Assertions.assertNotSame(v1, result.getConfiguration());
    }

    // SECTION: version 1 to 2

    @Test
    public void v1ToV2KeyPathsTest() {
        final JSONObject initialSelector = new JSONObject().put("rules", new JSONArray().put("initial"));
        final JSONObject contextSelector = new JSONObject().put("rules", new JSONArray().put("context"));
        final JSONObject contributors = new JSONObject().put("cvss", new JSONObject().put("active", false));
        final JSONArray labels = new JSONArray().put(new JSONObject().put("label", "Evident"));
        final JSONArray representationPriority = new JSONArray().put(new JSONObject().put("src", "NVD").put("impl", "CVE").put("st", "vu"));
        final JSONArray overviewTables = new JSONArray().put(new JSONObject().put("src", "CERT_FR").put("impl", "*").put("st", "sa"));

        final JSONObject v1 = new JSONObject()
                .put("initialCvssSelector", initialSelector)
                .put("contextCvssSelector", contextSelector)
                .put("cvssVersionSelectionPolicy", new JSONArray().put("HIGHEST"))
                .put("cvssSeverityRanges", "cvss-ranges")
                .put("epssSeverityRanges", "epss-ranges")
                .put("priorityScoreConfiguration", contributors)
                .put("priorityScoreSeverityRanges", "priority-ranges")
                .put("exploitability", labels)
                .put("exploitabilitySeverityRanges", "exploitability-ranges")
                .put("insignificantThreshold", 4.5)
                .put("assessmentReviewPeriod", "3 months")
                .put("sourceAssessmentContextPattern", "$[asset.current.Asset Id]")
                .put("vulnerabilityStatusDisplayMapperName", "abstracted")
                .put("vulnerabilityRepresentationProviderPriority", representationPriority)
                .put("generateOverviewTablesForAdvisories", overviewTables)
                .put("jsonSchemaValidationErrorsHandling", "LENIENT");

        final CspMigration.Result result = CspMigration.migrate(v1, null);
        final JSONObject v2 = result.getConfiguration();

        Assertions.assertEquals("1", result.getSourceVersion());
        Assertions.assertFalse(result.hasIncompatibilities(), () -> "unexpected incompatibilities: " + result.getIncompatibilities());

        assertSimilar(initialSelector, getValueAtDotSeparatedPath(v2, "scoring.cvss.initialSelector"));
        assertSimilar(contextSelector, getValueAtDotSeparatedPath(v2, "scoring.cvss.contextSelector"));
        assertSimilar(new JSONArray().put("HIGHEST"), getValueAtDotSeparatedPath(v2, "scoring.cvss.versionSelectionPolicy"));
        Assertions.assertEquals("cvss-ranges", getValueAtDotSeparatedPath(v2, "scoring.cvss.severityRanges"));
        Assertions.assertEquals("epss-ranges", getValueAtDotSeparatedPath(v2, "scoring.epss.severityRanges"));
        assertSimilar(contributors, getValueAtDotSeparatedPath(v2, "scoring.priority.contributors"));
        Assertions.assertEquals("priority-ranges", getValueAtDotSeparatedPath(v2, "scoring.priority.severityRanges"));
        assertSimilar(labels, getValueAtDotSeparatedPath(v2, "scoring.exploitability.labels"));
        Assertions.assertEquals("exploitability-ranges", getValueAtDotSeparatedPath(v2, "scoring.exploitability.severityRanges"));

        Assertions.assertEquals(4.5, ((Number) getValueAtDotSeparatedPath(v2, "assessment.insignificantThreshold")).doubleValue(), 0.0001);
        Assertions.assertEquals("3 months", getValueAtDotSeparatedPath(v2, "assessment.reviewPeriod"));
        Assertions.assertEquals("$[asset.current.Asset Id]", getValueAtDotSeparatedPath(v2, "assessment.sourceContextPattern"));

        Assertions.assertEquals("abstracted", getValueAtDotSeparatedPath(v2, "report.vulnerabilityStatusMapper"));
        assertSimilar(representationPriority, getValueAtDotSeparatedPath(v2, "report.vulnerabilityRepresentationProviderPriority"));
        assertSimilar(overviewTables, getValueAtDotSeparatedPath(v2, "report.overviewTablesForAdvisories"));

        Assertions.assertEquals("LENIENT", v2.get("jsonSchemaValidationErrorsHandling"));

        Assertions.assertEquals(
                Arrays.asList("assessment", "jsonSchemaValidationErrorsHandling", "report", "scoring"),
                v2.keySet().stream().sorted().toList(),
                "no version 1 key may remain at the top level");
    }

    @Test
    public void v1ToV2SelectorAliasesTest() {
        final JSONObject initialSelector = new JSONObject().put("rules", new JSONArray().put("initial"));
        final JSONObject contextSelector = new JSONObject().put("rules", new JSONArray().put("context"));

        final JSONObject v2 = CspMigration.migrate(new JSONObject()
                .put("baseCvssSelector", initialSelector)
                .put("effectiveCvssSelector", contextSelector), null).getConfiguration();

        assertSimilar(initialSelector, getValueAtDotSeparatedPath(v2, "scoring.cvss.initialSelector"));
        assertSimilar(contextSelector, getValueAtDotSeparatedPath(v2, "scoring.cvss.contextSelector"));
    }

    @Test
    public void v1ToV2IncludeScoreThresholdTest() {
        Assertions.assertTrue(migrateSingleV1Key("includeScoreThreshold", -1.0).getJSONObject("filter").getJSONObject("vulnerability").getJSONArray("cvssScore").isEmpty());
        Assertions.assertTrue(migrateSingleV1Key("includeScoreThreshold", Double.MIN_VALUE).getJSONObject("filter").getJSONObject("vulnerability").getJSONArray("cvssScore").isEmpty());

        final JSONArray fromNumber = (JSONArray) getValueAtDotSeparatedPath(migrateSingleV1Key("includeScoreThreshold", 5), "filter.vulnerability.cvssScore");
        Assertions.assertEquals(1, fromNumber.length());
        Assertions.assertEquals(5.0, fromNumber.getJSONObject(0).getDouble("min"), 0.0001);
        Assertions.assertEquals(Collections.singleton("min"), fromNumber.getJSONObject(0).keySet());

        final JSONArray fromZero = (JSONArray) getValueAtDotSeparatedPath(migrateSingleV1Key("includeScoreThreshold", 0.0), "filter.vulnerability.cvssScore");
        Assertions.assertEquals(0.0, fromZero.getJSONObject(0).getDouble("min"), 0.0001, "0.0 is an active threshold, not off");

        final JSONArray fromString = (JSONArray) getValueAtDotSeparatedPath(migrateSingleV1Key("includeScoreThreshold", "6.5"), "filter.vulnerability.cvssScore");
        Assertions.assertEquals(6.5, fromString.getJSONObject(0).getDouble("min"), 0.0001);

        final CspMigration.Result invalid = CspMigration.migrate(new JSONObject().put("includeScoreThreshold", "abc"), null);
        Assertions.assertTrue(invalid.hasIncompatibilities());
        Assertions.assertFalse(invalid.getConfiguration().has("filter"), "an unreadable value must be dropped");
    }

    @Test
    public void v1ToV2StringListFiltersTest() {
        final List<String> stringListKeys = Arrays.asList(
                "includeVulnerabilitiesWithAssessmentStatus",
                "includeVulnerabilitiesWithAdvisoryReviewStatus");
        final List<String> stringListPaths = Arrays.asList(
                "filter.vulnerability.assessmentStatus",
                "filter.vulnerability.advisory.reviewStatus");

        for (int i = 0; i < stringListKeys.size(); i++) {
            final String key = stringListKeys.get(i);
            final String path = stringListPaths.get(i);

            Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put("any"), path), key + ": any");
            Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put("ALL"), path), key + ": ALL");
            Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put("All"), path), key + ": mixed case all");
            Assertions.assertEquals(List.of(), migratedList(key, new JSONArray(), path), key + ": empty list");
            Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put("applicable").put("any"), path), key + ": keyword among values");
            Assertions.assertEquals(List.of("applicable", "in review"), migratedList(key, new JSONArray().put("applicable").put("in review"), path), key + ": specific values");
            Assertions.assertEquals(List.of("new"), migratedList(key, "[\"new\"]", path), key + ": array given as string");
        }

        final CspMigration.Result invalid = CspMigration.migrate(new JSONObject().put("includeVulnerabilitiesWithAssessmentStatus", "not an array"), null);
        Assertions.assertTrue(invalid.hasIncompatibilities());
        Assertions.assertFalse(invalid.getConfiguration().has("filter"), "an unreadable value must be dropped");
    }

    @Test
    public void v1ToV2ProviderFilterTest() {
        final String key = "includeVulnerabilitiesWithAdvisoryProviders";
        final String path = "filter.vulnerability.advisory.providers";
        final JSONObject certFr = new JSONObject().put("src", "CERT_FR").put("impl", "*").put("st", "sa");

        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put(new JSONObject().put("src", "*").put("impl", "*").put("st", "*")), path), "full wildcard");
        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put(new JSONObject().put("st", "sa")), path), "missing name and implementation count as wildcard");
        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put(new JSONObject().put("name", "*").put("implementation", "*")), path), "long key variants");
        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put(new JSONObject().put("sourceName", "*").put("sourceImplementation", "*")), path), "source key variants");
        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray(), path), "empty list");
        Assertions.assertEquals(List.of(), migratedList(key, new JSONArray().put(certFr).put(new JSONObject().put("src", "*").put("impl", "*")), path), "wildcard among specific entries");

        final List<Object> specific = migratedList(key, new JSONArray().put(certFr), path);
        Assertions.assertEquals(1, specific.size());
        Assertions.assertEquals(certFr.toMap(), specific.get(0));

        final List<Object> wildcardImplementationOnly = migratedList(key, new JSONArray().put(new JSONObject().put("src", "CERT_FR").put("impl", "*")), path);
        Assertions.assertEquals(1, wildcardImplementationOnly.size(), "a specific source with a wildcard implementation is not a full wildcard");
    }

    @Test
    public void v1ToV2IncludeAdvisoryProvidersSplitTest() {
        final JSONObject wildcard = new JSONObject().put("src", "*").put("impl", "*").put("st", "*");
        final JSONObject certFr = new JSONObject().put("src", "CERT_FR").put("impl", "*").put("st", "sa");

        final JSONObject fromWildcard = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray().put(wildcard));
        Assertions.assertEquals(List.of("*"), ((JSONArray) getValueAtDotSeparatedPath(fromWildcard, "enrichment.advisory.providers")).toList(), "the selection selects every provider");
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromWildcard, "filter.advisory.providers")).toList(), "the filter is switched off");

        final JSONObject fromAllKeyword = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray().put(new JSONObject().put("name", "all").put("implementation", "all")));
        Assertions.assertEquals(List.of("*"), ((JSONArray) getValueAtDotSeparatedPath(fromAllKeyword, "enrichment.advisory.providers")).toList());
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromAllKeyword, "filter.advisory.providers")).toList());

        final JSONObject fromWildcardAndSpecific = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray().put(certFr).put(wildcard));
        Assertions.assertEquals(List.of("*"), ((JSONArray) getValueAtDotSeparatedPath(fromWildcardAndSpecific, "enrichment.advisory.providers")).toList(), "the wildcard already selects everything");

        final JSONObject fromEmpty = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray());
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromEmpty, "enrichment.advisory.providers")).toList(), "an empty selection stays empty");
        Assertions.assertEquals(List.of(new JSONObject().put("src", "none").put("impl", "none").toMap()), ((JSONArray) getValueAtDotSeparatedPath(fromEmpty, "filter.advisory.providers")).toList(), "an empty list hid every advisory, the filter matches nothing");

        final JSONObject fromStringEntries = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray().put("all"));
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromStringEntries, "enrichment.advisory.providers")).toList(), "entries that are not objects were ignored");
        Assertions.assertEquals(List.of(new JSONObject().put("src", "none").put("impl", "none").toMap()), ((JSONArray) getValueAtDotSeparatedPath(fromStringEntries, "filter.advisory.providers")).toList());

        final JSONObject fromSpecific = migrateSingleV1Key("includeAdvisoryProviders", new JSONArray().put(certFr));
        Assertions.assertEquals(List.of(certFr.toMap()), ((JSONArray) getValueAtDotSeparatedPath(fromSpecific, "enrichment.advisory.providers")).toList());
        Assertions.assertEquals(List.of(certFr.toMap()), ((JSONArray) getValueAtDotSeparatedPath(fromSpecific, "filter.advisory.providers")).toList());
    }

    @Test
    public void v1ToV2IncludeAdvisoryTypesSplitTest() {
        final JSONObject fromAll = migrateSingleV1Key("includeAdvisoryTypes", new JSONArray().put("all"));
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromAll, "enrichment.advisory.types")).toList());
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromAll, "filter.advisory.types")).toList());

        final JSONObject fromEmpty = migrateSingleV1Key("includeAdvisoryTypes", new JSONArray());
        Assertions.assertEquals(List.of(), ((JSONArray) getValueAtDotSeparatedPath(fromEmpty, "enrichment.advisory.types")).toList(), "the enrichment queried all types");
        Assertions.assertEquals(List.of("none"), ((JSONArray) getValueAtDotSeparatedPath(fromEmpty, "filter.advisory.types")).toList(), "an empty list hid every advisory, the filter matches nothing");

        final JSONObject fromSpecific = migrateSingleV1Key("includeAdvisoryTypes", new JSONArray().put("alert").put("notice"));
        Assertions.assertEquals(List.of("alert", "notice"), ((JSONArray) getValueAtDotSeparatedPath(fromSpecific, "enrichment.advisory.types")).toList());
        Assertions.assertEquals(List.of("alert", "notice"), ((JSONArray) getValueAtDotSeparatedPath(fromSpecific, "filter.advisory.types")).toList());
    }

    @Test
    public void v1ToV2NullIsMovedTest() {
        final JSONObject v2 = CspMigration.migrate(new JSONObject()
                .put("cvssSeverityRanges", JSONObject.NULL)
                .put("includeScoreThreshold", JSONObject.NULL)
                .put("includeVulnerabilitiesWithAssessmentStatus", JSONObject.NULL)
                .put("includeVulnerabilitiesWithAdvisoryProviders", JSONObject.NULL)
                .put("includeAdvisoryProviders", JSONObject.NULL)
                .put("includeAdvisoryTypes", JSONObject.NULL), null).getConfiguration();

        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "scoring.cvss.severityRanges"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "filter.vulnerability.cvssScore"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "filter.vulnerability.assessmentStatus"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "filter.vulnerability.advisory.providers"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "enrichment.advisory.providers"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "filter.advisory.providers"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "enrichment.advisory.types"));
        Assertions.assertEquals(JSONObject.NULL, getValueAtDotSeparatedPath(v2, "filter.advisory.types"));
    }

    @Test
    public void v1ToV2UnknownAndNeutralKeysTest() {
        final CspMigration.Result result = CspMigration.migrate(new JSONObject()
                .put("insignificantThreshold", 1.0)
                .put("someRemovedParameter", "value")
                .put("$type", "CentralSecurityPolicyConfiguration")
                .put("id", "stored-policy")
                .put("active", true), null);

        Assertions.assertEquals(1, result.getIncompatibilities().size());
        Assertions.assertTrue(result.getIncompatibilities().get(0).contains("someRemovedParameter"));
        Assertions.assertFalse(result.getConfiguration().has("someRemovedParameter"));

        Assertions.assertEquals("CentralSecurityPolicyConfiguration", result.getConfiguration().get("$type"));
        Assertions.assertEquals("stored-policy", result.getConfiguration().get("id"));
        Assertions.assertEquals(true, result.getConfiguration().get("active"));
    }

    // SECTION: utilities

    private static JSONObject migrateSingleV1Key(String key, Object value) {
        final CspMigration.Result result = CspMigration.migrate(new JSONObject().put(key, value), null);
        Assertions.assertFalse(result.hasIncompatibilities(), () -> "unexpected incompatibilities: " + result.getIncompatibilities());
        return result.getConfiguration();
    }

    private static List<Object> migratedList(String v1Key, Object v1Value, String v2Path) {
        return ((JSONArray) getValueAtDotSeparatedPath(migrateSingleV1Key(v1Key, v1Value), v2Path)).toList();
    }

    private static void assertSimilar(Object expected, Object actual) {
        if (expected instanceof JSONObject expectedObject) {
            Assertions.assertTrue(expectedObject.similar(actual), () -> "expected " + expected + " but was " + actual);
        } else if (expected instanceof JSONArray expectedArray) {
            Assertions.assertTrue(expectedArray.similar(actual), () -> "expected " + expected + " but was " + actual);
        } else {
            Assertions.assertEquals(expected, actual);
        }
    }

    private static Object getValueAtDotSeparatedPath(JSONObject root, String dotSeparatedPath) {
        final String[] segments = dotSeparatedPath.split("\\.");
        JSONObject current = root;
        for (int i = 0; i < segments.length - 1; i++) {
            current = current.getJSONObject(segments[i]);
        }
        return current.get(segments[segments.length - 1]);
    }
}
