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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Class representing a part of a document.
 */
@Slf4j
@Getter
@Setter
public class DocumentPart {

    String identifier;

    /**
     * List containing the inventoryContexts for each inventory we want to add to a report. Each inventoryContext contains
     * an inventory and other data needed for the report.
     */
    private List<InventoryContext> inventoryContexts;

    /**
     * The type of DocumentPart (e.g. vulnerability-statistics-report, vulnerability-summary-report, etc.)
     */
    private DocumentPartType documentPartType;

    /**
     * We define params on document-level as well as document-part-level. If a documentPart defines a parameter that the
     * already defines, then we expect the Document parameter to be overwritten on document-part-level.
     */
    private Map<String, String> params;

    /**
     * If this part was derived/split from an original part, this holds the identifier of the original part.
     */
    private String parentIdentifier;

    /**
     * Inline content map (with 'title' and 'body' keys) for CUSTOM_CONTENT parts.
     */
    private Map<String, String> content;

    /**
     * Optional preset name scoped to {@link #documentPartType} (e.g. "vulnerability", "exploitability", "summary", "periodic").
     */
    private String preset;

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params) {
        this(identifier, inventoryContexts, documentPartType, params, null, null);
    }

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params, Map<String, String> content) {
        this(identifier, inventoryContexts, documentPartType, params, content, null);
    }

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params, Map<String, String> content, String preset) {
        this.inventoryContexts = inventoryContexts;
        this.documentPartType = documentPartType;
        this.params = params;
        this.identifier = identifier;
        this.content = content;
        this.preset = preset;
    }

    /**
     * Parses a JSON array of file paths (relative to {@code basePath} or absolute) from the {@code files} parameter.
     *
     * @param filesParam     raw JSON array string value of the {@code files} parameter
     * @param partIdentifier identifier of the owning part (used in error messages)
     * @return unmodifiable list of non-empty file path strings, or an empty list if {@code filesParam} is {@code null}
     * @throws IllegalStateException if {@code filesParam} is blank, not valid JSON, not a JSON array, empty, or contains non-string/blank elements
     */
    public static List<String> parseCustomContentFiles(String filesParam, String partIdentifier) {
        if (filesParam == null) {
            return Collections.emptyList();
        }
        String trimmed = filesParam.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' must be a non-empty JSON array of file paths.");
        }
        final JsonElement root;
        try {
            root = JsonParser.parseString(trimmed);
        } catch (JsonSyntaxException e) {
            throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' is not a valid JSON array: " + e.getMessage(), e);
        }
        if (!root.isJsonArray()) {
            throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' must be a JSON array of file path strings.");
        }
        JsonArray array = root.getAsJsonArray();
        if (array.isEmpty()) {
            throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' must contain at least one file path.");
        }
        List<String> result = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            JsonElement element = array.get(i);
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' must contain only string file paths (invalid element at index " + i + ").");
            }
            String filePath = element.getAsString();
            if (filePath.trim().isEmpty()) {
                throw new IllegalStateException("Parameter 'files' in part '" + partIdentifier + "' contains an empty file path at index " + i + ".");
            }
            result.add(filePath);
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Returns the parsed list of custom content file paths configured in {@code params.files},
     * or an empty list if {@code params.files} is not set.
     */
    public List<String> getCustomContentFiles() {
        if (params == null || !params.containsKey(PartPresetRegistry.CUSTOM_CONTENT_FILES)) {
            return Collections.emptyList();
        }
        return parseCustomContentFiles(params.get(PartPresetRegistry.CUSTOM_CONTENT_FILES), identifier);
    }

    public void validate() {

        // check if the identifier is set
        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalStateException("The identifier of a part must be specified.");
        }
        // check if the identifier is valid for file naming
        if (!identifier.matches("^[a-zA-Z0-9_-]+$")) {
            throw new IllegalStateException("The identifier '" + identifier + "' contains invalid characters. Only alphanumeric characters, hyphens, and underscores are allowed.");
        }
        // check if document type is set
        if (documentPartType == null) {
            throw new IllegalStateException("The part type must be specified.");
        }

        // validate optional preset against the part type
        PartPresetRegistry.validatePreset(documentPartType, preset);

        // validate part-scoped parameters are only configured on their owning part type(s)
        PartPresetRegistry.validatePartParams(documentPartType, params);

        if (documentPartType == DocumentPartType.CUSTOM_CONTENT) {
            String filesParam = params != null ? params.get(PartPresetRegistry.CUSTOM_CONTENT_FILES) : null;
            boolean hasFiles = filesParam != null;
            boolean hasContent = content != null && !content.isEmpty();
            if (hasFiles && hasContent) {
                throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify either parameter 'files' or 'content', not both.");
            }
            if (!hasFiles && !hasContent) {
                throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify either parameter 'files' or 'content'.");
            }
            if (hasFiles) {
                parseCustomContentFiles(filesParam, identifier);
            }
            if (hasContent) {
                String title = content.get("title");
                String body = content.get("body");
                if (title == null || title.trim().isEmpty()) {
                    throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify a non-empty 'title' in 'content'.");
                }
                if (body == null || body.trim().isEmpty()) {
                    throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify a non-empty 'body' in 'content'.");
                }
            }
        }

        if (inventoryContexts != null && inventoryContexts.size() > 1 && documentPartType == DocumentPartType.INITIAL_LICENSE_DOCUMENTATION) {
            throw new IllegalStateException("The part '" + documentPartType + "' currently does not support multiple input inventories.");
        }

        // validate each inventoryContext
        if (inventoryContexts != null) {
            for (InventoryContext context : inventoryContexts) {
                // check if each inventoryContext references an inventory
                if (context.getInventory() == null) {
                    throw new IllegalStateException("The inventory must be specified.");
                }
                // check if each inventoryContext has an identifier
                if (context.getIdentifier() == null){
                    throw new IllegalStateException("The identifier must be specified.");
                }
                // check if each inventoryContext has an identifier
                if (context.getIdentifier().isEmpty()){
                    throw new IllegalStateException("The identifier must not be empty.");
                }
            }
        }
    }
}
