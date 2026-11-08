package com.jonas.binary_to_text_encoding.codec;

import java.io.IOException;
import java.math.BigInteger;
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

class Base62CodecTest {

	private final Base62Codec codec = new Base62Codec();

	private static byte[] bytes(int... values) {
		byte[] b = new byte[values.length];
		for (int i = 0; i < values.length; i++) {
			b[i] = (byte) values[i];
		}
		return b;
	}

	private void assertRejected(String input, String expectedMessage) {
		InvalidEncodingException e = assertThrows(InvalidEncodingException.class, () -> codec.decode(input));
		assertEquals(expectedMessage, e.getMessage());
	}

	// Acceptance table: text vectors, each also decodes back (B62-3, B62-7)
	@ParameterizedTest(name = "\"{0}\" <-> \"{1}\"")
	@CsvSource(value = {
			"'',''",
			"f,1e",
			"fo,6ox",
			"foo,SAPP",
			"foobar,VytN8Wjy",
			"hello world,AAwf93rvy4aWQVw",
			"café,7VuRskb"
	})
	void textVectorsRoundTrip(String text, String encoded) {
		assertEquals(encoded, codec.encode(text.getBytes(StandardCharsets.UTF_8)));
		assertEquals(text, new String(codec.decode(encoded), StandardCharsets.UTF_8));
	}

	// Acceptance table: raw-byte cases, including leading zero bytes (B62-5)
	@Test
	void rawByteVectorsRoundTrip() {
		assertEquals("47", codec.encode(bytes(0xFF)));
		assertEquals("H31", codec.encode(bytes(0xFF, 0xFF)));
		assertEquals("0", codec.encode(bytes(0x00)));
		assertEquals("001", codec.encode(bytes(0x00, 0x00, 0x01)));
		assertArrayEquals(bytes(0xFF), codec.decode("47"));
		assertArrayEquals(bytes(0xFF, 0xFF), codec.decode("H31"));
		assertArrayEquals(bytes(0x00), codec.decode("0"));
		assertArrayEquals(bytes(0x00, 0x00, 0x01), codec.decode("001"));
	}

	@Test
	void leadingZeroCharacterBecomesZeroByte_B62_6() {
		byte[] expected = bytes('\0', 'f', 'o', 'o');
		assertArrayEquals(expected, codec.decode("0SAPP"));
	}

	@Test
	void rejectsCharactersOutsideTheAlphabet_ERR2() {
		assertRejected("SAP+", "Invalid character '+' at position 4");
		assertRejected("1e==", "Invalid character '=' at position 3");
		assertRejected("a/b", "Invalid character '/' at position 2");
	}

	@Test
	void emptyInGivesEmptyOut_B62_7() {
		assertEquals("", codec.encode(new byte[0]));
		assertEquals(0, codec.decode("").length);
	}

	// B62-1 reference comparison with BigInteger, allowed in tests only
	private static String reference(byte[] data) {
		int zeros = 0;
		while (zeros < data.length && data[zeros] == 0) {
			zeros++;
		}
		String alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
		BigInteger n = new BigInteger(1, java.util.Arrays.copyOfRange(data, zeros, data.length));
		StringBuilder sb = new StringBuilder();
		while (n.signum() > 0) {
			BigInteger[] qr = n.divideAndRemainder(BigInteger.valueOf(62));
			sb.append(alphabet.charAt(qr[1].intValue()));
			n = qr[0];
		}
		return "0".repeat(zeros) + sb.reverse();
	}

	@Test
	void matchesBigIntegerReferenceForRandomInput() {
		Random random = new Random(7);
		for (int i = 0; i < 2000; i++) {
			byte[] data = new byte[random.nextInt(201)];
			random.nextBytes(data);
			int zeros = random.nextInt(4) == 0 ? random.nextInt(Math.min(data.length, 5) + 1) : 0;
			for (int z = 0; z < zeros; z++) {
				data[z] = 0;
			}
			String expected = reference(data);
			assertEquals(expected, codec.encode(data));
			assertArrayEquals(data, codec.decode(expected));
		}
	}

	@Test
	void allZeroBytesRoundTrip() {
		byte[] data = new byte[5];
		assertEquals("00000", codec.encode(data));
		assertArrayEquals(data, codec.decode("00000"));
	}

	// B62-1: program code never uses BigInteger
	@Test
	void programCodeDoesNotUseBigInteger() throws IOException {
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			List<Path> offenders = files.filter(p -> p.toString().endsWith(".java"))
					.filter(p -> {
						try {
							return Files.readString(p).contains("BigInteger");
						}
						catch (IOException e) {
							throw new IllegalStateException(e);
						}
					})
					.toList();
			assertTrue(offenders.isEmpty(), "BigInteger used in: " + offenders);
		}
	}
}
