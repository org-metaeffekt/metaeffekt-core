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
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.model.InventoryInfo;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.CspLoader;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * One run of the {@code ContentFilter} (logic lives in artifact analysis), recording what items it removed from an inventory, retaining the type of the reason of removal.<br>
 * Records are stored as a JSON array in the inventory info column {@link #INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS}.
 * Depending on the data type, different inventory info namespaces are used:
 * <ul>
 *     <li>vulnerability: use the vulnerability context inventory "context" (<code>vulnerability-context-inventory[-&lt;context&gt;]</code>)</li>
 *     <li>advisory records in the <code>inventory-enrichment</code> row, without a context, since the advisory sheet exists once per inventory</li>
 * </ul>
 * <p>
 * Every removal record is self-contained: it carries its own timestamp, the policy version and a copy of the effective {@link #filter} node, as the one stored in the inventory may change at any time.
 * Use {@link #parseFilterConfiguration()} to retrieve a policy in a properly migrated version.
 * <p>
 * Merging inventories must concatenate the record lists.
 *
 * @see VulnerabilityRemovalReason
 * @see AdvisoryRemovalReason
 */
@Slf4j
@Getter
@Setter
@Accessors(chain = true)
public class ContentFilterRemovalRecord {

    public final static String INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS = "Content Filter Removals";

    private long timestamp;

    /**
     * Name of the vulnerability context the removed vulnerabilities belong to, <code>null</code> on advisory records.<br>
     * The various inventory mergers properly rewrite this field to fit the potentially renamed context, so it will always match the context of the vulnerability list it relates to.
     */
    private String context;

    /**
     * {@link CentralSecurityPolicyConfiguration#getVersion()} value of the {@link #filter} origin.<br>
     * Used by {@link #parseFilterConfiguration()} to migrate old records.
     */
    private String policyVersion;

    private JSONObject filter;
    private List<Entry<VulnerabilityRemovalReason>> vulnerabilities;
    private List<Entry<AdvisoryRemovalReason>> advisories;

    /**
     * Parses the recorded filter node into the current structure.<br>
     * The node is wrapped into a policy configuration carrying the {@link #policyVersion} and loaded through the official {@link CspLoader}.
     * Incompatibilities are logged as warnings (<code>CspLoader#setFailOnVersionIncompatibility(boolean)</code>) to mimic the policy in the inventory info sheet.
     * <p>
     * As the filter configuration has all filters as inactive by default, rendering only those that are set to a non-empty/default value will show those that are active.
     *
     * @return the parsed filter node of the recorded policy, with defaults for keys the record does not contain
     */
    public CspFilterConfiguration parseFilterConfiguration() {
        final JSONObject configuration = new JSONObject().put("version", policyVersion).put("filter", filter);
        final String originDescription = "content filter removal record" + (context != null ? " [" + context + "]" : "") + " from [" + Instant.ofEpochMilli(timestamp) + "]";

        final CspLoader loader = new CspLoader();
        loader.setFailOnVersionIncompatibility(false);
        return loader.loadConfiguration(CspLoader.CspLoaderEntry.of(configuration, originDescription)).getFilter();
    }

    public JSONObject toJson() {
        final JSONObject json = new JSONObject()
                .put("timestamp", timestamp)
                .put("context", context)
                .put("policyVersion", policyVersion)
                .put("filter", filter);
        if (vulnerabilities != null) {
            json.put("vulnerabilities", new JSONArray(vulnerabilities.stream().map(Entry::toJson).collect(Collectors.toList())));
        }
        if (advisories != null) {
            json.put("advisories", new JSONArray(advisories.stream().map(Entry::toJson).collect(Collectors.toList())));
        }
        return json;
    }

    public static JSONArray toJsonArray(Collection<ContentFilterRemovalRecord> records) {
        final JSONArray recordsJson = new JSONArray();
        for (ContentFilterRemovalRecord removalRecord : records) {
            recordsJson.put(removalRecord.toJson());
        }
        return recordsJson;
    }

    public static ContentFilterRemovalRecord fromJson(JSONObject json) {
        final ContentFilterRemovalRecord removalRecord = new ContentFilterRemovalRecord()
                .setTimestamp(json.optLong("timestamp", 0))
                .setContext(json.optString("context", null))
                .setPolicyVersion(json.optString("policyVersion", null))
                .setFilter(json.optJSONObject("filter"));

        final JSONArray vulnerabilitiesJson = json.optJSONArray("vulnerabilities");
        if (vulnerabilitiesJson != null) {
            removalRecord.setVulnerabilities(Entry.fromJsonArray(vulnerabilitiesJson, VulnerabilityRemovalReason.class));
        }
        final JSONArray advisoriesJson = json.optJSONArray("advisories");
        if (advisoriesJson != null) {
            removalRecord.setAdvisories(Entry.fromJsonArray(advisoriesJson, AdvisoryRemovalReason.class));
        }
        return removalRecord;
    }

    @Override
    public ContentFilterRemovalRecord clone() {
        return new ContentFilterRemovalRecord()
                .setTimestamp(timestamp)
                .setContext(context)
                .setPolicyVersion(policyVersion)
                .setFilter(filter != null ? new JSONObject(filter.toString()) : null)
                .setVulnerabilities(cloneEntries(vulnerabilities))
                .setAdvisories(cloneEntries(advisories));
    }

    private static <R extends Enum<R>> List<Entry<R>> cloneEntries(List<Entry<R>> entries) {
        if (entries == null) return null;
        return entries.stream().map(Entry::clone).collect(Collectors.toList());
    }

    public static void appendToInventoryInfo(InventoryInfo inventoryInfo, ContentFilterRemovalRecord removalRecord) {
        final List<ContentFilterRemovalRecord> removalRecords = readFromInventoryInfo(inventoryInfo);
        removalRecords.add(removalRecord);
        writeToInventoryInfo(inventoryInfo, removalRecords);
    }

    public static void writeToInventoryInfo(InventoryInfo inventoryInfo, List<ContentFilterRemovalRecord> removalRecords) {
        if (removalRecords.isEmpty()) {
            inventoryInfo.set(INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS, null);
            return;
        }
        inventoryInfo.set(INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS, toJsonArray(removalRecords).toString());
    }

    public static List<ContentFilterRemovalRecord> readFromInventoryInfo(InventoryInfo inventoryInfo) {
        final JSONArray recordsJson = readRecordsJsonFromInventoryInfo(inventoryInfo);
        final List<ContentFilterRemovalRecord> removalRecords = new ArrayList<>();
        for (int i = 0; i < recordsJson.length(); i++) {
            final JSONObject recordJson = recordsJson.optJSONObject(i);
            if (recordJson == null) {
                log.warn("Skipping unreadable content filter removal record [{}] in inventory info [{}]", recordsJson.opt(i), inventoryInfo.getId());
                continue;
            }
            removalRecords.add(fromJson(recordJson));
        }
        return removalRecords;
    }

    private static JSONArray readRecordsJsonFromInventoryInfo(InventoryInfo inventoryInfo) {
        final String value = inventoryInfo.get(INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS);
        if (StringUtils.isBlank(value)) return new JSONArray();

        try {
            return new JSONArray(value);
        } catch (JSONException e) {
            log.warn("Ignoring unreadable [{}] in inventory info [{}], it is replaced on the next write: {}", INVENTORY_INFO_KEY_CONTENT_FILTER_REMOVALS, inventoryInfo.getId(), e.getMessage());
            return new JSONArray();
        }
    }

    /**
     * One removed element, identified like a <code>ContentRef</code> without the store type, which is implied by the list the entry is in.<br>
     * A vulnerability composite is written as one entry per representation, each carrying the reasons of the composite.
     * This keeps every id of the composite findable, not only the one of a preferred representation.
     *
     * @param <R> the reason enum, {@link VulnerabilityRemovalReason} or {@link AdvisoryRemovalReason}
     */
    @Getter
    @RequiredArgsConstructor
    public static class Entry<R extends Enum<R>> {
        private final String id;
        private final String src;
        private final String impl;
        private final EnumSet<R> reasons;

        public JSONObject toJson() {
            return new JSONObject()
                    .put("id", id)
                    .put("src", src)
                    .put("impl", impl)
                    .put("reasons", new JSONArray(reasons.stream().map(Enum::name).collect(Collectors.toList())));
        }

        @Override
        public Entry<R> clone() {
            return new Entry<>(id, src, impl, EnumSet.copyOf(reasons));
        }

        public static <R extends Enum<R>> Entry<R> fromJsonObject(JSONObject json, Class<R> reasonType) {
            final EnumSet<R> reasons = EnumSet.noneOf(reasonType);
            final JSONArray reasonsJson = json.optJSONArray("reasons");
            if (reasonsJson != null) {
                for (int i = 0; i < reasonsJson.length(); i++) {
                    final String reasonName = reasonsJson.optString(i, null);
                    try {
                        reasons.add(Enum.valueOf(reasonType, reasonName));
                    } catch (IllegalArgumentException | NullPointerException e) {
                        log.warn("Skipping unknown {} [{}] of removed element [{}]", reasonType.getSimpleName(), reasonsJson.opt(i), json.opt("id"));
                    }
                }
            }
            return new Entry<>(json.optString("id", null), json.optString("src", null), json.optString("impl", null), reasons);
        }

        public static <R extends Enum<R>> List<Entry<R>> fromJsonArray(JSONArray entriesJson, Class<R> reasonType) {
            final List<Entry<R>> entries = new ArrayList<>();
            for (int i = 0; i < entriesJson.length(); i++) {
                final JSONObject entryJson = entriesJson.optJSONObject(i);
                if (entryJson == null) {
                    log.warn("Skipping unreadable removed element [{}]", entriesJson.opt(i));
                    continue;
                }
                entries.add(Entry.fromJsonObject(entryJson, reasonType));
            }
            return entries;
        }
    }
}
