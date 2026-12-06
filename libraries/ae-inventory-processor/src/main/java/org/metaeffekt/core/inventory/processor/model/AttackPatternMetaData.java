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
package org.metaeffekt.core.inventory.processor.model;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;

public class AttackPatternMetaData extends AbstractModelBase {

    public AttackPatternMetaData(AbstractModelBase baseModelInstance) {
        super(baseModelInstance);
    }

    public AttackPatternMetaData() {
    }

    public enum Attribute implements AbstractModelBase.Attribute {
        ID("Id"),
        NAME("Name"),
        DESCRIPTION("Description"),
        DEPRECATED("Deprecated"),
        ALTERNATE_TERMS("Alternate Terms"),
        RELATED_ATTACK_PATTERNS("Related Attack Pattern"),
        REFERENCES("References"),
        URL("Url"),
        MITIGATIONS("Mitigations"),
        DETECTION_METHODS("Detection Methods"),
        CONTENT("Content"),

        REFERENCED_VULNERABILITIES("Referenced Vulnerabilities"),
        REFERENCED_SECURITY_ADVISORIES("Referenced Advisories"),
        REFERENCED_THREATS("Referenced Threats"),
        REFERENCED_OTHER("Other Referenced Ids");

        private String key;

        Attribute(String key) {
            this.key = key;
        }

        public static AttackPatternMetaData.Attribute match(String key) {
            for (AttackPatternMetaData.Attribute a : values()) {
                if (a.getKey().equalsIgnoreCase(key)) {
                    return a;
                }
            }
            return null;
        }

        public String getKey() {
            return key;
        }
    }

    @Override
    protected AbstractModelBase.Attribute[] getDefinedAttributes() {
        return Attribute.values();
    }

    /**
     * Defines the minimum set of attributes for serialization. The order is not relevant.
     */
    public static ArrayList<String> MIN_ATTRIBUTES = new ArrayList<>();

    static {
        MIN_ATTRIBUTES.add(Attribute.ID.getKey());
    }

    /**
     * Defines the core attributes. Used for logging and ordering.
     */
    public static ArrayList<String> CORE_ATTRIBUTES = new ArrayList<>();

    static {
        CORE_ATTRIBUTES.add(Attribute.ID.getKey());
    }

    /**
     * Validates that the mandatory attributes of a component are set.
     *
     * @return Boolean indicating whether the instance is valid.
     */
    public boolean isValid() {
        if (StringUtils.isEmpty(get(Attribute.ID))) return false;
        return true;
    }
}
