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

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Versioned document part types.
 * <p>
 * Each constant represents a specific {@code major.minor} contract version of a {@link DocumentPartFamily}
 * (e.g., {@link #ANNEX_1_0}). Unversioned names (e.g., {@code "ANNEX"}) are resolved via
 * {@link #resolve(String)} with an automatic {@code 1_0} fallback for backwards compatibility.
 * Non-breaking patches do not bump {@link #version}; instead, they are tracked via {@link #revision}.
 * </p>
 */
@Getter
public enum DocumentPartType {

    // Software distribution annex part for license and license obligation documentation
    ANNEX_1_0(
            DocumentPartFamily.ANNEX,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for software distribution annex."
    ),

    // Initial license documentation part with focus on associated license reporting
    INITIAL_LICENSE_DOCUMENTATION_1_0(
            DocumentPartFamily.INITIAL_LICENSE_DOCUMENTATION,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for initial license documentation."
    ),

    // Software license documentation similar to ANNEX, but with an emphasis on licenses
    LICENSE_DOCUMENTATION_1_0(
            DocumentPartFamily.LICENSE_DOCUMENTATION,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for license documentation."
    ),

    // Lists vulnerabilities (overview and details)
    VULNERABILITY_REPORT_1_0(
            DocumentPartFamily.VULNERABILITY_REPORT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for vulnerability report."
    ),

    // Lists exploitable vulnerabilities
    EXPLOITABILITY_REPORT_1_0(
            DocumentPartFamily.EXPLOITABILITY_REPORT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for exploitability report."
    ),

    // Provides a summary of the vulnerabilities; cover graphic & summary properties
    VULNERABILITY_SUMMARY_PART_1_0(
            DocumentPartFamily.VULNERABILITY_SUMMARY_PART,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for vulnerability summary part."
    ),

    // Provides a summary of the vulnerabilities; asset/vulnerability tables
    VULNERABILITY_SUMMARY_REPORT_1_0(
            DocumentPartFamily.VULNERABILITY_SUMMARY_REPORT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for vulnerability summary report."
    ),

    // Details vulnerability statistics
    VULNERABILITY_STATISTICS_REPORT_1_0(
            DocumentPartFamily.VULNERABILITY_STATISTICS_REPORT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for vulnerability statistics report."
    ),

    // Details vulnerability exploitability statistics
    EXPLOITABILITY_STATISTICS_REPORT_1_0(
            DocumentPartFamily.EXPLOITABILITY_STATISTICS_REPORT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for exploitability statistics report."
    ),

    // Context part of a document
    CONTEXT_1_0(
            DocumentPartFamily.CONTEXT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for document context."
    ),

    // Purpose part of a document
    PURPOSE_1_0(
            DocumentPartFamily.PURPOSE,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for document purpose."
    ),

    // Notice part of a document
    NOTICE_1_0(
            DocumentPartFamily.NOTICE,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for document notice."
    ),

    // Fully custom content part
    CUSTOM_CONTENT_1_0(
            DocumentPartFamily.CUSTOM_CONTENT,
            "1.0",
            0,
            "2026-12-10",
            "Initial versioned contract for custom content."
    );

    public static final String DEFAULT_FALLBACK_VERSION = "1.0";
    public static final String DEFAULT_FALLBACK_VERSION_SUFFIX = "_1_0";

    private static final Map<String, DocumentPartType> BY_NAME;
    private static final Map<DocumentPartFamily, List<DocumentPartType>> BY_FAMILY;

    static {
        Map<String, DocumentPartType> byName = new LinkedHashMap<>();
        Map<DocumentPartFamily, List<DocumentPartType>> byFamily = new EnumMap<>(DocumentPartFamily.class);
        for (DocumentPartType type : values()) {
            byName.put(type.name(), type);
            byFamily.computeIfAbsent(type.family, k -> new ArrayList<>()).add(type);
        }
        BY_NAME = Collections.unmodifiableMap(byName);
        Map<DocumentPartFamily, List<DocumentPartType>> immutableByFamily = new EnumMap<>(DocumentPartFamily.class);
        for (Map.Entry<DocumentPartFamily, List<DocumentPartType>> entry : byFamily.entrySet()) {
            immutableByFamily.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        }
        BY_FAMILY = Collections.unmodifiableMap(immutableByFamily);
    }

    private final DocumentPartFamily family;

    /**
     * Major and minor contract version of this part type (e.g., {@code "1.0"}).
     */
    private final String version;

    /**
     * Patch revision counter within this {@code major.minor} version (starts at {@code 0}); incremented when
     * non-breaking patches are applied without causing a {@link #version} bump.
     */
    private final int revision;

    /**
     * ISO-8601 date string ({@code YYYY-MM-DD}) marking when this part version was introduced.
     */
    private final String introducedIn;

    /**
     * Human-readable description of this version and why it was introduced or bumped.
     */
    private final String versionDescription;

    /**
     * Marks whether this part version is deprecated (e.g., superseded by a newer major version).
     */
    private final boolean deprecated;

    /**
     * Expected end-of-support date (ISO-8601 {@code YYYY-MM-DD}, typically 2 years after deprecation/superseding),
     * or {@code null} when no end-of-support date is currently scheduled.
     */
    private final String supportedUntil;

    DocumentPartType(DocumentPartFamily family, String version, int revision, String introducedIn, String versionDescription) {
        this(family, version, revision, introducedIn, versionDescription, false, null);
    }

    DocumentPartType(DocumentPartFamily family, String version, int revision, String introducedIn, String versionDescription,
                     boolean deprecated, String supportedUntil) {
        this.family = Objects.requireNonNull(family, "DocumentPartFamily must not be null.");
        this.version = Objects.requireNonNull(version, "Version must not be null.");
        if (revision < 0) {
            throw new IllegalArgumentException("Revision must not be negative: " + revision);
        }
        this.revision = revision;
        this.introducedIn = Objects.requireNonNull(introducedIn, "introducedIn must not be null.");
        this.versionDescription = Objects.requireNonNull(versionDescription, "versionDescription must not be null.");
        this.deprecated = deprecated;
        this.supportedUntil = supportedUntil;
    }

    /**
     * Returns the unversioned base name of this part type (e.g., {@code "ANNEX"} for {@link #ANNEX_1_0}).
     */
    public String getBaseName() {
        return family.name();
    }

    /**
     * Returns the dot-separated lowercase prefix used in {@code asset-descriptor.properties}
     * (e.g., {@code "vulnerability.report"} for {@link #VULNERABILITY_REPORT_1_0}).
     */
    public String getPropertyKeyPrefix() {
        return family.getPropertyKeySegment();
    }

    /**
     * Resolves a raw document part type string to a versioned {@link DocumentPartType}.
     * <p>
     * Resolution order:
     * <ol>
     *     <li>Exact versioned enum name (e.g., {@code "ANNEX_1_0"})</li>
     *     <li>Dot-separated version normalized to underscores (e.g., {@code "ANNEX_1.0"} &rarr; {@code ANNEX_1_0})</li>
     *     <li>Unversioned legacy fallback appending {@code "_1_0"} (e.g., {@code "ANNEX"} &rarr; {@code ANNEX_1_0})</li>
     * </ol>
     *
     * @throws IllegalArgumentException if {@code rawType} is null, blank, or does not match any known part type or version
     */
    public static DocumentPartType resolve(String rawType) {
        if (rawType == null || rawType.trim().isEmpty()) {
            throw new IllegalArgumentException("Document part type must not be null or blank.");
        }
        String trimmed = rawType.trim();

        DocumentPartType exact = BY_NAME.get(trimmed);
        if (exact != null) {
            return exact;
        }

        String normalized = trimmed.replace('.', '_');
        DocumentPartType dotNormalized = BY_NAME.get(normalized);
        if (dotNormalized != null) {
            return dotNormalized;
        }

        DocumentPartType fallback = BY_NAME.get(trimmed + DEFAULT_FALLBACK_VERSION_SUFFIX);
        if (fallback != null) {
            return fallback;
        }

        throw new IllegalArgumentException("Unknown document part type: '" + rawType + "'.");
    }

    /**
     * Resolves a {@link DocumentPartType} from an unversioned {@link DocumentPartFamily} and optional version string
     * (falling back to {@link #DEFAULT_FALLBACK_VERSION} when {@code version} is null or blank).
     */
    public static DocumentPartType resolve(DocumentPartFamily family, String version) {
        if (family == null) {
            throw new IllegalArgumentException("DocumentPartFamily must not be null.");
        }
        String effectiveVersion = (version == null || version.trim().isEmpty())
                ? DEFAULT_FALLBACK_VERSION
                : version.trim();
        return resolve(family.name() + "_" + effectiveVersion.replace('.', '_'));
    }

    /**
     * Returns all registered versions for the given {@link DocumentPartFamily}.
     */
    public static List<DocumentPartType> getVersions(DocumentPartFamily family) {
        if (family == null) {
            return Collections.emptyList();
        }
        return BY_FAMILY.getOrDefault(family, Collections.emptyList());
    }
}
