package com.jonas.binary_to_text_encoding.codec;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Base64CodecDecodeTest {

	private final Base64Codec codec = new Base64Codec();

	private String decodeToText(String input) {
		return new String(codec.decode(input), StandardCharsets.UTF_8);
	}

	private void assertRejected(String input, String expectedMessagePart) {
		InvalidEncodingException e = assertThrows(InvalidEncodingException.class, () -> codec.decode(input));
		assertTrue(e.getMessage().contains(expectedMessagePart),
				"message was: " + e.getMessage());
	}

	// ALG-5: every encode vector decodes back to its input
	@ParameterizedTest(name = "\"{1}\" -> \"{0}\"")
	@CsvSource(value = {
			"'',''",
			"f,Zg==",
			"fo,Zm8=",
			"foo,Zm9v",
			"foob,Zm9vYg==",
			"fooba,Zm9vYmE=",
			"foobar,Zm9vYmFy",
			"café,Y2Fmw6k="
	})
	void decodesRfcVectors(String expected, String encoded) {
		assertEquals(expected, decodeToText(encoded));
	}

	@Test
	void decodesAllOnesAndPlusCases() {
		assertArrayEquals(new byte[] {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF}, codec.decode("////"));
		assertArrayEquals(new byte[] {(byte) 0xFB, (byte) 0xEF, (byte) 0xBE}, codec.decode("++++"));
	}

	// ERR-1
	@Test
	void removesWhitespaceBeforeDecoding() {
		assertEquals("foobar", decodeToText("Zm9v\nYmFy"));
		assertEquals("foobar", decodeToText(" Zm9v\r\n\tYmFy \n"));
	}

	// ALG-8
	@Test
	void acceptsInputWithoutPadding() {
		assertEquals("f", decodeToText("Zg"));
		assertEquals("fo", decodeToText("Zm8"));
		assertEquals("fooba", decodeToText("Zm9vYmE"));
	}

	// ERR-2
	@Test
	void rejectsInvalidCharacterWithPosition() {
		assertRejected("Zm9*", "Invalid character '*' at position 4");
	}

	// ERR-3
	@Test
	void rejectsOneLeftoverCharacter() {
		assertRejected("Zm9vY", "one leftover character");
	}

	@Test
	void rejectsIncompletePadding() {
		assertRejected("Zg=", "Incomplete padding");
	}

	// ERR-4
	@Test
	void rejectsPaddingInTheWrongPlace() {
		assertRejected("Zg=a", "wrong place");
		assertRejected("Zg==Zg==", "wrong place");
	}

	@Test
	void rejectsTooMuchPadding() {
		assertRejected("Z===", "Too much padding");
	}

	// ERR-11
	@Test
	void rejectsNonZeroTrailingBits() {
		assertRejected("Zh==", "trailing bits");
		assertRejected("Zm9=", "trailing bits");
		assertRejected("Zm9", "trailing bits");
	}

	@Test
	void emptyAndWhitespaceOnlyInputDecodeToNothing() {
		assertEquals(0, codec.decode("").length);
		assertEquals(0, codec.decode(" \n").length);
	}

	// Reference comparison against java.util.Base64 (allowed in tests, ALG-1)
	@Test
	void matchesJavaUtilBase64ForRandomInput() {
		Random random = new Random(42);
		for (int n = 0; n <= 1000; n++) {
			byte[] data = new byte[random.nextInt(1001)];
			random.nextBytes(data);
			String reference = java.util.Base64.getEncoder().encodeToString(data);
			assertEquals(reference, codec.encode(data));
			assertArrayEquals(data, codec.decode(reference));
		}
	}

	// ALG-1: program code never uses java.util.Base64
	@Test
	void programCodeDoesNotUseJavaUtilBase64() throws IOException {
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			List<Path> offenders = files.filter(p -> p.toString().endsWith(".java"))
					.filter(p -> {
						try {
							String source = Files.readString(p);
							return source.contains("java.util.Base64");
						}
						catch (IOException e) {
							throw new IllegalStateException(e);
						}
					})
					.toList();
			assertTrue(offenders.isEmpty(), "java.util.Base64 used in: " + offenders);
		}
	}
}
