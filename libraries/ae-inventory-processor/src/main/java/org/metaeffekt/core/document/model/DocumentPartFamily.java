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

/**
 * Unversioned logical family of a {@link DocumentPartType}.
 * <p>
 * Version-invariant concerns (such as {@code asset-descriptor.properties} key prefixes and
 * per-family uniqueness checks) operate on {@code DocumentPartFamily}, while version-specific
 * behavior (presets, handlers, parameter allowlists) keys directly on {@link DocumentPartType}.
 * </p>
 */
public enum DocumentPartFamily {

    ANNEX,
    INITIAL_LICENSE_DOCUMENTATION,
    LICENSE_DOCUMENTATION,
    VULNERABILITY_REPORT,
    EXPLOITABILITY_REPORT,
    VULNERABILITY_SUMMARY_PART,
    VULNERABILITY_SUMMARY_REPORT,
    VULNERABILITY_STATISTICS_REPORT,
    EXPLOITABILITY_STATISTICS_REPORT,
    CONTEXT,
    PURPOSE,
    NOTICE,
    CUSTOM_CONTENT;

    /**
     * Returns the dot-separated lowercase segment used in {@code asset-descriptor.properties}
     * (e.g., {@code "vulnerability.report"} for {@link #VULNERABILITY_REPORT}).
     */
    public String getPropertyKeySegment() {
        return name().toLowerCase().replace("_", ".");
    }
}
