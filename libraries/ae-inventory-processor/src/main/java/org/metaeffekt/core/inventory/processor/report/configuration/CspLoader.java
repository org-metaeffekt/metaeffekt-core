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
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.metaeffekt.core.util.FileUtils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Data
public class CspLoader {

    /**
     * Paths of the policy whose values are replaced as a whole when policy entries are merged, where it would not make sense for them to not be fully replaced.
     * This is necessary for JSON objects that would otherwise not replace a full subtree, and rather replace the leaf nodes individually.<br>
     * The merge strategy for all other non-JSON-object keys, applied in the order the entries are loaded:
     * <ul>
     *     <li>An explicit <code>null</code> removes the key from the merged result, so that the field keeps its default.</li>
     *     <li>JSON objects are merged per key recursively, so that an entry only replaces the leaf values it defines.</li>
     *     <li>All other values, including arrays, replace the previous value, arrays are never appended.</li>
     * </ul>
     * The listed paths describe values that are considered atomic.
     * These are:
     * <ul>
     *     <li>CVSS selectors (initial, context)</li>
     *     <li>Priority score contributor configuration</li>
     * </ul>
     */
    private final static Set<String> ATOMIC_MERGE_PATHS = new HashSet<>(Arrays.asList(
            "scoring.cvss.initialSelector",
            "scoring.cvss.contextSelector",
            "scoring.priority.contributors"
    ));

    private File file;
    private List<File> files = new ArrayList<>();
    private String inlineOverwriteJson;

    private List<String> activeIds = new ArrayList<>();

    // validation
    private boolean failOnMissingPolicyFile = true;
    private boolean failOnVersionIncompatibility = true;
    private boolean failOnMissingVersion = false;

    public void addFile(File... files) {
        this.files.addAll(Arrays.asList(files));
    }

    public List<File> getFiles() {
        final List<File> policyFiles = new ArrayList<>(files);
        if (file != null) policyFiles.add(file);
        return Collections.unmodifiableList(policyFiles);
    }

    public CentralSecurityPolicyConfiguration loadConfiguration() {
        try {
            return this.loadConfigurationInternal();
        } catch (Exception e) {
            log.error("└── Failed to load Security Policy");
            final String message = StringUtils.defaultString(e.getMessage(), e.getClass().getName());
            Arrays.stream(message.split("\n")).forEach(msg -> log.error("    ├── {}", msg));
            log.error("    └── file={}, files={}, inlineOverwriteJson={}, activeIds={}", file, files, inlineOverwriteJson, activeIds);
            throw new RuntimeException("Central security policy loader failed to create Central security policy instance from parameters.", e);
        }
    }

