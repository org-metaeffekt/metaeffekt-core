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

import org.junit.jupiter.api.Test;
import org.metaeffekt.core.document.report.DocumentPartHandlerRegistry;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DocumentPartTypeVersioningTest {

    private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern MAJOR_MINOR_VERSION = Pattern.compile("\\d+\\.\\d+");

    @Test
    public void testAllPartTypesHaveValidVersionMetadataAndRegisteredHandlers() {
        for (DocumentPartType type : DocumentPartType.values()) {
            assertNotNull(type.getFamily(), "Missing family on " + type);
            assertNotNull(type.getVersion(), "Missing version on " + type);
            assertTrue(MAJOR_MINOR_VERSION.matcher(type.getVersion()).matches(),
                    "version must be major.minor on " + type + ": " + type.getVersion());
            assertTrue(type.getRevision() >= 0, "revision must be non-negative on " + type + ": " + type.getRevision());
            assertNotNull(type.getIntroducedIn(), "Missing introducedIn on " + type);
            assertTrue(ISO_DATE.matcher(type.getIntroducedIn()).matches(),
                    "introducedIn must be ISO-8601 YYYY-MM-DD on " + type + ": " + type.getIntroducedIn());
            assertNotNull(type.getVersionDescription(), "Missing versionDescription on " + type);
            assertFalse(type.getVersionDescription().trim().isEmpty(), "Blank versionDescription on " + type);
            assertFalse(type.isDeprecated(), "Initial v1 part type should not be deprecated: " + type);
            assertNull(type.getSupportedUntil(), "Active v1 part type should not have supportedUntil set: " + type);
            assertNotNull(DocumentPartHandlerRegistry.getHandler(type), "Missing handler for " + type);
        }

        // Explicitly verify NOTICE_1_0 is an active, non-deprecated part with revision 0
        assertEquals(DocumentPartFamily.NOTICE, DocumentPartType.NOTICE_1_0.getFamily());
        assertEquals("1.0", DocumentPartType.NOTICE_1_0.getVersion());
        assertEquals(0, DocumentPartType.NOTICE_1_0.getRevision());
        assertFalse(DocumentPartType.NOTICE_1_0.isDeprecated());
        assertNull(DocumentPartType.NOTICE_1_0.getSupportedUntil());
    }

    @Test
    public void testResolveCanonicalDotNormalizedAndLegacyFallback() {
        // Canonical explicit versions
        assertEquals(DocumentPartType.ANNEX_1_0, DocumentPartType.resolve("ANNEX_1_0"));
        assertEquals(DocumentPartType.VULNERABILITY_REPORT_1_0, DocumentPartType.resolve("VULNERABILITY_REPORT_1_0"));
        assertEquals(DocumentPartType.CUSTOM_CONTENT_1_0, DocumentPartType.resolve("CUSTOM_CONTENT_1_0"));
        assertEquals(DocumentPartType.NOTICE_1_0, DocumentPartType.resolve("NOTICE_1_0"));

        // Dot-normalized version syntax
        assertEquals(DocumentPartType.ANNEX_1_0, DocumentPartType.resolve("ANNEX_1.0"));
        assertEquals(DocumentPartType.VULNERABILITY_REPORT_1_0, DocumentPartType.resolve("VULNERABILITY_REPORT_1.0"));

        // Backwards-compatible unversioned fallback to 1_0
        for (DocumentPartFamily family : DocumentPartFamily.values()) {
            DocumentPartType resolved = DocumentPartType.resolve(family.name());
            assertEquals(family, resolved.getFamily());
            assertEquals("1.0", resolved.getVersion());
            assertEquals(0, resolved.getRevision());
            assertEquals(family.name() + "_1_0", resolved.name());
        }

        // Family + version overload
        assertEquals(DocumentPartType.VULNERABILITY_REPORT_1_0,
                DocumentPartType.resolve(DocumentPartFamily.VULNERABILITY_REPORT, "1.0"));
        assertEquals(DocumentPartType.ANNEX_1_0,
                DocumentPartType.resolve(DocumentPartFamily.ANNEX, null));
        assertEquals(DocumentPartType.ANNEX_1_0,
                DocumentPartType.resolve(DocumentPartFamily.ANNEX, "   "));
    }

    @Test
    public void testResolveRejectsUnknownTypesAndUnknownVersions() {
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve(null));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve(""));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("   "));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("UNKNOWN_PART"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("ANNEX_1_0_0"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("ANNEX_1.0.0"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("ANNEX_2_0"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve("ANNEX_2.0"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve((DocumentPartFamily) null, "1.0"));
        assertThrows(IllegalArgumentException.class, () -> DocumentPartType.resolve(DocumentPartFamily.ANNEX, "2.0"));
    }

    @Test
    public void testFamilyHelpersAndPropertyKeyPrefix() {
        assertEquals("ANNEX", DocumentPartType.ANNEX_1_0.getBaseName());
        assertEquals("annex", DocumentPartType.ANNEX_1_0.getPropertyKeyPrefix());
        assertEquals("VULNERABILITY_REPORT", DocumentPartType.VULNERABILITY_REPORT_1_0.getBaseName());
        assertEquals("vulnerability.report", DocumentPartType.VULNERABILITY_REPORT_1_0.getPropertyKeyPrefix());
        assertEquals("initial.license.documentation", DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0.getPropertyKeyPrefix());
        assertEquals("notice", DocumentPartType.NOTICE_1_0.getPropertyKeyPrefix());

        List<DocumentPartType> vulnVersions = DocumentPartType.getVersions(DocumentPartFamily.VULNERABILITY_REPORT);
        assertEquals(Collections.singletonList(DocumentPartType.VULNERABILITY_REPORT_1_0), vulnVersions);
    }

    @Test
    public void testHandlerRegistryRejectsNull() {
        assertThrows(IllegalStateException.class, () -> DocumentPartHandlerRegistry.getHandler(null));
    }

    @Test
    public void testDescriptorRejectsDuplicateInventoryContextWithinSameFamily() {
        InventoryContext sharedContext = new InventoryContext(new Inventory(), "shared-inv", "shared-inv", null, null);
        DocumentPart first = new DocumentPart("part-1", Collections.singletonList(sharedContext), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap());
        DocumentPart second = new DocumentPart("part-2", Collections.singletonList(sharedContext), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap());

        DocumentDescriptor descriptor = new DocumentDescriptor();
        descriptor.setIdentifier("dup-family-test");
        descriptor.setDocumentType(DocumentType.VULNERABILITY_REPORT);
        descriptor.setLanguage("en");
        descriptor.setTargetDocumentDir(new File("target/test-dup-family"));
        descriptor.setDocumentParts(Arrays.asList(first, second));

        IllegalStateException ex = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(ex.getMessage().contains("VULNERABILITY_REPORT"));
    }
}
