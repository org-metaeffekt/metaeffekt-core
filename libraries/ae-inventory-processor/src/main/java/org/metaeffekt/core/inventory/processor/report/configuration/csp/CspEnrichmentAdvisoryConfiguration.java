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
import org.json.JSONArray;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfigurationProperty;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.configuration.converter.JsonArrayConverter;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;

import java.util.List;

/**
 * Node <code>enrichment.advisory</code> of the {@link CentralSecurityPolicyConfiguration}, selecting which advisories the periodic advisory enrichment queries.<br>
 * The parameters use the same entry format as the criteria in {@link CspFilterConfiguration}, but select instead of remove: an advisory is queried if it matches every parameter.
 * Removing advisories from an inventory is configured separately in <code>filter.advisory</code>.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspEnrichmentAdvisoryConfiguration extends ProcessConfiguration {

    /**
     * Selects the advisory providers that are queried, using <code>ContentRef</code> entries.<br>
     * The entries are resolved through the registered advisory providers, since a query needs to know which index to use.
     * Unlike the filter criteria, <code>[]</code> queries no provider at all, <code>"*"</code> queries every registered provider.<p>
     * Entries: <code>"*"</code>, <code>ContentRef</code> instances.<p>
     * Example: <code>[{"src": "CERT_FR", "impl": "*", "st": "sa"}, {"src": "RHSA", "impl": "CSAF", "st": "sa"}]</code><br>
     * Default: <code>["*"]</code>
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String providers = new JSONArray().put(FilterCriterion.WILDCARD).toString();

    /**
     * Restricts the queried advisories to the given types.<br>
     * <code>[]</code> applies no restriction, every advisory has a type, so <code>"*"</code> has the same effect.<p>
     * Entries: <code>"*"</code>, types: <code>alert</code>, <code>notice</code>, <code>news</code>.<p>
     * Example: <code>["alert", "notice"]</code><br>
     * Default: <code>[]</code>
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String types = FilterCriterion.INACTIVE;

    public FilterCriterion<String> getTypesCriterion() {
        return accessCachedProperty("types", types,
                raw -> FilterCriterion.requireNoErrors(errors -> FilterCriterion.Literal.parse("enrichment.advisory.types", raw, errors)));
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        FilterCriterion.validate(this::getTypesCriterion, misconfigurations);
    }
}