    protected CentralSecurityPolicyConfiguration loadConfigurationInternal() throws IOException {
        final List<File> policyFiles = this.getFiles();

        if (policyFiles.isEmpty() && StringUtils.isEmpty(inlineOverwriteJson)) {
            if (failOnMissingPolicyFile) {
                throw new IllegalStateException("No valid security policy files were provided and property failOnMissingPolicyFile is set to true.");
            }

            log.info("No policyFiles or inlineOverwriteJson were provided, using default Central Security Policy instance");
            return new CentralSecurityPolicyConfiguration();
        }

        if (activeIds.isEmpty()) {
            log.info("Security Policy Loader initialized, no active Ids provided (using defaults/inline only)");
        } else {
            log.info("Security Policy Loader initialized for active Ids: {}", activeIds);
        }

        final List<CspLoaderEntry> allEntries = new ArrayList<>();
        for (File policyFile : policyFiles) {
            log.info("├── Loading: file://{}", canonicalOrAbsolute(policyFile));
            final List<CspLoaderEntry> entries = CspLoaderEntry.fromFile(policyFile);
            log.info("│   └── File provides {} configuration{}: {}", entries.size(), entries.size() == 1 ? "" : "s", entries.stream().map(CspLoaderEntry::getId).collect(Collectors.toList()));
            allEntries.addAll(entries);
        }

        final Map<String, CspLoaderEntry> idToEntryMap = new HashMap<>();
        for (CspLoaderEntry entry : allEntries) {
            idToEntryMap.put(entry.getId(), entry);
        }

        log.info("└── Resolving active configurations");
        final List<CspLoaderEntry> activeEntries = new ArrayList<>();

        // the ones that are active by default must be loaded first
        allEntries.stream().filter(CspLoaderEntry::isActiveByDefault).forEach(entry -> {
            log.info("    ├── [{}] (active by default)", entry.getId());
            activeEntries.add(entry);
        });

        // search the user-specified ids in the known events
        for (String activeId : activeIds) {
            final CspLoaderEntry foundEntry = idToEntryMap.get(activeId);
            if (foundEntry == null) {
                throw new IllegalStateException("Configured Configuration Id [" + activeId + "] does not exist");
            }
            if (!activeEntries.contains(foundEntry)) {
                log.info("    ├── [{}]", foundEntry.getId());
                activeEntries.add(foundEntry);
            }
        }

        final Set<CspLoaderEntry> checkedExtends = new HashSet<>();
        final Queue<CspLoaderEntry> checkExtends = new LinkedList<>(activeEntries);
        while (!checkExtends.isEmpty()) {
            final CspLoaderEntry current = checkExtends.poll();
            if (!checkedExtends.add(current)) continue;

            for (String extendedId : current.getExtendsEntries()) {
                final CspLoaderEntry extendsEntry = idToEntryMap.get(extendedId);
                if (extendsEntry == null) {
                    throw new IllegalStateException("Configuration [" + current.getId() + "] extends entry does not exist [" + extendedId + "]");
                }
                if (!activeEntries.contains(extendsEntry)) {
                    log.info("    ├── [{}] (dependency of {})", extendsEntry.getId(), current.getId());
                    activeEntries.add(0, extendsEntry);
                    checkExtends.add(extendsEntry);
                }
            }
        }

        final List<CspLoaderEntry> mergeEntries = new ArrayList<>(activeEntries);

        final boolean hasOverwrite = inlineOverwriteJson != null && !inlineOverwriteJson.trim().isEmpty();
        if (hasOverwrite) {
            final JSONObject json = new JSONObject(inlineOverwriteJson);
            log.info("    ├── Inline overwrite JSON with {} keys", json.keySet().size());
            mergeEntries.add(CspLoaderEntry.of(json, "inline overwrite JSON"));
        }

        return this.migrateMergeAndParse(mergeEntries);
    }

    /**
     * Constructs a policy from configurations of any version, in the same way as policy files are loaded.<br>
     * Each entry is migrated to the latest version according to the settings of this loader, then all are merged in the given order, later ones overwriting earlier ones, and the result is parsed and validated.
     * The entries are used as given, their <code>id</code>, <code>activeByDefault</code> and <code>extendsEntries</code> are not evaluated.
     *
     * @param entries the entries in merge order
     * @return the parsed policy
     */
    public CentralSecurityPolicyConfiguration loadConfiguration(CspLoaderEntry... entries) {
        return this.loadConfiguration(Arrays.asList(entries));
    }

    /**
     * See {@link #loadConfiguration(CspLoaderEntry...)}.
     *
     * @param entries the entries in merge order
     * @return the parsed policy
     */
    public CentralSecurityPolicyConfiguration loadConfiguration(List<CspLoaderEntry> entries) {
        try {
            return this.migrateMergeAndParse(entries);
        } catch (Exception e) {
            log.error("└── Failed to load Security Policy from {}", entries.stream().map(CspLoaderEntry::getOriginDescription).collect(Collectors.toList()));
            throw new RuntimeException("Central security policy loader failed to create Central security policy instance from configurations.", e);
        }
    }

