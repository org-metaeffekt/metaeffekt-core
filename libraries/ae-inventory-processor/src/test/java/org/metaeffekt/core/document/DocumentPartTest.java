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
package org.metaeffekt.core.document;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.DocumentPartType;
import org.metaeffekt.core.document.model.DocumentType;
import org.metaeffekt.core.document.report.DocumentDescriptorReportGenerator;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;
import org.metaeffekt.core.util.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class DocumentPartTest {

        File targetReportDir = new File("target/test-document-parts");

    @Test
    public void generateDocument() throws IOException {
        cleanUpTargetReportDir();

        DocumentDescriptor documentDescriptor = new DocumentDescriptor();

        Inventory inventory = new Inventory();
        InventoryContext inventoryContext = new InventoryContext(inventory, "test", "test", null, null);
        List<InventoryContext> contexts = new ArrayList<>();
        contexts.add(inventoryContext);
        Map<String, String> partParams = new HashMap<>();

        List<DocumentPart> parts = new ArrayList<>();

        DocumentPart vulnerabilityReportPart = new DocumentPart("test", contexts, DocumentPartType.VULNERABILITY_REPORT_1_0_0, partParams);
        DocumentPart annexPart = new DocumentPart("test", contexts, DocumentPartType.ANNEX_1_0_0, partParams);
        parts.add(annexPart);
        parts.add(vulnerabilityReportPart);

        Map<String, String> documentParams = new HashMap<>();
        documentParams.put("targetLicensesDir", "test");
        documentParams.put("targetComponentsDir", "test");
        documentDescriptor.setDocumentParts(parts);
        documentDescriptor.setLanguage("en");
        documentDescriptor.setDocumentType(DocumentType.ANNEX);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setParams(documentParams);
        documentDescriptor.setIdentifier("annex");

        DocumentDescriptorReportGenerator documentDescriptorReportGenerator = new DocumentDescriptorReportGenerator();
        documentDescriptorReportGenerator.generate(documentDescriptor);
    }

    public void cleanUpTargetReportDir() throws IOException {
        if (targetReportDir.exists()) {
            FileUtils.deleteDirectory(targetReportDir);
        }
        if (targetReportDir.mkdirs()) {
            log.info("Created target report dir: {}", targetReportDir);
        }
    }
}
