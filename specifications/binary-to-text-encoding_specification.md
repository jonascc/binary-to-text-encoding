# Base64 and Base62 Encoder/Decoder: Functional Requirements

Oct 3, 2026 · @Jonas

## Overview and scope

The program is an interactive command-line application, built with Java, Spring Boot 4 and Spring Shell 4, and run without a web server. It encodes and decodes Base64, for text and for files, and Base62, for text only, using hand-written implementations of both algorithms.

| Decision | Choice |
| --- | --- |
| Interface | Interactive Spring Shell prompt with named commands |
| Framework | Spring Boot 4 with Spring Shell 4, and no web server |
| Java and build tool | Java 25, built with Gradle |
| Input | Text and files for Base64; text only for Base62 |
| Base64 logic | Written by hand; `java.util.Base64` is not used in program code |
| Base64 variant | Standard Base64 (RFC 4648, section 4) with `=` padding written by the encoder; the decoder also accepts input without padding |
| Base62 variant | Alphabet `0`–`9`, `A`–`Z`, `a`–`z`; no padding; one `0` character per leading zero byte |
| Base62 logic | Written by hand, including the long division; `java.math.BigInteger` is not used in program code |
| Text charset | UTF-8 in both directions |

All nine rows are confirmed decisions.

## Platform and framework

The program is a Spring Boot 4 application that starts no web server and opens no network port.

| ID | Requirement |
| --- | --- |
| APP-1 | The program is built with Spring Boot 4, Spring Shell 4 and Java 25. |
| APP-2 | The application runs with no web server: it includes no web starter, its web application type is set to none, and it opens no network port. |
| APP-3 | The interface is built with Spring Shell 4. Its interactive shell starts automatically once the application has started. |
| APP-4 | When the user runs `exit` or the input stream ends, the application shuts down and the process ends with exit code 0. |
| APP-5 | The Spring banner and startup log lines do not appear on the console. The first thing the user sees is the shell prompt. |
| APP-6 | The project builds with Gradle 9.1 or later, through the Gradle wrapper, and produces one executable JAR that runs with `java -jar`. |
| APP-7 | The Base64 core (ALG-6) is plain Java with no Spring imports. Spring may register it as a bean, but its tests run without starting the application. |

