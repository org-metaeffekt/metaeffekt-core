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

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfigurationProperty;
import org.metaeffekt.core.inventory.processor.configuration.converter.JsonArrayConverter;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;

import java.util.List;

/**
 * Node <code>filter.advisory</code> of the {@link CentralSecurityPolicyConfiguration}.<br>
 * An advisory is removed if it does not pass every active criterion of this node.
 * Vulnerabilities are judged by all of their advisories before any advisory is removed, and vulnerabilities whose advisories are removed are kept.
 * Which advisories are queried in the first place is configured separately in <code>enrichment.advisory</code>.
 * See {@link CspFilterConfiguration} for the general format of the criteria.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspFilterAdvisoryConfiguration extends ProcessConfiguration {

    /**
     * Compares the provider of the advisory using <code>ContentRef</code> entries.<br>
     * Every advisory has a provider, so <code>"*"</code> has the same effect as <code>[]</code>.<p>
     * Entries: <code>"*"</code>, <code>ContentRef</code> instances.<p>
     * Example: <code>[{"src": "CERT_FR", "impl": "*", "st": "sa"}]</code><br>
     * Default: <code>[]</code>
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String providers = FilterCriterion.INACTIVE;

    /**
     * Compares the type of the advisory, an advisory without a type is compared as <code>notice</code>.<br>
     * Every advisory has a type, so <code>"*"</code> has the same effect as <code>[]</code>.<p>
     * Entries: <code>"*"</code>, types:<code>alert</code>, <code>notice</code>, <code>news</code>.<p>
     * Example: <code>["alert"]</code><br>
     * Default: <code>[]</code>
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String types = FilterCriterion.INACTIVE;

    public FilterCriterion<String> getTypesCriterion() {
        return accessCachedProperty("types", types,
                raw -> FilterCriterion.requireNoErrors(errors -> FilterCriterion.Literal.parse("filter.advisory.types", raw, errors)));
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        FilterCriterion.validate(this::getTypesCriterion, misconfigurations);
    }
}