    private CentralSecurityPolicyConfiguration migrateMergeAndParse(List<CspLoaderEntry> entries) throws IOException {
        final JSONObject mergedConfig = new JSONObject();
        for (CspLoaderEntry entry : entries) {
            final JSONObject migrated = this.migrateConfiguration(entry.getOriginDescription(), entry.getConfiguration(), entry.getDeclaredVersion());
            log.debug("    Merging {}: {}", entry.getOriginDescription(), migrated);
            mergeJson(mergedConfig, migrated);
        }

        log.debug("    ├── {}", mergedConfig);
        if (entries.size() > 1) {
            log.info("    └── Merged {} configurations", entries.size());
        }

        final String origin = entries.size() == 1 ? entries.get(0).getOriginDescription() : "merged from " + entries.size() + " configurations";
        return CentralSecurityPolicyConfiguration.fromJson(mergedConfig, origin);
    }

    private static void mergeJson(JSONObject target, JSONObject source) {
        mergeJson(target, source, "");
    }

    private static void mergeJson(JSONObject target, JSONObject source, String parentPath) {
        for (String key : source.keySet()) {
            final String path = parentPath.isEmpty() ? key : parentPath + "." + key;
            final Object sourceValue = source.get(key);

            if (JSONObject.NULL.equals(sourceValue)) {
                // null is a merge instruction to make the field fall back to its default
                target.remove(key);
            } else if (sourceValue instanceof JSONObject sourceObject && !ATOMIC_MERGE_PATHS.contains(path)) {
                // merged into a fresh object if absent, so that nested values are applied according to the merge rules individually
                if (!(target.opt(key) instanceof JSONObject)) {
                    target.put(key, new JSONObject());
                }
                mergeJson(target.getJSONObject(key), sourceObject, path);
            } else {
                // anything else replaces the current value
                target.put(key, sourceValue);
            }
        }
    }

    private JSONObject migrateConfiguration(String origin, JSONObject configuration, String declaredVersion) {
        if (failOnMissingVersion && StringUtils.isEmpty(declaredVersion) && StringUtils.isEmpty(configuration.optString("version", null))) {
            throw new IllegalStateException("'failOnMissingVersion' is active and security policy configuration " + origin + " does not specify a version, neither itself nor through its wrapper. Latest version is [" + CentralSecurityPolicyConfiguration.LATEST_VERSION + "]");
        }

        final CspMigration.Result result = CspMigration.migrate(configuration, declaredVersion);

        if (!CentralSecurityPolicyConfiguration.LATEST_VERSION.equals(result.getSourceVersion())) {
            log.warn("Security policy configuration {} in version [{}] was migrated to latest version [{}]", origin, result.getSourceVersion(), CentralSecurityPolicyConfiguration.LATEST_VERSION);
        }

        if (result.hasIncompatibilities()) {
            if (failOnVersionIncompatibility) {
                throw new IllegalStateException("'failOnVersionIncompatibility' is active and security policy configuration " + origin + " could not be fully migrated from version [" + result.getSourceVersion() + "]:\n- " + String.join("\n- ", result.getIncompatibilities()));
            }

            log.warn("Security policy configuration {} could not be fully migrated:", origin);
            result.getIncompatibilities().forEach(incompatibility -> log.warn("- {}", incompatibility));
        }

        return result.getConfiguration();
    }

