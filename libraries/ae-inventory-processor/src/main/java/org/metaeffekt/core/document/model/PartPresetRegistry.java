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
package org.metaeffekt.core.document.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Central registry of base defaults, named presets, and part-scoped parameter keys per {@link DocumentPartType}.
 */
public final class PartPresetRegistry {

    public static final String PRESET_VULNERABILITY = "vulnerability";
    public static final String PRESET_EXPLOITABILITY = "exploitability";
    public static final String PRESET_SUMMARY = "summary";
    public static final String PRESET_PERIODIC = "periodic";
    public static final String PRESET_PERIODIC_OVERALL = "periodic-overall";
    public static final String PRESET_STANDARD = "standard";
    public static final String PRESET_COMPLETE = "complete";

    // CONTEXT part-scoped parameter keys
    public static final String CONTEXT_INTRO = "document.context.intro";
    public static final String CONTEXT_INTRO_KEY = "document.context.intro.key";
    public static final String CONTEXT_METRICS_EPSS_ENABLED = "document.context.metrics.epss.enabled";
    public static final String CONTEXT_REMEDIATION_ENABLED = "document.context.remediation.enabled";
    public static final String CONTEXT_ASSESSMENT_STATUS_ENABLED = "document.context.assessment.status.enabled";
    public static final String CONTEXT_PRIORITIZATION_ENABLED = "document.context.prioritization.enabled";
    public static final String CONTEXT_EXPLOITABILITY_ENABLED = "document.context.exploitability.enabled";
    public static final String CONTEXT_THRESHOLD_ENABLED = "document.context.threshold.enabled";

    // PURPOSE part-scoped parameter keys
    public static final String PURPOSE_INTRO = "document.purpose.intro";
    public static final String PURPOSE_INTRO_KEY = "document.purpose.intro.key";
    public static final String PURPOSE_SUBCOMPONENT_ENABLED = "document.purpose.subcomponent.enabled";
    public static final String PURPOSE_QUERY_PERIOD_ENABLED = "document.purpose.query.period.enabled";
    public static final String PURPOSE_EXTERNAL_DATA_ENABLED = "document.purpose.external.data.enabled";

    // VULNERABILITY_STATISTICS_REPORT part-scoped parameter keys
    public static final String VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED = "vulnerability-overview.charts-intro.enabled";
    public static final String VULNERABILITY_OVERVIEW_CHARTS_ENABLED = "vulnerability-overview.charts.enabled";
    public static final String VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED = "vulnerability-overview.charts-based-on.enabled";
    public static final String VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED = "vulnerability-overview.derived-info.enabled";
    public static final String VULNERABILITY_OVERVIEW_TABLES_ENABLED = "vulnerability-overview.tables.enabled";

    public static final String VULNERABILITY_OVERVIEW_TITLE = "vulnerability-overview.title";
    public static final String VULNERABILITY_OVERVIEW_TITLE_KEY = "vulnerability-overview.title.key";
    public static final String VULNERABILITY_OVERVIEW_NONE_TEXT = "vulnerability-overview.none.text";
    public static final String VULNERABILITY_OVERVIEW_NONE_TEXT_KEY = "vulnerability-overview.none.text.key";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO = "vulnerability-overview.initial.charts-intro";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO_KEY = "vulnerability-overview.initial.charts-intro.key";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_CHARTS_BASED_ON = "vulnerability-overview.initial.charts-based-on";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_CHARTS_BASED_ON_KEY = "vulnerability-overview.initial.charts-based-on.key";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_DERIVED_INFO = "vulnerability-overview.initial.derived-info";
    public static final String VULNERABILITY_OVERVIEW_INITIAL_DERIVED_INFO_KEY = "vulnerability-overview.initial.derived-info.key";
    public static final String VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO = "vulnerability-overview.report.charts-intro";
    public static final String VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO_KEY = "vulnerability-overview.report.charts-intro.key";
    public static final String VULNERABILITY_OVERVIEW_REPORT_CHARTS_BASED_ON = "vulnerability-overview.report.charts-based-on";
    public static final String VULNERABILITY_OVERVIEW_REPORT_CHARTS_BASED_ON_KEY = "vulnerability-overview.report.charts-based-on.key";
    public static final String VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO = "vulnerability-overview.report.derived-info";
    public static final String VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY = "vulnerability-overview.report.derived-info.key";
    public static final String VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS = "vulnerability-overview.report.derived-status";
    public static final String VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS_KEY = "vulnerability-overview.report.derived-status.key";

