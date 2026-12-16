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

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable declarative node describing a {@code <chapter>} or {@code <topicref>} entry in a preset-driven part bookmap.
 */
@Getter
@EqualsAndHashCode
@ToString
public final class BookMapTopicNode {

    private final String elementName;
    private final String href;
    private final String requiredPropertySwitch;
    private final boolean unwrapIfSingleArtifactType;
    private final List<BookMapTopicNode> children;

    public BookMapTopicNode(String elementName, String href, String requiredPropertySwitch,
                            boolean unwrapIfSingleArtifactType, List<BookMapTopicNode> children) {
        this.elementName = Objects.requireNonNull(elementName, "Element name must not be null.");
        this.href = href;
        this.requiredPropertySwitch = requiredPropertySwitch;
        this.unwrapIfSingleArtifactType = unwrapIfSingleArtifactType;
        this.children = children == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(children));
    }

    public static BookMapTopicNode chapter(String href, BookMapTopicNode... children) {
        return new BookMapTopicNode("chapter", href, null, false, Arrays.asList(children));
    }

    public static BookMapTopicNode chapterWrapper(BookMapTopicNode... children) {
        return new BookMapTopicNode("chapter", null, null, false, Arrays.asList(children));
    }

    public static BookMapTopicNode topicref(String href, BookMapTopicNode... children) {
        return new BookMapTopicNode("topicref", href, null, false, Arrays.asList(children));
    }

    public static BookMapTopicNode conditionalTopicref(String href, String requiredPropertySwitch) {
        return new BookMapTopicNode("topicref", href, requiredPropertySwitch, false, Collections.emptyList());
    }

    public static BookMapTopicNode unwrapOnSingleArtifactTypeTopicref(String href, BookMapTopicNode... children) {
        return new BookMapTopicNode("topicref", href, null, true, Arrays.asList(children));
    }
}
