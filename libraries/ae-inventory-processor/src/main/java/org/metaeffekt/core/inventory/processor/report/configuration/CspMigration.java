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

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.report.configuration.csp.FilterCriterion;

import java.util.*;
import java.util.function.Predicate;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CspMigration {

    public final static String VERSION_1 = "1";
    public final static String VERSION_2 = "2";

    private final static String V2_NO_MATCH_VALUE = "none";

    /**
     * Creates a security policy configuration using the latest version, upgrading any paths the provided policy contains.
     * Every version migration to the next is implemented separately, and called one after the other.<br>
     * The source version is chosen such that the more specific level wins:
     * <ol>
     *     <li>The <code>version</code> key of the configuration itself.</li>
     *     <li>The version declared around it, depending on the container type, such as the <code>version</code> of the wrapper in a policy file.</li>
     *     <li>The structure of the configuration is the last fallback and may not be reliable for every version, see {@link #detectVersionFromStructure(JSONObject)}.</li>
     * </ol>
     *
     * @param configuration   the configuration to migrate, it is not modified
     * @param declaredVersion the version declared around the configuration, or <code>null</code> if none is declared
     * @return the migrated copy of the configuration, the source version and the recorded incompatibilities
     * @throws IllegalArgumentException if the source version is unknown, or if the structure mixes keys of different versions while it has to decide the version
     */
    public static Result migrate(JSONObject configuration, String declaredVersion) {
        final String ownVersion = configuration.optString("version", null);
        final String sourceVersion;
        if (StringUtils.isNotEmpty(ownVersion)) {
            sourceVersion = ownVersion;
        } else if (StringUtils.isNotEmpty(declaredVersion)) {
            sourceVersion = declaredVersion;
        } else {
            sourceVersion = detectVersionFromStructure(configuration);
        }
        final Result result = new Result(sourceVersion);

        JSONObject current = new JSONObject(configuration.toString());
        String currentVersion = result.sourceVersion;

        if (VERSION_1.equals(currentVersion)) {
            current = upgradeV1ToV2(current, result.incompatibilities);
            currentVersion = VERSION_2;
        }

        if (!CentralSecurityPolicyConfiguration.LATEST_VERSION.equals(currentVersion)) {
            throw new IllegalArgumentException("Unknown security policy version [" + result.sourceVersion + "], latest version is [" + CentralSecurityPolicyConfiguration.LATEST_VERSION + "]");
        }

        result.configuration = current;
        return result;
    }

    public static String detectVersionFromStructure(JSONObject configuration) {
        final boolean hasV1Keys = configuration.keySet().stream().anyMatch(V1_KEYS::contains);
        final boolean hasV2Keys = configuration.keySet().stream().anyMatch(V2_KEYS::contains);

        if (hasV1Keys && hasV2Keys) {
            throw new IllegalArgumentException("Security policy mixes version " + VERSION_1 + " keys and version " + V2_KEYS + " nodes: " + configuration.keySet());
        }

        return hasV1Keys ? VERSION_1 : CentralSecurityPolicyConfiguration.LATEST_VERSION;
    }

    // SECTION: version 1 to 2

    private final static Set<String> V1_KEYS = new HashSet<>(Arrays.asList(
            "initialCvssSelector", "baseCvssSelector",
            "contextCvssSelector", "effectiveCvssSelector",
            "cvssVersionSelectionPolicy", "cvssSeverityRanges",
            "epssSeverityRanges",
            "priorityScoreConfiguration", "priorityScoreSeverityRanges",
            "exploitability", "exploitabilitySeverityRanges",
            "insignificantThreshold", "assessmentReviewPeriod", "sourceAssessmentContextPattern",
            "includeScoreThreshold",
            "includeVulnerabilitiesWithAssessmentStatus",
            "includeVulnerabilitiesWithAdvisoryProviders",
            "includeVulnerabilitiesWithAdvisoryReviewStatus",
            "includeAdvisoryProviders", "includeAdvisoryTypes",
            "vulnerabilityStatusDisplayMapperName",
            "vulnerabilityRepresentationProviderPriority",
            "generateOverviewTablesForAdvisories"
    ));

    /**
     * Brings a policy configuration from the flat version 1 shape to the version 2 tree of <code>scoring</code>, <code>assessment</code>, <code>enrichment</code>, <code>filter</code> and <code>report</code>.<br>
     * Every version 1 key is moved to its version 2 path, filter values are converted to the version 2 criterion format.
     * An explicit <code>null</code> is moved to the new path as well, so that it still resets the field when configurations are merged.
     * Keys without a version 2 equivalent are dropped and recorded as incompatibilities.
     *
     * @param v1                the policy configuration, already confirmed to be exactly version 1 shaped
     * @param incompatibilities the list to record values to that could not be carried over
     * @return a new object in the version 2 shape
     */
    private static JSONObject upgradeV1ToV2(JSONObject v1, List<String> incompatibilities) {
        final JSONObject v2 = new JSONObject();

        for (String key : v1.keySet()) {
            final Object value = v1.get(key);

            // @formatter:off
            switch (key) {
                case "initialCvssSelector", "baseCvssSelector" -> putValueAtDotSeparatedPath(v2, "scoring.cvss.initialSelector", value);
                case "contextCvssSelector", "effectiveCvssSelector" -> putValueAtDotSeparatedPath(v2, "scoring.cvss.contextSelector", value);
                case "cvssVersionSelectionPolicy" -> putValueAtDotSeparatedPath(v2, "scoring.cvss.versionSelectionPolicy", value);
                case "cvssSeverityRanges" -> putValueAtDotSeparatedPath(v2, "scoring.cvss.severityRanges", value);
                case "epssSeverityRanges" -> putValueAtDotSeparatedPath(v2, "scoring.epss.severityRanges", value);
                case "priorityScoreConfiguration" -> putValueAtDotSeparatedPath(v2, "scoring.priority.contributors", value);
                case "priorityScoreSeverityRanges" -> putValueAtDotSeparatedPath(v2, "scoring.priority.severityRanges", value);
                case "exploitability" -> putValueAtDotSeparatedPath(v2, "scoring.exploitability.labels", value);
                case "exploitabilitySeverityRanges" -> putValueAtDotSeparatedPath(v2, "scoring.exploitability.severityRanges", value);

                case "insignificantThreshold" -> putValueAtDotSeparatedPath(v2, "assessment.insignificantThreshold", value);
                case "assessmentReviewPeriod" -> putValueAtDotSeparatedPath(v2, "assessment.reviewPeriod", value);
                case "sourceAssessmentContextPattern" -> putValueAtDotSeparatedPath(v2, "assessment.sourceContextPattern", value);

                case "includeScoreThreshold" -> putValueAtDotSeparatedPath(v2, "filter.vulnerability.cvssScore", convertV1IncludeScoreThresholdToV2CvssScoreCriterion(key, value, incompatibilities));
                case "includeVulnerabilitiesWithAssessmentStatus" -> putValueAtDotSeparatedPath(v2, "filter.vulnerability.assessmentStatus", convertV1ListFilterToV2Criterion(key, value, CspMigration::isV1AllOrAnyKeyword, incompatibilities));
                case "includeVulnerabilitiesWithAdvisoryReviewStatus" -> putValueAtDotSeparatedPath(v2, "filter.vulnerability.advisory.reviewStatus", convertV1ListFilterToV2Criterion(key, value, CspMigration::isV1AllOrAnyKeyword, incompatibilities));
                case "includeVulnerabilitiesWithAdvisoryProviders" -> putValueAtDotSeparatedPath(v2, "filter.vulnerability.advisory.providers", convertV1ListFilterToV2Criterion(key, value, CspMigration::isV1FullWildcardContentRef, incompatibilities));
                case "includeAdvisoryProviders" -> {
                    final Object providers = retainV1ContentRefEntries(value);
                    putValueAtDotSeparatedPath(v2, "enrichment.advisory.providers", convertV1WildcardSelectionToV2(providers, CspMigration::isV1FullWildcardContentRef));
                    putValueAtDotSeparatedPath(v2, "filter.advisory.providers", convertV1ListFilterToV2Criterion(key, providers, CspMigration::isV1FullWildcardContentRef, new JSONArray().put(new JSONObject().put("src", V2_NO_MATCH_VALUE).put("impl", V2_NO_MATCH_VALUE)), incompatibilities));
                }
                case "includeAdvisoryTypes" -> {
                    putValueAtDotSeparatedPath(v2, "enrichment.advisory.types", convertV1ListFilterToV2Criterion(key, value, CspMigration::isV1AllOrAnyKeyword, incompatibilities));
                    putValueAtDotSeparatedPath(v2, "filter.advisory.types", convertV1ListFilterToV2Criterion(key, value, CspMigration::isV1AllOrAnyKeyword, new JSONArray().put(V2_NO_MATCH_VALUE), incompatibilities));
                }

                case "vulnerabilityStatusDisplayMapperName" -> putValueAtDotSeparatedPath(v2, "report.vulnerabilityStatusMapper", value);
                case "vulnerabilityRepresentationProviderPriority" -> putValueAtDotSeparatedPath(v2, "report.vulnerabilityRepresentationProviderPriority", value);
                case "generateOverviewTablesForAdvisories" -> putValueAtDotSeparatedPath(v2, "report.overviewTablesForAdvisories", value);

                case "version" -> v2.put(key, VERSION_2);
                case "jsonSchemaValidationErrorsHandling", "$type", "id", "active" -> v2.put(key, value);

                default -> incompatibilities.add("Unknown key [" + key + "] has no equivalent in version " + VERSION_2 + " and is dropped");
            }
            // @formatter:on
        }

        return v2;
    }

    /**
     * Converts the version 1 <code>includeScoreThreshold</code> number into the version 2 <code>filter.vulnerability.cvssScore</code> criterion.<br>
     * <code>-1.0</code> and {@link Double#MIN_VALUE} disabled the threshold in version 1 and become <code>[]</code>, any other value <code>x</code> becomes <code>[{"min": x}]</code>.
     *
     * @param v1Key             the version 1 key, used in recorded incompatibilities
     * @param v1Value           the version 1 value, a number, a numeric string or <code>null</code>
     * @param incompatibilities the list to record a value to that is not a number
     * @return the version 2 criterion array, <code>null</code> as {@link JSONObject#NULL} if the version 1 value was <code>null</code>, or <code>null</code> if the value is dropped
     */
    private static Object convertV1IncludeScoreThresholdToV2CvssScoreCriterion(String v1Key, Object v1Value, List<String> incompatibilities) {
        if (JSONObject.NULL.equals(v1Value)) {
            return JSONObject.NULL;
        }

        final double threshold;
        if (v1Value instanceof Number number) {
            threshold = number.doubleValue();
        } else {
            try {
                threshold = Double.parseDouble(String.valueOf(v1Value));
            } catch (NumberFormatException e) {
                incompatibilities.add("Key [" + v1Key + "] must be a number, value [" + v1Value + "] is dropped");
                return null;
            }
        }

        if (threshold == -1.0 || threshold == Double.MIN_VALUE) {
            return new JSONArray();
        }
        return new JSONArray().put(new JSONObject().put("min", threshold));
    }

    /**
     * Converts a version 1 list filter into a version 2 criterion array.<br>
     * In version 1, an empty list and a list containing a "no filter" entry both meant that nothing is filtered at the report sites, both become <code>[]</code>.
     * Any other list is taken over unchanged, its entries are valid version 2 entries.
     *
     * @param v1Key             the version 1 key, used in recorded incompatibilities
     * @param v1Value           the version 1 value, a JSON array, a string containing a JSON array or <code>null</code>
     * @param isV1NoFilterEntry decides whether an entry meant "no filter" for this key in version 1
     * @param incompatibilities the list to record a value to that is not a JSON array
     * @return the version 2 criterion array, <code>null</code> as {@link JSONObject#NULL} if the version 1 value was <code>null</code>, or <code>null</code> if the value is incompatible and was dropped
     */
    private static Object convertV1ListFilterToV2Criterion(String v1Key, Object v1Value, Predicate<Object> isV1NoFilterEntry, List<String> incompatibilities) {
        return convertV1ListFilterToV2Criterion(v1Key, v1Value, isV1NoFilterEntry, new JSONArray(), incompatibilities);
    }

    /**
     * Converts a version 1 list filter into a version 2 criterion array, with an explicit result for an empty list.<br>
     * Where version 1 hid everything for an empty list, the version 2 criterion for it must be one that matches nothing, as an empty version 2 criterion is inactive.
     *
     * @param v1Key             the version 1 key, used in recorded incompatibilities
     * @param v1Value           the version 1 value, a JSON array, a string containing a JSON array or <code>null</code>
     * @param isV1NoFilterEntry decides whether an entry meant "no filter" for this key in version 1
     * @param emptyListResult   the version 2 criterion array an empty version 1 list is converted to
     * @param incompatibilities the list to record a value to that is not a JSON array
     * @return the version 2 criterion array, <code>null</code> as {@link JSONObject#NULL} if the version 1 value was <code>null</code>, or <code>null</code> if the value is incompatible and was dropped
     */
    private static Object convertV1ListFilterToV2Criterion(String v1Key, Object v1Value, Predicate<Object> isV1NoFilterEntry, JSONArray emptyListResult, List<String> incompatibilities) {
        if (JSONObject.NULL.equals(v1Value)) {
            return JSONObject.NULL;
        }

        final JSONArray entries;
        try {
            entries = v1Value instanceof JSONArray array ? array : new JSONArray(String.valueOf(v1Value));
        } catch (Exception e) {
            incompatibilities.add("Key [" + v1Key + "] must be a JSON array, value [" + v1Value + "] is dropped");
            return null;
        }

        if (entries.isEmpty()) {
            return emptyListResult;
        }

        for (int i = 0; i < entries.length(); i++) {
            if (isV1NoFilterEntry.test(entries.get(i))) {
                return new JSONArray();
            }
        }
        return entries;
    }

    /**
     * Converts a version 1 list that selects entries into a version 2 selection.<br>
     * Unlike a version 2 filter criterion, an empty selection selects nothing, so a list containing an entry that meant "everything" becomes <code>["*"]</code>.
     * Any other list is taken over unchanged.
     *
     * @param v1Value         the version 1 value, usually a JSON array
     * @param isV1AllEntry    decides whether an entry meant "everything" in version 1
     * @return the version 2 selection, or the value unchanged if it is not a JSON array or contains no such entry
     */
    private static Object convertV1WildcardSelectionToV2(Object v1Value, Predicate<Object> isV1AllEntry) {
        if (v1Value instanceof JSONArray entries) {
            for (int i = 0; i < entries.length(); i++) {
                if (isV1AllEntry.test(entries.get(i))) {
                    return new JSONArray().put(FilterCriterion.WILDCARD);
                }
            }
        }
        return v1Value;
    }

    /**
     * Keeps only the object entries of a version 1 provider list, as version 1 ignored every entry that was not a <code>ContentRef</code> object.
     *
     * @param v1Value the version 1 value, a JSON array, a string containing a JSON array or <code>null</code>
     * @return the object entries as a JSON array, or the value unchanged if it is <code>null</code> or not a JSON array
     */
    private static Object retainV1ContentRefEntries(Object v1Value) {
        if (JSONObject.NULL.equals(v1Value)) {
            return v1Value;
        }

        final JSONArray entries;
        try {
            entries = v1Value instanceof JSONArray array ? array : new JSONArray(String.valueOf(v1Value));
        } catch (Exception e) {
            return v1Value;
        }

        final JSONArray objectEntries = new JSONArray();
        for (int i = 0; i < entries.length(); i++) {
            if (entries.get(i) instanceof JSONObject) {
                objectEntries.put(entries.get(i));
            }
        }
        return objectEntries;
    }

    /**
     * Version 1 string list filters used <code>all</code> or <code>any</code> as "no filter".
     *
     * @param entry an entry of a version 1 string list filter
     * @return whether the entry is <code>all</code> or <code>any</code>, ignoring case
     */
    private static boolean isV1AllOrAnyKeyword(Object entry) {
        return entry instanceof String string && (string.equalsIgnoreCase("all") || string.equalsIgnoreCase("any"));
    }

    /**
     * Version 1 provider filters used a <code>ContentRef</code> with a wildcard or missing source name and implementation as "no filter".
     * Key detection is synchronized with <code>ContentRef</code>.
     *
     * @param entry an entry of a version 1 provider filter
     * @return whether the entry is a <code>ContentRef</code> object matching every provider (<code>name</code> and <code>implementation</code> are <code>null</code>, <code>*</code>, <code>all</code> or <code>any</code>, the latter two ignoring case)
     */
    private static boolean isV1FullWildcardContentRef(Object entry) {
        if (!(entry instanceof JSONObject ref)) {
            return false;
        }

        final String name = ObjectUtils.firstNonNull(
                ref.optString("src", null),
                ref.optString("source", null),
                ref.has("implementation") ? ref.optString("name", null) : null);
        final String implementation = ObjectUtils.firstNonNull(
                ref.optString("impl", null),
                ref.optString("implementation", null),
                ref.optString("sourceImplementation", null));

        return isV1WildcardOrMissing(name) && isV1WildcardOrMissing(implementation);
    }

    private static boolean isV1WildcardOrMissing(String value) {
        return value == null || "*".equals(value) || isV1AllOrAnyKeyword(value);
    }

    // SECTION: utilities

    /**
     * Puts a value into a nested object structure, creating the intermediate objects where missing.
     *
     * @param root             the object to put the value into
     * @param dotSeparatedPath the path of the value, such as <code>scoring.cvss.severityRanges</code>
     * @param value            the value to put, nothing is put if it is <code>null</code>
     */
    private static void putValueAtDotSeparatedPath(JSONObject root, String dotSeparatedPath, Object value) {
        if (value == null) {
            return;
        }

        final String[] segments = dotSeparatedPath.split("\\.");
        JSONObject current = root;
        for (int i = 0; i < segments.length - 1; i++) {
            if (!(current.opt(segments[i]) instanceof JSONObject)) {
                current.put(segments[i], new JSONObject());
            }
            current = current.getJSONObject(segments[i]);
        }
        current.put(segments[segments.length - 1], value);
    }

    @Getter
    @RequiredArgsConstructor
    public static class Result {
        private JSONObject configuration;
        private final String sourceVersion;
        private final List<String> incompatibilities = new ArrayList<>();

        public boolean hasIncompatibilities() {
            return !this.incompatibilities.isEmpty();
        }
    }

    private final static Set<String> V2_KEYS = new HashSet<>(Arrays.asList(
            "scoring", "assessment", "enrichment", "filter", "report"
    ));
}
