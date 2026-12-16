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
package org.metaeffekt.core.inventory.processor.report.configuration.csp;

/**
 * The criteria of {@link CspFilterAdvisoryConfiguration} that can exclude an advisory.<br>
 * The Javadoc of each enum value lists the {@link CspFilterVulnerabilityConfiguration} it belongs to.
 * It is a separate enum from {@link VulnerabilityRemovalReason}, so that an advisory can never carry a vulnerability reason and both can use the same names without a type prefix.
 * <p>
 * The names are a stored format, see {@link VulnerabilityRemovalReason} for what that means for renames.
 *
 * @see ContentFilterRemovalRecord
 */
public enum AdvisoryRemovalReason {
    /**
     * <code>filter.advisory.providers</code>
     */
    PROVIDERS,
    /**
     * <code>filter.advisory.types</code>
     */
    TYPES
}
