/*
 * Copyright 2018 OpenAPI-Generator Contributors (https://openapi-generator.tech)
 * Copyright 2018 SmartBear Software
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.openapitools.codegen.ignore.rules;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public class IgnoreLineParser {
    @Getter
    enum Token {
        MATCH_ALL("**"),
        MATCH_ANY("*"),
        ESCAPED_EXCLAMATION("\\!"),
        ESCAPED_SPACE("\\ "),
        PATH_DELIM("/"),
        NEGATE("!"),
        TEXT(null),
        DIRECTORY_MARKER("/"),
        ROOTED_MARKER("/"),
        COMMENT(null);

        private final String pattern;

        Token(String pattern) {
            this.pattern = pattern;
        }

    }

    // NOTE: Comments that start with a : (e.g. //:) are pulled from git documentation for .gitignore
    // see: https://github.com/git/git/blob/90f7b16b3adc78d4bbabbd426fb69aa78c714f71/Documentation/gitignore.txt
    static List<Part> parse(String text) throws ParserException {
        List<Part> parts = new ArrayList<>();
        StringBuilder pendingText = new StringBuilder();
        int index = consumePrefix(text, pendingText, parts);
        while (index < text.length()) {
            index = consumeNext(text, index, pendingText, parts);
        }
        if (pendingText.length() > 0) {
            //: Trailing spaces are ignored unless they are quoted with backslash ("`\`")
            parts.add(new Part(Token.TEXT, pendingText.toString().trim()));
        }
        return parts;
    }

    private static int consumePrefix(String text, StringBuilder pendingText, List<Part> parts) throws ParserException {
        if (text.isEmpty()) {
            return 0;
        }

        int nextIndex = 0;
        switch (text.charAt(0)) {
            case '#':
                //: A line starting with # serves as a comment.
                parts.add(new Part(Token.COMMENT, text));
                nextIndex = text.length();
                break;
            case '!':
                if (text.length() == 1) {
                    throw new ParserException("Negation with no negated pattern.");
                }
                parts.add(new Part(Token.NEGATE));
                nextIndex = 1;
                break;
            case '/':
                parts.add(new Part(Token.ROOTED_MARKER));
                nextIndex = 1;
                break;
            case '\\':
                //: A backslash before the first hash makes it part of the pattern.
                if (text.length() > 1 && text.charAt(1) == '#') {
                    pendingText.append('#');
                    nextIndex = 2;
                }
                break;
            default:
                break;
        }
        return nextIndex;
    }

    private static int consumeNext(String text, int index, StringBuilder pendingText, List<Part> parts) throws ParserException {
        char current = text.charAt(index);
        char next = index < text.length() - 1 ? text.charAt(index + 1) : '\0';
        int nextIndex;
        switch (current) {
            case '*':
                nextIndex = consumeWildcard(text, index, next, pendingText, parts);
                break;
            case '/':
                nextIndex = consumeSlash(text, index, next, pendingText, parts);
                break;
            case '\\':
                nextIndex = consumeEscape(index, next, pendingText, parts);
                break;
            default:
                pendingText.append(current);
                nextIndex = index + 1;
        }
        return nextIndex;
    }

    private static int consumeWildcard(String text, int index, char next, StringBuilder pendingText, List<Part> parts) throws ParserException {
        if (next == '*') {
            if (index + 2 < text.length() - 1 && text.charAt(index + 2) == '*') {
                throw new ParserException("The pattern *** is invalid.");
            }
            parts.add(new Part(Token.MATCH_ALL));
            return index + 2;
        }

        if (pendingText.length() > 0) {
            emitText(pendingText, parts);
        }
        parts.add(new Part(Token.MATCH_ANY));
        return index + 1;
    }

    private static int consumeEscape(int index, char next, StringBuilder pendingText, List<Part> parts) {
        if (next == ' ') {
            parts.add(new Part(Token.ESCAPED_SPACE));
            return index + 2;
        }
        if (next == '!') {
            parts.add(new Part(Token.ESCAPED_EXCLAMATION));
            return index + 2;
        }
        pendingText.append('\\');
        return index + 1;
    }

    private static int consumeSlash(String text, int index, char next, StringBuilder pendingText, List<Part> parts) {
        if (index == text.length() - 1) {
            emitText(pendingText, parts);
            parts.add(new Part(Token.DIRECTORY_MARKER));
            return index + 1;
        }

        if (pendingText.length() > 0) {
            emitText(pendingText, parts);
        }
        parts.add(new Part(Token.PATH_DELIM));
        return index + (next == '/' ? 2 : 1);
    }

    private static void emitText(StringBuilder pendingText, List<Part> parts) {
        parts.add(new Part(Token.TEXT, pendingText.toString()));
        pendingText.setLength(0);
    }
}