Sources: [Spring Boot 4.0 system requirements](https://docs.spring.io/spring-boot/4.0/system-requirements.html) for Java 17 to 25 support; the [Gradle compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html) for Gradle 9.1 as the first release that runs on Java 25; the [Spring Shell 4 migration guide](https://github.com/spring-projects/spring-shell/wiki/v4-migration-guide) for Spring Shell 4 requiring Spring Boot 4; and the [Spring Shell reference](https://docs.spring.io/spring-shell/reference/commands/syntax.html) for command syntax and built-in commands.

## Shell commands

The program opens a Spring Shell prompt and offers four commands of its own, plus the built-in `help` and `exit`.

| Command | Options | Program shows |
| --- | --- | --- |
| `encode-text` | `--text`: the text to encode; `--base`: 64 (default) or 62 | The encoded string |
| `decode-text` | `--text`: the string to decode; `--base`: 64 (default) or 62 | The decoded text |
| `encode-file` | `--input`: the file to read; `--output`: the file to write | Bytes read and characters written |
| `decode-file` | `--input`: the file to read; `--output`: the file to write | Characters read and bytes written |
| `help` | None | The list of commands with their descriptions |
| `exit` | None | Nothing; the program ends |

Examples: `encode-text --text "hello world"` prints `aGVsbG8gd29ybGQ=`, and `encode-text --text "hello world" --base 62` prints `AAwf93rvy4aWQVw`.

| ID | Requirement |
| --- | --- |
| UI-1 | On start, the program shows the Spring Shell prompt and waits for a command. |
| UI-2 | After every command, successful or failed, the prompt appears again. |
| UI-3 | The program keeps running until the user runs `exit`. |
| UI-4 | An unknown command or a missing required option shows an error message, and the prompt appears again. |
| UI-5 | Each result is printed on its own line after a label, so it can be copied without extra characters. |
| UI-6 | If the input stream ends (Ctrl+D or Ctrl+Z), the program exits cleanly. |
| UI-7 | Commands are defined with Spring Shell's `@Command` annotation and take named options. Each option has a long name and a one-letter short name: `--text` and `-t`, `--input` and `-i`, `--output` and `-o`, `--base` and `-b`. |
| UI-8 | Every command and every option has a description, and `help` lists all four commands. |
| UI-9 | `--base` is available on the text commands only. It accepts 64 or 62 and defaults to 64. |

Spring Shell's other built-in commands (`clear`, `version`, `script`) may stay enabled; nothing in this spec depends on them.

## Text encoding and decoding

The text commands take their input from the `--text` option and treat text as UTF-8.

| ID | Requirement |
| --- | --- |
| TXT-1 | `encode-text` converts the value of `--text` to bytes using UTF-8 and prints the result in the encoding chosen by `--base`. |
| TXT-2 | `decode-text` decodes the value of `--text` with the encoding chosen by `--base` and prints the resulting bytes as UTF-8 text. |
| TXT-3 | The text is one option value on one line. Text that contains spaces is wrapped in double quotes. |
| TXT-4 | When encoding, spaces inside the quotes are kept, including leading and trailing ones. |
| TXT-5 | An empty value produces an empty result, not an error. |
| TXT-6 | If the decoded bytes are not valid UTF-8, the program says the data is not text and suggests `decode-file` instead of printing unreadable characters. |
| TXT-7 | Running `decode-text` on the output of `encode-text` with the same `--base` always returns the original text exactly. |

## File encoding and decoding

The file commands read raw bytes, so they work for any file type, not only text files.

| ID | Requirement |
| --- | --- |
| FILE-1 | `encode-file` reads the file given by `--input` as raw bytes and writes the Base64 result to the file given by `--output` as ASCII text. |
| FILE-2 | `decode-file` reads Base64 text from the file given by `--input` and writes the decoded bytes to the file given by `--output`. |
| FILE-3 | Encoded output is written as one line with no line breaks. |
| FILE-4 | If the output file already exists, the program asks for confirmation before overwriting it. |
| FILE-5 | The input path and the output path must not point to the same file. |
| FILE-6 | On success, the program shows the size of the input and of the output. |
| FILE-7 | Files are loaded fully into memory. The program handles files up to 50 MB and reports a clear error for a file too large to load. |
| FILE-8 | Encoding a file and then decoding the result produces a file identical to the original, byte for byte. |
| FILE-9 | An empty input file produces an empty output file, not an error. |
| FILE-10 | The file commands support Base64 only. Base62 is not offered for files, because its conversion time grows with the square of the input size. |

## Base64 algorithm

Encoding and decoding are implemented in the project's own code, following RFC 4648 section 4, with no Base64 library.

| ID | Requirement |
| --- | --- |
| ALG-1 | Program code does not call `java.util.Base64` or any third-party Base64 library. Tests may use `java.util.Base64` as a reference. |
| ALG-2 | The alphabet is `A`–`Z` (values 0–25), `a`–`z` (26–51), `0`–`9` (52–61), `+` (62) and `/` (63). |
| ALG-3 | The encoder takes input in groups of 3 bytes (24 bits), splits each group into four 6-bit values, and maps each value to its alphabet character. |
| ALG-4 | If 1 byte is left at the end, the encoder outputs 2 characters followed by `==`. If 2 bytes are left, it outputs 3 characters followed by `=`. |
| ALG-5 | The decoder turns each group of 4 characters back into 3 bytes. A group ending in `=` gives 2 bytes, and a group ending in `==` gives 1 byte. |
| ALG-6 | The core is two operations that work on bytes only: encode (bytes to Base64 string) and decode (Base64 string to bytes). They contain no console or file code. |
| ALG-7 | The text commands and the file commands all use the same core operations. |
| ALG-8 | The decoder also accepts input without padding. A final group of 3 characters gives 2 bytes, and a final group of 2 characters gives 1 byte. A final group of 1 character is invalid. |

Worked example: `Man` is the bytes 0x4D 0x61 0x6E, which split into the 6-bit values 19, 22, 5 and 46, giving `TWFu`. The output length is always 4 × ceil(n ÷ 3) characters for n input bytes.

Implementation note: Java's `byte` is signed, so each byte needs `& 0xFF` before shifting. The `////` and `++++` cases in the acceptance tests catch this mistake.

## Base62 algorithm

Base62 has no standard, so this section fixes its rules. The encoder treats the input as one large number and converts it to base 62 with long division written by hand.

| ID | Requirement |
| --- | --- |
| B62-1 | Program code does not use `java.math.BigInteger` or any Base62 library. Tests may use `BigInteger` as a reference. |
| B62-2 | The alphabet is `0`–`9` (values 0–9), `A`–`Z` (10–35) and `a`–`z` (36–61). |
| B62-3 | The encoder reads the input bytes as one unsigned number, most significant byte first, and divides it by 62 repeatedly until the quotient is zero. Each remainder is one output character, and the last remainder is the first character. |
| B62-4 | Each division is one pass over a byte array in the program's own code. For each byte, the running remainder times 256 plus the byte is divided by 62, giving one quotient byte and a new remainder. |
| B62-5 | Each leading zero byte of the input becomes one leading `0` character. The conversion runs on the bytes after them. |
| B62-6 | The decoder reverses this. Each leading `0` character becomes one zero byte, and the remaining characters are folded into a byte array by multiplying it by 62 and adding each character's value, also by hand. |
| B62-7 | There is no padding, and empty input gives empty output in both directions. |
| B62-8 | Base62 offers the same two byte-level operations as Base64 (ALG-6), so both codecs share one interface and the text commands choose between them. |

Worked example: `f` is the byte 0x66, the number 102. 102 ÷ 62 is 1 remainder 40, and 1 ÷ 62 is 0 remainder 1, so the values are 1 and 40 and the output is `1e`.

With these rules, every string of alphabet characters decodes to exactly one byte array, so Base62 needs no equivalent of the padding and trailing-bit checks.

Implementation note: every division pass walks the whole array and produces one character, so the time grows with the square of the input length. That is why Base62 is limited to the text commands.

## Validation and error handling

Every error produces a plain message and a return to the shell prompt; the program never shows a Java stack trace or exits on bad input.

| ID | Condition | Program response |
| --- | --- | --- |
| ERR-1 | Base64 input contains spaces, tabs or line breaks | Whitespace is removed before decoding by both decode commands. This lets line-wrapped Base64 from other tools decode. |
| ERR-2 | A character outside the alphabet of the chosen encoding. In Base62 this includes `+`, `/` and `=`. | Decoding is rejected. The message names the character and its position. |
| ERR-3 | After whitespace is removed, the length is 1 more than a multiple of 4, or the input has padding and its length is not a multiple of 4 (as in `Zg=`) | Decoding is rejected. One leftover character can never form a byte, and padding must be complete when it is present. |
| ERR-4 | `=` appears anywhere except the last one or two positions, or more than two `=` appear | Decoding is rejected. |
| ERR-5 | `decode-text` produces bytes that are not valid UTF-8 | The program says the data is not text and suggests `decode-file`. |
| ERR-6 | Input file does not exist, is a folder, or cannot be read | The message names the path and the reason. |
| ERR-7 | Output file cannot be written (missing folder, no permission) | The message names the path and the reason. |
| ERR-8 | A file decode fails validation | No output file is created or changed. |
| ERR-9 | Any unexpected failure | The program shows a short message and returns to the shell prompt. |
| ERR-10 | An unknown command, or a command with a required option missing | Spring Shell's own error message is shown, with no stack trace. |
| ERR-11 | The unused trailing bits of the final group are not zero, with or without padding, as in `Zh==` or `Zm9=` | Decoding is rejected. |
| ERR-12 | `--base` has a value other than 64 or 62 | The command is rejected, and the message lists the two valid values. |

ERR-3, ERR-4 and ERR-11 apply to Base64 only, because Base62 has no padding and no unused bits.

## Acceptance tests

The program is done when every case below passes. The first seven are the official test vectors from RFC 4648 section 10, and each must also decode back to its input.

| Operation | Input | Expected result |
| --- | --- | --- |
| Encode | (empty) | (empty) |
| Encode | `f` | `Zg==` |
| Encode | `fo` | `Zm8=` |
| Encode | `foo` | `Zm9v` |
| Encode | `foob` | `Zm9vYg==` |
| Encode | `fooba` | `Zm9vYmE=` |
| Encode | `foobar` | `Zm9vYmFy` |
| Encode | `café` (UTF-8, 5 bytes) | `Y2Fmw6k=` |
| Encode | Bytes 0xFF 0xFF 0xFF | `////` |
| Encode | Bytes 0xFB 0xEF 0xBE | `++++` |
| Decode | `Zm9v` and `YmFy` on two lines | `foobar` |
| Decode | `Zg` (no padding) | `f` |
| Decode | `Zm8` (no padding) | `fo` |
| Decode | `Zm9*` | Rejected: invalid character `*` at position 4 |
| Decode | `Zm9vY` | Rejected: one leftover character cannot form a byte |
| Decode | `Zg=a` | Rejected: padding in the wrong place |
| Decode | `Z===` | Rejected: too much padding |
| Decode | `Zg=` | Rejected: incomplete padding |
| Decode | `Zh==` | Rejected: unused trailing bits are not zero |
| Decode | `Zm9=` | Rejected: unused trailing bits are not zero |
| Decode | `Zm9` (no padding) | Rejected: unused trailing bits are not zero |
| `decode-text` | `////` | Rejected as text: not valid UTF-8, suggests `decode-file` |

The Base62 cases below use `--base 62`, and each encode case must also decode back to its input.

| Operation | Input | Expected result |
| --- | --- | --- |
| Encode | (empty) | (empty) |
| Encode | `f` | `1e` |
| Encode | `fo` | `6ox` |
| Encode | `foo` | `SAPP` |
| Encode | `foobar` | `VytN8Wjy` |
| Encode | `hello world` | `AAwf93rvy4aWQVw` |
| Encode | `café` (UTF-8, 5 bytes) | `7VuRskb` |
| Encode | Byte 0xFF | `47` |
| Encode | Bytes 0xFF 0xFF | `H31` |
| Encode | Byte 0x00 | `0` |
| Encode | Bytes 0x00 0x00 0x01 | `001` |
| Decode | `0SAPP` | Byte 0x00 followed by the bytes of `foo` |
| Decode | `SAP+` | Rejected: invalid character `+` at position 4 |
| Decode | `1e==` | Rejected: invalid character `=` at position 3 |
| Either text command | `--base 58` | Rejected: the valid values are 64 and 62 |

The cases given as raw bytes are tests of the Base62 core, because the text commands cannot produce those bytes from typed text.

Three further checks cover what a table cannot:

- Round trip on a binary file: encode a file such as a PNG or a JAR, decode the result, and confirm the copy matches the original byte for byte.
- Reference comparison: for random byte arrays of length 0 to 1,000, the encoder's output equals the output of `java.util.Base64`, and the decoder returns the original bytes.
- Base62 reference comparison: for random byte arrays of length 0 to 200, some with leading zero bytes, the encoder's output equals a reference built in the test with `java.math.BigInteger`, and the decoder returns the original bytes.

## Out of scope

This version leaves out the following:

- URL-safe Base64 (`-` and `_`) and MIME output wrapped at 76 characters
- Non-interactive mode (one command run straight from the operating system command line), script files and a graphical interface
- Streaming files too large to hold in memory
- Multi-line text in a text command; the file commands cover that case

## Implementation to-do list

Eight steps, built from the inside out, each ending in something you can run or test before moving on. The codes in brackets are the requirements each task covers.

### Step 1: Project setup

- [ ] Turn off the web server, the banner and the startup log lines on the console (APP-2, APP-5)
- [ ] Build the JAR, run it, and confirm the prompt appears and `help` and `exit` work (APP-3, APP-4, UI-1, UI-3)

### Step 2: Base64 encoder

- [ ] Define the codec interface in plain Java: encode bytes to a string, decode a string to bytes (ALG-6, B62-8)
- [ ] Write the encoder: 3-byte groups, the alphabet table, and padding for 1 or 2 leftover bytes (ALG-2, ALG-3, ALG-4)
- [ ] Unit-test every Encode row of the first acceptance table, including `////` and `++++`

### Step 3: Base64 decoder

- [ ] Decode full groups and padded final groups (ALG-5)
- [ ] Accept input without padding (ALG-8)
- [ ] Add validation: whitespace removal, invalid characters with their position, length, padding placement and trailing bits (ERR-1, ERR-2, ERR-3, ERR-4, ERR-11)
- [ ] Unit-test every Decode row of the first acceptance table
- [ ] Add the reference comparison test against `java.util.Base64`, and confirm program code never calls it (ALG-1)

### Step 4: Text commands

- [ ] Add `encode-text` and `decode-text` with `--text` and `-t`, each with a description (TXT-1, TXT-2, TXT-3, TXT-4, TXT-5, UI-7, UI-8)
- [ ] Decode UTF-8 strictly and show the "not text" message for invalid bytes (TXT-6, ERR-5)
- [ ] Print each result on its own line after a label (UI-5)
- [ ] Turn every failure into a plain message with no stack trace, and check the prompt returns (ERR-9, ERR-10, UI-2, UI-4)

### Step 5: File commands

- [ ] Add `encode-file` and `decode-file` with `--input` and `--output`, writing encoded output as one line (FILE-1, FILE-2, FILE-3, FILE-10)
- [ ] Check the paths: missing or unreadable input, unwritable output, same file for both, and the 50 MB limit (FILE-5, FILE-7, ERR-6, ERR-7)
- [ ] Ask for confirmation before overwriting an existing output file (FILE-4)
- [ ] Show input and output sizes on success, and create no output file when a decode fails (FILE-6, ERR-8)
- [ ] Test a binary file round trip and an empty file (FILE-8, FILE-9)

### Step 6: Base62 codec

- [ ] Write the encoder: count leading zero bytes, then repeated division by 62 on the byte array (B62-2, B62-3, B62-4, B62-5, B62-7)
- [ ] Write the decoder: leading `0` characters, then multiply by 62 and add, with the invalid-character check (B62-6, ERR-2)
- [ ] Unit-test every row of the Base62 acceptance table against the core
- [ ] Add the reference comparison test using `BigInteger`, and confirm program code never uses it (B62-1)

### Step 7: The `--base` option

- [ ] Add `--base` and `-b` to the two text commands, defaulting to 64, and select the codec from it (UI-9, TXT-1, TXT-2)
- [ ] Reject any value other than 64 or 62 with a message listing both (ERR-12)
- [ ] Check a round trip with `--base 62` in the running shell (TXT-7)

### Step 8: Final check

- [ ] Walk through both acceptance tables in the running shell
- [ ] Check that Ctrl+D ends the program cleanly with exit code 0 (UI-6, APP-4)
- [ ] Run the full build and all tests from a clean checkout with the Gradle wrapper (APP-6)