    /**
     * A single security policy configuration in some version, together with what is known about where it comes from.<br>
     * Entries read from policy files additionally carry the information needed to resolve which entries are active.
     * Use {@link #of(JSONObject, String)} to construct an entry that does not come from a policy file.
     */
    @Getter
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    public static class CspLoaderEntry {
        /**
         * The policy file that declares the entry, or <code>null</code> if the entry does not come from a policy file.
         */
        private final File originFile;
        /**
         * A readable description of where the configuration comes from, used in log and error messages.
         * May differ from {@link #originFile} if the configuration was read from a nested file.
         */
        private String originDescription;

        private String id;
        private boolean activeByDefault = false;
        private final Set<String> extendsEntries = new HashSet<>();

        private JSONObject configuration;

        /**
         * The version declared around the configuration, such as by the wrapper in a policy file, or <code>null</code>.
         */
        private String declaredVersion;

        /**
         * Constructs an active entry that does not come from a policy file and declares no version.
         *
         * @param configuration     the configuration in the structure of its version
         * @param originDescription a readable description of where the configuration comes from, also used as the id
         * @return the entry
         */
        public static CspLoaderEntry of(JSONObject configuration, String originDescription) {
            final CspLoaderEntry entry = new CspLoaderEntry(null);
            entry.id = originDescription;
            entry.activeByDefault = true;
            entry.configuration = configuration;
            entry.originDescription = originDescription;
            return entry;
        }

        private static final Set<String> ALLOWED_WRAPPER_KEYS = new HashSet<>(Arrays.asList("id", "name", "description", "version", "configurations"));
        private static final Set<String> ALLOWED_CONFIGURATION_KEYS = new HashSet<>(Arrays.asList("id", "extends", "activeByDefault", "configuration"));

        public static List<CspLoaderEntry> fromFile(File file) throws IOException {
            if (file == null || !file.exists() || !file.isFile()) {
                throw new FileNotFoundException("CSP file must exist but was not found: file://" + canonicalOrAbsolute(file));
            }

            final List<CspLoaderEntry> entries = new ArrayList<>();
            // in the past there was a case where there were multiple empty lines at the start of a file.
            // it was therefore completely ignored by the if-else later in this method.
            // we now strip the content and throw an exception if we cannot determine the type of the file.
            final String content = StringUtils.strip(FileUtils.readFileToString(file, StandardCharsets.UTF_8));

            if (content.startsWith("[")) {
                entries.addAll(fromJsonArray(file, new JSONArray(content), null));

            } else if (content.startsWith("{")) {
                entries.addAll(fromJsonObject(file, new JSONObject(content)));

            } else {
                throw new IllegalArgumentException("CSP file content must be a JSON Object or JSON Array: file://" + file.getAbsoluteFile() +
                        "\nBut was: " + content);
            }

            return entries;
        }

        private static List<CspLoaderEntry> fromJsonObject(File file, JSONObject json) {
            final List<CspLoaderEntry> entries = new ArrayList<>();

            final String defaultEntryId = file.getName() + "-" + Integer.toHexString(file.getAbsolutePath().hashCode());
            final boolean looksLikeWrapper = json.has("configurations");

            if (looksLikeWrapper) {
                final String policyId = json.optString("id", defaultEntryId);
                final String policyName = json.optString("name", null);
                final String policyDescription = json.optString("description", null);

                if (policyName != null) log.info("│   ├── {} ({})", policyName, policyId);
                else log.info("│   ├── {}", policyId);
                if (policyDescription != null) log.info("│   ├── {}", policyDescription);

                for (String key : json.keySet()) {
                    if (!ALLOWED_WRAPPER_KEYS.contains(key)) {
                        throw new IllegalStateException("Unknown key in configuration wrapper '" + key + "' in file://" + canonicalOrAbsolute(file));
                    }
                }

                final String version = json.optString("version", null);

                final JSONArray jsonArray = json.optJSONArray("configurations");
                if (jsonArray == null) {
                    throw new IllegalStateException("Key 'configurations' is in an invalid format, expected JSON Array in file://" + canonicalOrAbsolute(file));
                }
                entries.addAll(fromJsonArray(file, jsonArray, version));

            } else {
                final CspLoaderEntry entry = new CspLoaderEntry(file);
                entry.id = defaultEntryId;
                entry.configuration = json;
                entry.originDescription = "file://" + canonicalOrAbsolute(file);
                entry.activeByDefault = true;
                entries.add(entry);
            }

            return entries;
        }

        private static List<CspLoaderEntry> fromJsonArray(File file, JSONArray jsonArray, String declaredVersion) {
            final List<CspLoaderEntry> entries = new ArrayList<>();

            for (int i = 0; i < jsonArray.length(); i++) {
                final JSONObject jsonEntry = jsonArray.optJSONObject(i);
                if (jsonEntry == null) {
                    throw new IllegalStateException("Expected JSON Object in file://" + canonicalOrAbsolute(file) + " but got: " + jsonArray.get(i));
                }

                final Set<String> keys = jsonEntry.keySet();
                for (String key : keys) {
                    if (!ALLOWED_CONFIGURATION_KEYS.contains(key)) {
                        throw new IllegalStateException("Unknown key in configuration entry '" + key + "' in file://" + canonicalOrAbsolute(file));
                    }
                }

                if (!jsonEntry.has("id")) {
                    throw new IllegalStateException("Missing required key 'id' in configuration entry in file://" + canonicalOrAbsolute(file));
                }
                if (!jsonEntry.has("configuration")) {
                    throw new IllegalStateException("Missing required key 'configuration' in configuration entry [" + jsonEntry.get("id") + "] in file://" + canonicalOrAbsolute(file));
                }

                final CspLoaderEntry entry = new CspLoaderEntry(file);
                entry.id = jsonEntry.getString("id");

                if (jsonEntry.has("extends")) {
                    final Object extendsObj = jsonEntry.get("extends");
                    if (!(extendsObj instanceof JSONArray extendsArray)) {
                        throw new IllegalStateException("'extends' must be a JSON array in configuration entry [" + entry.id + "] in file://" + canonicalOrAbsolute(file));
                    }
                    for (int j = 0; j < extendsArray.length(); j++) {
                        final Object val = extendsArray.get(j);
                        if (!(val instanceof String)) {
                            throw new IllegalStateException("All elements of 'extends' must be strings in configuration entry [" + entry.id + "] in file://" + canonicalOrAbsolute(file));
                        }
                        entry.extendsEntries.add((String) val);
                    }
                }

                if (jsonEntry.has("activeByDefault")) {
                    final Object activeObj = jsonEntry.get("activeByDefault");
                    if (!(activeObj instanceof Boolean)) {
                        throw new IllegalStateException("'activeByDefault' must be a boolean in configuration entry [" + entry.id + "] in file://" + canonicalOrAbsolute(file));
                    }
                    entry.activeByDefault = (Boolean) activeObj;
                }

                final Object config = jsonEntry.get("configuration");
                if (config instanceof String) {
                    final File nestedFile = new File(file.getParentFile(), (String) config);
                    final JSONObject nestedConfiguration;
                    try {
                        nestedConfiguration = new JSONObject(FileUtils.readFileToString(nestedFile, StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        throw new IllegalStateException("Failed to load sub-configuration from://" + canonicalOrAbsolute(nestedFile), e);
                    } catch (JSONException e) {
                        throw new IllegalStateException("Invalid JSON in sub-configuration file://" + canonicalOrAbsolute(nestedFile), e);
                    }
                    entry.configuration = nestedConfiguration;
                    entry.originDescription = "[" + entry.id + "] in file://" + canonicalOrAbsolute(nestedFile);
                } else if (config instanceof JSONObject) {
                    entry.configuration = (JSONObject) config;
                    entry.declaredVersion = declaredVersion;
                    entry.originDescription = "[" + entry.id + "] in file://" + canonicalOrAbsolute(file);
                } else {
                    throw new IllegalStateException("'configuration' must be a string path or JSON object in configuration entry [" + entry.id + "] in file://" + canonicalOrAbsolute(file));
                }

                entries.add(entry);
            }

            return entries;
        }
    }

    private static String canonicalOrAbsolute(File file) {
        try {
            return file.getCanonicalPath();
        } catch (IOException e) {
            return file.getAbsolutePath();
        }
    }
}
