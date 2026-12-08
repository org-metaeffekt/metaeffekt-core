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

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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

    private static final Map<DocumentPartType, Map<String, String>> BASE_DEFAULTS;
    private static final Map<DocumentPartType, Map<String, PartPreset>> PRESETS;
    private static final Map<DocumentPartType, Set<String>> PART_SCOPED_PARAM_KEYS;
    private static final Map<String, DocumentPartType> PARAM_KEY_TO_PART_TYPE;

    static {
        Map<DocumentPartType, Map<String, String>> baseDefaults = new EnumMap<>(DocumentPartType.class);
        baseDefaults.put(DocumentPartType.CONTEXT, contextParams(
                "document.context.intro.default",
                false, false, false, false, false, false
        ));
        baseDefaults.put(DocumentPartType.PURPOSE, purposeParams(
                "document.purpose.intro.default",
                false, false, false
        ));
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
        presets.put(DocumentPartType.CONTEXT, Collections.unmodifiableMap(contextPresets));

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
        presets.put(DocumentPartType.PURPOSE, Collections.unmodifiableMap(purposePresets));

        PRESETS = Collections.unmodifiableMap(presets);

        Map<DocumentPartType, Set<String>> partScopedKeys = new EnumMap<>(DocumentPartType.class);
        Set<String> contextKeys = new LinkedHashSet<>();
        contextKeys.add(CONTEXT_INTRO);
        contextKeys.add(CONTEXT_INTRO_KEY);
        contextKeys.add(CONTEXT_METRICS_EPSS_ENABLED);
        contextKeys.add(CONTEXT_REMEDIATION_ENABLED);
        contextKeys.add(CONTEXT_ASSESSMENT_STATUS_ENABLED);
        contextKeys.add(CONTEXT_PRIORITIZATION_ENABLED);
        contextKeys.add(CONTEXT_EXPLOITABILITY_ENABLED);
        contextKeys.add(CONTEXT_THRESHOLD_ENABLED);
        partScopedKeys.put(DocumentPartType.CONTEXT, Collections.unmodifiableSet(contextKeys));

        Set<String> purposeKeys = new LinkedHashSet<>();
        purposeKeys.add(PURPOSE_INTRO);
        purposeKeys.add(PURPOSE_INTRO_KEY);
        purposeKeys.add(PURPOSE_SUBCOMPONENT_ENABLED);
        purposeKeys.add(PURPOSE_QUERY_PERIOD_ENABLED);
        purposeKeys.add(PURPOSE_EXTERNAL_DATA_ENABLED);
        partScopedKeys.put(DocumentPartType.PURPOSE, Collections.unmodifiableSet(purposeKeys));

        PART_SCOPED_PARAM_KEYS = Collections.unmodifiableMap(partScopedKeys);

        Map<String, DocumentPartType> reverseMap = new LinkedHashMap<>();
        for (Map.Entry<DocumentPartType, Set<String>> entry : partScopedKeys.entrySet()) {
            for (String key : entry.getValue()) {
                reverseMap.put(key, entry.getKey());
            }
        }
        PARAM_KEY_TO_PART_TYPE = Collections.unmodifiableMap(reverseMap);
    }

    private PartPresetRegistry() {
    }

    private static void registerPreset(Map<String, PartPreset> target, String name, Map<String, String> params) {
        target.put(name, new PartPreset(name, params));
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
     * Validates that none of the part-scoped parameters (e.g. CONTEXT/PURPOSE toggles and intro overrides)
     * are set at document level.
     *
     * @throws IllegalStateException if a part-scoped parameter key is found in {@code documentParams}
     */
    public static void validateDocumentLevelParams(Map<String, String> documentParams) {
        if (documentParams == null || documentParams.isEmpty()) {
            return;
        }
        for (String key : documentParams.keySet()) {
            DocumentPartType ownerType = PARAM_KEY_TO_PART_TYPE.get(key);
            if (ownerType != null) {
                throw new IllegalStateException("Parameter '" + key + "' is scoped to part type '" + ownerType
                        + "' and must not be configured at document level. Set it on the part's params instead.");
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
