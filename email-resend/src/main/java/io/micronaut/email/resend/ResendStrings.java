/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.email.resend;

import io.micronaut.core.annotation.Internal;

/**
 * Makes text from requests or responses safe to put in exception messages and logs.
 */
@Internal
final class ResendStrings {
    private static final int MAX_LENGTH = 200;
    private static final String ELLIPSIS = "...";

    private ResendStrings() {
    }

    /**
     * Truncates the text to 200 characters and replaces control characters, such as line breaks, with spaces, so that
     * the text cannot forge log lines (CWE-117).
     *
     * @param text Text, for example from a Resend response
     * @return Sanitized text
     */
    static String sanitize(String text) {
        String truncated = text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) + ELLIPSIS : text;
        StringBuilder sb = new StringBuilder(truncated.length());
        truncated.codePoints().forEach(c -> sb.appendCodePoint(Character.isISOControl(c) ? ' ' : c));
        return sb.toString();
    }
}