    // Shared part-level chapter title/body override parameter keys
    public static final String CHAPTER_TITLE = "chapter.title";
    public static final String CHAPTER_BODY = "chapter.body";

    // NOTICE parameter keys
    public static final String NOTICE_PRIORITIZATION_ENABLED = "document.notice.prioritization.enabled";

    // CUSTOM_CONTENT part-scoped parameter keys
    public static final String CUSTOM_CONTENT_FILES = "files";

    // Disallowed / obsolete language parameter keys (language is only supported as the document-level field)
    public static final String DOCUMENT_LANGUAGE = "language";
    public static final String OBSOLETE_REPORT_LANGUAGE = "reportLanguage";

    private static final Map<DocumentPartType, Map<String, String>> BASE_DEFAULTS;
    private static final Map<DocumentPartType, Map<String, PartPreset>> PRESETS;
    private static final Map<DocumentPartType, Set<String>> PART_SCOPED_PARAM_KEYS;
    private static final Map<String, Set<DocumentPartType>> PARAM_KEY_TO_PART_TYPES;

    static {
        Map<DocumentPartType, Map<String, String>> baseDefaults = new EnumMap<>(DocumentPartType.class);
        baseDefaults.put(DocumentPartType.CONTEXT_1_0, contextParams(
                "document.context.intro.default",
                false, false, false, false, false, false
        ));
        baseDefaults.put(DocumentPartType.PURPOSE_1_0, purposeParams(
                "document.purpose.intro.default",
                false, false, false
        ));
        baseDefaults.put(DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, vulnerabilityStatisticsParams(
                "default", true,
                true, true, true, true, true
        ));
        baseDefaults.put(DocumentPartType.NOTICE_1_0, noticeParams(true));
        BASE_DEFAULTS = Collections.unmodifiableMap(baseDefaults);

        Map<DocumentPartType, Map<String, PartPreset>> presets = new EnumMap<>(DocumentPartType.class);

        Map<String, PartPreset> contextPresets = new LinkedHashMap<>();
        registerPreset(contextPresets, PRESET_VULNERABILITY, contextParams(
                "document.context.intro.vulnerability",
                true, true, true, true, false, true
        ));
        registerPreset(contextPresets, PRESET_EXPLOITABILITY, contextParams(
                "document.context.intro.exploitability",
                true, true, false, true, true, false
        ));
        registerPreset(contextPresets, PRESET_SUMMARY, contextParams(
                "document.context.intro.summary",
                false, false, true, false, false, false
        ));
        registerPreset(contextPresets, PRESET_PERIODIC, contextParams(
                "document.context.intro.periodic",
                true, true, true, true, false, true
        ));
        presets.put(DocumentPartType.CONTEXT_1_0, Collections.unmodifiableMap(contextPresets));

        Map<String, PartPreset> purposePresets = new LinkedHashMap<>();
        registerPreset(purposePresets, PRESET_VULNERABILITY, purposeParams(
                "document.purpose.intro.vulnerability",
                true, false, true
        ));
        registerPreset(purposePresets, PRESET_EXPLOITABILITY, purposeParams(
                "document.purpose.intro.exploitability",
                true, false, true
        ));
        registerPreset(purposePresets, PRESET_SUMMARY, purposeParams(
                "document.purpose.intro.summary",
                false, false, false
        ));
        registerPreset(purposePresets, PRESET_PERIODIC, purposeParams(
                "document.purpose.intro.periodic",
                false, true, true
        ));
        presets.put(DocumentPartType.PURPOSE_1_0, Collections.unmodifiableMap(purposePresets));

        Map<String, PartPreset> statisticsPresets = new LinkedHashMap<>();
        registerPreset(statisticsPresets, PRESET_VULNERABILITY, vulnerabilityStatisticsParams(
                PRESET_VULNERABILITY, false,
                true, true, true, true, true
        ));
        registerPreset(statisticsPresets, PRESET_SUMMARY, vulnerabilityStatisticsParams(
                PRESET_SUMMARY, false,
                true, true, true, true, true
        ));
        registerPreset(statisticsPresets, PRESET_PERIODIC, vulnerabilityStatisticsParams(
                PRESET_PERIODIC, false,
                true, true, false, false, true
        ));
        registerPreset(statisticsPresets, PRESET_PERIODIC_OVERALL, vulnerabilityStatisticsParams(
                PRESET_PERIODIC_OVERALL, false,
                true, true, false, false, true
        ));
        presets.put(DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.unmodifiableMap(statisticsPresets));

        Map<String, PartPreset> annexPresets = new LinkedHashMap<>();
        List<BookMapTopicNode> annexCompleteTopics = annexCompleteTopics();
        registerTopicPreset(annexPresets, PRESET_STANDARD, annexCompleteTopics);
        registerTopicPreset(annexPresets, PRESET_COMPLETE, annexCompleteTopics);
        presets.put(DocumentPartType.ANNEX_1_0, Collections.unmodifiableMap(annexPresets));

        Map<String, PartPreset> initialLicensePresets = new LinkedHashMap<>();
        registerTopicPreset(initialLicensePresets, PRESET_COMPLETE, Arrays.asList(
                BookMapTopicNode.chapter("tpc_asset-report.dita"),
                BookMapTopicNode.chapter("tpc_asset-licenses.dita"),
                BookMapTopicNode.conditionalTopicref("tpc_asset-no-license.dita", "ae.inventory.components.no.license-switch")
        ));
        presets.put(DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0, Collections.unmodifiableMap(initialLicensePresets));

        Map<String, PartPreset> licenseDocPresets = new LinkedHashMap<>();
        registerTopicPreset(licenseDocPresets, PRESET_COMPLETE, licenseDocumentationCompleteTopics());
        presets.put(DocumentPartType.LICENSE_DOCUMENTATION_1_0, Collections.unmodifiableMap(licenseDocPresets));

        Map<String, PartPreset> vulnerabilityReportPresets = new LinkedHashMap<>();
        registerTopicPreset(vulnerabilityReportPresets, PRESET_STANDARD, Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-vulnerability-header.dita",
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-report.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-details.dita")
                )
        ));
        registerTopicPreset(vulnerabilityReportPresets, PRESET_COMPLETE, Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-vulnerability-header.dita",
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-report.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-assets.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-components.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-details.dita")
                )
        ));
        presets.put(DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.unmodifiableMap(vulnerabilityReportPresets));

        Map<String, PartPreset> exploitabilityReportPresets = new LinkedHashMap<>();
        registerTopicPreset(exploitabilityReportPresets, PRESET_STANDARD, Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-vulnerability-header.dita",
                        BookMapTopicNode.topicref("tpc_inventory-exploitability-report.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-details.dita")
                )
        ));
        registerTopicPreset(exploitabilityReportPresets, PRESET_COMPLETE, Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-vulnerability-header.dita",
                        BookMapTopicNode.topicref("tpc_inventory-exploitability-report.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-assets.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-components.dita"),
                        BookMapTopicNode.topicref("tpc_inventory-vulnerability-details.dita")
                )
        ));
        presets.put(DocumentPartType.EXPLOITABILITY_REPORT_1_0, Collections.unmodifiableMap(exploitabilityReportPresets));

        Map<String, PartPreset> vulnerabilitySummaryReportPresets = new LinkedHashMap<>();
        registerTopicPreset(vulnerabilitySummaryReportPresets, PRESET_STANDARD, Collections.singletonList(
                BookMapTopicNode.chapterWrapper(
                        BookMapTopicNode.topicref("tpc_asset-assessment-overview-unmodified.dita"),
                        BookMapTopicNode.topicref("tpc_asset-assessment-overview-modified.dita")
                )
        ));
        registerTopicPreset(vulnerabilitySummaryReportPresets, PRESET_COMPLETE, Collections.singletonList(
                BookMapTopicNode.chapterWrapper(
                        BookMapTopicNode.topicref("tpc_asset-assessment-overview-modified.dita"),
                        BookMapTopicNode.topicref("tpc_asset-assessment-overview-unmodified.dita")
                )
        ));
        presets.put(DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0, Collections.unmodifiableMap(vulnerabilitySummaryReportPresets));

        Map<String, PartPreset> noticePresets = new LinkedHashMap<>();
        registerPreset(noticePresets, PRESET_VULNERABILITY, noticeParams(true));
        registerPreset(noticePresets, PRESET_EXPLOITABILITY, noticeParams(true));
        registerPreset(noticePresets, PRESET_SUMMARY, noticeParams(false));
        registerPreset(noticePresets, PRESET_PERIODIC, noticeParams(true));
        presets.put(DocumentPartType.NOTICE_1_0, Collections.unmodifiableMap(noticePresets));

        PRESETS = Collections.unmodifiableMap(presets);

        Map<DocumentPartType, Set<String>> partScopedKeys = new EnumMap<>(DocumentPartType.class);
        Set<String> contextKeys = new LinkedHashSet<>();
        contextKeys.add(CHAPTER_TITLE);
        contextKeys.add(CONTEXT_INTRO);
        contextKeys.add(CONTEXT_INTRO_KEY);
        contextKeys.add(CONTEXT_METRICS_EPSS_ENABLED);
        contextKeys.add(CONTEXT_REMEDIATION_ENABLED);
        contextKeys.add(CONTEXT_ASSESSMENT_STATUS_ENABLED);
        contextKeys.add(CONTEXT_PRIORITIZATION_ENABLED);
        contextKeys.add(CONTEXT_EXPLOITABILITY_ENABLED);
        contextKeys.add(CONTEXT_THRESHOLD_ENABLED);
        partScopedKeys.put(DocumentPartType.CONTEXT_1_0, Collections.unmodifiableSet(contextKeys));

        Set<String> purposeKeys = new LinkedHashSet<>();
        purposeKeys.add(CHAPTER_TITLE);
        purposeKeys.add(PURPOSE_INTRO);
        purposeKeys.add(PURPOSE_INTRO_KEY);
        purposeKeys.add(PURPOSE_SUBCOMPONENT_ENABLED);
        purposeKeys.add(PURPOSE_QUERY_PERIOD_ENABLED);
        purposeKeys.add(PURPOSE_EXTERNAL_DATA_ENABLED);
        partScopedKeys.put(DocumentPartType.PURPOSE_1_0, Collections.unmodifiableSet(purposeKeys));

        Set<String> annexAndLicenseKeys = Collections.unmodifiableSet(new LinkedHashSet<>(Collections.singletonList(CHAPTER_TITLE)));
        partScopedKeys.put(DocumentPartType.ANNEX_1_0, annexAndLicenseKeys);
        partScopedKeys.put(DocumentPartType.LICENSE_DOCUMENTATION_1_0, annexAndLicenseKeys);

        Set<String> statisticsKeys = new LinkedHashSet<>();
        statisticsKeys.add(CHAPTER_TITLE);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_CHARTS_ENABLED);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_TABLES_ENABLED);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_TITLE);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_TITLE_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_NONE_TEXT);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_NONE_TEXT_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_BASED_ON);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_BASED_ON_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_DERIVED_INFO);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_INITIAL_DERIVED_INFO_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_CHARTS_BASED_ON);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_CHARTS_BASED_ON_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS);
        statisticsKeys.add(VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS_KEY);
        partScopedKeys.put(DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.unmodifiableSet(statisticsKeys));

        Set<String> exploitabilityStatisticsKeys = Collections.unmodifiableSet(new LinkedHashSet<>(Collections.singletonList(CHAPTER_TITLE)));
        partScopedKeys.put(DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0, exploitabilityStatisticsKeys);

        Set<String> chapterHeaderKeys = new LinkedHashSet<>();
        chapterHeaderKeys.add(CHAPTER_TITLE);
        chapterHeaderKeys.add(CHAPTER_BODY);
        Set<String> immutableHeaderKeys = Collections.unmodifiableSet(chapterHeaderKeys);
        partScopedKeys.put(DocumentPartType.VULNERABILITY_REPORT_1_0, immutableHeaderKeys);
        partScopedKeys.put(DocumentPartType.EXPLOITABILITY_REPORT_1_0, immutableHeaderKeys);

        Set<String> customContentKeys = new LinkedHashSet<>();
        customContentKeys.add(CUSTOM_CONTENT_FILES);
        partScopedKeys.put(DocumentPartType.CUSTOM_CONTENT_1_0, Collections.unmodifiableSet(customContentKeys));

        Set<String> noticeKeys = new LinkedHashSet<>();
        noticeKeys.add(NOTICE_PRIORITIZATION_ENABLED);
        partScopedKeys.put(DocumentPartType.NOTICE_1_0, Collections.unmodifiableSet(noticeKeys));

        PART_SCOPED_PARAM_KEYS = Collections.unmodifiableMap(partScopedKeys);

        Map<String, Set<DocumentPartType>> reverseMap = new LinkedHashMap<>();
        for (Map.Entry<DocumentPartType, Set<String>> entry : partScopedKeys.entrySet()) {
            for (String key : entry.getValue()) {
                reverseMap.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(entry.getKey());
            }
        }
        Map<String, Set<DocumentPartType>> immutableReverseMap = new LinkedHashMap<>();
        for (Map.Entry<String, Set<DocumentPartType>> entry : reverseMap.entrySet()) {
            immutableReverseMap.put(entry.getKey(), Collections.unmodifiableSet(entry.getValue()));
        }
        PARAM_KEY_TO_PART_TYPES = Collections.unmodifiableMap(immutableReverseMap);
    }

    private PartPresetRegistry() {
    }

    private static void registerPreset(Map<String, PartPreset> target, String name, Map<String, String> params) {
        target.put(name, new PartPreset(name, params));
    }

    private static void registerTopicPreset(Map<String, PartPreset> target, String name, List<BookMapTopicNode> bookMapTopics) {
        target.put(name, new PartPreset(name, Collections.emptyMap(), bookMapTopics));
    }

    private static BookMapTopicNode[] effectiveArtifactTypeTopicNodes() {
        return new BookMapTopicNode[] {
                BookMapTopicNode.conditionalTopicref("tpc_inventory-application-report-effective.dita", "ae.inventory.application.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-module-report-effective.dita", "ae.inventory.module.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-webmodule-report-effective.dita", "ae.inventory.web.module.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-package-report-effective.dita", "ae.inventory.package.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-driver-report-effective.dita", "ae.inventory.driver.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-installation-package-report-effective.dita", "ae.inventory.installation.package.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-content-report-effective.dita", "ae.inventory.content.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-appliance-report-effective.dita", "ae.inventory.appliance.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-container-report-effective.dita", "ae.inventory.container.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-device-report-effective.dita", "ae.inventory.device.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-part-report-effective.dita", "ae.inventory.part.effective.switch"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-artifact-report-effective.dita", "ae.inventory.artifact.effective.switch")
        };
    }

    private static BookMapTopicNode[] licensingTopicNodes() {
        return new BookMapTopicNode[] {
                BookMapTopicNode.conditionalTopicref("tpc_inventory-components-no-license.dita", "ae.inventory.components.no.license-switch"),
                BookMapTopicNode.topicref("tpc_inventory-licenses-effective.dita"),
                BookMapTopicNode.topicref("tpc_inventory-license-usage.dita"),
                BookMapTopicNode.conditionalTopicref("tpc_inventory-component-license-details.dita", "ae.inventory.component.license.details.switch")
        };
    }

    private static List<BookMapTopicNode> annexCompleteTopics() {
        return Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-asset.dita",
                        BookMapTopicNode.unwrapOnSingleArtifactTypeTopicref("tpc_inventory-bill-of-materials.dita", effectiveArtifactTypeTopicNodes()),
                        BookMapTopicNode.topicref("tpc_inventory-licensing.dita", licensingTopicNodes())
                )
        );
    }

    private static List<BookMapTopicNode> licenseDocumentationCompleteTopics() {
        return Collections.singletonList(
                BookMapTopicNode.chapter("tpc_inventory-asset.dita",
                        BookMapTopicNode.topicref("tpc_license-overview.dita", licensingTopicNodes()),
                        BookMapTopicNode.topicref("tpc_inventory-bill-of-materials.dita", effectiveArtifactTypeTopicNodes())
                )
        );
    }

    private static Map<String, String> contextParams(
            String introKey,
            boolean epssMetricsEnabled,
            boolean remediationEnabled,
            boolean assessmentStatusEnabled,
            boolean prioritizationEnabled,
            boolean exploitabilityEnabled,
            boolean thresholdEnabled) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put(CONTEXT_INTRO_KEY, introKey);
        params.put(CONTEXT_METRICS_EPSS_ENABLED, String.valueOf(epssMetricsEnabled));
        params.put(CONTEXT_REMEDIATION_ENABLED, String.valueOf(remediationEnabled));
        params.put(CONTEXT_ASSESSMENT_STATUS_ENABLED, String.valueOf(assessmentStatusEnabled));
        params.put(CONTEXT_PRIORITIZATION_ENABLED, String.valueOf(prioritizationEnabled));
        params.put(CONTEXT_EXPLOITABILITY_ENABLED, String.valueOf(exploitabilityEnabled));
        params.put(CONTEXT_THRESHOLD_ENABLED, String.valueOf(thresholdEnabled));
        return Collections.unmodifiableMap(params);
    }

    private static Map<String, String> purposeParams(
            String introKey,
            boolean subcomponentEnabled,
            boolean queryPeriodEnabled,
            boolean externalDataEnabled) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put(PURPOSE_INTRO_KEY, introKey);
        params.put(PURPOSE_SUBCOMPONENT_ENABLED, String.valueOf(subcomponentEnabled));
        params.put(PURPOSE_QUERY_PERIOD_ENABLED, String.valueOf(queryPeriodEnabled));
        params.put(PURPOSE_EXTERNAL_DATA_ENABLED, String.valueOf(externalDataEnabled));
        return Collections.unmodifiableMap(params);
    }

    private static Map<String, String> noticeParams(boolean prioritizationEnabled) {
        return Collections.singletonMap(NOTICE_PRIORITIZATION_ENABLED, String.valueOf(prioritizationEnabled));
    }

    private static Map<String, String> vulnerabilityStatisticsParams(
            String suffix,
            boolean useDefaultSharedKeys,
            boolean chartsIntroEnabled,
            boolean chartsEnabled,
            boolean chartsBasedOnEnabled,
            boolean derivedInfoEnabled,
            boolean tablesEnabled) {
        String sharedSuffix = useDefaultSharedKeys ? ".default" : "";
        Map<String, String> params = new LinkedHashMap<>();
        params.put(VULNERABILITY_OVERVIEW_TITLE_KEY, "vulnerability-overview.title." + suffix);
        params.put(VULNERABILITY_OVERVIEW_NONE_TEXT_KEY, "vulnerability-overview.none.text." + suffix);
        params.put(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO_KEY, "vulnerability-overview.initial.charts-intro." + suffix);
        params.put(VULNERABILITY_OVERVIEW_INITIAL_CHARTS_BASED_ON_KEY, "vulnerability-overview.initial.charts-based-on" + sharedSuffix);
        params.put(VULNERABILITY_OVERVIEW_INITIAL_DERIVED_INFO_KEY, "vulnerability-overview.initial.derived-info" + sharedSuffix);
        params.put(VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO_KEY, "vulnerability-overview.report.charts-intro." + suffix);
        params.put(VULNERABILITY_OVERVIEW_REPORT_CHARTS_BASED_ON_KEY, "vulnerability-overview.report.charts-based-on" + sharedSuffix);
        params.put(VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY, "vulnerability-overview.report.derived-info" + sharedSuffix);
        params.put(VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS_KEY, "vulnerability-overview.report.derived-status." + suffix);
        params.put(VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED, String.valueOf(chartsIntroEnabled));
        params.put(VULNERABILITY_OVERVIEW_CHARTS_ENABLED, String.valueOf(chartsEnabled));
        params.put(VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED, String.valueOf(chartsBasedOnEnabled));
        params.put(VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED, String.valueOf(derivedInfoEnabled));
        params.put(VULNERABILITY_OVERVIEW_TABLES_ENABLED, String.valueOf(tablesEnabled));
        return Collections.unmodifiableMap(params);
    }

    /**
     * Validates that {@code presetName} (if non-null) is supported by {@code partType}.
     *
     * @throws IllegalStateException if the preset is blank, the part type does not support presets, or the preset is unknown
     */
    public static void validatePreset(DocumentPartType partType, String presetName) {
        if (presetName == null) {
            return;
        }
        if (partType == null) {
            throw new IllegalStateException("Part type must be specified when validating a preset.");
        }
        if (presetName.trim().isEmpty()) {
            throw new IllegalStateException("Preset for part type '" + partType + "' must not be empty or blank.");
        }
        Map<String, PartPreset> partPresets = PRESETS.get(partType);
        if (partPresets == null || partPresets.isEmpty()) {
            throw new IllegalStateException("Part type '" + partType + "' does not support presets (got '" + presetName + "').");
        }
        if (!partPresets.containsKey(presetName)) {
            throw new IllegalStateException("Unsupported preset '" + presetName + "' for part type '" + partType
                    + "'. Supported presets: " + partPresets.keySet());
        }
    }

    /**
     * Validates that none of the part-scoped parameters (e.g. CONTEXT/PURPOSE/VULNERABILITY_STATISTICS_REPORT toggles and text overrides)
     * are set at document level.
     *
     * @throws IllegalStateException if a part-scoped parameter key is found in {@code documentParams}
     */
    public static void validateDocumentLevelParams(Map<String, String> documentParams) {
        if (documentParams == null || documentParams.isEmpty()) {
            return;
        }
        for (String key : documentParams.keySet()) {
            if (OBSOLETE_REPORT_LANGUAGE.equals(key)) {
                throw new IllegalStateException("Parameter '" + OBSOLETE_REPORT_LANGUAGE
                        + "' is obsolete and has been removed. Configure the document-level 'language' field instead.");
            }
            if (DOCUMENT_LANGUAGE.equals(key)) {
                throw new IllegalStateException("Parameter '" + DOCUMENT_LANGUAGE
                        + "' must not be configured under 'params'. Configure the document-level 'language' field instead.");
            }
            Set<DocumentPartType> ownerTypes = PARAM_KEY_TO_PART_TYPES.get(key);
            if (ownerTypes != null && !ownerTypes.isEmpty()) {
                String ownerDescription = ownerTypes.size() == 1
                        ? "part type '" + ownerTypes.iterator().next() + "'"
                        : "part types " + ownerTypes;
                throw new IllegalStateException("Parameter '" + key + "' is scoped to " + ownerDescription
                        + " and must not be configured at document level. Set it on the part's params instead.");
            }
        }
    }

    /**
     * Validates that none of the part-scoped parameters configured on {@code partType} belong exclusively
     * to a different {@link DocumentPartType}, and that document-only/obsolete language parameters are not set on parts.
     *
     * @throws IllegalStateException if a disallowed or mis-scoped parameter key is found in {@code partParams}
     */
    public static void validatePartParams(DocumentPartType partType, Map<String, String> partParams) {
        if (partParams == null || partParams.isEmpty()) {
            return;
        }
        for (String key : partParams.keySet()) {
            if (OBSOLETE_REPORT_LANGUAGE.equals(key)) {
                throw new IllegalStateException("Parameter '" + OBSOLETE_REPORT_LANGUAGE
                        + "' is obsolete and not allowed on part level. Configure the document-level 'language' field instead.");
            }
            if (DOCUMENT_LANGUAGE.equals(key)) {
                throw new IllegalStateException("Parameter '" + DOCUMENT_LANGUAGE
                        + "' is not allowed on part level. Configure the document-level 'language' field instead.");
            }
            Set<DocumentPartType> ownerTypes = PARAM_KEY_TO_PART_TYPES.get(key);
            if (ownerTypes != null && !ownerTypes.isEmpty() && !ownerTypes.contains(partType)) {
                String ownerDescription = ownerTypes.size() == 1
                        ? "part type '" + ownerTypes.iterator().next() + "'"
                        : "part types " + ownerTypes;
                throw new IllegalStateException("Parameter '" + key + "' is only allowed for " + ownerDescription
                        + " and must not be configured on part type '" + partType + "'.");
            }
        }
    }

    public static Map<String, String> getBaseDefaults(DocumentPartType partType) {
        if (partType == null) {
            return Collections.emptyMap();
        }
        return BASE_DEFAULTS.getOrDefault(partType, Collections.emptyMap());
    }

    public static PartPreset getPreset(DocumentPartType partType, String presetName) {
        if (presetName == null) {
            return null;
        }
        validatePreset(partType, presetName);
        return PRESETS.get(partType).get(presetName);
    }

    public static Set<String> getSupportedPresets(DocumentPartType partType) {
        if (partType == null) {
            return Collections.emptySet();
        }
        Map<String, PartPreset> partPresets = PRESETS.get(partType);
        return partPresets == null ? Collections.emptySet() : partPresets.keySet();
    }

    public static Set<String> getPartScopedParamKeys(DocumentPartType partType) {
        if (partType == null) {
            return Collections.emptySet();
        }
        return PART_SCOPED_PARAM_KEYS.getOrDefault(partType, Collections.emptySet());
    }
}
