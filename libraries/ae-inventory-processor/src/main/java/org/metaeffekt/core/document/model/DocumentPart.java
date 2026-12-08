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
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;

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
     * List of file paths (relative to basePath or absolute) for CUSTOM_CONTENT parts.
     */
    private List<String> files;

    /**
     * Inline content map (with 'title' and 'body' keys) for CUSTOM_CONTENT parts.
     */
    private Map<String, String> content;

    /**
     * Optional preset name scoped to {@link #documentPartType} (e.g. "vulnerability", "exploitability", "summary", "periodic").
     */
    private String preset;

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params) {
        this(identifier, inventoryContexts, documentPartType, params, null, null, null);
    }

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params, List<String> files) {
        this(identifier, inventoryContexts, documentPartType, params, files, null, null);
    }

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params, List<String> files, Map<String, String> content) {
        this(identifier, inventoryContexts, documentPartType, params, files, content, null);
    }

    public DocumentPart(String identifier, List<InventoryContext> inventoryContexts, DocumentPartType documentPartType, Map<String, String> params, List<String> files, Map<String, String> content, String preset) {
        this.inventoryContexts = inventoryContexts;
        this.documentPartType = documentPartType;
        this.params = params;
        this.identifier = identifier;
        this.files = files;
        this.content = content;
        this.preset = preset;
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

        if (documentPartType == DocumentPartType.CUSTOM_CONTENT) {
            boolean hasFiles = files != null && !files.isEmpty();
            boolean hasContent = content != null && !content.isEmpty();
            if (hasFiles && hasContent) {
                throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify either 'files' or 'content', not both.");
            }
            if (!hasFiles && !hasContent) {
                throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' must specify either 'files' or 'content'.");
            }
            if (hasFiles) {
                for (String file : files) {
                    if (file == null || file.trim().isEmpty()) {
                        throw new IllegalStateException("The part '" + identifier + "' of type '" + documentPartType + "' contains an empty file path.");
                    }
                }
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
