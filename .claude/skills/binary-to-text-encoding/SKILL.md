---
name: binary-to-text-encoding
description: Implement, modify, test or review the interactive Base64/Base62 encoder-decoder shell app (Java 25, Spring Boot 4, Spring Shell 4, Gradle) defined in specifications/binary-to-text-encoding_specification.md. Use this skill whenever the user works on this project in any way - adding or changing shell commands (encode-text, decode-text, encode-file, decode-file), the hand-written Base64 or Base62 codec, validation and error messages, Gradle setup, or tests - or mentions Base64, Base62, RFC 4648, Spring Shell commands or the requirement IDs (APP-, UI-, TXT-, FILE-, ALG-, B62-, ERR-), even if they don't name the spec.
---

# Base64 / Base62 shell app

The source of truth is `specifications/binary-to-text-encoding_specification.md`. Read the sections relevant to the task before writing code, and cite requirement IDs (e.g. `ERR-11`) in test names and commit messages so behavior stays traceable to the spec. If the spec and a user request conflict, surface the conflict instead of silently picking one.

## Fixed decisions (do not re-open)

- Java 25, Spring Boot 4, Spring Shell 4, Gradle 9.1+ via wrapper; one executable JAR (`java -jar`).
- No web server: no web starter, web application type `NONE`, no port. No banner or startup logs; the first thing visible is the prompt.
- Both codecs are hand-written. Program code must not use `java.util.Base64` or `java.math.BigInteger` (tests may, as references). The reason: the project exists to implement the algorithms.
- Text is UTF-8 both ways. Files are raw bytes. Base62 is text-only; file commands are Base64-only (Base62 is O(n²)).

## Architecture

- A plain-Java codec layer with **no Spring imports** (APP-7), so unit tests run without a Spring context. Both codecs share one interface with two byte-level operations: `encode(byte[]) -> String` and `decode(String) -> byte[]` (ALG-6, B62-8). No console or file code in it.
- A thin Spring Shell layer using `@Command` with named options, each with a long and short name and a description: `--text/-t`, `--input/-i`, `--output/-o`, `--base/-b` (UI-7, UI-8). `--base` exists only on text commands, accepts 64 or 62, default 64.
- Text and file commands call the same codec operations (ALG-7); the commands only choose a codec and handle I/O.
- Validation failures are a dedicated exception type carrying a plain message; the command layer turns it into output and returns to the prompt. Never show a stack trace or exit on bad input (ERR-9).

## Behavior that is easy to get wrong

- **Signed bytes**: mask with `& 0xFF` before shifting. The `////` (0xFF×3) and `++++` (0xFB 0xEF 0xBE) vectors catch this.
- **Base64 decoder**: strip whitespace first (ERR-1); accept missing padding; reject a lone trailing character, partial padding like `Zg=`, `=` anywhere but the last one or two positions, and non-zero unused trailing bits, with or without padding (`Zh==`, `Zm9=`, `Zm9`). Errors for invalid characters name the character and its 1-based position.
- **Base62 encoder**: repeated division of the byte array by 62 written by hand; each leading zero byte becomes one leading `0` character and is excluded from the division. Decoder reverses it with multiply-by-62-and-add on a byte array. `+`, `/`, `=` are invalid characters. No padding; empty in, empty out.
- **Empty input** gives empty output, not an error (TXT-5, FILE-9, B62-7).
- **Non-UTF-8 result in `decode-text`** gives a "not text" message that suggests `decode-file` (TXT-6).
- **File commands**: confirm before overwriting an existing output (FILE-4); reject input and output being the same file (FILE-5); write encoded output as a single line (FILE-3); report input and output sizes (FILE-6); cap at 50 MB with a clear error (FILE-7); a failed decode must not create or modify the output file, so decode fully in memory before writing (ERR-8).
- After every command, success or failure, the prompt returns. `exit` or end of input ends the process with code 0 (APP-4, UI-6).

## Testing

Write tests alongside the code, not at the end.

1. Table-driven tests from the spec's acceptance tables (RFC 4648 vectors, the Base64 rejection cases, the Base62 vectors including raw-byte cases like `0xFF -> 47` and `00 00 01 -> 001`). Every encode case also round-trips.
2. Property-style comparison: random byte arrays (0-1000 bytes) against `java.util.Base64`; random arrays (0-200 bytes, some with leading zeros) against a `BigInteger` reference built in the test.
3. A binary round trip through the file commands (e.g. a PNG or the JAR) compared byte for byte.
4. Codec tests run as plain unit tests with no Spring context; command-level tests cover error messages, `--base 58` rejection (ERR-12), and prompt-return behavior.

Run `./gradlew test` before saying a change is done, and report failures with their output rather than summarizing them away.

## Out of scope

URL-safe Base64, MIME line wrapping, non-interactive/OS-command-line mode, script files, GUI, streaming of huge files, multi-line text in text commands. Don't add these unprompted; mention them if the user asks and point to the spec's out-of-scope list.
